package com.voicechatspells.client.voice;

import com.google.gson.JsonArray;
import com.voicechatspells.magic.Spell;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Os encantamentos (em ingles) e a sua correspondencia com o que foi ouvido. */
public final class SpellMatcher {
	private static final List<String> POLYMORPH_FORMS = List.of("cow", "pig", "sheep", "horse", "chicken");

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

	/** Animal pedido na frase de Polymorph; por omissao e galinha. */
	public static String polymorphType(String text) {
		String heard = normalize(text);
		return POLYMORPH_FORMS.stream().filter(form -> heard.contains(normalize(form))).findFirst().orElse("chicken");
	}

	@Nullable
	public static Spell match(String text) {
		String heard = normalize(text);
		Spell best = null;
		int bestLength = 0;
		for (Spell spell : Spell.values()) {
			for (String form : spell.spokenForms()) {
				String phrase = normalize(form);
				if (heard.contains(phrase) && phrase.length() > bestLength) {
					best = spell;
					bestLength = phrase.length();
				}
			}
		}
		return best;
	}

	private static String normalize(String text) {
		String clean = text.toLowerCase(Locale.ROOT).replace("[unk]", " ").replaceAll("[^a-z' ]", " ").replaceAll("\\s+", " ").trim();
		// Os espacos evitam meias palavras.
		return " " + clean + " ";
	}
}
