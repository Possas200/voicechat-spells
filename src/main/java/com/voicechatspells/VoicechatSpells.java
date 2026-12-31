package com.voicechatspells;

import com.voicechatspells.command.SpellCommands;
import com.voicechatspells.magic.Magic;
import com.voicechatspells.network.CastSpellPayload;
import com.voicechatspells.registry.ModCreativeTabs;
import com.voicechatspells.registry.ModEffects;
import com.voicechatspells.registry.ModItems;
import com.voicechatspells.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public final class VoicechatSpells implements ModInitializer {
	public static final String MODID = "voicechat_spells";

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
	}
}
