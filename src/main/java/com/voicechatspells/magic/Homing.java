package com.voicechatspells.magic;

import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Mira assistida e projecteis teleguiados: a mira pode falhar o alvo por ate 4 blocos. */
public final class Homing {
	private static final double ASSIST = 4.0;

	private Homing() {
	}

	@Nullable
	static LivingEntity aim(ServerPlayer player, double range) {
		return aim(player, range, LivingEntity.class, e -> true);
	}

	@Nullable
	static <T extends LivingEntity> T aim(ServerPlayer player, double range, Class<T> type, Predicate<T> extra) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		T best = null;
		double bestScore = Double.MAX_VALUE;
		for (T candidate : player.level().getEntitiesOfClass(type, player.getBoundingBox().inflate(range),
				e -> e != player && e.isAlive() && !e.isSpectator() && e.isPickable() && !(e instanceof ArmorStand)
						&& !SpellEffects.isAlly(player, e) && extra.test(e))) {
			Vec3 to = candidate.getBoundingBox().getCenter().subtract(eye);
			double along = to.dot(look);
			if (along < 0.0 || along > range) {
				continue;
			}
			double miss = Math.max(0.0, to.subtract(look.scale(along)).length() - candidate.getBbWidth() / 2.0);
			if (miss > ASSIST || !player.hasLineOfSight(candidate)) {
				continue;
			}
			// Quem esta mesmo na mira ganha; a seguir os monstros.
			double score = miss + along * 0.02 - (candidate instanceof Enemy ? 1.5 : 0.0);
			if (score < bestScore) {
				bestScore = score;
				best = candidate;
			}
		}
		return best;
	}

	/** Projectil de particulas que curva ate ao alvo e acerta sempre. */
	static void bolt(ServerPlayer player, LivingEntity target, Vec3 from, double speed, ParticleOptions particle, Runnable onHit) {
		ServerLevel level = player.level();
		ServerScheduler.add(new ServerScheduler.Task() {
			private Vec3 pos = from;
			private Vec3 velocity = player.getLookAngle().scale(speed);
			private int ticks;

			@Override
			public boolean tick() {
				if (player.isRemoved() || !target.isAlive() || target.level() != level) {
					return true;
				}
				Vec3 goal = target.getBoundingBox().getCenter();
				double turn = Math.min(1.0, 0.2 + ++this.ticks * 0.08);
				this.velocity = this.velocity.scale(1.0 - turn).add(goal.subtract(this.pos).normalize().scale(speed * turn));
				Vec3 next = this.pos.add(this.velocity);
				for (int i = 1; i <= 4; i++) {
					Vec3 p = this.pos.lerp(next, i / 4.0);
					level.sendParticles(particle, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
				}
				this.pos = next;
				if (this.pos.distanceTo(goal) <= speed + 0.5 || this.ticks > 30) {
					onHit.run();
					return true;
				}
				return false;
			}
		});
	}

	/** Mantem um projectil verdadeiro a apontar para o alvo. */
	static void steer(Entity projectile, LivingEntity target, double speed) {
		ServerScheduler.add(new ServerScheduler.Task() {
			private int ticks;

			@Override
			public boolean tick() {
				if (!projectile.isAlive() || !target.isAlive() || ++this.ticks > 80) {
					return true;
				}
				Vec3 to = target.getBoundingBox().getCenter().subtract(projectile.position()).normalize();
				projectile.setDeltaMovement(to.scale(speed));
				projectile.needsSync = true;
				return false;
			}
		});
	}
}
