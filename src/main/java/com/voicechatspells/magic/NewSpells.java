package com.voicechatspells.magic;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Escada ate a superficie, caminhar no gelo e bencaos. */
final class NewSpells {
	private static final int TIME_TICKS = 140;
	private static boolean timeMoving;

	/** Oito casas a volta de um pilar, cada uma ao lado da anterior. */
	private static final int[][] RING = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};

	private NewSpells() {
	}

	private static boolean refuse(ServerPlayer player, String key) {
		SpellCasting.actionBar(player, Component.translatable(key).withStyle(ChatFormatting.GRAY));
		return false;
	}

	static boolean stairway(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos feet = player.blockPosition();
		if (!player.mayBuild()) {
			return refuse(player, "message.voicechat_spells.no_build");
		}
		if (level.canSeeSky(feet)) {
			return refuse(player, "message.voicechat_spells.already_surface");
		}
		BlockPos center = feet.offset(-RING[1][0], 0, -RING[1][1]);
		List<BlockPos> steps = new ArrayList<>();
		BlockPos previous = feet;
		List<Direction> facings = new ArrayList<>();
		for (int i = 1; i <= 384; i++) {
			int[] cell = RING[(1 + i) % RING.length];
			BlockPos step = new BlockPos(center.getX() + cell[0], feet.getY() + i - 1, center.getZ() + cell[1]);
			facings.add(Direction.getApproximateNearest(step.getX() - previous.getX(), 0, step.getZ() - previous.getZ()));
			steps.add(step);
			previous = step;
			if (step.getY() + 1 >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, step.getX(), step.getZ())) {
				break;
			}
		}
		for (int i = 0; i < steps.size(); i++) {
			int index = i;
			ServerScheduler.schedule(1 + i / 3, () -> {
				BlockPos step = steps.get(index);
				for (int up = 1; up <= 3; up++) {
					clear(player, level, step.above(up));
				}
				if (canChange(player, level, step)) {
					level.setBlock(step, Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facings.get(index)),
							Block.UPDATE_CLIENTS);
				}
				BlockPos pillar = new BlockPos(center.getX(), step.getY(), center.getZ());
				if (canChange(player, level, pillar)) {
					level.setBlock(pillar, (index % 6 == 0 ? Blocks.GLOWSTONE : Blocks.COBBLESTONE).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			});
		}
		clear(player, level, feet.above(2));
		SpellFx.cinematic(level, player.position(), Spell.STAIRWAY.color(), 3.0F, 60);
		return true;
	}

	private static boolean canChange(ServerPlayer player, ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock().getExplosionResistance() < 600.0F && !state.hasBlockEntity() && level.mayInteract(player, pos);
	}

	private static void clear(ServerPlayer player, ServerLevel level, BlockPos pos) {
		if (!canChange(player, level, pos)) {
			return;
		}
		// Tapa agua e lava a volta para a escada nao inundar.
		for (Direction side : Direction.values()) {
			BlockPos next = pos.relative(side);
			if (side != Direction.DOWN && !level.getFluidState(next).isEmpty() && canChange(player, level, next)) {
				level.setBlock(next, Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	static boolean setTime(ServerPlayer player, Spell spell, String time) {
		if (player.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) {
			return refuse(player, "message.voicechat_spells.no_sky");
		}
		if (timeMoving) {
			return refuse(player, "message.voicechat_spells.sky_busy");
		}
		ServerLevel level = player.level();
		var server = level.getServer();
		long target = time.equals("day") ? 1000L : 13500L;
		long delta = Math.floorMod(target - level.getDefaultClockTime() % 24000L, 24000L);
		SpellFx.grand(level, player.position(), spell.color(), 10.0F, TIME_TICKS);
		timeMoving = true;
		// O ceu avanca aos poucos (arranca e trava suavemente) ate a hora pedida.
		ServerScheduler.add(new ServerScheduler.Task() {
			private final long start = level.getDefaultClockTime();
			private int ticks;

			@Override
			public boolean tick() {
				double t = (double)++this.ticks / TIME_TICKS;
				long wanted = this.start + Math.round(delta * t * t * (3.0 - 2.0 * t));
				// Conta com o que o relogio ja andou sozinho (ou nao, se o ciclo estiver parado).
				long step = wanted - level.getDefaultClockTime();
				if (step > 0) {
					server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time add " + step);
				}
				if (this.ticks < TIME_TICKS) {
					return false;
				}
				timeMoving = false;
				return true;
			}
		});
		return true;
	}

	/** Um mundo que fecha a meio nao pode deixar o ceu marcado como ocupado. */
	static void reset() {
		timeMoving = false;
	}

	static boolean frostWalk(ServerPlayer player, float power) {
		ServerLevel level = player.level();
		int duration = (int)(1800 * power);
		ServerScheduler.add(new ServerScheduler.Task() {
			private int ticks;

			@Override
			public boolean tick() {
				if (player.isRemoved() || !player.isAlive() || ++this.ticks > duration) {
					return true;
				}
				if (player.level() == level) {
					BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.5, player.getZ());
					for (BlockPos pos : BlockPos.betweenClosed(under.offset(-3, 0, -3), under.offset(3, 0, 3))) {
						BlockState state = level.getBlockState(pos);
						if (pos.distSqr(under) <= 10.0 && state.is(Blocks.WATER) && state.getFluidState().isSource()
								&& level.getBlockState(pos.above()).isAir()) {
							BlockPos ice = pos.immutable();
							level.setBlockAndUpdate(ice, Blocks.FROSTED_ICE.defaultBlockState());
							level.scheduleTick(ice, Blocks.FROSTED_ICE, 60 + player.getRandom().nextInt(60));
						}
					}
				}
				return false;
			}
		});
		SpellFx.blessing(level, player, Spell.FROST_WALK.color());
		return true;
	}

	static boolean strength(ServerPlayer player, float power) {
		player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, (int)(1800 * power), 1));
		SpellFx.blessing(player.level(), player, Spell.STRENGTH.color());
		return true;
	}

	static boolean nightSight(ServerPlayer player, float power) {
		player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, (int)(18000 * power), 0, false, false, true));
		SpellFx.blessing(player.level(), player, Spell.NIGHT_SIGHT.color());
		return true;
	}

	static boolean cleanse(ServerPlayer player) {
		if (player.getActiveEffects().isEmpty()) {
			return refuse(player, "message.voicechat_spells.no_effects");
		}
		player.removeAllEffects();
		SpellFx.blessing(player.level(), player, Spell.CLEANSE.color());
		return true;
	}
}
