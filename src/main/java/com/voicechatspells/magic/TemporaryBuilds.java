package com.voicechatspells.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.voicechatspells.VoicechatSpells;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Construcoes magicas que desaparecem. Ficam guardadas no mundo, por isso desaparecem mesmo que o jogo
 * feche entretanto, e o terreno que estava por baixo volta ao que era.
 */
public final class TemporaryBuilds {
	public record Change(BlockPos pos, BlockState placed, BlockState before) {
		static final Codec<Change> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Change::pos),
				BlockState.CODEC.fieldOf("placed").forGetter(Change::placed),
				BlockState.CODEC.fieldOf("before").forGetter(Change::before)).apply(i, Change::new));
	}

	public record Build(long expires, List<Change> changes) {
		static final Codec<Build> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("expires").forGetter(Build::expires),
				Change.CODEC.listOf().fieldOf("changes").forGetter(Build::changes)).apply(i, Build::new));
	}

	private static final AttachmentType<List<Build>> TYPE = AttachmentRegistry.create(
			VoicechatSpells.id("temporary_builds"), builder -> builder.persistent(Build.CODEC.listOf()));

	private TemporaryBuilds() {
	}

	/** Carrega a classe cedo, para o registo existir antes de o mundo abrir. */
	public static void init() {
	}

	static void add(ServerLevel level, List<Change> changes, int lifetime) {
		List<Build> builds = new ArrayList<>(level.getAttachedOrElse(TYPE, List.of()));
		builds.add(new Build(level.getGameTime() + lifetime, List.copyOf(changes)));
		level.setAttached(TYPE, builds);
	}

	/** Faz desaparecer ja tudo o que esta por expirar (usado nos testes). */
	public static void expireAll(ServerLevel level) {
		List<Build> builds = level.getAttachedOrElse(TYPE, List.of()).stream().map(b -> new Build(0L, b.changes())).toList();
		level.setAttached(TYPE, new ArrayList<>(builds));
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 10 != 0) {
			return;
		}
		for (ServerLevel level : server.getAllLevels()) {
			List<Build> builds = level.getAttached(TYPE);
			if (builds == null || builds.isEmpty()) {
				continue;
			}
			List<Build> kept = new ArrayList<>();
			boolean changed = false;
			for (Build build : builds) {
				if (build.expires() > level.getGameTime()) {
					kept.add(build);
					continue;
				}
				changed = true;
				List<Change> waiting = remove(level, build.changes());
				if (!waiting.isEmpty()) {
					kept.add(new Build(build.expires(), waiting));
				}
			}
			if (changed) {
				level.setAttached(TYPE, kept);
			}
		}
	}

	/** Repoe o que ainda la estiver; devolve o que ficou em zonas nao carregadas. */
	private static List<Change> remove(ServerLevel level, List<Change> changes) {
		List<Change> waiting = new ArrayList<>();
		for (int i = changes.size() - 1; i >= 0; i--) {
			Change change = changes.get(i);
			if (!level.isLoaded(change.pos())) {
				waiting.add(0, change);
				continue;
			}
			// Se o jogador trocou o bloco por outro, fica o dele.
			BlockState now = level.getBlockState(change.pos());
			// A relva tapada por um muro passa a terra sozinha: continua a ser nossa.
			if (now.is(change.placed().getBlock()) || now.is(Blocks.DIRT) && change.placed().is(Blocks.GRASS_BLOCK)) {
				level.setBlock(change.pos(), change.before(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
		return waiting;
	}
}
