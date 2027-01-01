package com.voicechatspells.magic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;

/**
 * Ergue um castelo de 33 x 33: muralha com ameias, quatro torres, uma cerejeira no patio e uma torre
 * de menagem mobilada. Coordenadas locais: s para a direita, d para a frente, y para cima.
 */
final class Castle {
	private static final int HALF = 16;
	private static final int DEPTH = 32;
	private static final int TOP = 20;
	private static final Set<String> NATURAL = Set.of("stone", "deepslate", "dirt", "grass_block", "coarse_dirt", "rooted_dirt", "podzol",
			"mycelium", "mud", "moss_block", "sand", "red_sand", "gravel", "clay", "andesite", "diorite", "granite", "tuff", "calcite",
			"dripstone_block", "sandstone", "red_sandstone", "terracotta", "snow", "snow_block", "ice", "packed_ice", "netherrack", "bedrock",
			"pumpkin", "melon", "cactus", "sugar_cane", "bamboo", "brown_mushroom_block", "red_mushroom_block", "mushroom_stem", "bee_nest");

	private final ServerLevel level;
	private final BlockPos origin;
	private final Direction forward;
	private final Direction right;
	/** Primeiro a estrutura, depois o que precisa de apoio (portas, camas, tochas...). */
	private final List<Placement> solid = new ArrayList<>();
	private final List<Placement> details = new ArrayList<>();

	private record Placement(BlockPos pos, BlockState state) {
	}

	private Castle(ServerLevel level, BlockPos origin, Direction forward) {
		this.level = level;
		this.origin = origin;
		this.forward = forward;
		this.right = forward.getClockWise();
	}

	static boolean build(ServerPlayer player) {
		ServerLevel level = player.level();
		Direction forward = player.getDirection();
		BlockPos origin = player.blockPosition().relative(forward, 6);
		Castle castle = new Castle(level, origin, forward);
		if (!player.mayBuild() || !castle.clearGround(player)) {
			SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.castle_blocked").withStyle(ChatFormatting.GRAY));
			return false;
		}
		castle.design();
		SpellFx.grand(level, Vec3.atCenterOf(castle.at(0, 0, DEPTH / 2)), Spell.ROYAL_CASTLE.color(), 24.0F, 240);
		castle.place();
		return true;
	}

	private BlockPos at(int s, int y, int d) {
		return origin.relative(right, s).relative(forward, d).above(y);
	}

	/** Recusa se houver construcoes (ou baus) no local, para nunca destruir o trabalho de ninguem. */
	private boolean clearGround(ServerPlayer player) {
		for (int s = -HALF - 1; s <= HALF + 1; s++) {
			for (int d = -1; d <= DEPTH + 1; d++) {
				for (int y = -1; y <= TOP; y++) {
					BlockPos pos = at(s, y, d);
					BlockState state = level.getBlockState(pos);
					if (!level.mayInteract(player, pos) || state.hasBlockEntity()) {
						return false;
					}
					String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
					if (!state.isAir() && !state.canBeReplaced() && !NATURAL.contains(name) && !name.endsWith("_ore")
							&& !name.endsWith("_log") && !name.endsWith("_leaves") && !name.endsWith("terracotta")
							&& state.getFluidState().isEmpty() && state.isCollisionShapeFullBlock(level, pos)) {
						return false;
					}
				}
			}
		}
		return true;
	}

	// ---------- blocos

