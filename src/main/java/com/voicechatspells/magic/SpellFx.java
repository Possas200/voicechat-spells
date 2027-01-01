package com.voicechatspells.magic;

import com.voicechatspells.network.CircleFxPayload;
import com.voicechatspells.network.ImpactPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Os efeitos visuais de cada momento de um feitico: circulos magicos e particulas. */
public final class SpellFx {
	public static final int ARCANE = 0;
	public static final int RUNES = 1;
	public static final int STAR = 2;
	public static final int CLOCK = 3;
	public static final int ELEMENTAL = 4;
	public static final int VOID = 5;

	public enum Kind {
		CAST, FIZZLE, LEARN, MISSILE, FEATHER_FALL, SWIFTNESS, FIRE_BALL, TELEKINESIS, VERDANT_BLOOM, MEND, VENOM_CLOUD, GUST,
		GUST_JUMP, POLYMORPH, POLYMORPH_REVERT, FROST_NOVA, SUMMON_SPIRIT, SPIRIT_FADE, TIDAL_BLESSING, ARCANE_WARD, WARD_HIT,
		VANISH, EARTHQUAKE, IRON_SKIN, JARONA_LEAP, JARONA_STOMP, JARONA_HOME, LIFE_DRAIN, IRON_GUARDIAN, BARRAGE_BOLT,
		SHADOW_STEP, WEATHER_CALL, THUNDER_STRIKE, DRAGON_SKIN, TIME_STOP, RECALL_CHANNEL, RECALL_CANCEL, RECALL_DEPART,
		RECALL_ARRIVE, SONIC_BOOM, METEOR_MARK, METEOR_IMPACT, KAMEHAMEHA_CHARGE, KAMEHAMEHA_BEAM, FUS_RO_DAH, EXPELLIARMUS,
		SHALL_NOT_PASS, PASS_BLOCKED, UNLIMITED_POWER, FORCE_LIGHTNING, BARREL_ROLL, ROLL_DODGE, HEY_LISTEN, GROOT, GROOT_ROOTS,
		INFINITY_LAUNCH, FALCON_WINDUP, FALCON_PUNCH, SHELTER, GATE
	}

	private SpellFx() {
	}

	public static void send(ServerLevel level, Kind kind, Vec3 a) {
		send(level, kind, a, a, 1.0F, 0, null);
	}

	public static void send(ServerLevel level, Kind kind, Vec3 a, float power, int data, @Nullable Entity entity) {
		send(level, kind, a, a, power, data, entity);
	}

