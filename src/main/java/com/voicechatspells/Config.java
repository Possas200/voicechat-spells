package com.voicechatspells;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Equilibrio dos feiticos, guardado em config/voicechat_spells.json (lido no arranque). */
public final class Config {
	private static final Logger LOGGER = LoggerFactory.getLogger(VoicechatSpells.MODID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config instance = new Config();

	public int baseMaxMana = 60;
	public int manaPerSpellLearned = 10;
	public double manaRegenPerSecond = 2.0;
	public double manaRegenMultiplier = 1.0;
	public double manaPotionRegenMultiplier = 3.0;
	public double manaCostMultiplier = 1.0;
	public double cooldownMultiplier = 1.0;
	public double shoutPowerMultiplier = 1.5;
	public double shoutCostMultiplier = 1.5;
	public boolean requireWand = true;
	public boolean meteorsBreakBlocks = true;

	public static Config get() {
		return instance;
	}

	public static void load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve(VoicechatSpells.MODID + ".json");
		try {
			if (Files.exists(file)) {
				Config read = GSON.fromJson(Files.readString(file), Config.class);
				if (read != null) {
					instance = read;
				}
			} else {
				Files.writeString(file, GSON.toJson(instance));
			}
		} catch (IOException | JsonParseException e) {
			LOGGER.warn("Could not read {}, using defaults", file, e);
		}
	}
}
