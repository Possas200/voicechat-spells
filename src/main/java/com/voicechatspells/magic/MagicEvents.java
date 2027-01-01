package com.voicechatspells.magic;

import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.Vec3;

/** Ligacoes aos eventos do jogo: agendador, criaturas invocadas, tempo parado, escudo e desbloqueios. */
public final class MagicEvents {
	private static final Set<LivingEntity> TRACKED = new LinkedHashSet<>();

	private MagicEvents() {
	}

	static void track(Entity entity) {
		if (entity instanceof LivingEntity living) {
			TRACKED.add(living);
		}
	}

	public static void init() {
		TemporaryBuilds.init();
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerScheduler.tick();
			Portals.tick();
			TemporaryBuilds.tick(server);
			for (LivingEntity entity : new ArrayList<>(TRACKED)) {
				if (entity.isRemoved() || !(entity.level() instanceof ServerLevel level)) {
					TRACKED.remove(entity);
				} else {
					tickTracked(level, entity);
				}
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				PlayerMagic magic = Magic.get(player);
				UnlockTracker.tick(player, magic);
				if (magic.getRollTicks() > 0) {
					barrelRollTick(player, magic);
				}
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().stream().anyMatch(tag -> tag.startsWith("voicechat_spells_"))) {
				track(entity);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ServerScheduler.clear();
			NewSpells.reset();
			Portals.clear();
			TRACKED.clear();
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			giveStarterKit(handler.getPlayer());
			track(handler.getPlayer());
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> frozenResult(player));
		UseItemCallback.EVENT.register((player, level, hand) -> frozenResult(player));
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> frozenResult(player));
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> frozenResult(player));
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (player instanceof ServerPlayer serverPlayer) {
				UnlockTracker.onUseEntity(serverPlayer, entity, player.getItemInHand(hand));
			}
			return frozenResult(player);
		});
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> !SpellEffects.isTimeFrozen(player));
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer serverPlayer) {
				UnlockTracker.onBreak(serverPlayer, pos, state);
			}
		});

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayer player && blockedByMagic(player, source)) {
				return false;
			}
			// Os meteoros e raios nao ferem os aliados de quem os lancou.
			Entity direct = source.getDirectEntity();
			if (direct != null && direct.entityTags().contains("voicechat_spells_meteor")
					&& source.getEntity() instanceof ServerPlayer caster && SpellEffects.isAlly(caster, entity)) {
				return false;
			}
			UnlockTracker.onHurt(entity, source, amount);
			return true;
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			// Os espiritos desaparecem sem deixar itens nem experiencia.
			if (entity.entityTags().contains("voicechat_spells_spirit") && entity.level() instanceof ServerLevel level) {
				SpellFx.send(level, SpellFx.Kind.SPIRIT_FADE, entity.position());
				entity.discard();
				return false;
			}
			return true;
		});
		ServerLivingEntityEvents.AFTER_DEATH.register(UnlockTracker::onDeath);
	}

	private static InteractionResult frozenResult(Player player) {
		return SpellEffects.isTimeFrozen(player) ? InteractionResult.FAIL : InteractionResult.PASS;
	}

	private static void giveStarterKit(ServerPlayer player) {
		CompoundTag data = SpellData.of(player);
		if (data.getBooleanOr("voicechat_spells_starter_kit", false)) {
			return;
		}
		data.putBoolean("voicechat_spells_starter_kit", true);
		for (Item item : new Item[] {ModItems.ARCANE_WAND, ModItems.GRIMOIRE}) {
			ItemStack stack = new ItemStack(item);
			if (!player.getInventory().add(stack)) {
				player.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack));
			}
		}
	}

	private static void barrelRollTick(ServerPlayer player, PlayerMagic magic) {
		magic.setRollTicks(magic.getRollTicks() - 1);
		player.resetFallDistance();
		for (Projectile projectile : player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(2.5),
				p -> p.isAlive() && p.getOwner() != player && p.getDeltaMovement().lengthSqr() > 0.01)) {
			projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-1.0));
			projectile.setOwner(player);
			projectile.needsSync = true;
		}
	}

	private static boolean blockedByMagic(ServerPlayer player, DamageSource source) {
		boolean attack = source.getEntity() != null || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION);
		if (!attack || source.getEntity() == player) {
			return false;
		}
		PlayerMagic magic = Magic.get(player);
		if (magic.getRollTicks() > 0) {
			return true;
		}
		if (magic.getWardCharges() <= 0) {
			return false;
		}
		long now = player.level().getGameTime();
		if (now - SpellData.of(player).getLongOr("voicechat_spells_ward_hit", 0L) >= 10) {
			SpellData.of(player).putLong("voicechat_spells_ward_hit", now);
			int left = magic.consumeWardCharge();
			SpellFx.send(player.level(), SpellFx.Kind.WARD_HIT, player.position(), 1.0F, left, player);
			if (left == 0) {
				SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.ward_broken")
						.withStyle(ChatFormatting.LIGHT_PURPLE));
			}
		}
		return true;
	}

	private static void tickTracked(ServerLevel level, LivingEntity entity) {
		Set<String> tags = entity.entityTags();
		if (tags.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		if (tags.contains("voicechat_spells_spirit")) {
			if (now >= SpellData.of(entity).getLongOr("voicechat_spells_expire", 0L)) {
				SpellFx.send(level, SpellFx.Kind.SPIRIT_FADE, entity.position());
				entity.discard();
				return;
			}
			if (entity.tickCount % 10 == 0) {
				level.sendParticles(ParticleTypes.WITCH, entity.getX(), entity.getY() + 0.6, entity.getZ(), 1, 0.2, 0.2, 0.2, 0.01);
				if (entity instanceof Mob guardian) {
					guardOwner(level, guardian);
				}
			}
		}
		if (tags.contains("voicechat_spells_frozen")) {
			tickFrozen(level, entity, now);
		}
		if (tags.contains("voicechat_spells_polymorph")
				&& now >= SpellData.of(entity).getLongOr("voicechat_spells_polymorph_until", 0L)) {
			revert(level, entity);
		}
	}

	private static void tickFrozen(ServerLevel level, LivingEntity entity, long now) {
		CompoundTag data = SpellData.of(entity);
		if (now >= data.getLongOr("voicechat_spells_unfreeze", 0L)) {
			if (entity instanceof Mob mob) {
				mob.setNoAi(false);
			}
			entity.removeTag("voicechat_spells_frozen");
			data.remove("voicechat_spells_frozen_pos");
			return;
		}
		if (entity instanceof ServerPlayer frozen && data.contains("voicechat_spells_frozen_pos")) {
			CompoundTag pos = data.getCompoundOrEmpty("voicechat_spells_frozen_pos");
			double x = pos.getDoubleOr("x", frozen.getX());
			double y = pos.getDoubleOr("y", frozen.getY());
			double z = pos.getDoubleOr("z", frozen.getZ());
			if (frozen.position().distanceToSqr(x, y, z) > 0.01) {
				frozen.teleportTo(x, y, z);
			}
			frozen.setDeltaMovement(Vec3.ZERO);
			frozen.resetFallDistance();
		}
		if (entity.tickCount % 5 == 0) {
			level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + entity.getBbHeight() / 2.0F, entity.getZ(),
					1, 0.3, 0.4, 0.3, 0.0);
		}
	}

	/** Devolve a galinha a criatura original. */
	private static void revert(ServerLevel level, LivingEntity chicken) {
		CompoundTag data = SpellData.of(chicken);
		Identifier id = Identifier.tryParse(data.getStringOr("voicechat_spells_type", ""));
		if (id == null) {
			VoicechatSpells.LOGGER.warn("Polymorphed chicken without an original type");
			chicken.removeTag("voicechat_spells_polymorph");
			return;
		}
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
		EntityType.create(type, TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(),
				data.getCompoundOrEmpty("voicechat_spells_original")), level, EntitySpawnReason.LOAD).ifPresent(restored -> {
					restored.snapTo(chicken.getX(), chicken.getY(), chicken.getZ(), chicken.getYRot(), chicken.getXRot());
					level.addFreshEntity(restored);
				});
		SpellFx.send(level, SpellFx.Kind.POLYMORPH_REVERT, chicken.position());
		chicken.discard();
	}

	private static void guardOwner(ServerLevel level, Mob guardian) {
		java.util.UUID id = SpellData.owner(guardian);
		if (id == null || !(level.getPlayerInAnyDimension(id) instanceof ServerPlayer owner)) {
			return;
		}
		LivingEntity threat = owner.getLastHurtByMob();
		if (threat == null && owner.tickCount - owner.getLastHurtMobTimestamp() < 200) {
			threat = owner.getLastHurtMob();
		}
		if (threat != null && threat != guardian.getTarget() && threat.isAlive() && threat.level() == level
				&& threat.distanceToSqr(guardian) < 576.0 && !SpellEffects.isAlly(owner, threat)) {
			guardian.setTarget(threat);
		}
	}
}