	/** b pode ser um ponto de destino ou, nos feiticos lancados em frente, a direccao. */
	public static void send(ServerLevel level, Kind kind, Vec3 a, Vec3 b, float power, int data, @Nullable Entity entity) {
		float yaw = entity != null ? entity.getYRot() : 0.0F;
		float pitch = entity != null ? entity.getXRot() : 0.0F;
		float big = power > 1.0F ? 1.35F : 1.0F;
		switch (kind) {
			case MISSILE -> {
				front(level, a, b.subtract(a), 0.55F * big, 0xB478FF, 18, ARCANE);
				beam(level, ParticleTypes.WITCH, a, b, 3);
				face(level, b, b.subtract(a), 0.9F * big, 0xD8B0FF, 14, STAR);
			}
			case FIRE_BALL -> {
				for (int i = 0; i < 3; i++) {
					front(level, a.add(b.scale(0.4 * i)), b, (0.75F - 0.18F * i) * big, i == 1 ? 0xFFD040 : 0xFF6A20, 20, ELEMENTAL);
				}
				burst(level, ParticleTypes.FLAME, a, 24, 0.25, 0.06);
			}
			case FEATHER_FALL -> aura(level, entity, a, 1.4F, 0xE8F6FF, ELEMENTAL, ParticleTypes.CLOUD);
			case SWIFTNESS -> aura(level, entity, a, 1.4F, 0x8CFFD8, STAR, ParticleTypes.END_ROD);
			case MEND -> {
				aura(level, entity, a, 1.6F, 0x7CFF8A, RUNES, ParticleTypes.HAPPY_VILLAGER);
				burst(level, ParticleTypes.HEART, a.add(0, 1.4, 0), 8, 0.5, 0);
			}
			case IRON_SKIN -> aura(level, entity, a, 1.5F, 0xC8D0D8, RUNES, ParticleTypes.CRIT);
			case DRAGON_SKIN -> aura(level, entity, a, 1.7F, 0xFF5A1E, STAR, ParticleTypes.FLAME);
			case TIDAL_BLESSING -> aura(level, entity, a, 1.7F, 0x38C8FF, ELEMENTAL, ParticleTypes.NAUTILUS);
			case ARCANE_WARD, WARD_HIT -> {
				for (int i = 0; i < 4; i++) {
					circle(level, a.add(Vec3.directionFromRotation(0, i * 90).scale(1.1)).add(0, kind == Kind.ARCANE_WARD ? 1 : 0, 0),
							i * 90, 0, 0.8F, 0x70B8FF, kind == Kind.ARCANE_WARD ? 40 : 10, ARCANE, 6, null);
				}
			}
			case VANISH -> aura(level, entity, a, 1.5F, 0x6040A0, RUNES, ParticleTypes.SMOKE);
			case SHADOW_STEP -> {
				ground(level, a, 1.2F, 0x8040C0, 25, RUNES);
				burst(level, ParticleTypes.PORTAL, a.add(0, 1, 0), 60, 0.4, 0.4);
			}
			case TELEKINESIS, LIFE_DRAIN, EXPELLIARMUS, FALCON_PUNCH, FALCON_WINDUP -> {
				int color = kind == Kind.LIFE_DRAIN ? 0xD02040 : kind == Kind.TELEKINESIS ? 0x50E0D0 : 0xFF7030;
				front(level, a.distanceTo(b) < 0.1 ? a.add(0, 1, 0) : a, b.subtract(a), 0.7F * big, color, 20, ARCANE);
				if (a.distanceTo(b) > 1.5) {
					beam(level, kind == Kind.LIFE_DRAIN ? ParticleTypes.DAMAGE_INDICATOR : ParticleTypes.END_ROD, a, b, 2);
					ground(level, b, 1.1F, color, 20, STAR);
				}
			}
			case VERDANT_BLOOM -> {
				ground(level, a, 5.0F * big, 0x58E050, 50, RUNES);
				burst(level, ParticleTypes.HAPPY_VILLAGER, a.add(0, 0.6, 0), 120, 3.0, 0);
			}
			case VENOM_CLOUD -> {
				ground(level, a, 3.2F * big, 0x70C030, 200, ELEMENTAL);
				circle(level, a.add(0, 3.0, 0), 0, 90, 2.2F * big, 0x9040B0, 200, RUNES, -1, null);
			}
			case GUST -> {
				for (int i = 1; i <= 3; i++) {
					front(level, a.add(b.scale(i * 1.2)), b, 0.5F * i * big, 0xD0F4FF, 12 + i * 3, ELEMENTAL);
				}
				burst(level, ParticleTypes.CLOUD, a.add(b.scale(2)), 30, 0.8, 0.2);
			}
			case GUST_JUMP, INFINITY_LAUNCH -> {
				ground(level, a, 2.0F * big, 0xD0F4FF, 30, ELEMENTAL);
				burst(level, ParticleTypes.CLOUD, a, 40, 0.8, 0.15);
			}
			case POLYMORPH, POLYMORPH_REVERT, SUMMON_SPIRIT, SPIRIT_FADE, IRON_GUARDIAN -> {
				ground(level, a, 1.4F, 0xFF90E0, 30, STAR);
				circle(level, a.add(0, 2.2, 0), 0, 90, 1.0F, 0xFFC0F0, 30, ARCANE, -8, null);
				burst(level, ParticleTypes.ENCHANT, a.add(0, 1, 0), 40, 0.5, 0.5);
			}
			case FROST_NOVA -> {
				ground(level, a, 6.0F * big, 0x90E8FF, 45, ELEMENTAL);
				burst(level, ParticleTypes.SNOWFLAKE, a.add(0, 0.5, 0), 250, 3.0, 0.05);
			}
			case EARTHQUAKE -> {
				ground(level, a, 7.0F * big, 0xC89050, 35, RUNES);
				burst(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, a, 60, 3.0, 0.02);
			}
			case JARONA_STOMP, JARONA_LEAP, JARONA_HOME, BARRAGE_BOLT, PASS_BLOCKED, ROLL_DODGE, FORCE_LIGHTNING -> {
				if (kind == Kind.FORCE_LIGHTNING) {
					face(level, a, b.subtract(a), 0.4F, 0x80A0FF, 8, STAR);
					beam(level, ParticleTypes.ELECTRIC_SPARK, a, b, 4);
				} else {
					ground(level, a, 1.0F, 0xC090FF, 12, STAR);
					burst(level, ParticleTypes.CRIT, a.add(0, 0.5, 0), 12, 0.3, 0.2);
				}
			}
			case WEATHER_CALL -> {
				circle(level, a.add(0, 14, 0), 0, 90, 12.0F, 0x80C0FF, 100, RUNES, 0.6F, null);
				circle(level, a.add(0, 17, 0), 0, 90, 7.0F, 0xFFFFFF, 100, ARCANE, -1.2F, null);
				aura(level, entity, a, 2.0F, 0x80C0FF, ELEMENTAL, ParticleTypes.ENCHANT);
			}
			case THUNDER_STRIKE -> {
				ground(level, a, 2.5F * big, 0xFFF070, 30, STAR);
				for (int i = 1; i <= 3; i++) {
					circle(level, a.add(0, i * 3.5, 0), 0, 90, 2.8F - i * 0.5F, 0xFFF8B0, 20 + i * 4, ARCANE, i * 3, null);
				}
			}
			case TIME_STOP -> {
				circle(level, a.add(0, 0.08, 0), 0, 90, 12.0F * big, 0xFFD860, (int)(100 * power), CLOCK, 0.0F, null);
				circle(level, a.add(0, 8, 0), 0, 90, 9.0F * big, 0xFFE890, (int)(100 * power), CLOCK, -0.4F, null);
				front(level, a.add(Vec3.directionFromRotation(0, yaw)).add(0, 1.5, 0), Vec3.directionFromRotation(0, yaw), 1.8F, 0xFFD860, 40, CLOCK);
				burst(level, ParticleTypes.END_ROD, a.add(0, 1, 0), 120, 5.0, 0);
			}
			case RECALL_CHANNEL, GATE -> {
				aura(level, entity, a, 1.8F, 0x70A0FF, ARCANE, ParticleTypes.PORTAL);
				circle(level, a.add(0, 2.6, 0), 0, 90, 1.2F, 0xB0D0FF, 60, RUNES, -4, entity);
			}
			case RECALL_DEPART, RECALL_ARRIVE, RECALL_CANCEL -> {
				for (int i = 0; i < 3; i++) {
					circle(level, a.add(0, 0.1 + i * 0.9, 0), 0, 90, 1.5F - i * 0.25F, 0x90B8FF, 30, i, i % 2 == 0 ? 7 : -7, null);
				}
				burst(level, ParticleTypes.REVERSE_PORTAL, a.add(0, 1, 0), 80, 0.4, 0.2);
			}
			case SONIC_BOOM, KAMEHAMEHA_BEAM -> {
				boolean wave = kind == Kind.KAMEHAMEHA_BEAM;
				Vec3 dir = a.distanceTo(b) > 1.5 ? b.subtract(a).normalize() : Vec3.directionFromRotation(pitch, yaw);
				Vec3 end = a.distanceTo(b) > 1.5 ? b : a.add(dir.scale(20 * big));
				beam(level, wave ? ParticleTypes.END_ROD : ParticleTypes.SONIC_BOOM, a, end, wave ? 5 : 1);
				for (int i = 1; i <= 6; i++) {
					face(level, a.add(dir.scale(i * 2.5)), dir, (wave ? 1.3F : 0.9F) * big, wave ? 0x60D8FF : 0x207880, 20, i % 2 == 0 ? ARCANE : STAR);
				}
			}
			case KAMEHAMEHA_CHARGE -> {
				Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
				Vec3 at = a.add(0, 1.2, 0).add(dir.scale(1.2));
				front(level, at, dir, 1.2F * big, 0x60D8FF, 32, ARCANE);
				front(level, at.add(dir.scale(0.3)), dir, 0.7F * big, 0xFFFFFF, 32, STAR);
				burst(level, ParticleTypes.END_ROD, at, 30, 0.2, 0.02);
			}
			case FUS_RO_DAH -> {
				Vec3 dir = a.distanceTo(b) > 1.5 ? b.subtract(a).normalize() : b.lengthSqr() < 1.1 && b.lengthSqr() > 0.5 ? b : Vec3.directionFromRotation(pitch, yaw);
				for (int i = 1; i <= 5; i++) {
					face(level, a.add(dir.scale(i * 1.8)), dir, 0.5F + i * 0.55F, 0x90C8FF, 8 + i * 4, ELEMENTAL);
				}
				burst(level, ParticleTypes.POOF, a.add(dir.scale(3)), 50, 1.5, 0.15);
			}
			case METEOR_MARK -> {
				ground(level, a, 7.0F * big, 0xFF4010, 80, STAR);
				circle(level, a.add(0, 26, 0), 0, 90, 11.0F * big, 0xFF7030, 80, RUNES, 1.2F, null);
				circle(level, a.add(0, 30, 0), 0, 90, 6.0F * big, 0xFFC050, 80, ARCANE, -2, null);
			}
			case METEOR_IMPACT -> ground(level, a, 3.0F, 0xFF6020, 15, ELEMENTAL);
			case SHALL_NOT_PASS -> {
				Vec3 dir = Vec3.directionFromRotation(0, yaw);
				Vec3 side = new Vec3(-dir.z, 0, dir.x);
				for (int i = -2; i <= 2; i++) {
					circle(level, a.add(dir.scale(3)).add(side.scale(i * 2.0 * big)).add(0, 1.6, 0), yaw, 0, 1.6F, 0xFFF0C0,
							(int)(160 * power), i % 2 == 0 ? ARCANE : RUNES, i % 2 == 0 ? 2 : -2, null);
				}
			}
			case UNLIMITED_POWER -> {
				aura(level, entity, a, 2.0F, 0x8090FF, STAR, ParticleTypes.ELECTRIC_SPARK);
				circle(level, a.add(0, 3, 0), 0, 90, 1.6F, 0xC0C8FF, 45, CLOCK, 8, entity);
			}
			case BARREL_ROLL -> face(level, a.add(0, 1, 0), Vec3.directionFromRotation(0, yaw), 1.5F, 0xFFD070, 14, ELEMENTAL);
			case HEY_LISTEN -> {
				ground(level, a, 9.0F, 0x80F0FF, 40, ARCANE);
				if (a.distanceTo(b) > 1.0) {
					beam(level, ParticleTypes.GLOW, a.add(0, 1.2, 0), b.add(0, 1, 0), 2);
				}
			}
			case GROOT, GROOT_ROOTS -> {
				ground(level, a, kind == Kind.GROOT ? 8.0F * big : 1.2F, 0x8A6030, 60, RUNES);
				burst(level, ParticleTypes.HAPPY_VILLAGER, a.add(0, 0.5, 0), 60, 2.5, 0);
			}
			case SHELTER -> {
				ground(level, a, 4.5F, 0xFFC870, 60, ARCANE);
				circle(level, a.add(0, 6, 0), 0, 90, 4.0F, 0xFFE0A0, 60, RUNES, -1.5F, null);
				burst(level, ParticleTypes.ENCHANT, a.add(0, 2, 0), 150, 2.5, 0.3);
			}
			case LEARN -> aura(level, entity, a, 2.0F, 0xFFD860, ARCANE, ParticleTypes.ENCHANT);
			default -> burst(level, ParticleTypes.SMOKE, a.add(0, 1, 0), 10, 0.3, 0.02);
		}
	}

