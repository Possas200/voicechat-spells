package com.voicechatspells.registry;

import com.voicechatspells.VoicechatSpells;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
	public static final SoundEvent SPELL_CAST = register("spell.cast");
	public static final SoundEvent SPELL_EMPOWERED = register("spell.empowered");
	public static final SoundEvent SPELL_FIZZLE = register("spell.fizzle");
	public static final SoundEvent ARCANE_IMPACT = register("spell.impact");
	public static final SoundEvent TIME_STOP = register("spell.time_stop");
	public static final SoundEvent TIME_TICK = register("spell.time_tick");
	public static final SoundEvent TIME_RESUME = register("spell.time_resume");

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		Identifier id = VoicechatSpells.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void init() {
	}
}
