package com.voicechatspells.magic;

import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Como se aprendem os feiticos a jogar (as pistas estao no grimorio). */
final class UnlockTracker {
	private UnlockTracker() {
	}

	private static void unlock(ServerPlayer player, Spell spell) {
		PlayerMagic magic = Magic.get(player);
		if (magic.isAwakened() && !magic.isUnlocked(spell)) {
			Magic.learn(player, spell);
		}
	}

	private static void progress(ServerPlayer player, Spell spell, int amount) {
		PlayerMagic magic = Magic.get(player);
		String key = spell.progressKey();
		if (key != null && magic.isAwakened() && !magic.isUnlocked(spell)) {
			magic.markDirty();
			if (magic.addProgress(key, amount) >= spell.progressGoal()) {
				Magic.learn(player, spell);
			}
		}
	}

	/** Progresso medido pelas estatisticas do jogo, contado a partir do momento em que o jogador despertou. */
	private static void fromStat(ServerPlayer player, PlayerMagic magic, Spell spell, int value) {
		if (magic.isUnlocked(spell)) {
			return;
		}
		String base = "base_" + spell.progressKey();
		if (magic.getProgress(base) == 0) {
			magic.addProgress(base, value + 1);
			return;
		}
		int gained = value + 1 - magic.getProgress(base) - magic.getProgress(spell.progressKey());
		if (gained > 0) {
			progress(player, spell, gained);
		}
	}