	public static void sendTo(ServerPlayer player, Kind kind, Vec3 a, int data) {
		send(player.level(), kind, a, 1.0F, data, player);
	}

	/** Circulo aos pes de quem lanca, na cor do feitico. */
	public static void castCircle(ServerPlayer player, Spell spell, boolean shouted) {
		ServerLevel level = player.level();
		Vec3 at = player.position().add(0, 0.05, 0);
		int style = Math.floorMod(spell.ordinal(), 3);
		circle(level, at, 0, 90, shouted ? 2.2F : 1.5F, spell.color(), 30, style, 4, player);
		helix(level, player.position(), spell.color(), shouted ? 1.6F : 1.0F);
		if (spell == Spell.TIME_STOP || spell == Spell.METEOR_STORM || spell == Spell.KAMEHAMEHA || spell == Spell.RECALL
				|| spell == Spell.FRIEND_GATE || spell == Spell.WEATHER_CALL || spell == Spell.THUNDER_STRIKE) {
			cinematic(level, player.position(), spell.color(), 5.0F, spell == Spell.RECALL ? 60 : 40);
		}
		// Circulo vertical a frente, do lado para onde se olha.
		Vec3 look = player.getLookAngle();
		face(level, player.getEyePosition().add(look.scale(1.6)), look, shouted ? 1.0F : 0.7F, spell.color(), 18, style);
		if (shouted) {
			circle(level, at.add(0, 0.03, 0), 0, 90, 3.0F, 0xFFD860, 30, RUNES, -2, player);
		}
	}

