package com.voicechatspells.magic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Teleporte longo e portais entre os pontos marcados no grimorio. */
final class Portals {
	private static final List<Gate> GATES = new ArrayList<>();
	/** Quem acabou de atravessar: nenhum portal o volta a levar antes de passar o descanso e de sair dele. */
	private static final Map<UUID, Integer> REST = new HashMap<>();
	private static final int REST_TICKS = 40;
	private static final double EXIT_DISTANCE = 2.0;

	private Portals() {
	}

	private static final class Gate {
		final ServerLevel level;
		final Vec3 pos;
		final float yaw;
		final int color;
		int ticks;
		@Nullable
		Gate exit;
		boolean entrance = true;
		/** Quem acabou de chegar tem de sair antes de voltar a atravessar. */
		final Set<UUID> inside = new HashSet<>();

		Gate(ServerLevel level, Vec3 pos, float yaw, int color, int ticks) {
			this.level = level;
			this.pos = pos;
			this.yaw = yaw;
			this.color = color;
			this.ticks = ticks;
		}

		AABB box() {
			return new AABB(pos.x - 0.9, pos.y - 0.2, pos.z - 0.9, pos.x + 0.9, pos.y + 2.4, pos.z + 0.9);
		}
	}

	static void clear() {
		REST.clear();
		GATES.clear();
	}

	static void tick() {
		REST.replaceAll((id, left) -> left - 1);
		REST.values().removeIf(left -> left <= 0);
		for (Gate gate : new ArrayList<>(GATES)) {
			if (--gate.ticks <= 0) {
				SpellFx.impact(gate.level, gate.pos.add(0, 1.2, 0), gate.color);
				GATES.remove(gate);
				continue;
			}
			if (gate.ticks % 20 == 0) {
				SpellFx.gate(gate.level, gate.pos, gate.yaw, gate.color);
			}
			if (gate.ticks % 2 == 0) {
				gate.level.sendParticles(ParticleTypes.PORTAL, gate.pos.x, gate.pos.y + 1.1, gate.pos.z, 8, 0.4, 0.8, 0.4, 0.3);
			}
			List<Entity> here = gate.level.getEntitiesOfClass(Entity.class, gate.box(),
					e -> e.isAlive() && !e.isSpectator() && !e.isPassenger()
							&& !e.getType().builtInRegistryHolder().is(ConventionalEntityTypeTags.BOSSES));
			Set<UUID> present = new HashSet<>();
			here.forEach(e -> present.add(e.getUUID()));
			// Logo apos a travessia o jogo pode ainda nao ver a entidade no destino: nao a esquecer.
			gate.inside.removeIf(id -> !present.contains(id) && !REST.containsKey(id));
			if (!gate.entrance || gate.exit == null) {
				continue;
			}
			Gate exit = gate.exit;
			for (Entity entity : here) {
				if (REST.containsKey(entity.getUUID())) {
					gate.inside.add(entity.getUUID());
				} else if (!gate.inside.contains(entity.getUUID())) {
					arrive(entity, exit);
				}
			}
		}
	}

	/** Sai 2 blocos a frente do portal de destino (ou no sitio livre mais perto disso). */
	private static void arrive(Entity entity, Gate exit) {
		Vec3 spot = landing(entity, exit);
		REST.put(entity.getUUID(), REST_TICKS);
		// Se nao houve espaco e ficou dentro do portal, tem de sair dele antes de o usar.
		exit.inside.add(entity.getUUID());
		entity.teleportTo(exit.level, spot.x, spot.y, spot.z, Set.of(), exit.yaw, entity.getXRot(), false);
		entity.resetFallDistance();
	}

	private static Vec3 landing(Entity entity, Gate exit) {
		ServerLevel level = exit.level;
		// Carrega o destino antes de procurar espaco.
		for (int dx = -3; dx <= 3; dx += 3) {
			for (int dz = -3; dz <= 3; dz += 3) {
				level.getChunkAt(BlockPos.containing(exit.pos.x + dx, exit.pos.y, exit.pos.z + dz));
			}
		}
		Vec3 ahead = Vec3.directionFromRotation(0.0F, exit.yaw);
		Vec3 ideal = exit.pos.add(ahead.scale(EXIT_DISTANCE));
		List<Vec3> spots = new ArrayList<>();
		spots.add(ideal);
		for (double y : new double[] {0.0, 1.0, -1.0}) {
			for (double x = -EXIT_DISTANCE; x <= EXIT_DISTANCE; x += 0.5) {
				for (double z = -EXIT_DISTANCE; z <= EXIT_DISTANCE; z += 0.5) {
					if (x * x + z * z <= EXIT_DISTANCE * EXIT_DISTANCE) {
						spots.add(exit.pos.add(x, y, z));
					}
				}
			}
		}
		spots.sort(Comparator.comparingDouble(spot -> spot.distanceToSqr(ideal)));
		// Primeiro com chao firme; se nao houver (portal no ar), basta haver espaco.
		for (boolean needsGround : new boolean[] {true, false}) {
			for (Vec3 spot : spots) {
				if (fits(entity, exit, spot, needsGround)) {
					return spot;
				}
			}
		}
		return exit.pos;
	}

