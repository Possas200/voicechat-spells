package com.voicechatspells.client.voice;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.magic.Spell;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;

/** Os encantamentos em cada lingua e a sua correspondencia com o que foi ouvido. */
public final class SpellMatcher {
	public static final List<String> LANGUAGES = List.of("pt", "en", "es", "ja");
	private static final Map<String, Map<Spell, List<String>>> CACHE = new ConcurrentHashMap<>();

	private SpellMatcher() {
	}

	public static List<String> forms(Spell spell, String language) {
		return CACHE.computeIfAbsent(language, SpellMatcher::load).getOrDefault(spell, spell.spokenForms());
	}

	/** A frase a mostrar no livro. */
	public static String words(Spell spell, String language) {
		if (language.equals("en")) {
			return spell.incantation();
		}
		// O japones mostra-se em letras latinas; o reconhecimento continua a usar a escrita japonesa.
		return forms(spell, language.equals("ja") ? "ja_romaji" : language).getFirst();
	}

	private static Map<Spell, List<String>> load(String language) {
		Map<Spell, List<String>> result = new EnumMap<>(Spell.class);
		if (language.equals("en")) {
			return result;
		}
		String path = "/assets/voicechat_spells/incantations/" + language + ".json";
		try (InputStream in = SpellMatcher.class.getResourceAsStream(path)) {
			var json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Spell spell : Spell.values()) {
				JsonElement phrases = json.get(spell.id());
				if (phrases != null) {
					List<String> list = new ArrayList<>();
					if (phrases.isJsonArray()) {
						phrases.getAsJsonArray().forEach(e -> list.add(e.getAsString()));
					} else {
						list.add(phrases.getAsString());
					}
					result.put(spell, list);
				}
			}
		} catch (Exception e) {
			VoicechatSpells.LOGGER.error("[Voicechat: Spells] Could not read {}", path, e);
		}
		return result;
	}

	public static String grammarJson(String language) {
		JsonArray phrases = new JsonArray();
		for (Spell spell : Spell.values()) {
			forms(spell, language).forEach(phrases::add);
		}
		phrases.add("[unk]");
		return phrases.toString();
	}

	@Nullable
	public static Spell match(String text, String language) {
		String heard = normalize(text, language);
		Spell best = null;
		int bestLength = 0;
		for (Spell spell : Spell.values()) {
			for (String form : forms(spell, language)) {
				String phrase = normalize(form, language);
				if (heard.contains(phrase) && phrase.length() > bestLength) {
					best = spell;
					bestLength = phrase.length();
				}
			}
		}
		return best;
	}

	private static String normalize(String text, String language) {
		String clean = text.toLowerCase(Locale.ROOT).replace("[unk]", " ").replaceAll("[^\\p{L}\\p{M}' ]", " ")
				.replaceAll("\\s+", " ").trim();
		// O japones nao separa palavras; nas outras linguas os espacos evitam meias palavras.
		return language.equals("ja") ? clean.replace(" ", "") : " " + clean + " ";
	}
}
