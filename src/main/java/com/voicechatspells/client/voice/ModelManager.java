package com.voicechatspells.client.voice;

import com.voicechatspells.Config;
import com.voicechatspells.VoicechatSpells;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.CopyOption;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

public final class ModelManager {
   private ModelManager() {
   }

   public static Path modelsDir() {
      return FabricLoader.getInstance().getGameDir().resolve("voicechat_spells").resolve("models");
   }

   private static String url(String language) {
      return switch (language) {
         case "pt" -> "https://alphacephei.com/vosk/models/vosk-model-small-pt-0.3.zip";
         case "es" -> "https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip";
         case "ja" -> "https://alphacephei.com/vosk/models/vosk-model-small-ja-0.22.zip";
         default -> Config.get().modelUrl;
      };
   }

   public static Path ensureModel(String language, DoubleConsumer downloadProgress) throws IOException {
      // O modelo ingles fica onde ja estava; cada outra lingua tem a sua pasta.
      Path dir = language.equals("en") ? modelsDir() : modelsDir().resolve(language);
      Files.createDirectories(dir, new FileAttribute[0]);
      Path existing = findModel(dir);
      if (existing != null) {
         return existing;
      }

      if (!Config.get().autoDownloadModel) {
         throw new IOException("No speech model found in " + dir + " - download one from https://alphacephei.com/vosk/models and unzip it there");
      }

      String url = url(language);
      Path zip = dir.resolve("download.zip.part");
      Path staging = dir.resolve(".extracting");
      download(url, zip, downloadProgress);
      deleteRecursively(staging);
      Files.createDirectories(staging, new FileAttribute[0]);
      unzip(zip, staging);
      Files.deleteIfExists(zip);
      if (isModel(staging)) {
         Files.move(staging, dir.resolve("model"), new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
      } else {
         Stream<Path> stream = Files.list(staging);

         List<Path> children;
         try {
            children = stream.toList();
         } catch (Throwable var11) {
            if (stream != null) {
               try {
                  stream.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (stream != null) {
            stream.close();
         }

         for (Path child : children) {
            Path target = dir.resolve(child.getFileName().toString());
            deleteRecursively(target);
            Files.move(child, target, new CopyOption[0]);
         }

         deleteRecursively(staging);
      }

      Path model = findModel(dir);
      if (model == null) {
         throw new IOException("The downloaded archive did not contain a Vosk model: " + url);
      } else {
         return model;
      }
   }

   @Nullable
   private static Path findModel(Path dir) throws IOException {
      Stream<Path> stream = Files.list(dir);

      Path var2;
      try {
         var2 = (Path)stream.filter(x$0 -> Files.isDirectory(x$0, new LinkOption[0]))
            .filter(p -> !p.getFileName().toString().startsWith("."))
            .filter(ModelManager::isModel)
            .min(Comparator.comparing(Path::toString))
            .orElse(null);
      } catch (Throwable var5) {
         if (stream != null) {
            try {
               stream.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }
         }

         throw var5;
      }

      if (stream != null) {
         stream.close();
      }

      return var2;
   }

   private static boolean isModel(Path dir) {
      return Files.isRegularFile(dir.resolve("am").resolve("final.mdl"), new LinkOption[0])
         || Files.isRegularFile(dir.resolve("conf").resolve("model.conf"), new LinkOption[0])
         // Modelos antigos (como o portugues) tem os ficheiros na raiz.
         || Files.isRegularFile(dir.resolve("final.mdl"), new LinkOption[0]);
   }

   private static void download(String url, Path target, DoubleConsumer progress) throws IOException {
      VoicechatSpells.LOGGER.info("[Voicechat: Spells] Downloading the speech model (one time only) from {}", url);
      HttpURLConnection connection = (HttpURLConnection)URI.create(url).toURL().openConnection();
      connection.setConnectTimeout(15000);
      connection.setReadTimeout(30000);
      connection.setInstanceFollowRedirects(true);
      connection.setRequestProperty("User-Agent", "VoicechatSpells Minecraft mod");

      try {
         int status = connection.getResponseCode();
         if (status / 100 != 2) {
            throw new IOException("HTTP " + status + " while downloading " + url);
         }

         long total = connection.getContentLengthLong();
         InputStream in = connection.getInputStream();

         try {
            OutputStream out = Files.newOutputStream(target, new OpenOption[0]);

            try {
               byte[] buffer = new byte[65536];
               long done = 0L;

               int read;
               while ((read = in.read(buffer)) > 0) {
                  out.write(buffer, 0, read);
                  done += read;
                  if (total > 0L) {
                     progress.accept((double)done / total);
                  }
               }
            } catch (Throwable var21) {
               if (out != null) {
                  try {
                     out.close();
                  } catch (Throwable var20) {
                     var21.addSuppressed(var20);
                  }
               }

               throw var21;
            }

            if (out != null) {
               out.close();
            }
         } catch (Throwable var22) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable var19) {
                  var22.addSuppressed(var19);
               }
            }

            throw var22;
         }

         if (in != null) {
            in.close();
         }
      } finally {
         connection.disconnect();
      }

      VoicechatSpells.LOGGER.info("[Voicechat: Spells] Speech model downloaded");
   }

   private static void unzip(Path zip, Path destination) throws IOException {
      Path root = destination.toAbsolutePath().normalize();
      ZipInputStream in = new ZipInputStream(Files.newInputStream(zip, new OpenOption[0]));

      ZipEntry entry;
      try {
         while ((entry = in.getNextEntry()) != null) {
            Path out = root.resolve(entry.getName()).normalize();
            if (!out.startsWith(root)) {
               throw new IOException("Refusing to extract outside the models folder: " + entry.getName());
            }

            if (entry.isDirectory()) {
               Files.createDirectories(out, new FileAttribute[0]);
            } else {
               Files.createDirectories(out.getParent(), new FileAttribute[0]);
               Files.copy(in, out, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }
         }
      } catch (Throwable var7) {
         try {
            in.close();
         } catch (Throwable var6) {
            var7.addSuppressed(var6);
         }

         throw var7;
      }

      in.close();
   }

   private static void deleteRecursively(Path path) throws IOException {
      if (Files.exists(path, new LinkOption[0])) {
         Stream<Path> stream = Files.walk(path, new FileVisitOption[0]);

         try {
            for (Path p : stream.sorted(Comparator.reverseOrder()).toList()) {
               Files.deleteIfExists(p);
            }
         } catch (Throwable var5) {
            if (stream != null) {
               try {
                  stream.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (stream != null) {
            stream.close();
         }
      }
   }
}
