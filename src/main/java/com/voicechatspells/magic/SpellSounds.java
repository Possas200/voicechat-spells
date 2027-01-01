package com.voicechatspells.magic;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** O som de cada feitico, feito de sons do jogo. Formato: id@tom@volume@atraso em ticks. */
public final class SpellSounds {
	private static final Map<Spell, String> SOUNDS = new EnumMap<>(Spell.class);

	static {
		String[] entries = ("magic_missile=entity.illusioner.cast_spell@1.4,block.amethyst_block.chime@1.6 "
				+ "feather_fall=entity.phantom.flap@1.4,block.amethyst_block.chime@1.8 "
				+ "swiftness=entity.breeze.wind_burst@1.6,block.note_block.chime@1.8 "
				+ "fire_ball=entity.blaze.shoot@0.8,item.firecharge.use@1 "
				+ "telekinesis=entity.fishing_bobber.retrieve@0.7,entity.enderman.teleport@1.6 "
				+ "verdant_bloom=item.bone_meal.use@1,block.azalea_leaves.place@1.2 "
				+ "mend=block.beacon.activate@1.8,entity.player.levelup@1.6 "
				+ "venom_cloud=entity.puffer_fish.blow_up@0.6,entity.witch.throw@0.8 "
				+ "gust=entity.breeze.wind_burst@1 "
				+ "polymorph=entity.illusioner.mirror_move@1.3,entity.chicken.egg@1 "
				+ "frost_nova=block.glass.break@0.6,entity.player.hurt_freeze@0.7 "
				+ "call_the_pack=item.goat_horn.sound.0@1.2 "
				+ "tidal_blessing=block.conduit.activate@1,entity.dolphin.splash@1 "
				+ "arcane_ward=block.beacon.power_select@1.2,item.shield.block@0.8 "
				+ "vanish=entity.illusioner.mirror_move@0.6 "
				+ "earthquake=entity.warden.emerge@1.2,entity.generic.explode@0.5 "
				+ "iron_skin=block.anvil.use@0.8,item.armor.equip_iron@0.8 "
				+ "jarona=entity.slime.jump@0.7,entity.breeze.jump@1.2 "
				+ "life_drain=entity.vex.charge@0.6,entity.warden.heartbeat@1.4 "
				+ "iron_guardian=entity.iron_golem.repair@0.7,block.bell.resonate@1 "
				+ "arcane_barrage=entity.evoker.cast_spell@1.4,entity.firework_rocket.blast@1.4 "
				+ "shadow_step=entity.enderman.teleport@0.8 "
				+ "weather_call=entity.lightning_bolt.thunder@1.6@0.5,block.beacon.power_select@0.6 "
				+ "thunder_strike=entity.lightning_bolt.impact@1,entity.lightning_bolt.thunder@1.2@0.8@4 "
				+ "dragon_skin=entity.ender_dragon.growl@1.4@0.6,block.fire.ambient@0.8 "
				+ "time_stop=block.bell.resonate@0.5,block.conduit.deactivate@0.5@1@8 "
				+ "recall=block.portal.trigger@1.4@0.6,block.respawn_anchor.charge@1 "
				+ "sonic_boom=entity.warden.sonic_boom@1 "
				+ "meteor_storm=entity.wither.shoot@0.5,entity.generic.explode@0.6@1@20 "
				+ "kamehameha=block.beacon.activate@0.5,entity.warden.sonic_charge@0.8,entity.generic.explode@0.6@1.5@30 "
				+ "fus_ro_dah=entity.warden.sonic_boom@0.7,entity.breeze.wind_burst@0.5 "
				+ "expelliarmus=entity.illusioner.cast_spell@1.8,entity.item.pickup@0.6 "
				+ "shall_not_pass=block.anvil.land@0.5,block.beacon.activate@0.7 "
				+ "unlimited_power=entity.lightning_bolt.thunder@1.8@0.6,entity.wither.spawn@1.8@0.4 "
				+ "barrel_roll=entity.breeze.jump@0.8 "
				+ "hey_listen=block.note_block.bell@2,block.note_block.bell@1.6@1@4 "
				+ "i_am_groot=block.wood.place@0.5,block.azalea.break@0.6 "
				+ "infinity_and_beyond=entity.firework_rocket.launch@0.7,entity.breeze.wind_burst@1.2 "
				+ "falcon_punch=entity.blaze.shoot@0.6,entity.player.attack.crit@0.6@1.5@10 "
				+ "arcane_shelter=block.anvil.use@1.4,block.wood.place@0.8@1@8 "
				+ "friend_gate=block.portal.trigger@1.6@0.5 "
				+ "stairway=block.stone.place@0.8,block.note_block.chime@1.2@1@6 "
				+ "frost_walk=block.glass.place@1.4,block.powder_snow.step@0.8 "
				+ "strength=entity.ravager.roar@1.2@0.7 "
				+ "night_sight=block.conduit.ambient.short@1.4,block.amethyst_block.chime@0.8 "
				+ "cleanse=item.honey_bottle.drink@1.4,block.beacon.power_select@1.8 "
				+ "grand_teleport=block.portal.trigger@0.9@0.7,block.end_portal.spawn@1.4@0.5@30 "
				+ "twin_gates=block.end_portal_frame.fill@0.6,block.respawn_anchor.set_spawn@1 "
				+ "one_way_gate=block.end_portal_frame.fill@1.2,entity.enderman.teleport@0.6 "
				+ "daybreak=block.beacon.activate@1.5,block.bell.use@1.4@1@10 "
				+ "nightfall=block.beacon.deactivate@0.7,entity.elder_guardian.curse@1.6@0.4 "
				+ "vein_mining=block.amethyst_block.break@0.7,block.stone.break@0.8,entity.experience_orb.pickup@0.6 "
				+ "tree_felling=item.axe.strip@0.6,block.wood.break@0.7,block.azalea_leaves.break@0.8@1@4 "
				+ "black_hole=block.portal.ambient@0.5@1.5,entity.warden.sonic_charge@0.5,entity.generic.explode@0.4@1.5@160 "
				+ "apocalypse=entity.wither.spawn@0.7,entity.ender_dragon.growl@0.5@1.5@20 "
				+ "judgement=block.bell.resonate@0.7,entity.lightning_bolt.thunder@0.8@2@30 "
				+ "absolute_zero=block.glass.break@0.4@2,entity.elder_guardian.curse@1.8@0.6 "
				+ "excalibur=block.beacon.activate@0.6@2,entity.warden.sonic_charge@1.4,entity.generic.explode@0.5@2@40 "
				+ "sanctuary=block.beacon.activate@1.2@2,entity.player.levelup@0.6@1.5@10 "
				+ "chronos=block.bell.resonate@0.4@2,block.end_portal.spawn@1.8 "
				+ "royal_castle=ui.toast.challenge_complete@1,block.anvil.use@0.7@1@20,block.stone.place@0.6@1.5@30 "
				+ "singularity=entity.wither.spawn@0.5,block.portal.ambient@0.5@2,entity.generic.explode@0.3@3@200 "
				+ "archmagic_vein_mining=entity.warden.sonic_boom@1.4,block.amethyst_block.break@0.5@2,block.ancient_debris.break@0.7@2@3 "
				+ "archmagic_tree_felling=entity.breeze.wind_burst@0.5@2,block.wood.break@0.5@2,entity.ravager.roar@0.7@1@4")
				.split(" ");
		for (String entry : entries) {
			String[] pair = entry.split("=");
			Spell spell = Spell.byId(pair[0]);
			if (spell != null) {
				SOUNDS.put(spell, pair[1]);
			}
		}
	}

