package com.voicechatspells.magic;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Feiticos novos: construir uma casa e viajar ate outro jogador. */
final class UtilitySpells {
	private static final int SHELTER_LIFETIME = 90 * 20;

	private UtilitySpells() {
	}

	static boolean shelter(ServerPlayer player) {
		ServerLevel level = player.level();
		Direction forward = player.getDirection();
		Direction right = forward.getClockWise();
		BlockPos door = player.blockPosition().relative(forward, 3);
		// Nada e substituido: todo o volume acima do chao tem de estar livre.
		for (int depth = 0; depth < 5; depth++) {
			for (int side = -2; side <= 2; side++) {
				for (int y = 0; y <= 4; y++) {
					BlockPos pos = at(door, forward, right, side, y, depth);
					if (!level.getBlockState(pos).canBeReplaced() || !level.mayInteract(player, pos) || !player.mayBuild()) {
						SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_build").withStyle(ChatFormatting.GRAY));
						return false;
					}
				}
			}
		}
		// Lembra o que estava em cada sitio: a casa desaparece ao fim de um minuto e meio.
		List<BlockPos> volume = new ArrayList<>();
		List<BlockState> before = new ArrayList<>();
		for (int y = -1; y <= 4; y++) {
			for (int depth = 0; depth < 5; depth++) {
				for (int side = -2; side <= 2; side++) {
					BlockPos pos = at(door, forward, right, side, y, depth).immutable();
					volume.add(pos);
					before.add(level.getBlockState(pos));
				}
			}
		}
		SpellFx.send(level, SpellFx.Kind.SHELTER, net.minecraft.world.phys.Vec3.atCenterOf(at(door, forward, right, 0, 0, 2)).add(0, -0.5, 0));
		for (int y = -1; y <= 4; y++) {
			int layer = y;
			ServerScheduler.schedule((y + 2) * 6, () -> buildLayer(level, door, forward, right, layer));
		}
		ServerScheduler.schedule(38, () -> {
			bed(level, at(door, forward, right, -1, 0, 2), forward);
			List<TemporaryBuilds.Change> changes = new ArrayList<>();
			for (int i = 0; i < volume.size(); i++) {
				BlockState now = level.getBlockState(volume.get(i));
				if (now != before.get(i)) {
					changes.add(new TemporaryBuilds.Change(volume.get(i), now, before.get(i)));
				}
			}
			TemporaryBuilds.add(level, changes, SHELTER_LIFETIME - 38);
		});
		return true;
	}

	private static void bed(ServerLevel level, BlockPos foot, Direction forward) {
		BlockState bed = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("red_bed")).defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, forward);
		BlockPos head = foot.relative(forward);
		if (level.getBlockState(foot).canBeReplaced() && level.getBlockState(head).canBeReplaced()) {
			level.setBlock(foot, bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			level.setBlock(head, bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	private static BlockPos at(BlockPos door, Direction forward, Direction right, int side, int y, int depth) {
		return door.relative(forward, depth).relative(right, side).above(y);
	}

	private static void buildLayer(ServerLevel level, BlockPos door, Direction forward, Direction right, int y) {
		for (int depth = 0; depth < 5; depth++) {
			for (int side = -2; side <= 2; side++) {
				boolean wall = depth == 0 || depth == 4 || Math.abs(side) == 2;
				boolean corner = (depth == 0 || depth == 4) && Math.abs(side) == 2;
				Block block = null;
				if (y == -1) {
					block = Blocks.COBBLESTONE;
				} else if (y == 3) {
					block = wall ? Blocks.OAK_LOG : Blocks.OAK_PLANKS;
				} else if (y < 3 && wall && !(depth == 0 && side == 0 && y < 2)) {
					boolean window = y == 1 && !corner && (depth == 2 || depth == 4 && side == 0);
					block = corner ? Blocks.OAK_LOG : window ? Blocks.GLASS : Blocks.OAK_PLANKS;
				} else if (y == 2 && depth == 2 && side == 0) {
					block = Blocks.SEA_LANTERN;
				} else if (y == 0 && depth == 3 && side == 1) {
					block = Blocks.CRAFTING_TABLE;
				}
				if (block != null) {
					place(level, at(door, forward, right, side, y, depth), block.defaultBlockState());
				}
			}
		}
		if (y == 0) {
			BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, forward);
			if (level.getBlockState(door).canBeReplaced() && level.getBlockState(door.above()).canBeReplaced()) {
				level.setBlock(door, lower, Block.UPDATE_CLIENTS);
				level.setBlock(door.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
			}
		}
	}

	private static void place(ServerLevel level, BlockPos pos, BlockState state) {
		if (level.getBlockState(pos).canBeReplaced()) {
			level.setBlockAndUpdate(pos, state);
		}
	}

	static boolean friendGate(ServerPlayer player, float power) {
		ServerPlayer friend = chooseFriend(player);
		if (friend == null) {
			SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_friend").withStyle(ChatFormatting.GRAY));
			return false;
		}
		int delay = power > 1.0F ? 20 : 40;
		UUID target = friend.getUUID();
		SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.gate_to", friend.getDisplayName())
				.withStyle(ChatFormatting.AQUA));
		SpellFx.send(player.level(), SpellFx.Kind.GATE, player.position(), 1.0F, 0, player);
		SpellFx.send(friend.level(), SpellFx.Kind.RECALL_ARRIVE, friend.position());
		ServerScheduler.schedule(delay, () -> {
			ServerPlayer now = player.level().getServer().getPlayerList().getPlayer(target);
			if (player.isRemoved() || !player.isAlive()) {
				return;
			}
			if (now == null || !now.isAlive()) {
				SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.gate_lost").withStyle(ChatFormatting.RED));
				return;
			}
			SpellFx.send(player.level(), SpellFx.Kind.RECALL_DEPART, player.position());
			player.stopRiding();
			player.teleportTo(now.level(), now.getX(), now.getY(), now.getZ(), Set.of(), now.getYRot(), 0.0F, true);
			player.resetFallDistance();
			SpellFx.send(now.level(), SpellFx.Kind.RECALL_ARRIVE, now.position());
		});
		return true;
	}

	/** O jogador escolhido no grimorio, ou o mais proximo. */
	private static ServerPlayer chooseFriend(ServerPlayer player) {
		String chosen = SpellData.of(player).getStringOr("voicechat_spells_friend", "");
		ServerPlayer best = null;
		double bestDistance = Double.MAX_VALUE;
		for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
			if (other == player || other.isSpectator()) {
				continue;
			}
			if (other.getUUID().toString().equals(chosen)) {
				return other;
			}
			double distance = other.level() == player.level() ? other.distanceToSqr(player) : Double.MAX_VALUE / 2;
			if (distance < bestDistance) {
				best = other;
				bestDistance = distance;
			}
		}
		return best;
	}
}
