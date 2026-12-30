package com.voicechatspells.registry;

import com.voicechatspells.VoicechatSpells;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class ModEffects {
	public static final Holder<MobEffect> MANA_SURGE = Registry.registerForHolder(
			BuiltInRegistries.MOB_EFFECT, VoicechatSpells.id("mana_surge"), new ManaSurgeEffect());

	private ModEffects() {
	}

	public static void init() {
	}

	private static final class ManaSurgeEffect extends MobEffect {
		ManaSurgeEffect() {
			super(MobEffectCategory.BENEFICIAL, 3832831);
		}
	}
}
