package com.voicechatspells.registry;

import com.voicechatspells.VoicechatSpells;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
	private ModCreativeTabs() {
	}

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, VoicechatSpells.id("main"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.voicechat_spells"))
				.icon(() -> new ItemStack(ModItems.ARCANE_WAND))
				.displayItems((parameters, output) -> {
					output.accept(ModItems.GRIMOIRE);
					output.accept(ModItems.ARCANE_WAND);
					output.accept(ModItems.MANA_POTION);
				})
				.build());
	}
}
