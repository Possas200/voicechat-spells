package com.voicechatspells.magic;

import com.voicechatspells.Config;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Os feiticos mais poderosos. */
final class Archmagic {
	private Archmagic() {
	}

	/** Destroi um tunel de blocos, menos os resistentes a explosoes (obsidiana, bedrock, ...). */
	static void carve(ServerPlayer player, Vec3 from, Vec3 to, double radius) {
		if (!player.mayBuild() || !Config.get().beamsBreakBlocks) {
			return;
		}
		ServerLevel level = player.level();
		Set<BlockPos> blocks = new LinkedHashSet<>();
		Vec3 step = to.subtract(from).normalize();
		double length = to.distanceTo(from);
		int r = (int)Math.ceil(radius);
		for (double d = 0; d <= length; d += 1.0) {
			Vec3 at = from.add(step.scale(d));
			BlockPos center = BlockPos.containing(at);
			for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
				if (Vec3.atCenterOf(pos).distanceToSqr(at) <= radius * radius) {
					blocks.add(pos.immutable());
				}
			}
		}
		List<BlockPos> list = new ArrayList<>(blocks);
		int perTick = 4000;
		for (int start = 0; start < list.size(); start += perTick) {
			List<BlockPos> part = list.subList(start, Math.min(list.size(), start + perTick));
			ServerScheduler.schedule(1 + start / perTick, () -> {
				for (BlockPos pos : part) {
					// Nao gerar terreno novo so para o destruir.
					if (!level.isLoaded(pos)) {
						continue;
					}
					BlockState state = level.getBlockState(pos);
					if (state.isAir() || state.getBlock().getExplosionResistance() >= 600.0F || !level.mayInteract(player, pos)) {
						continue;
					}
					if (state.hasBlockEntity()) {
						level.destroyBlock(pos, true);
					} else {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			});
		}
	}

	private static Vec3 aimedPoint(ServerPlayer player, double range) {
		LivingEntity marked = Homing.aim(player, range);
		if (marked != null) {
			return marked.position();
		}
		Vec3 point = SpellEffects.findTargetPoint(player, range);
		return point != null ? point : player.position().add(SpellEffects.horizontalLook(player).scale(24));
	}

	private static List<LivingEntity> around(ServerPlayer player, Vec3 center, double radius) {
		return player.level().getEntitiesOfClass(LivingEntity.class,
				new net.minecraft.world.phys.AABB(center, center).inflate(radius),
				e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand) && !SpellEffects.isAlly(player, e)
						&& e.position().distanceToSqr(center) <= radius * radius);
	}

	static boolean apocalypse(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		Vec3 target = aimedPoint(player, 160.0);
		RandomSource random = player.getRandom();
		SpellFx.grand(level, target, Spell.APOCALYPSE.color(), 64.0F, 220);
		int meteors = power > 1.0F ? 130 : 100;
		for (int i = 0; i < meteors; i++) {
			ServerScheduler.schedule(40 + i, () -> {
				if (!player.isRemoved() && player.level() == level) {
					Vec3 at = target.add((random.nextDouble() - 0.5) * 120.0, 36.0 + random.nextDouble() * 10.0,
							(random.nextDouble() - 0.5) * 120.0);
					LargeFireball meteor = new LargeFireball(level, player, new Vec3(0, -1, 0), Config.get().meteorsBreakBlocks ? 4 : 1);
					meteor.setPos(at.x, at.y, at.z);
					meteor.setDeltaMovement(0, -1.8, 0);
					meteor.addTag(SpellEffects.METEOR_TAG);
					level.addFreshEntity(meteor);
				}
			});
		}
		return true;
	}

