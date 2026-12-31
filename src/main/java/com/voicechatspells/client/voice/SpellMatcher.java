package com.voicechatspells.client.voice;

import com.google.gson.JsonArray;
import com.voicechatspells.magic.Spell;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

public final class SpellMatcher {
   private SpellMatcher() {
   }

   public static String grammarJson() {
      JsonArray phrases = new JsonArray();

      for (Spell spell : Spell.values()) {
         spell.spokenForms().forEach(phrases::add);
      }

      phrases.add("[unk]");
      return phrases.toString();
   }

   @Nullable
   public static Spell match(String text) {
      String normalized = " " + normalize(text) + " ";
      Spell best = null;
      int bestLength = 0;

      for (Spell spell : Spell.values()) {
         for (String form : spell.spokenForms()) {
            String phrase = " " + form + " ";
            if (normalized.contains(phrase) && phrase.length() > bestLength) {
               best = spell;
               bestLength = phrase.length();
            }
         }
      }

      return best;
   }

   public static String normalize(String text) {
      return text.toLowerCase(Locale.ROOT).replace("[unk]", " ").replaceAll("[^a-z ]", " ").replaceAll("\\s+", " ").trim();
   }
}
