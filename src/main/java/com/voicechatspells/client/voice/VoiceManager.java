package com.voicechatspells.client.voice;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.voicechatspells.Config;
import com.voicechatspells.VoicechatSpells;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;
import javax.sound.sampled.DataLine.Info;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

public final class VoiceManager {
   public static final float SILENCE_DB = -80.0F;
   private static final int PREROLL_CHUNKS = 8;
   public static final String DEFAULT_MIC = "*default*";
   private static final VoiceManager INSTANCE = new VoiceManager();
   private volatile VoiceManager.Status status = VoiceManager.Status.STARTING;
   private volatile String errorMessage = "";
   private volatile float downloadProgress;
   private volatile boolean micActive;
   private volatile boolean listening;
   private volatile boolean micWorking;
   private volatile String micError = "";
   private volatile String partialText = "";
   private volatile float levelDb = -80.0F;
   private volatile String micName = "";
   private volatile boolean reopenRequested;
   private final ConcurrentLinkedQueue<VoiceManager.Utterance> results = new ConcurrentLinkedQueue<>();
   private Thread thread;

   public static VoiceManager get() {
      return INSTANCE;
   }

   private VoiceManager() {
   }

   public synchronized void start() {
      if (this.thread == null) {
         this.thread = new Thread(this::run, "VoicechatSpells Voice");
         this.thread.setDaemon(true);
         this.thread.start();
      }
   }

   public void setMicActive(boolean active) {
      this.micActive = active;
   }

   public void setListening(boolean listen) {
      this.listening = listen;
   }

   public boolean isListening() {
      return this.listening && this.status == VoiceManager.Status.READY && this.micWorking;
   }

   public VoiceManager.Utterance pollResult() {
      return (VoiceManager.Utterance)this.results.poll();
   }

   public VoiceManager.Status getStatus() {
      return this.status;
   }

   public String getErrorMessage() {
      return this.errorMessage;
   }

   public float getDownloadProgress() {
      return this.downloadProgress;
   }

   public boolean isMicWorking() {
      return this.micWorking;
   }

   public String getMicError() {
      return this.micError;
   }

   public String getPartialText() {
      return this.partialText;
   }

   public float getLevelDb() {
      return this.levelDb;
   }

   public String getMicName() {
      return this.micName;
   }

   public void reopenMicrophone() {
      this.reopenRequested = true;
   }

   private void run() {
      while (true) {
         String language = Config.get().language;
         this.status = VoiceManager.Status.STARTING;
         Model model = null;
         try {
            Path modelDir = ModelManager.ensureModel(language, progress -> {
               this.status = VoiceManager.Status.DOWNLOADING;
               this.downloadProgress = (float)progress;
            });
            this.status = VoiceManager.Status.LOADING;
            model = loadModel(modelDir);
            this.status = VoiceManager.Status.READY;
            VoicechatSpells.LOGGER.info("[Voicechat: Spells] Speech recognition ready ({}). Microphones found: {}", language, listMicrophones());
            this.captureLoop(model, language);
         } catch (Throwable t) {
            this.fail("Voice recognition could not start", t);
         } finally {
            if (model != null) {
               model.close();
            }
         }
         // Depois de um erro, so volta a tentar quando se escolhe outra lingua.
         while (language.equals(Config.get().language)) {
            try {
               Thread.sleep(500L);
            } catch (InterruptedException e) {
               return;
            }
         }
      }
   }

   private static Model loadModel(Path modelDir) throws Exception {
      VoicechatSpells.LOGGER.info("[Voicechat: Spells] Loading speech model from {}", modelDir);

      try {
         LibVosk.setLogLevel(LogLevel.WARNINGS);
      } catch (LinkageError e) {
         throw new IllegalStateException(
            "could not load the native speech library for " + System.getProperty("os.name") + " " + System.getProperty("os.arch") + " (" + e + ")", e
         );
      }

      return new Model(modelDir.toAbsolutePath().toString());
   }

   private void fail(String what, Throwable t) {
      VoicechatSpells.LOGGER.error("[Voicechat: Spells] {}", what, t);
      this.errorMessage = t.getMessage() != null ? t.getMessage() : t.toString();
      this.status = VoiceManager.Status.ERROR;
   }