	/** Duas fitas de po luminoso na cor do feitico a subir em espiral, com um anel que se abre. */
	private static void helix(ServerLevel level, Vec3 at, int color, float size) {
		DustParticleOptions dust = new DustParticleOptions(color, 1.1F);
		for (int step = 0; step < 10; step++) {
			int i = step;
			Runnable run = () -> {
				for (int k = 0; k < 6; k++) {
					double t = (i * 6 + k) / 60.0;
					double angle = t * Math.PI * 4.0;
					double r = size * (1.1 - t * 0.6);
					for (int side = 0; side < 2; side++) {
						double a = angle + side * Math.PI;
						level.sendParticles(dust, at.x + Math.cos(a) * r, at.y + t * 2.4, at.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
					}
				}
				double ring = size * (0.5 + i * 0.28);
				for (int k = 0; k < 24; k++) {
					double a = k * Math.PI / 12.0;
					level.sendParticles(dust, at.x + Math.cos(a) * ring, at.y + 0.15, at.z + Math.sin(a) * ring, 1, 0, 0, 0, 0);
				}
			};
			if (step == 0) {
				run.run();
			} else {
				ServerScheduler.schedule(step, run);
			}
		}
	}

	/** O nucleo de um buraco negro: discos negros cruzados e aneis de acrecao inclinados. */
	static void voidSphere(ServerLevel level, Vec3 center, float size, int ticks, int color) {
		for (int i = 0; i < 4; i++) {
			circle(level, center, i * 45, 0, size * 0.55F, color, ticks, VOID, 0.0F, null);
		}
		circle(level, center, 0, 90, size * 0.55F, color, ticks, VOID, 0.0F, null);
		circle(level, center, 0, 78, size * 1.3F, color, ticks, ARCANE, 9.0F, null);
		circle(level, center, 0, 78, size * 1.7F, 0xFF9A3C, ticks, RUNES, -6.0F, null);
		circle(level, center, 0, 78, size * 2.3F, color, ticks, ELEMENTAL, 4.0F, null);
		circle(level, center.add(0, -size, 0), 0, 90, size * 2.0F, color, ticks, STAR, -2.0F, null);
	}

	/** A materia a cair em espiral para dentro. */
	static void accretion(ServerLevel level, Vec3 center, float size, int ticks, int color) {
		DustParticleOptions dust = new DustParticleOptions(color, 1.6F);
		DustParticleOptions hot = new DustParticleOptions(0xFFB060, 1.2F);
		for (int arm = 0; arm < 4; arm++) {
			for (int i = 0; i < 12; i++) {
				double t = (i / 12.0 + ticks * 0.03) % 1.0;
				double r = size * (3.0 - t * 2.4);
				double angle = arm * Math.PI / 2.0 + t * 5.0 + ticks * 0.12;
				level.sendParticles(i % 3 == 0 ? hot : dust, center.x + Math.cos(angle) * r,
						center.y + Math.sin(angle) * r * 0.2, center.z + Math.sin(angle) * r, 1, 0, 0, 0, 0);
			}
		}
		level.sendParticles(ParticleTypes.SQUID_INK, center.x, center.y, center.z, 12, size * 0.15, size * 0.15, size * 0.15, 0.01);
		level.sendParticles(ParticleTypes.PORTAL, center.x, center.y, center.z, 30, 0.5, 0.5, 0.5, size * 0.6);
	}

	static void collapse(ServerLevel level, Vec3 center, float size, int color) {
		for (int i = 1; i <= 4; i++) {
			float radius = size * i * 0.8F;
			circle(level, center, 0, 90, radius, i % 2 == 0 ? 0xFFFFFF : color, 10 + i * 5, ARCANE, 8, null);
			circle(level, center, i * 45, 0, radius * 0.7F, color, 10 + i * 4, STAR, -8, null);
		}
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, (int)size, size * 0.4, size * 0.4, size * 0.4, 0);
		level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, (int)(size * 60), 0.2, 0.2, 0.2, size * 0.08);
	}

	/** Impact frames para quem esta perto. */
	static void impactFrame(ServerPlayer caster, int color) {
		for (ServerPlayer viewer : PlayerLookup.around(caster.level(), caster.position(), 128.0)) {
			ServerPlayNetworking.send(viewer, new ImpactPayload(color));
		}
	}

	/** Circulos em camadas no chao, aneis que sobem e um circulo no ceu. */
	static void cinematic(ServerLevel level, Vec3 at, int color, float radius, int ticks) {
		circle(level, at.add(0, 0.06, 0), 0, 90, radius, color, ticks, RUNES, 1.5F, null);
		circle(level, at.add(0, 0.09, 0), 0, 90, radius * 0.6F, 0xFFFFFF, ticks, ARCANE, -3, null);
		circle(level, at.add(0, radius * 1.6, 0), 0, 90, radius * 0.8F, color, ticks, CLOCK, 2, null);
		for (int i = 0; i < 4; i++) {
			float height = 0.5F + i * 0.7F;
			float size = radius * (0.55F - i * 0.08F);
			int left = Math.max(10, ticks - 8 - i * 8);
			ServerScheduler.schedule(8 + i * 8, () -> circle(level, at.add(0, height, 0), 0, 90, size, color, left, ARCANE, 6, null));
		}
		burst(level, ParticleTypes.END_ROD, at.add(0, 1, 0), 60, radius * 0.5, 0.08);
	}

	/** Para a arquimagia: cinematico, com circulos enormes no ceu e a volta. */
	static void grand(ServerLevel level, Vec3 at, int color, float radius, int ticks) {
		cinematic(level, at, color, radius, ticks);
		circle(level, at.add(0, 40, 0), 0, 90, radius, color, ticks, RUNES, -0.8F, null);
		circle(level, at.add(0, 34, 0), 0, 90, radius * 0.6F, 0xFFFFFF, ticks, STAR, 1.6F, null);
		for (int i = 0; i < 6; i++) {
			Vec3 dir = Vec3.directionFromRotation(0, i * 60);
			face(level, at.add(dir.scale(radius * 0.8)).add(0, 4, 0), dir, Math.min(5.0F, radius * 0.25F), color, ticks, ELEMENTAL);
		}
	}

	static void gate(ServerLevel level, Vec3 at, float yaw, int color) {
		circle(level, at.add(0, 1.2, 0), yaw, 0, 1.3F, color, 30, ARCANE, 6, null);
		circle(level, at.add(0, 1.2, 0), yaw, 0, 0.9F, 0xFFFFFF, 30, STAR, -9, null);
		circle(level, at.add(0, 0.05, 0), 0, 90, 1.6F, color, 30, RUNES, 2, null);
	}

	static void ring(ServerLevel level, Vec3 at, Vec3 dir, float radius, int color, int ticks) {
		face(level, at, dir, radius, color, ticks, ARCANE);
	}

	static void impact(ServerLevel level, Vec3 at, int color) {
		circle(level, at, 0, 90, 1.4F, color, 14, STAR, 10, null);
		burst(level, ParticleTypes.ENCHANTED_HIT, at, 30, 0.3, 0.3);
	}

	static void blessing(ServerLevel level, Entity entity, int color) {
		aura(level, entity, entity.position(), 1.6F, color, RUNES, ParticleTypes.END_ROD);
	}

	private static void aura(ServerLevel level, @Nullable Entity entity, Vec3 at, float radius, int color, int style, ParticleOptions particle) {
		circle(level, at.add(0, 0.07, 0), 0, 90, radius, color, 50, style, 3, entity);
		circle(level, at.add(0, 2.3, 0), 0, 90, radius * 0.55F, color, 35, ARCANE, -5, entity);
		burst(level, particle, at.add(0, 1, 0), 30, radius * 0.4, 0.03);
	}

	private static void ground(ServerLevel level, Vec3 at, float radius, int color, int ticks, int style) {
		circle(level, at.add(0, 0.06, 0), 0, 90, radius, color, ticks, style, 1.5F, null);
	}

	private static void front(ServerLevel level, Vec3 at, Vec3 dir, float radius, int color, int ticks, int style) {
		face(level, at.add(dir.lengthSqr() > 1.0E-6 ? dir.normalize().scale(0.6) : dir), dir, radius, color, ticks, style);
	}

	/** Circulo virado para uma direccao. */
	private static void face(ServerLevel level, Vec3 at, Vec3 dir, float radius, int color, int ticks, int style) {
		float yaw = (float)Math.toDegrees(Math.atan2(-dir.x, dir.z));
		float pitch = (float)Math.toDegrees(-Math.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)));
		circle(level, at, yaw, pitch, radius, color, ticks, style, 5, null);
	}

	private static void circle(ServerLevel level, Vec3 at, float yaw, float pitch, float radius, int color, int ticks, int style,
			float spin, @Nullable Entity follow) {
		CircleFxPayload payload = new CircleFxPayload(at.x, at.y, at.z, yaw, pitch, radius, color, ticks, style, spin,
				follow == null ? -1 : follow.getId());
		for (ServerPlayer viewer : PlayerLookup.around(level, at, 192.0)) {
			ServerPlayNetworking.send(viewer, payload);
		}
	}

	private static void burst(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
		level.sendParticles(type, at.x, at.y, at.z, count, spread, spread * 0.5, spread, speed);
	}

	private static void beam(ServerLevel level, ParticleOptions type, Vec3 from, Vec3 to, int perBlock) {
		Vec3 step = to.subtract(from);
		int points = (int)Math.min(200, step.length() * perBlock);
		for (int i = 1; i <= points; i++) {
			Vec3 p = from.add(step.scale((double)i / points));
			level.sendParticles(type, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
		}
	}
}