	static void tick(ServerPlayer player, PlayerMagic magic) {
		if (!magic.isAwakened() || player.isSpectator()) {
			return;
		}
		if (!magic.isUnlocked(Spell.FIRE_BALL) && player.isOnFire()) {
			progress(player, Spell.FIRE_BALL, 1);
		}
		if (player.isAlive() && player.getHealth() <= 2.0F) {
			unlock(player, Spell.MEND);
		}
		if (player.level().dimension() == Level.OVERWORLD) {
			if (player.getY() >= 200.0) {
				unlock(player, Spell.GUST);
			}
			if (player.getY() >= 300.0) {
				unlock(player, Spell.INFINITY_AND_BEYOND);
			}
		}
		double fall = player.fallDistance;
		if (magic.lastFallDistance >= 30.0F && fall == 0.0 && player.isAlive() && !player.getAbilities().flying) {
			unlock(player, Spell.FEATHER_FALL);
		}
		magic.lastFallDistance = (float)fall;

		boolean had = magic.hasLastPosition;
		double dx = player.getX() - magic.lastX;
		double dy = player.getY() - magic.lastY;
		double dz = player.getZ() - magic.lastZ;
		double horizontal = had ? Math.sqrt(dx * dx + dz * dz) : 0.0;
		magic.lastX = player.getX();
		magic.lastY = player.getY();
		magic.lastZ = player.getZ();
		magic.hasLastPosition = true;
		if (had && magic.lastDy < -0.2 && dy > 0.15
				&& player.level().getBlockState(BlockPos.containing(player.getX(), player.getY() - 1.0, player.getZ())).is(Blocks.SLIME_BLOCK)) {
			progress(player, Spell.JARONA, 1);
		}
		magic.lastDy = had ? dy : 0.0;
		if (had && player.isSprinting() && !player.isPassenger() && !player.isFallFlying() && horizontal < 2.0) {
			progress(player, Spell.SWIFTNESS, (int)Math.round(horizontal * 10.0));
		}
		if (player.isInLava() && player.isAlive()) {
			progress(player, Spell.DRAGON_SKIN, 1);
		}
		var ground = player.level().getBlockState(player.getOnPos());
		if (player.onGround() && (ground.is(Blocks.ICE) || ground.is(Blocks.PACKED_ICE) || ground.is(Blocks.BLUE_ICE)
				|| ground.is(Blocks.FROSTED_ICE))) {
			progress(player, Spell.FROST_WALK, 1);
		}
		if (!magic.isUnlocked(Spell.VANISH)) {
			boolean still = had && horizontal < 0.01 && Math.abs(dy) < 0.01;
			if (player.isCrouching() && still && player.level().getMaxLocalRawBrightness(player.blockPosition()) == 0) {
				progress(player, Spell.VANISH, 1);
			}
		}

		if (player.tickCount % 40 != 0) {
			return;
		}
		var stats = player.getStats();
		fromStat(player, magic, Spell.TELEKINESIS, stats.getValue(Stats.CUSTOM.get(Stats.FISH_CAUGHT)));
		fromStat(player, magic, Spell.POLYMORPH, stats.getValue(Stats.CUSTOM.get(Stats.ANIMALS_BRED)));
		int saplings = 0;
		for (var item : List.of(Items.OAK_SAPLING, Items.SPRUCE_SAPLING, Items.BIRCH_SAPLING, Items.JUNGLE_SAPLING,
				Items.ACACIA_SAPLING, Items.DARK_OAK_SAPLING, Items.CHERRY_SAPLING)) {
			saplings += stats.getValue(Stats.ITEM_USED.get(item));
		}
		fromStat(player, magic, Spell.I_AM_GROOT, saplings);
		if (stats.getValue(Stats.CUSTOM.get(Stats.DAMAGE_BLOCKED_BY_SHIELD)) > 0) {
			// a estatistica conta dano (x10), por isso qualquer aumento vale um bloqueio
			int blocked = stats.getValue(Stats.CUSTOM.get(Stats.DAMAGE_BLOCKED_BY_SHIELD));
			if (blocked > magic.getProgress("shield_seen")) {
				magic.addProgress("shield_seen", blocked - magic.getProgress("shield_seen"));
				progress(player, Spell.IRON_SKIN, 1);
			}
		}
		if (stats.getValue(Stats.ITEM_USED.get(Items.PUFFERFISH)) > 0) {
			unlock(player, Spell.VENOM_CLOUD);
		}
		if (!magic.isUnlocked(Spell.CALL_THE_PACK) && player.level().getEntitiesOfClass(Wolf.class,
				player.getBoundingBox().inflate(32.0), wolf -> wolf.isOwnedBy(player) && !wolf.entityTags().contains("voicechat_spells_spirit"))
				.size() >= 3) {
			unlock(player, Spell.CALL_THE_PACK);
		}
		int oresMined = 0;
		int logsMined = 0;
		for (var block : BuiltInRegistries.BLOCK) {
			int mined = stats.getValue(Stats.BLOCK_MINED.get(block));
			if (mined == 0) continue;
			BlockState defaultState = block.defaultBlockState();
			if (isOre(defaultState)) oresMined += mined;
			if (defaultState.is(BlockTags.LOGS)) logsMined += mined;
		}
		fromStat(player, magic, Spell.VEIN_MINING, oresMined);
		fromStat(player, magic, Spell.TREE_FELLING, logsMined);
		if (stats.getValue(Stats.BLOCK_MINED.get(Blocks.ANCIENT_DEBRIS)) > 0) {
			unlock(player, Spell.ARCHMAGIC_VEIN_MINING);
			unlock(player, Spell.ARCHMAGIC_TREE_FELLING);
		}
		fromStat(player, magic, Spell.STAIRWAY, stats.getValue(Stats.BLOCK_MINED.get(Blocks.STONE))
				+ stats.getValue(Stats.BLOCK_MINED.get(Blocks.DEEPSLATE)));
		fromStat(player, magic, Spell.STRENGTH, stats.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)));
		fromStat(player, magic, Spell.NIGHT_SIGHT, stats.getValue(Stats.CUSTOM.get(Stats.SLEEP_IN_BED)));
		fromStat(player, magic, Spell.GRAND_TELEPORT, (stats.getValue(Stats.CUSTOM.get(Stats.WALK_ONE_CM))
				+ stats.getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM))) / 100);
		fromStat(player, magic, Spell.ONE_WAY_GATE, stats.getValue(Stats.ITEM_USED.get(Items.ENDER_PEARL)));
		if (stats.getValue(Stats.ITEM_USED.get(Items.MILK_BUCKET)) > 0) {
			unlock(player, Spell.CLEANSE);
		}
		if (stats.getValue(Stats.CUSTOM.get(Stats.SLEEP_IN_BED)) > 0) {
			unlock(player, Spell.DAYBREAK);
		}
		if (stats.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)) >= 10) {
			unlock(player, Spell.NIGHTFALL);
		}
		if (stats.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)) >= 200) {
			unlock(player, Spell.JUDGEMENT);
		}
		if (stats.getValue(Stats.BLOCK_MINED.get(Blocks.ICE)) >= 64) {
			unlock(player, Spell.ABSOLUTE_ZERO);
		}
		if (stats.getValue(Stats.ENTITY_KILLED.get(net.minecraft.world.entity.EntityTypes.WITHER)) > 0) {
			unlock(player, Spell.EXCALIBUR);
		}
		if (stats.getValue(Stats.ITEM_CRAFTED.get(Items.STONE_BRICKS)) >= 64) {
			unlock(player, Spell.ROYAL_CASTLE);
		}
		if (advancement(player, "story/enter_the_nether")) {
			unlock(player, Spell.TWIN_GATES);
		}
		if (advancement(player, "story/enter_the_end")) {
			unlock(player, Spell.BLACK_HOLE);
		}
		if (advancement(player, "adventure/hero_of_the_village")) {
			unlock(player, Spell.SANCTUARY);
		}
		if (advancement(player, "adventure/totem_of_undying")) {
			unlock(player, Spell.CHRONOS);
		}
		if (advancement(player, "end/kill_dragon")) {
			unlock(player, Spell.APOCALYPSE);
		}
		if (advancement(player, "end/kill_dragon")) {
			unlock(player, Spell.METEOR_STORM);
		}
		if (advancement(player, "adventure/summon_iron_golem")) {
			unlock(player, Spell.IRON_GUARDIAN);
		}
		if (advancement(player, "nether/create_full_beacon")) {
			unlock(player, Spell.UNLIMITED_POWER);
		}
	}

	private static boolean isOre(BlockState state) {
		String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		return path.endsWith("_ore") || path.equals("ancient_debris");
	}

	private static boolean advancement(ServerPlayer player, String path) {
		AdvancementHolder holder = player.level().getServer().getAdvancements().get(Identifier.withDefaultNamespace(path));
		return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	static void onHurt(LivingEntity entity, DamageSource source, float amount) {
		if (entity instanceof ServerPlayer player) {
			if (source.is(DamageTypes.FREEZE)) {
				unlock(player, Spell.FROST_NOVA);
			}
			if (source.is(DamageTypes.LIGHTNING_BOLT)) {
				unlock(player, Spell.THUNDER_STRIKE);
			}
			if (player.getHealth() > amount) {
				if (source.is(DamageTypes.SONIC_BOOM)) {
					unlock(player, Spell.SONIC_BOOM);
				}
				if (source.is(DamageTypeTags.IS_EXPLOSION)) {
					unlock(player, Spell.ARCANE_WARD);
				}
			}
		}
	}

	static void onDeath(LivingEntity dead, DamageSource source) {
		if (!(source.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		String type = dead.getType().getDescriptionId();
		if (type.endsWith(".enderman")) {
			unlock(player, Spell.SHADOW_STEP);
		}
		if (type.endsWith(".witch")) {
			unlock(player, Spell.LIFE_DRAIN);
		}
		if (type.endsWith(".warden")) {
			unlock(player, Spell.SONIC_BOOM);
		}
		if (type.endsWith(".wither") || type.endsWith(".ender_dragon")) {
			unlock(player, Spell.METEOR_STORM);
		}
		if (type.endsWith(".blaze")) {
			progress(player, Spell.SHALL_NOT_PASS, 1);
		}
		if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) {
			progress(player, Spell.ARCANE_BARRAGE, 1);
		}
		if (dead instanceof Mob && !dead.getMainHandItem().isEmpty()) {
			progress(player, Spell.EXPELLIARMUS, 1);
		}
		if (source.is(DamageTypes.PLAYER_ATTACK) && player.getMainHandItem().isEmpty()) {
			progress(player, Spell.FALCON_PUNCH, 1);
		}
	}

	static void onUseEntity(ServerPlayer player, Entity target, ItemStack held) {
		String type = target.getType().getDescriptionId();
		if (type.endsWith(".dolphin") && (held.getItem() == Items.COD || held.getItem() == Items.SALMON)) {
			unlock(player, Spell.TIDAL_BLESSING);
		}
		if (type.endsWith(".allay") && !held.isEmpty()) {
			unlock(player, Spell.HEY_LISTEN);
		}
	}

	static void onBreak(ServerPlayer player, BlockPos pos, BlockState state) {
		if (pos.getY() < 0 && (state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE))) {
			unlock(player, Spell.EARTHQUAKE);
		}
		if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
			progress(player, Spell.VERDANT_BLOOM, 1);
		}
	}
}