   private void captureLoop(Model model, String language) throws InterruptedException {
      String grammar = SpellMatcher.grammarJson(language);
      TargetDataLine line = null;
      Recognizer recognizer = null;
      byte[] chunk = new byte[0];
      Deque<byte[]> preroll = new ArrayDeque<>();
      boolean wasListening = false;
      float peak = -80.0F;
      long nextMicAttempt = 0L;

      while (language.equals(Config.get().language)) {
         while (this.micActive && language.equals(Config.get().language)) {
            if (this.reopenRequested) {
               this.reopenRequested = false;
               if (line != null) {
                  closeQuietly(line);
                  line = null;
               }

               this.micWorking = false;
               this.micName = "";
               nextMicAttempt = 0L;
            }

            label96:
            if (line != null) {
               int read;
               try {
                  read = line.read(chunk, 0, chunk.length);
               } catch (Exception e) {
                  VoicechatSpells.LOGGER.warn("[Voicechat: Spells] Microphone stopped working, retrying", e);
                  closeQuietly(line);
                  line = null;
                  this.micWorking = false;
                  nextMicAttempt = System.currentTimeMillis() + 2000L;
                  continue;
               }

               if (read <= 0) {
                  Thread.sleep(5L);
               } else {
                  float db = loudnessDb(chunk, read);
                  this.levelDb = db;
                  boolean listen = this.listening;
                  if (listen) {
                     if (!wasListening) {
                        recognizer.reset();
                        peak = -80.0F;

                        for (byte[] old : preroll) {
                           recognizer.acceptWaveForm(old, old.length);
                        }

                        preroll.clear();
                     }

                     peak = Math.max(peak, db);
                     if (recognizer.acceptWaveForm(chunk, read)) {
                        this.emit(textOf(recognizer.getResult(), "text"), peak);
                        peak = -80.0F;
                        this.partialText = "";
                     } else {
                        this.partialText = textOf(recognizer.getPartialResult(), "partial");
                     }
                  } else {
                     if (wasListening) {
                        this.emit(textOf(recognizer.getFinalResult(), "text"), peak);
                        this.partialText = "";
                     }

                     preroll.addLast(Arrays.copyOf(chunk, read));

                     while (preroll.size() > 8) {
                        preroll.removeFirst();
                     }
                  }

                  wasListening = listen;
               }
            } else if (System.currentTimeMillis() < nextMicAttempt) {
               Thread.sleep(100L);
            } else {
               try {
                  line = openMicrophone();
                  float sampleRate = line.getFormat().getSampleRate();
                  if (recognizer != null) {
                     recognizer.close();
                  }

                  recognizer = new Recognizer(model, sampleRate, grammar);
                  chunk = new byte[(int)(sampleRate / 20.0F) * 2];
                  this.micWorking = true;
                  this.micError = "";
                  VoicechatSpells.LOGGER.info("[Voicechat: Spells] Microphone opened ({})", line.getFormat());
                  break label96;
               } catch (Exception e) {
                  if (line != null) {
                     closeQuietly(line);
                  }

                  line = null;
                  this.micWorking = false;
                  this.micName = "";
                  this.micError = e.getMessage() != null ? e.getMessage() : e.toString();
                  VoicechatSpells.LOGGER.warn("[Voicechat: Spells] Could not open the microphone: {}", this.micError);
                  nextMicAttempt = System.currentTimeMillis() + 5000L;
               }
            }
         }

         if (line != null) {
            closeQuietly(line);
            line = null;
         }

         if (recognizer != null) {
            recognizer.close();
            recognizer = null;
         }

         preroll.clear();
         wasListening = false;
         this.micWorking = false;
         this.partialText = "";
         this.levelDb = -80.0F;
         Thread.sleep(100L);
      }
      if (line != null) {
         closeQuietly(line);
      }
      if (recognizer != null) {
         recognizer.close();
      }
      this.micWorking = false;
   }

   private void emit(String text, float peak) {
      String trimmed = text.trim();
      if (!trimmed.isEmpty()) {
         VoicechatSpells.LOGGER.debug("[Voicechat: Spells] Heard: '{}' (peak {} dB)", trimmed, peak);
         this.results.add(new VoiceManager.Utterance(trimmed, peak));
      }
   }

   private static String textOf(String json, String key) {
      try {
         JsonObject object = JsonParser.parseString(json).getAsJsonObject();
         return object.has(key) ? object.get(key).getAsString() : "";
      } catch (Exception e) {
         return "";
      }
   }

