package com.voicechatspells.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Efeitos ja portados. Os efeitos visuais sao particulas simples, por enquanto. */
public final class SpellEffects {
	private SpellEffects() {
	}

	public static boolean cast(Spell spell, ServerPlayer player, float power) {
		return switch (spell) {
			case MAGIC_MISSILE -> magicMissile(player, power);
			case FEATHER_FALL -> featherFall(player, power);
			case SWIFTNESS -> swiftness(player, power);
			case FIRE_BALL -> fireBall(player, power);
			case MEND -> mend(player, power);
			case GUST -> gust(player, power);
			case FROST_NOVA -> frostNova(player, power);
			default -> {
				SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.not_ported", spell.displayName())
						.withStyle(ChatFormatting.GRAY));
				yield false;
			}
		};
	}

	private static boolean magicMissile(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 end = eye.add(look.scale(32.0));
		HitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.MISS) {
			end = hit.getLocation();
		}
		LivingEntity target = null;
		double best = Double.MAX_VALUE;
		for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1.6),
				e -> e != player && e.isAlive() && !e.isSpectator())) {
			var point = candidate.getBoundingBox().inflate(0.6).clip(eye, end);
			if (point.isPresent() && eye.distanceToSqr(point.get()) < best) {
				best = eye.distanceToSqr(point.get());
				target = candidate;
			}
		}
		if (target != null) {
			end = target.getBoundingBox().getCenter();
			target.hurtServer(level, player.damageSources().indirectMagic(player, player), 6.0F * power);
			launch(target, look.x * 0.35 * power, 0.2, look.z * 0.35 * power);
		}
		Vec3 step = end.subtract(eye);
		int points = (int)(step.length() * 3);
		for (int i = 2; i < points; i++) {
			particles(level, ParticleTypes.WITCH, eye.add(step.scale((double)i / points)), 1, 0.02);
		}
		return true;
	}

	private static boolean featherFall(ServerPlayer player, float power) {
		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, (int)(400.0F * power), 0));
		player.resetFallDistance();
		particles(player.level(), ParticleTypes.CLOUD, player.position(), 25, 0.6);
		return true;
	}

	private static boolean swiftness(ServerPlayer player, float power) {
		int duration = (int)(400.0F * power);
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, duration, 2));
		player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, duration, 1));
		particles(player.level(), ParticleTypes.END_ROD, player.position(), 25, 0.6);
		return true;
	}

	private static boolean fireBall(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		int count = power > 1.0F ? 3 : 1;
		for (int i = 0; i < count; i++) {
			float spread = i == 0 ? 0.0F : (i == 1 ? 0.2F : -0.2F);
			Vec3 dir = look.yRot(spread);
			SmallFireball fireball = new SmallFireball(level, player, dir.scale(1.3));
			fireball.setPos(player.getX() + dir.x, player.getEyeY() - 0.2 + dir.y, player.getZ() + dir.z);
			level.addFreshEntity(fireball);
		}
		return true;
	}

	private static boolean mend(ServerPlayer player, float power) {
		if (player.getHealth() >= player.getMaxHealth() && !player.isOnFire()) {
			SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.full_health").withStyle(ChatFormatting.GRAY));
			return false;
		}
		player.heal(8.0F * power);
		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, (int)(100.0F * power), 0));
		player.clearFire();
		particles(player.level(), ParticleTypes.HEART, player.position(), 12, 0.6);
		return true;
	}

	private static boolean gust(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 eye = player.getEyePosition();
		if (player.getXRot() > 60.0F) {
			launch(player, 0.0, Math.sqrt(power) + 0.1 - player.getDeltaMovement().y, 0.0);
			player.resetFallDistance();
		} else {
			double range = 8.0 * power;
			for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(range), e -> e.isAlive() && !e.isSpectator())) {
				Vec3 to = entity.position().add(0.0, entity.getBbHeight() / 2.0, 0.0).subtract(eye);
				double distance = to.length();
				if (distance <= range && distance >= 0.01 && to.normalize().dot(look) >= 0.55) {
					double strength = (1.0 - distance / range) * 1.6 * power + 0.6;
					launch(entity, look.x * strength, Math.max(0.35, look.y * strength * 0.5 + 0.3), look.z * strength);
				}
			}
		}
		particles(level, ParticleTypes.CLOUD, eye.add(look.scale(2.0)), 40, 1.0);
		return true;
	}

	private static boolean frostNova(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		double radius = power > 1.0F ? 8.0 : 6.0;
		int duration = (int)(100.0F * power);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 3.0, radius),
				e -> e != player && e.isAlive())) {
			if (target.distanceToSqr(player) <= radius * radius) {
				target.hurtServer(level, player.damageSources().indirectMagic(player, player), 4.0F * power);
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 3));
			}
		}
		particles(level, ParticleTypes.SNOWFLAKE, player.position(), 200, radius / 2);
		return true;
	}

	/** Empurra a entidade; os jogadores precisam de receber a nova velocidade. */
	private static void launch(Entity entity, double x, double y, double z) {
		entity.push(x, y, z);
		if (entity instanceof ServerPlayer target) {
			target.connection.send(new ClientboundSetEntityMotionPacket(target));
		}
	}

	private static void particles(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread) {
		level.sendParticles(type, at.x, at.y + (count > 1 ? 1.0 : 0.0), at.z, count, spread, spread / 2, spread, 0.02);
	}
}
