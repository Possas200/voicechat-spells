package com.voicechatspells.registry;

import com.voicechatspells.VoicechatSpells;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModParticles {
	public static final SimpleParticleType MAGIC_CIRCLE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
			VoicechatSpells.id("magic_circle"), FabricParticleTypes.simple(true));

	private ModParticles() {
	}

	public static void init() {
	}
}