   private static float loudnessDb(byte[] data, int length) {
      long sumSquares = 0L;
      int samples = length / 2;

      for (int i = 0; i + 1 < length; i += 2) {
         int sample = (short)(data[i] & 0xFF | data[i + 1] << 8);
         sumSquares += (long)sample * sample;
      }

      if (samples == 0) {
         return -80.0F;
      }

      double rms = Math.sqrt((double)sumSquares / samples) / 32768.0;
      return rms <= 1.0E-4 ? -80.0F : (float)Math.max(-80.0, 20.0 * Math.log10(rms));
   }

   private static TargetDataLine openMicrophone() throws LineUnavailableException {
      String wanted = Config.get().microphone.trim().toLowerCase(Locale.ROOT);

      for (float rate : new float[]{16000.0F, 44100.0F, 48000.0F}) {
         AudioFormat format = new AudioFormat(rate, 16, 1, true, false);
         Info info = new Info(TargetDataLine.class, format);
         int bufferBytes = (int)(rate / 20.0F) * 2 * 8;
         if (!wanted.isEmpty()) {
            for (boolean exact : new boolean[]{true, false}) {
               for (javax.sound.sampled.Mixer.Info mixerInfo : AudioSystem.getMixerInfo()) {
                  String name = mixerInfo.getName().toLowerCase(Locale.ROOT);
                  if (exact ? name.equals(wanted) : name.contains(wanted)) {
                     Mixer mixer = AudioSystem.getMixer(mixerInfo);
                     if (mixer.isLineSupported(info)) {
                        TargetDataLine line = (TargetDataLine)mixer.getLine(info);
                        line.open(format, bufferBytes);
                        line.start();
                        INSTANCE.micName = mixerInfo.getName();
                        return line;
                     }
                  }
               }
            }
         }

         if (AudioSystem.isLineSupported(info)) {
            TargetDataLine line = (TargetDataLine)AudioSystem.getLine(info);
            line.open(format, bufferBytes);
            line.start();
            INSTANCE.micName = "*default*";
            return line;
         }
      }

      throw new LineUnavailableException("no microphone found");
   }

   private static String listMicrophones() {
      List<String> names = microphones();
      return names.isEmpty() ? "none" : "\"" + String.join("\", \"", names) + "\"";
   }

   public static String englishName(String device) {
      String lower = device.toLowerCase(Locale.ROOT);

      for (String alias : new String[]{
         "driver primario di acquisizione suoni",
         "pilote de capture audio principal",
         "primärer soundaufnahmetreiber",
         "controlador primario de captura de sonido",
         "controlador de captura de som primário",
         "primaire geluidsopnamestuurprogramma",
         "podstawowy sterownik przechwytywania dźwięku"
      }) {
         if (lower.equals(alias)) {
            return "Primary Sound Capture Driver";
         }
      }

      return device.replaceFirst("^(?i)(Microfono|Microphone|Mikrofon|Micrófono|Microfone|Microfoon|Микрофон)\\b", "Microphone")
         .replaceFirst("^(?i)(Linea in ingresso|Entrée ligne|Line-In|Entrada de línea|Entrada de linha)\\b", "Line In")
         .replaceFirst("^(?i)(Missaggio stereo|Mixage stéréo|Stereomix|Mezcla estéreo|Mixagem estéreo)\\b", "Stereo Mix");
   }

   public static List<String> microphones() {
      List<String> names = new ArrayList<>();

      for (javax.sound.sampled.Mixer.Info mixerInfo : AudioSystem.getMixerInfo()) {
         try {
            for (javax.sound.sampled.Line.Info lineInfo : AudioSystem.getMixer(mixerInfo).getTargetLineInfo()) {
               if (TargetDataLine.class.isAssignableFrom(lineInfo.getLineClass())) {
                  names.add(mixerInfo.getName());
                  break;
               }
            }
         } catch (Exception var9) {
         }
      }

      return names;
   }

   private static void closeQuietly(TargetDataLine line) {
      try {
         line.stop();
         line.close();
      } catch (Exception var2) {
      }
   }

   public enum Status {
      STARTING,
      DOWNLOADING,
      LOADING,
      READY,
      ERROR;
   }

   public record Utterance(String text, float peakDb) {
   }
}