	private static boolean fits(Entity entity, Gate exit, Vec3 spot, boolean needsGround) {
		ServerLevel level = exit.level;
		AABB body = entity.getBoundingBox().move(spot.subtract(entity.position())).deflate(0.001);
		if (!level.noCollision(body) || level.containsAnyLiquid(body) || body.intersects(exit.box())) {
			return false;
		}
		BlockPos below = BlockPos.containing(spot.x, spot.y - 0.1, spot.z);
		if (needsGround && level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
			return false;
		}
		// Nunca do outro lado de uma parede.
		return level.clip(new ClipContext(exit.pos.add(0, 1.0, 0), spot.add(0, 1.0, 0), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, entity)).getType() == HitResult.Type.MISS;
	}

	private static Gate open(ServerLevel level, Vec3 pos, float yaw, int color, int ticks) {
		Gate gate = new Gate(level, pos, yaw, color, ticks);
		level.getEntitiesOfClass(Entity.class, gate.box()).forEach(e -> gate.inside.add(e.getUUID()));
		GATES.add(gate);
		SpellFx.cinematic(level, pos, color, 3.5F, 60);
		SpellFx.gate(level, pos, yaw, color);
		return gate;
	}

	private static boolean refuse(ServerPlayer player, String key) {
		SpellCasting.actionBar(player, Component.translatable(key).withStyle(ChatFormatting.GRAY));
		return false;
	}

	@Nullable
	private static ServerLevel levelOf(MinecraftServer server, Waypoint point) {
		Identifier id = Identifier.tryParse(point.dimension());
		return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
	}

	private static Vec3 vec(Waypoint point) {
		return new Vec3(point.x(), point.y(), point.z());
	}

	static boolean grandTeleport(ServerPlayer player, float power) {
		Waypoint target = Magic.get(player).waypointB();
		ServerLevel destination = target == null ? null : levelOf(player.level().getServer(), target);
		if (destination == null) {
			return refuse(player, "message.voicechat_spells.no_waypoint_b");
		}
		ServerLevel origin = player.level();
		Vec3 start = player.position();
		int channel = power > 1.0F ? 70 : 100;
		SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.channel", target.name())
				.withStyle(ChatFormatting.AQUA));
		SpellFx.cinematic(origin, start, Spell.GRAND_TELEPORT.color(), 5.0F, channel);
		ServerScheduler.add(new ServerScheduler.Task() {
			private int ticks;
			private float health = player.getHealth();

			@Override
			public boolean tick() {
				if (player.isRemoved() || !player.isAlive() || player.level() != origin) {
					return true;
				}
				if (player.position().distanceToSqr(start) > 1.0 || player.getHealth() < this.health - 0.01F) {
					SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.recall_interrupted")
							.withStyle(ChatFormatting.RED));
					return true;
				}
				this.health = player.getHealth();
				origin.sendParticles(ParticleTypes.END_ROD, start.x, start.y + this.ticks * 0.03, start.z, 6, 0.8, 0.1, 0.8, 0.02);
				if (++this.ticks < channel) {
					return false;
				}
				Gate from = open(origin, start, player.getYRot(), Spell.GRAND_TELEPORT.color(), 1200);
				Gate to = open(destination, vec(target), target.yaw(), Spell.GRAND_TELEPORT.color(), 1200);
				from.exit = to;
				to.exit = from;
				arrive(player, to);
				return true;
			}
		});
		return true;
	}

	static boolean twinGates(ServerPlayer player, float power) {
		PlayerMagic magic = Magic.get(player);
		Waypoint a = magic.waypointA();
		Waypoint b = magic.waypointB();
		MinecraftServer server = player.level().getServer();
		ServerLevel first = a == null ? null : levelOf(server, a);
		ServerLevel second = b == null ? null : levelOf(server, b);
		if (first == null || second == null || a.equals(b)) {
			return refuse(player, "message.voicechat_spells.no_waypoint_ab");
		}
		int ticks = (int)(2400 * power);
		Gate one = open(first, vec(a), a.yaw(), Spell.TWIN_GATES.color(), ticks);
		Gate two = open(second, vec(b), b.yaw(), Spell.TWIN_GATES.color(), ticks);
		one.exit = two;
		two.exit = one;
		SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.gates_open", a.name(), b.name())
				.withStyle(ChatFormatting.LIGHT_PURPLE));
		return true;
	}

	static boolean oneWay(ServerPlayer player, float power) {
		Waypoint target = Magic.get(player).waypointB();
		ServerLevel destination = target == null ? null : levelOf(player.level().getServer(), target);
		if (destination == null) {
			return refuse(player, "message.voicechat_spells.no_waypoint_b");
		}
		ServerLevel level = player.level();
		Vec3 front = player.position().add(SpellEffects.horizontalLook(player).scale(2.5));
		int ticks = (int)(600 * power);
		Gate entry = open(level, front, player.getYRot(), Spell.ONE_WAY_GATE.color(), ticks);
		Gate exit = open(destination, vec(target), target.yaw(), Spell.ONE_WAY_GATE.color(), ticks);
		exit.entrance = false;
		entry.exit = exit;
		return true;
	}
}
