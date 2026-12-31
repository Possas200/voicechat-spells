package com.voicechatspells;

import com.voicechatspells.command.SpellCommands;
import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.MagicEvents;
import com.voicechatspells.registry.ModParticles;
import com.voicechatspells.network.CastSpellPayload;
import com.voicechatspells.registry.ModCreativeTabs;
import com.voicechatspells.registry.ModEffects;
import com.voicechatspells.registry.ModItems;
import com.voicechatspells.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VoicechatSpells implements ModInitializer {
	public static final String MODID = "voicechat_spells";
	public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MODID, path);
	}

	@Override
	public void onInitialize() {
		Config.load();
		ModSounds.init();
		ModEffects.init();
		ModItems.init();
		ModCreativeTabs.init();
		Magic.init();
		SpellCommands.init();
		CastSpellPayload.init();
		MagicEvents.init();
		ModParticles.init();
	}
}