	static boolean judgement(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		SpellFx.grand(level, player.position(), Spell.JUDGEMENT.color(), 56.0F, 120);
		for (int wave = 0; wave < 3; wave++) {
			ServerScheduler.schedule(30 + wave * 20, () -> {
				if (player.isRemoved() || player.level() != level) {
					return;
				}
				SpellFx.impactFrame(player, Spell.JUDGEMENT.color());
				for (LivingEntity target : around(player, player.position(), 128.0)) {
					if (!SpellEffects.isFoe(player, target)) {
						continue;
					}
					LightningBolt bolt = (LightningBolt)EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.MOB_SUMMONED);
					if (bolt != null) {
						bolt.snapTo(target.position());
						bolt.setVisualOnly(true);
						level.addFreshEntity(bolt);
					}
					SpellFx.impact(level, target.getBoundingBox().getCenter(), Spell.JUDGEMENT.color());
					SpellEffects.rawStrike(player, target, 90.0F * power);
				}
			});
		}
		return true;
	}

	static boolean absoluteZero(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		Vec3 center = player.position();
		SpellFx.grand(level, center, Spell.ABSOLUTE_ZERO.color(), 60.0F, 120);
		for (LivingEntity target : around(player, center, 80.0)) {
			target.setTicksFrozen(target.getTicksRequiredToFreeze() + 200);
			SpellEffects.strike(player, target, 24.0F * power);
		}
		SpellEffects.freezeArea(player, power, 80.0, (int)(200 * power));
		BlockPos origin = player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-56, -4, -56), origin.offset(56, 2, 56))) {
			BlockState state = level.getBlockState(pos);
			if (pos.distSqr(origin) <= 3136 && state.is(Blocks.WATER) && state.getFluidState().isSource()) {
				level.setBlockAndUpdate(pos, Blocks.PACKED_ICE.defaultBlockState());
			}
		}
		level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 2, center.z, 4000, 40, 5, 40, 0.02);
		return true;
	}

	static boolean blackHole(ServerPlayer player, float power) {
		return voidSphere(player, power, Spell.BLACK_HOLE, new Void(64.0, 24.0, 4.0F, 3.0F * 3, 45.0F, 140));
	}

	/** A versao de arquimagia: muito maior, mais forte e com uma area enorme. */
	static boolean singularity(ServerPlayer player, float power) {
		return voidSphere(player, power, Spell.SINGULARITY, new Void(160.0, 80.0, 16.0F, 30.0F, 300.0F, 220));
	}

	private record Void(double aim, double pull, float size, float tickDamage, float burst, int duration) {
	}

	private static boolean voidSphere(ServerPlayer player, float power, Spell spell, Void hole) {
		ServerLevel level = player.level();
		Vec3 center = aimedPoint(player, hole.aim()).add(0, hole.size() * 0.6 + 2.0, 0);
		SpellFx.voidSphere(level, center, hole.size(), hole.duration(), spell.color());
		ServerScheduler.add(new ServerScheduler.Task() {
			private int ticks;

			@Override
			public boolean tick() {
				this.ticks++;
				SpellFx.accretion(level, center, hole.size(), this.ticks, spell.color());
				for (LivingEntity target : around(player, center, hole.pull())) {
					Vec3 pull = center.subtract(target.position());
					target.setDeltaMovement(pull.normalize().scale(Math.min(0.9, pull.length() * 0.15)));
					target.needsSync = true;
					if (this.ticks % 10 == 0 && pull.length() < hole.size() + 2.0) {
						SpellEffects.rawStrike(player, target, hole.tickDamage() * power);
					}
				}
				if (this.ticks < hole.duration()) {
					return false;
				}
				for (LivingEntity target : around(player, center, hole.size() * 3.0)) {
					SpellEffects.rawStrike(player, target, hole.burst() * power);
				}
				SpellFx.collapse(level, center, hole.size(), spell.color());
				if (spell == Spell.SINGULARITY) {
					SpellFx.impactFrame(player, spell.color());
				}
				return true;
			}
		});
		return true;
	}

	/** A criatura com o menor angulo em relacao a mira; se nao houver nenhuma a frente, a mais proxima. */
	private static LivingEntity nearestToAim(ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		LivingEntity best = null;
		double bestScore = Double.MAX_VALUE;
		for (LivingEntity target : around(player, player.position(), 128.0)) {
			if (!SpellEffects.isFoe(player, target)) {
				continue;
			}
			Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
			double dot = to.normalize().dot(look);
			double score = dot > 0.5 ? 1.0 - dot : 10.0 + to.length();
			if (score < bestScore) {
				bestScore = score;
				best = target;
			}
		}
		return best;
	}

	static boolean excalibur(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		SpellFx.grand(level, player.position(), Spell.EXCALIBUR.color(), 8.0F, 90);
		player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 45, 4, false, false, false));
		ServerScheduler.schedule(40, () -> {
			if (player.isRemoved() || !player.isAlive() || player.level() != level) {
				return;
			}
			Vec3 eye = player.getEyePosition();
			// Teleguiada: vira-se para a criatura mais perto da mira.
			LivingEntity prey = nearestToAim(player);
			Vec3 look = prey == null ? player.getLookAngle() : prey.getBoundingBox().getCenter().subtract(eye).normalize();
			Vec3 end = eye.add(look.scale(240));
			SpellFx.impactFrame(player, Spell.EXCALIBUR.color());
			carve(player, eye.add(look.scale(5)), end, 7.0);
			for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(eye, end).inflate(9),
					e -> e != player && e.isAlive() && !(e instanceof ArmorStand) && !SpellEffects.isAlly(player, e))) {
				if (target == prey || target.getBoundingBox().inflate(7.0).clip(eye, end).isPresent()) {
					SpellEffects.rawStrike(player, target, 335.0F * power);
				}
			}
			for (double d = 2; d < 240; d += 2.5) {
				Vec3 p = eye.add(look.scale(d));
				level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 14, 2.5, 2.5, 2.5, 0.05);
				if (d % 12 < 1.5) {
					SpellFx.ring(level, p, look, 5.0F, Spell.EXCALIBUR.color(), 40);
				}
			}
		});
		return true;
	}

	static boolean sanctuary(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		SpellFx.grand(level, player.position(), Spell.SANCTUARY.color(), 56.0F, 140);
		int ticks = (int)(1200 * power);
		for (Entity entity : level.getEntities((Entity)null, player.getBoundingBox().inflate(128), e -> e instanceof LivingEntity)) {
			if (entity == player || SpellEffects.isAlly(player, entity)) {
				LivingEntity ally = (LivingEntity)entity;
				ally.setHealth(ally.getMaxHealth());
				ally.clearFire();
				ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 2));
				ally.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 2));
				ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ticks, 4));
			}
		}
		return true;
	}

	static boolean chronos(ServerPlayer player, float power) {
		SpellFx.grand(player.level(), player.position(), Spell.CHRONOS.color(), 72.0F, 160);
		SpellEffects.freezeArea(player, power, 128.0, (int)(300 * power));
		return true;
	}
}
