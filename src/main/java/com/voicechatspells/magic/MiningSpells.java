package com.voicechatspells.magic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Mineracao de veios e derrube de arvores. */
final class MiningSpells {
	private static final int VEIN_LIMIT = 64;
	private static final int DEEP_VEIN_LIMIT = 512;
	private static final int PER_TICK = 600;

	private MiningSpells() {
	}

	private static boolean refuse(ServerPlayer player, String key) {
		SpellCasting.actionBar(player, Component.translatable(key).withStyle(ChatFormatting.GRAY));
		return false;
	}

	private static String path(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	private static boolean mineable(BlockState state, boolean deep) {
		String name = path(state);
		return name.endsWith("_ore") || deep && (name.equals("ancient_debris") || name.equals("obsidian"));
	}

	/** A versao de pedra e a de ardosia do mesmo minerio pertencem ao mesmo veio. */
	private static String family(BlockState state) {
		return path(state).replace("deepslate_", "");
	}

	static boolean veinMine(ServerPlayer player, boolean deep) {
		if (!player.mayBuild()) {
			return refuse(player, "message.voicechat_spells.no_build");
		}
		ServerLevel level = player.level();
		var eye = player.getEyePosition();
		HitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(24.0)), ClipContext.Block.OUTLINE,
				ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.BLOCK || !(hit instanceof BlockHitResult block)) {
			return refuse(player, "message.voicechat_spells.no_ore_target");
		}
		BlockPos origin = block.getBlockPos().immutable();
		BlockState first = level.getBlockState(origin);
		if (!mineable(first, deep)) {
			return refuse(player, "message.voicechat_spells.no_ore_target");
		}
		String family = family(first);
		int limit = deep ? DEEP_VEIN_LIMIT : VEIN_LIMIT;
		// Diagonais incluidas (26 vizinhos). Um deposito maior que o limite nao e um veio: nao se mexe.
		List<BlockPos> vein = flood(level, List.of(origin), pos -> {
			BlockState state = level.getBlockState(pos);
			return mineable(state, deep) && family(state).equals(family);
		}, limit);
		if (vein.size() > limit) {
			return refuse(player, "message.voicechat_spells.vein_too_large");
		}
		int broken = breakAll(player, level, vein);
		if (broken == 0) {
			return refuse(player, "message.voicechat_spells.no_ore_target");
		}
		SpellFx.impact(level, net.minecraft.world.phys.Vec3.atCenterOf(origin), (deep ? Spell.ARCHMAGIC_VEIN_MINING : Spell.VEIN_MINING).color());
		SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.vein_mined", broken).withStyle(ChatFormatting.GOLD));
		return true;
	}

	/** Derruba todas as arvores dentro de um quadrado de 10 x 10 (ou 25 x 25) centrado no jogador. */
	static boolean fellTrees(ServerPlayer player, boolean deep) {
		if (!player.mayBuild()) {
			return refuse(player, "message.voicechat_spells.no_build");
		}
		ServerLevel level = player.level();
		int width = deep ? 25 : 10;
		BlockPos at = player.blockPosition();
		int minX = at.getX() - width / 2;
		int minZ = at.getZ() - width / 2;
		int maxX = minX + width - 1;
		int maxZ = minZ + width - 1;
		int minY = at.getY() - 6;
		int maxY = at.getY() + 48;
		Predicate<BlockPos> inside = pos -> pos.getX() >= minX && pos.getX() <= maxX && pos.getZ() >= minZ && pos.getZ() <= maxZ
				&& pos.getY() >= minY && pos.getY() <= maxY && level.hasChunkAt(pos);
		Predicate<BlockPos> tree = pos -> inside.test(pos) && (isTrunk(level, pos) || isFoliage(level.getBlockState(pos)));

		Set<BlockPos> seen = new HashSet<>();
		List<BlockPos> felled = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
			if (seen.contains(pos) || !level.hasChunkAt(pos) || !isTrunk(level, pos)) {
				continue;
			}
			List<BlockPos> part = flood(level, List.of(pos.immutable()), tree, 40000);
			seen.addAll(part);
			// So e uma arvore se tiver folhas naturais (as colocadas por jogadores nao contam).
			if (part.stream().anyMatch(p -> isFoliage(level.getBlockState(p)))) {
				felled.addAll(part);
			}
		}
		if (felled.isEmpty()) {
			return refuse(player, "message.voicechat_spells.no_log_target");
		}
		int logs = (int)felled.stream().filter(p -> !isFoliage(level.getBlockState(p))).count();
		for (int start = 0; start < felled.size(); start += PER_TICK) {
			List<BlockPos> batch = felled.subList(start, Math.min(felled.size(), start + PER_TICK));
			if (start == 0) {
				breakAll(player, level, batch);
			} else {
				ServerScheduler.schedule(start / PER_TICK, () -> breakAll(player, level, batch));
			}
		}
		SpellFx.cinematic(level, player.position(), (deep ? Spell.ARCHMAGIC_TREE_FELLING : Spell.TREE_FELLING).color(), width / 2.0F, 40);
		SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.logs_felled", logs).withStyle(ChatFormatting.GREEN));
		return true;
	}

	/** Um tronco de arvore: madeira que nao foi trabalhada nem esta encostada a uma construcao. */
	private static boolean isTrunk(ServerLevel level, BlockPos pos) {
		String name = path(level.getBlockState(pos));
		if (!(name.endsWith("_log") || name.equals("crimson_stem") || name.equals("warped_stem")) || name.startsWith("stripped_")) {
			return false;
		}
		for (Direction side : Direction.values()) {
			String next = path(level.getBlockState(pos.relative(side)));
			if (next.contains("planks") || next.contains("glass") || next.contains("door") || next.contains("stairs")
					|| next.contains("slab") || next.contains("brick") || next.contains("fence") || next.contains("torch")
					|| next.contains("wool") || next.contains("chest") || next.contains("cobble")) {
				return false;
			}
		}
		return true;
	}

	private static boolean isFoliage(BlockState state) {
		String name = path(state);
		if (name.equals("nether_wart_block") || name.equals("warped_wart_block") || name.equals("shroomlight")) {
			return true;
		}
		return name.endsWith("_leaves")
				&& !(state.hasProperty(BlockStateProperties.PERSISTENT) && state.getValue(BlockStateProperties.PERSISTENT));
	}

	/** Blocos ligados (26 vizinhos). Para assim que passa o limite. */
	private static List<BlockPos> flood(ServerLevel level, List<BlockPos> start, Predicate<BlockPos> matches, int limit) {
		ArrayDeque<BlockPos> queue = new ArrayDeque<>(start);
		Set<BlockPos> seen = new HashSet<>(start);
		List<BlockPos> found = new ArrayList<>();
		while (!queue.isEmpty() && found.size() <= limit) {
			BlockPos pos = queue.removeFirst();
			if (!level.hasChunkAt(pos) || !matches.test(pos)) {
				continue;
			}
			found.add(pos);
			for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
				BlockPos copy = next.immutable();
				if (seen.add(copy)) {
					queue.addLast(copy);
				}
			}
		}
		return found;
	}

	private static int breakAll(ServerPlayer player, ServerLevel level, List<BlockPos> blocks) {
		int broken = 0;
		for (BlockPos pos : blocks) {
			BlockState state = level.getBlockState(pos);
			if (!state.isAir() && !state.hasBlockEntity() && level.mayInteract(player, pos) && level.destroyBlock(pos, true, player)) {
				broken++;
			}
		}
		return broken;
	}
}