	private SpellSounds() {
	}

	/** Lista os sons pedidos que nao existem no jogo (para os testes). */
	public static String missing() {
		StringBuilder missing = new StringBuilder();
		for (Spell spell : Spell.values()) {
			String sounds = SOUNDS.get(spell);
			if (sounds == null) {
				missing.append(spell.id()).append(' ');
				continue;
			}
			for (String sound : sounds.split(",")) {
				String id = sound.split("@")[0];
				if (BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.withDefaultNamespace(id)).isEmpty()) {
					missing.append(id).append(' ');
				}
			}
		}
		return missing.toString().trim();
	}

	static void play(ServerPlayer player, Spell spell) {
		String sounds = SOUNDS.get(spell);
		if (sounds == null) {
			return;
		}
		ServerLevel level = player.level();
		Vec3 at = player.position();
		for (String sound : sounds.split(",")) {
			String[] part = sound.split("@");
			float pitch = Float.parseFloat(part[1]);
			float volume = part.length > 2 ? Float.parseFloat(part[2]) : 1.0F;
			int delay = part.length > 3 ? Integer.parseInt(part[3]) : 0;
			BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.withDefaultNamespace(part[0])).ifPresent(event -> {
				Runnable run = () -> level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, volume, pitch);
				if (delay == 0) {
					run.run();
				} else {
					ServerScheduler.schedule(delay, run);
				}
			});
		}
	}
}