	private static BlockState block(String name, String... properties) {
		BlockState state = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(name)).defaultBlockState();
		for (int i = 0; i + 1 < properties.length; i += 2) {
			Property<?> property = state.getBlock().getStateDefinition().getProperty(properties[i]);
			if (property != null) {
				state = with(state, property, properties[i + 1]);
			}
		}
		return state;
	}

	private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
		return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
	}

	private static String name(Direction direction) {
		return direction.getName();
	}

	private void set(int s, int y, int d, String id, String... properties) {
		solid.add(new Placement(at(s, y, d), block(id, properties)));
	}

	private void detail(int s, int y, int d, String id, String... properties) {
		details.add(new Placement(at(s, y, d), block(id, properties)));
	}

	private void door(int s, int y, int d, Direction facing) {
		detail(s, y, d, "spruce_door", "facing", name(facing), "half", "lower");
		detail(s, y + 1, d, "spruce_door", "facing", name(facing), "half", "upper");
	}

	/** A cabeceira fica na direccao para onde a cama esta virada. */
	private void bed(int s, int y, int d) {
		detail(s, y, d, "red_bed", "facing", name(forward), "part", "foot");
		detail(s, y, d + 1, "red_bed", "facing", name(forward), "part", "head");
	}

	private static String wallStone(int s, int y, int d) {
		int mix = Math.floorMod(s * 31 + y * 17 + d * 13, 11);
		return mix == 0 ? "mossy_stone_bricks" : mix == 1 ? "cracked_stone_bricks" : "stone_bricks";
	}

	// ---------- projecto

	private void design() {
		ground();
		walls();
		for (int s : new int[] {-HALF + 2, HALF - 2}) {
			for (int d : new int[] {2, DEPTH - 2}) {
				tower(s, d);
			}
		}
		cherryTree(0, 11);
		keep();
	}

	private void ground() {
		for (int s = -HALF; s <= HALF; s++) {
			for (int d = 0; d <= DEPTH; d++) {
				set(s, -2, d, "cobblestone");
				boolean path = Math.abs(s) <= 1 && d <= 20;
				set(s, -1, d, path ? "polished_andesite" : "grass_block");
				if (!path && d < 19 && Math.floorMod(s * 7 + d * 5, 9) == 0) {
					detail(s, 0, d, "pink_petals", "flower_amount", "3");
				}
			}
		}
	}

	private void walls() {
		for (int i = -HALF; i <= HALF; i++) {
			wall(i, 0);
			wall(i, DEPTH);
		}
		for (int d = 1; d < DEPTH; d++) {
			wall(-HALF, d);
			wall(HALF, d);
		}
		// Portao com tres portas e um arco.
		for (int s = -1; s <= 1; s++) {
			door(s, 0, 0, forward);
		}
		detail(-2, 3, -1, "lantern");
		detail(2, 3, -1, "lantern");
	}

	private void wall(int s, int d) {
		boolean gate = d == 0 && Math.abs(s) <= 1;
		for (int y = 0; y <= 5; y++) {
			if (!gate || y >= 2) {
				set(s, y, d, wallStone(s, y, d));
			}
		}
		if (Math.floorMod(s + d, 2) == 0) {
			set(s, 6, d, "stone_bricks");
			if (Math.floorMod(s + d, 8) == 0) {
				detail(s, 7, d, "lantern");
			}
		}
	}

	private void tower(int cs, int cd) {
		for (int ds = -3; ds <= 3; ds++) {
			for (int dd = -3; dd <= 3; dd++) {
				double distance = Math.sqrt(ds * ds + dd * dd);
				if (distance > 3.4) {
					continue;
				}
				int s = cs + ds;
				int d = cd + dd;
				boolean shell = distance > 2.3;
				set(s, -1, d, "stone_bricks");
				for (int y = 0; y <= 11; y++) {
					boolean window = shell && (y == 3 || y == 8) && (ds == 0 || dd == 0);
					set(s, y, d, shell ? window ? "glass" : wallStone(s, y, d) : y == 6 || y == 11 ? "spruce_planks" : "air");
				}
			}
		}
		// Telhado em cone.
		for (int step = 0; step <= 4; step++) {
			int radius = 4 - step;
			for (int ds = -radius; ds <= radius; ds++) {
				for (int dd = -radius; dd <= radius; dd++) {
					if (Math.sqrt(ds * ds + dd * dd) <= radius + 0.4) {
						set(cs + ds, 12 + step, cd + dd, "dark_prismarine");
					}
				}
			}
		}
		detail(cs, 17, cd, "end_rod");
		// Porta virada para o patio, escada de mao e luzes.
		int inward = cs > 0 ? -1 : 1;
		door(cs + inward * 3, 0, cd, inward > 0 ? right : right.getOpposite());
		for (int y = 0; y <= 10; y++) {
			detail(cs - inward * 2, y, cd, "ladder", "facing", name(inward > 0 ? right : right.getOpposite()));
		}
		detail(cs, 5, cd, "lantern", "hanging", "true");
		detail(cs, 10, cd, "lantern", "hanging", "true");
		detail(cs, 7, cd + 1, "chest", "facing", name(forward.getOpposite()));
		detail(cs, 0, cd + 1, "barrel", "facing", "up");
	}

	private void cherryTree(int cs, int cd) {
		for (int y = 0; y <= 6; y++) {
			set(cs, y, cd, "cherry_log");
			if (y <= 2) {
				set(cs + 1, y, cd, "cherry_log");
				set(cs, y, cd + 1, "cherry_log");
			}
		}
		int[][] crowns = {{0, 8, 0, 5}, {-4, 7, 1, 3}, {4, 7, -1, 3}, {1, 7, 4, 3}, {-1, 7, -4, 3}};
		for (int[] crown : crowns) {
			for (int ds = -crown[3]; ds <= crown[3]; ds++) {
				for (int dy = -2; dy <= 2; dy++) {
					for (int dd = -crown[3]; dd <= crown[3]; dd++) {
						if (ds * ds + dy * dy * 3 + dd * dd <= crown[3] * crown[3]) {
							set(cs + crown[0] + ds, crown[1] + dy, cd + crown[2] + dd, "cherry_leaves", "persistent", "true");
						}
					}
				}
			}
		}
		// Ramos.
		for (int i = 1; i <= 3; i++) {
			set(cs - i, 5 + i / 2, cd, "cherry_log", "axis", name(right).equals("north") || name(right).equals("south") ? "z" : "x");
			set(cs + i, 5 + i / 2, cd, "cherry_log", "axis", name(right).equals("north") || name(right).equals("south") ? "z" : "x");
		}
		// Bancos e candeeiros a volta.
		for (int side : new int[] {-1, 1}) {
			for (int d = cd - 1; d <= cd + 1; d++) {
				detail(cs + side * 6, 0, d, "cherry_stairs", "facing", name(side > 0 ? right : right.getOpposite()));
			}
			detail(cs + side * 6, 0, cd - 4, "cherry_fence");
			detail(cs + side * 6, 1, cd - 4, "lantern");
			detail(cs + side * 6, 0, cd + 4, "cherry_fence");
			detail(cs + side * 6, 1, cd + 4, "lantern");
		}
	}

	private void keep() {
		int front = 20;
		int back = 29;
		for (int s = -9; s <= 9; s++) {
			for (int d = front; d <= back; d++) {
				boolean wall = Math.abs(s) == 9 || d == front || d == back;
				boolean beam = wall && (Math.abs(s) == 9 || Math.floorMod(s, 3) == 0) && (d == front || d == back || Math.floorMod(d, 3) == 2);
				set(s, -1, d, "spruce_planks");
				for (int y = 0; y <= 9; y++) {
					if (y == 4) {
						set(s, y, d, wall ? "stripped_cherry_log" : "cherry_planks");
					} else if (wall) {
						boolean window = !beam && (y == 2 || y == 7) && Math.floorMod(s + d, 3) != 0;
						set(s, y, d, beam ? "stripped_spruce_log" : window ? "glass" : "calcite");
					} else {
						set(s, y, d, "air");
					}
				}
			}
		}
		// Telhado de duas aguas.
		for (int step = 0; step <= 5; step++) {
			for (int s = -10; s <= 10; s++) {
				set(s, 10 + step, front - 1 + step, "dark_oak_stairs", "facing", name(forward));
				set(s, 10 + step, back + 1 - step, "dark_oak_stairs", "facing", name(forward.getOpposite()));
				if (Math.abs(s) == 9) {
					for (int d = front + step; d <= back - step; d++) {
						set(s, 10 + step, d, "calcite");
					}
				}
				if (step == 5) {
					set(s, 15, front + 4, "dark_oak_planks");
					set(s, 15, front + 5, "dark_oak_planks");
				}
			}
		}
		door(0, 0, front, forward);
		door(-1, 0, front, forward);
		detail(-3, 2, front - 1, "lantern");
		detail(3, 2, front - 1, "lantern");

		// Tapete ate ao fundo e mesa de encantamentos com estantes.
		for (int d = front + 1; d <= back - 3; d++) {
			detail(0, 0, d, "red_carpet");
			detail(-1, 0, d, "red_carpet");
		}
		detail(0, 0, back - 1, "enchanting_table");
		for (int s = -2; s <= 2; s++) {
			set(s, 1, back, "bookshelf");
			set(s, 2, back, "bookshelf");
		}
		// Oficina, do lado esquerdo.
		String[] workshop = {"crafting_table", "furnace", "furnace", "blast_furnace", "smoker", "smithing_table", "stonecutter"};
		for (int i = 0; i < workshop.length; i++) {
			detail(-8, 0, front + 1 + i, workshop[i], "facing", name(right));
		}
		detail(-6, 0, back - 1, "anvil", "facing", name(forward));
		detail(-4, 0, back - 1, "brewing_stand");
		detail(-5, 0, back - 1, "cauldron");
		detail(-7, 0, back - 1, "grindstone", "face", "floor");
		// Sala de jantar e arrumacao, do lado direito.
		for (int d = front + 3; d <= front + 5; d++) {
			detail(5, 0, d, "spruce_fence");
			detail(5, 1, d, "white_carpet");
			detail(4, 0, d, "spruce_stairs", "facing", name(right.getOpposite()));
			detail(6, 0, d, "spruce_stairs", "facing", name(right));
		}
		for (int i = 1; i <= 6; i++) {
			detail(8, 0, front + i, "chest", "facing", name(right.getOpposite()));
			detail(8, 1, front + i, "barrel", "facing", "up");
		}
		// Escada para o quarto, encostada ao fundo.
		for (int i = 0; i <= 4; i++) {
			set(3 + i, i, back - 1, "oak_stairs", "facing", name(right));
			set(3 + i, 4, back - 1, "air");
		}
		set(7, 4, back - 1, "oak_stairs", "facing", name(right));
		// Quarto.
		for (int s : new int[] {-7, -5, -3, 3, 5, 7}) {
			bed(s, 5, front + 1);
			detail(s, 5, front + 4, "chest", "facing", name(forward));
		}
		for (int s = -2; s <= 2; s++) {
			for (int d = front + 3; d <= front + 6; d++) {
				detail(s, 5, d, "pink_carpet");
			}
		}
		for (int s = -8; s <= -3; s++) {
			set(s, 5, back - 1, "bookshelf");
			set(s, 6, back - 1, "bookshelf");
		}
		detail(-1, 5, front + 1, "potted_cherry_sapling");
		detail(1, 5, front + 1, "potted_poppy");
		detail(0, 5, back - 1, "jukebox");
		for (int s : new int[] {-6, 0, 6}) {
			detail(s, 3, front + 4, "lantern", "hanging", "true");
			detail(s, 9, front + 4, "lantern", "hanging", "true");
			set(s, 9, front + 4, "air");
		}
		// Tecto do quarto.
		for (int s = -8; s <= 8; s++) {
			for (int d = front + 1; d < back; d++) {
				set(s, 10, d, "spruce_planks");
			}
		}
	}

	// ---------- construcao em varios ticks

	private void place() {
		List<Placement> all = new ArrayList<>();
		for (int y = -1; y <= TOP; y++) {
			for (int s = -HALF - 1; s <= HALF + 1; s++) {
				for (int d = -1; d <= DEPTH + 1; d++) {
					// Limpa plantas e terreno acima do chao.
					if (y >= 0 && !level.getBlockState(at(s, y, d)).isAir()) {
						all.add(new Placement(at(s, y, d), block("air")));
					}
				}
			}
		}
		all.addAll(solid);
		all.addAll(details);
		int perTick = 500;
		Map<BlockPos, BlockState> finalStates = new LinkedHashMap<>();
		for (Placement placement : all) finalStates.put(placement.pos(), placement.state());
		int lastDelay = 20 + Math.max(0, (all.size() - 1) / perTick) * 2;
		for (int start = 0; start < all.size(); start += perTick) {
			List<Placement> part = all.subList(start, Math.min(all.size(), start + perTick));
			ServerScheduler.schedule(20 + start / perTick * 2, () -> {
				for (Placement placement : part) {
					level.setBlock(placement.pos(), placement.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			});
		}
		// Auto-destruicao apos 15 minutos. So remove blocos que ainda sejam os colocados pelo castelo.
		ServerScheduler.schedule(lastDelay + 15 * 60 * 20, () -> {
			for (Map.Entry<BlockPos, BlockState> entry : finalStates.entrySet()) {
				BlockPos pos = entry.getKey();
				BlockState expected = entry.getValue();
				if (!expected.isAir() && level.isLoaded(pos) && level.getBlockState(pos).equals(expected)) {
					level.setBlock(pos, block("air"), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			}
		});
	}
}
