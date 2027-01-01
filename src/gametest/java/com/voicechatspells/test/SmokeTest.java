package com.voicechatspells.test;

import com.voicechatspells.client.GrimoireScreen;
import com.voicechatspells.magic.SpellSounds;
import com.voicechatspells.magic.TemporaryBuilds;
import com.voicechatspells.client.SkillTreeScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import com.voicechatspells.client.VoiceHud;
import com.voicechatspells.magic.Magic;
import java.util.List;
import net.minecraft.client.CameraType;
import org.slf4j.LoggerFactory;
import com.voicechatspells.client.voice.VoiceManager;
import com.voicechatspells.magic.Spell;
import com.voicechatspells.network.CastSpellPayload;
import com.voicechatspells.network.GrimoirePayload;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Entra num mundo, usa o grimorio, lanca cada feitico portado e espera pela voz. */
public class SmokeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksDownload();
			world.getServer().runCommand("item replace entity @a weapon.mainhand with voicechat_spells:grimoire");
			context.waitTicks(20);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitForScreen(GrimoireScreen.class);
			context.waitTicks(40);
			context.takeScreenshot("grimoire");
			context.setScreen(() -> null);

			world.getServer().runCommand("voicechat_spells unlock @a all");
			world.getServer().runCommand("item replace entity @a weapon.mainhand with voicechat_spells:arcane_wand");
			world.getServer().runCommand("time set noon");
			context.waitTicks(20);
			// Livro com os feiticos aprendidos e a pagina do portal para um amigo.
			world.getServer().runCommand("item replace entity @a weapon.offhand with voicechat_spells:grimoire");
			context.waitTicks(5);
			context.setScreen(GrimoireScreen::new);
			context.waitTicks(20);
			context.takeScreenshot("book_learned");
			for (GrimoireScreen.Tab tab : new GrimoireScreen.Tab[] {GrimoireScreen.Tab.PORTALS,
					GrimoireScreen.Tab.ARCH}) {
				context.runOnClient(client -> ((GrimoireScreen)client.gui.screen()).show(tab));
				if (tab == GrimoireScreen.Tab.PORTALS) {
					context.runOnClient(client -> {
						for (String name : new String[] {"Home", "Mine", "Village"}) {
							ClientPlayNetworking.send(new GrimoirePayload("route_add", name));
						}
						ClientPlayNetworking.send(new GrimoirePayload("route_mark", "0"));
						ClientPlayNetworking.send(new GrimoirePayload("route_mark", "1"));
						ClientPlayNetworking.send(new GrimoirePayload("route_mark", "2"));
						ClientPlayNetworking.send(new GrimoirePayload("route_pick", "0"));
						ClientPlayNetworking.send(new GrimoirePayload("route_pick", "2"));
					});
				}
				context.waitTicks(20);
				context.takeScreenshot("tab_" + tab.name().toLowerCase());
			}
			context.runOnClient(client -> ((GrimoireScreen)client.gui.screen()).show(GrimoireScreen.Tab.SPELLS));
			context.setScreen(() -> null);
			context.setScreen(SkillTreeScreen::new);
			context.waitTicks(20);
			context.takeScreenshot("skill_tree");
			context.setScreen(() -> null);
			context.runOnClient(client -> VoiceHud.heard(Spell.FIRE_BALL));
			context.waitTicks(8);
			context.takeScreenshot("hud");
			context.waitTicks(60);

			// Todos os feiticos, um a um, com uma criatura a frente como alvo. O tempo de espera so fica activo se o lancamento resultar.
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			List<Spell> shots = List.of(Spell.MAGIC_MISSILE, Spell.ARCANE_SHELTER, Spell.THUNDER_STRIKE, Spell.ARCANE_WARD,
					Spell.METEOR_STORM, Spell.TIME_STOP, Spell.KAMEHAMEHA, Spell.GRAND_TELEPORT, Spell.APOCALYPSE, Spell.BLACK_HOLE,
					Spell.EXCALIBUR, Spell.ONE_WAY_GATE);
			for (Spell spell : Spell.values()) {
				world.getServer().runCommand("execute at @a run summon minecraft:zombie ^ ^ ^5 {NoAI:1b,PersistenceRequired:1b}");
				context.waitTicks(3);
				world.getServer().runCommand("voicechat_spells refill @a");
				context.runOnClient(client -> ClientPlayNetworking.send(new CastSpellPayload(spell.ordinal(), false)));
				context.waitTicks(3);
				boolean cast = world.getServer().computeOnServer(server ->
						Magic.get(server.getPlayerList().getPlayers().get(0)).getCooldown(spell) > 0);
				LoggerFactory.getLogger("spelltest").info("SPELLTEST {} {}", spell.id(), cast ? "OK" : "FAILED");
				context.waitTicks(7);
				if (shots.contains(spell)) {
					context.takeScreenshot(spell.id());
				}
				context.waitTicks(spell == Spell.ARCANE_SHELTER ? 60 : 20);
				world.getServer().runCommand("kill @e[type=!minecraft:player]");
			}
			// Segunda ronda para os que precisam de condicoes proprias: ferido, plantacao e um alvo que se mexe.
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("effect give @a minecraft:resistance 60 3");
			for (Spell spell : List.of(Spell.MEND, Spell.LIFE_DRAIN, Spell.TIME_STOP, Spell.VERDANT_BLOOM)) {
				world.getServer().runCommand("execute as @a at @s run tp @s ~ -60 ~ 0 0");
				context.waitTicks(30);
				if (spell == Spell.MEND) {
					world.getServer().runCommand("effect clear @a");
					world.getServer().runCommand("effect give @a minecraft:instant_health 1 5");
					context.waitTicks(10);
					world.getServer().runCommand("damage @p 7 minecraft:magic");
				} else if (spell == Spell.VERDANT_BLOOM) {
					world.getServer().runCommand("execute at @a run setblock ~1 ~-1 ~1 minecraft:farmland[moisture=7]");
					world.getServer().runCommand("execute at @a run setblock ~1 ~ ~1 minecraft:wheat");
				} else {
					world.getServer().runCommand("execute at @a run summon minecraft:husk ~ ~ ~5 {PersistenceRequired:1b}");
				}
				context.waitTicks(3);
				world.getServer().runCommand("voicechat_spells refill @a");
				context.runOnClient(client -> ClientPlayNetworking.send(new CastSpellPayload(spell.ordinal(), false)));
				context.waitTicks(3);
				boolean cast = world.getServer().computeOnServer(server ->
						Magic.get(server.getPlayerList().getPlayers().get(0)).getCooldown(spell) > 0);
				LoggerFactory.getLogger("spelltest").info("SPELLTEST2 {} {}", spell.id(), cast ? "OK" : "FAILED");
				context.waitTicks(20);
				world.getServer().runCommand("kill @e[type=!minecraft:player]");
			}
			// Grimorio na mao e a casa vista de fora.
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("item replace entity @a weapon.offhand with minecraft:air");
			world.getServer().runCommand("item replace entity @a weapon.mainhand with voicechat_spells:grimoire");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("execute as @a at @s run tp @s ~60 -60 ~ 0 0");
			context.waitTicks(100);
			context.takeScreenshot("book_in_hand");
			world.getServer().runCommand("item replace entity @a weapon.offhand with voicechat_spells:arcane_wand");
			world.getServer().runCommand("voicechat_spells refill @a");
			context.waitTicks(5);
			context.runOnClient(client -> ClientPlayNetworking.send(new CastSpellPayload(Spell.ARCANE_SHELTER.ordinal(), false)));
			context.waitTicks(3);
			boolean built = world.getServer().computeOnServer(server ->
					Magic.get(server.getPlayerList().getPlayers().get(0)).getCooldown(Spell.ARCANE_SHELTER) > 0);
			LoggerFactory.getLogger("spelltest").info("SPELLTEST2 house {}", built ? "OK" : "FAILED");
			context.waitTicks(80);
			world.getServer().runCommand("execute as @a at @s run tp @s ~6 ~3 ~-7 35 18");
			context.waitTicks(40);
			context.takeScreenshot("house");
			context.waitTicks(400);

			checks(context, world);

			// Modelo de voz: descarregar e carregar a biblioteca nativa.
			context.waitFor(client -> VoiceManager.get().getStatus() == VoiceManager.Status.READY
					|| VoiceManager.get().getStatus() == VoiceManager.Status.ERROR, 3600);
			context.runOnClient(client -> {
				if (VoiceManager.get().getStatus() == VoiceManager.Status.ERROR) {
					throw new AssertionError("voice: " + VoiceManager.get().getErrorMessage());
				}
			});
		}
	}

	private static void log(String name, boolean ok) {
		LoggerFactory.getLogger("spelltest").info("CHECK {} {}", name, ok ? "OK" : "FAILED");
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().get(0);
	}

	private static void run(TestSingleplayerContext world, String... commands) {
		for (String command : commands) {
			world.getServer().runCommand(command);
		}
	}

	private static void cast(ClientGameTestContext context, TestSingleplayerContext world, Spell spell) {
		run(world, "voicechat_spells refill @a");
		context.waitTicks(2);
		context.runOnClient(client -> ClientPlayNetworking.send(new CastSpellPayload(spell.ordinal(), false)));
	}

	private static void send(ClientGameTestContext context, String action, String argument) {
		context.runOnClient(client -> ClientPlayNetworking.send(new GrimoirePayload(action, argument)));
		context.waitTicks(3);
	}

	private static boolean air(TestSingleplayerContext world, int x, int y, int z) {
		return world.getServer().computeOnServer(server -> server.overworld().getBlockState(new BlockPos(x, y, z)).isAir());
	}

	private static boolean at(TestSingleplayerContext world, double x, double z) {
		return world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			LoggerFactory.getLogger("spelltest").info("AT {}", player.position());
			return Math.abs(player.getX() - x) < 0.3 && Math.abs(player.getZ() - z) < 0.3;
		});
	}

	private static float health(TestSingleplayerContext world, int x, int z) {
		return world.getServer().computeOnServer(server -> server.overworld()
				.getEntitiesOfClass(LivingEntity.class, new AABB(x - 6, -63, z - 6, x + 6, -40, z + 6), e -> !(e instanceof ServerPlayer))
				.stream().map(LivingEntity::getHealth).findFirst().orElse(0.0F));
	}

	private static void newChecks(ClientGameTestContext context, TestSingleplayerContext world) {
		LoggerFactory.getLogger("spelltest").info("SOUNDS missing [{}]", SpellSounds.missing());
		log("sounds", SpellSounds.missing().isEmpty());
		run(world, "kill @e[type=!minecraft:player]", "time set noon", "gamemode creative @a");

		// Vein mine: apanha as diagonais; um deposito enorme fica intacto; obsidiana so com Deep Veins.
		run(world, "tp @p 100.5 -60 600.5 0 0", "setblock 100 -59 603 minecraft:iron_ore", "setblock 101 -58 604 minecraft:deepslate_iron_ore",
				"setblock 102 -57 605 minecraft:iron_ore");
		context.waitTicks(40);
		cast(context, world, Spell.VEIN_MINING);
		context.waitTicks(10);
		log("vein_diagonal", air(world, 100, -59, 603) && air(world, 101, -58, 604) && air(world, 102, -57, 605));
		run(world, "fill 98 -60 603 102 -56 607 minecraft:coal_ore");
		context.waitTicks(10);
		cast(context, world, Spell.VEIN_MINING);
		context.waitTicks(10);
		log("vein_too_big", !air(world, 100, -59, 603));
		run(world, "fill 98 -60 603 102 -56 607 minecraft:air", "fill 100 -59 603 100 -59 606 minecraft:obsidian");
		context.waitTicks(10);
		cast(context, world, Spell.VEIN_MINING);
		context.waitTicks(10);
		log("vein_no_obsidian", !air(world, 100, -59, 603));
		cast(context, world, Spell.ARCHMAGIC_VEIN_MINING);
		context.waitTicks(10);
		log("deep_veins_obsidian", air(world, 100, -59, 603) && air(world, 100, -59, 606));

		// Arvores: a natural cai inteira; a casa de troncos e a arvore fora da area ficam.
		run(world, "tp @p 100.5 -60 700.5 0 0",
				"fill 101 -56 701 105 -55 705 minecraft:oak_leaves", "fill 103 -60 703 103 -55 703 minecraft:oak_log",
				"fill 96 -60 697 96 -58 697 minecraft:oak_log", "setblock 96 -60 698 minecraft:oak_planks", "setblock 96 -59 698 minecraft:oak_planks",
				"setblock 96 -58 698 minecraft:oak_planks",
				"fill 118 -56 699 120 -55 701 minecraft:oak_leaves", "fill 119 -60 700 119 -55 700 minecraft:oak_log");
		context.waitTicks(40);
		cast(context, world, Spell.TREE_FELLING);
		context.waitTicks(20);
		log("tree_whole", air(world, 103, -60, 703) && air(world, 103, -55, 703) && air(world, 102, -56, 702));
		log("tree_spares_house", !air(world, 96, -59, 697));
		log("tree_area_limit", !air(world, 119, -60, 700));

		// Polymorph num monstro, com o animal escolhido.
		run(world, "kill @e[type=!minecraft:player]", "tp @p 100.5 -60 800.5 0 0", "summon minecraft:zombie 100.5 -60 805.5 {NoAI:1b,PersistenceRequired:1b}");
		context.waitTicks(40);
		run(world, "voicechat_spells refill @a");
		context.runOnClient(client -> ClientPlayNetworking.send(new CastSpellPayload(Spell.POLYMORPH.ordinal(), false, "cow")));
		context.waitTicks(10);
		log("polymorph_cow", world.getServer().computeOnServer(server -> server.overworld()
				.getEntitiesOfClass(LivingEntity.class, new AABB(95, -62, 800, 106, -55, 810), e -> !(e instanceof ServerPlayer))
				.stream().anyMatch(e -> e.getType().getDescriptionId().endsWith(".cow"))));

		// Dano num warden (500 de vida).
		int x = 900;
		for (Spell spell : List.of(Spell.JUDGEMENT, Spell.EXCALIBUR)) {
			// Para a excalibur a mira fica bastante ao lado.
			int yaw = spell == Spell.EXCALIBUR ? 35 : 0;
			run(world, "kill @e[type=!minecraft:player]", "tp @p " + x + ".5 -60 900.5 " + yaw + " 0",
					"summon minecraft:warden " + x + ".5 -60 915.5 {NoAI:1b,PersistenceRequired:1b}");
			context.waitTicks(60);
			cast(context, world, spell);
			context.waitTicks(spell == Spell.JUDGEMENT ? 33 : 42);
			context.takeScreenshot("impact_" + spell.id());
			context.waitTicks(100);
			float left = health(world, x, 915);
			LoggerFactory.getLogger("spelltest").info("WARDEN {} {}", spell.id(), left);
			log("warden_" + spell.id(), spell == Spell.JUDGEMENT ? left > 150.0F && left < 250.0F : left > 100.0F && left < 200.0F);
			x += 400;
		}

		// Buracos negros.
		x = 1900;
		for (Spell spell : List.of(Spell.BLACK_HOLE, Spell.SINGULARITY)) {
			run(world, "kill @e[type=!minecraft:player]", "time set midnight", "tp @p " + x + ".5 -60 900.5 0 -8");
			context.waitTicks(100);
			cast(context, world, spell);
			context.waitTicks(60);
			context.takeScreenshot(spell.id() + "_vfx");
			context.waitTicks(220);
			x += 400;
		}

		// A casa tem cama e desaparece.
		run(world, "time set noon", "tp @p 100.5 -60 1100.5 0 0");
		context.waitTicks(60);
		cast(context, world, Spell.ARCANE_SHELTER);
		context.waitTicks(80);
		boolean bed = world.getServer().computeOnServer(server -> BlockPos.betweenClosedStream(97, -60, 1102, 104, -57, 1110)
				.anyMatch(pos -> server.overworld().getBlockState(pos).toString().contains("red_bed")));
		log("house_has_bed", bed);
		world.getServer().runOnServer(server -> TemporaryBuilds.expireAll(server.overworld()));
		context.waitTicks(30);
		log("house_vanishes", world.getServer().computeOnServer(server -> BlockPos.betweenClosedStream(97, -60, 1102, 104, -56, 1110)
				.allMatch(pos -> server.overworld().getBlockState(pos).isAir())));

		// Livro e skill tree com os feiticos novos.
		context.setScreen(GrimoireScreen::new);
		context.waitTicks(30);
		context.takeScreenshot("book_final");
		context.setScreen(() -> null);
		context.setScreen(SkillTreeScreen::new);
		context.waitTicks(20);
		context.takeScreenshot("skill_tree_final");
		context.setScreen(() -> null);
	}

	/** Confirma o efeito, nao so que o lancamento foi aceite. */
	private static void checks(ClientGameTestContext context, TestSingleplayerContext world) {
		run(world, "gamemode creative @a", "kill @e[type=!minecraft:player]", "weather clear",
				"item replace entity @a weapon.mainhand with voicechat_spells:arcane_wand");

		// Mira 3 blocos ao lado do alvo: o missil tem de acertar na mesma.
		run(world, "tp @p 100.5 -60 100.5 0 0");
		context.waitTicks(40);
		run(world, "summon minecraft:husk 103.5 -60 110.5 {NoAI:1b,PersistenceRequired:1b}");
		context.waitTicks(20);
		cast(context, world, Spell.MAGIC_MISSILE);
		context.waitTicks(40);
		log("homing", world.getServer().computeOnServer(server -> server.overworld()
				.getEntitiesOfClass(LivingEntity.class, new AABB(100, -61, 106, 108, -55, 114), e -> !(e instanceof ServerPlayer))
				.stream().anyMatch(e -> e.getHealth() < e.getMaxHealth())));
		run(world, "kill @e[type=!minecraft:player]");

		// Passo sombrio atraves de uma parede de um bloco.
		run(world, "fill 98 -60 103 102 -57 103 minecraft:stone", "tp @p 100.5 -60 101.5 0 0");
		context.waitTicks(10);
		cast(context, world, Spell.SHADOW_STEP);
		context.waitTicks(10);
		log("shadow_step_wall", world.getServer().computeOnServer(server -> player(server).getZ() > 104.0));

		// Kamehameha parte pedra mas nao obsidiana.
		run(world, "fill 98 -60 110 102 -57 110 minecraft:stone", "setblock 100 -59 114 minecraft:obsidian", "tp @p 100.5 -60 105.5 0 0");
		context.waitTicks(10);
		cast(context, world, Spell.KAMEHAMEHA);
		context.waitTicks(80);
		log("kamehameha_breaks", world.getServer().computeOnServer(server -> server.overworld().getBlockState(new BlockPos(100, -59, 110)).isAir()
				&& server.overworld().getBlockState(new BlockPos(100, -59, 114)).is(Blocks.OBSIDIAN)));

		// Let it grow: um lancamento deve amadurecer o trigo (cinco farinhas de osso).
		run(world, "tp @p 150.5 -60 150.5 0 0", "setblock 151 -61 151 minecraft:farmland[moisture=7]", "setblock 151 -60 151 minecraft:wheat");
		context.waitTicks(30);
		cast(context, world, Spell.VERDANT_BLOOM);
		context.waitTicks(10);
		log("verdant_full_grown", world.getServer().computeOnServer(server ->
				server.overworld().getBlockState(new BlockPos(151, -60, 151)).toString().contains("age=7")));

		// Portais gemeos entre dois pontos marcados.
		run(world, "tp @p 200.5 -60 200.5 0 0");
		context.waitTicks(40);
		send(context, "route_add", "T1");
		int route = world.getServer().computeOnServer(server -> Magic.get(player(server)).routes().size()) - 1;
		send(context, "route_mark", Integer.toString(route * 2));
		run(world, "tp @p 230.5 -60 200.5 0 0");
		context.waitTicks(40);
		send(context, "route_mark", Integer.toString(route * 2 + 1));
		// Marcar outra vez no mesmo sitio nao pode mudar as coordenadas.
		send(context, "route_mark", Integer.toString(route * 2));
		log("route_points_fixed", world.getServer().computeOnServer(server ->
				Magic.get(player(server)).routes().get(route).a().x() < 210.0));
		// Limpa a escolha feita na captura do livro e escolhe as duas pontas.
		for (int code : world.getServer().computeOnServer(server -> new int[] {Magic.get(player(server)).pointFrom(),
				Magic.get(player(server)).pointTo()})) {
			if (code >= 0) {
				send(context, "route_pick", Integer.toString(code));
			}
		}
		send(context, "route_pick", Integer.toString(route * 2));
		send(context, "route_pick", Integer.toString(route * 2 + 1));
		run(world, "tp @p 215.5 -60 215.5 0 0");
		context.waitTicks(20);
		cast(context, world, Spell.TWIN_GATES);
		context.waitTicks(20);
		run(world, "tp @p 200.5 -60 200.5 0 0");
		context.waitTicks(100);
		// Chega 2 blocos a frente do portal B e fica la: nada de saltar de um para o outro.
		log("twin_gates", at(world, 230.5, 202.5));
		context.takeScreenshot("portal");
		// Voltar a entrar no portal B leva ate 2 blocos a frente do A.
		run(world, "tp @p 230.5 -60 200.5 0 0");
		context.waitTicks(100);
		log("gate_return", at(world, 200.5, 202.5));
		// Saida tapada: fica no sitio livre mais perto, sem ficar dentro de blocos.
		run(world, "fill 229 -60 202 231 -58 202 minecraft:stone", "tp @p 200.5 -60 200.5 0 0");
		context.waitTicks(100);
		log("gate_blocked_exit", world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			double distance = player.position().distanceTo(new net.minecraft.world.phys.Vec3(230.5, -60, 200.5));
			LoggerFactory.getLogger("spelltest").info("BLOCKED exit {}", player.position());
			return distance > 0.9 && distance <= 2.1 && server.overworld().noCollision(player) && player.getZ() < 202.0;
		}));
		run(world, "fill 229 -60 202 231 -58 202 minecraft:air");

		// Escada ate a superficie, debaixo de um tecto.
		run(world, "tp @p 300.5 -60 300.5 0 0", "fill 297 -52 297 303 -52 303 minecraft:stone");
		context.waitTicks(40);
		cast(context, world, Spell.STAIRWAY);
		context.waitTicks(60);
		log("stairway", world.getServer().computeOnServer(server -> BlockPos.betweenClosedStream(298, -60, 298, 302, -52, 302)
				.filter(pos -> server.overworld().getBlockState(pos).is(Blocks.COBBLESTONE_STAIRS)).count() >= 6));

		// Skill tree: pagar niveis para aprender e melhorar.
		run(world, "gamemode survival @a", "voicechat_spells lock @a fire_ball", "experience set @p 50 levels");
		context.waitTicks(10);
		send(context, "unlock", "fire_ball");
		send(context, "up_mana", "10");
		send(context, "up_cooldown", "10");
		log("skill_tree", world.getServer().computeOnServer(server -> {
			var magic = Magic.get(player(server));
			return magic.isUnlocked(Spell.FIRE_BALL) && magic.manaUpgrades() == 10 && magic.cooldownUpgrades() == 10
					&& player(server).experienceLevel == 28;
		}));
		run(world, "gamemode creative @a", "time set midnight");

		// Dia e noite.
		cast(context, world, Spell.DAYBREAK);
		context.waitTicks(60);
		long middle = world.getServer().computeOnServer(server -> server.overworld().getDefaultClockTime() % 24000L);
		context.waitTicks(140);
		long end = world.getServer().computeOnServer(server -> server.overworld().getDefaultClockTime() % 24000L);
		LoggerFactory.getLogger("spelltest").info("TIME middle {} end {}", middle, end);
		log("daybreak_gradual", middle > 18100L && middle < 23900L && end >= 900L && end < 1300L);

		// Castelo em terreno livre, visto de cima e por dentro.
		run(world, "tp @p 500.5 -60 500.5 0 0");
		context.waitTicks(100);
		cast(context, world, Spell.ROYAL_CASTLE);
		context.waitTicks(300);
		log("castle", world.getServer().computeOnServer(server -> {
			var blocks = BlockPos.betweenClosedStream(483, -60, 505, 517, -45, 540)
					.map(pos -> server.overworld().getBlockState(pos).toString()).toList();
			for (String name : new String[] {"red_bed", "crafting_table", "furnace", "chest", "cherry_log", "cherry_leaves", "spruce_door"}) {
				long count = blocks.stream().filter(state -> state.contains(name)).count();
				LoggerFactory.getLogger("spelltest").info("CASTLE {} {}", name, count);
				if (count == 0) {
					return false;
				}
			}
			return true;
		}));
		run(world, "tp @p 522.5 -38 492.5 38 25", "effect clear @a");
		context.runOnClient(client -> client.player.getAbilities().flying = true);
		context.waitTicks(200);
		context.takeScreenshot("castle_outside");
		run(world, "tp @p 500.5 -57 509.5 0 10");
		context.waitTicks(100);
		context.takeScreenshot("castle_courtyard");
		run(world, "tp @p 500.5 -59 527.5 0 15");
		context.waitTicks(100);
		context.takeScreenshot("castle_hall");

		// O castelo desaparece e o terreno volta.
		run(world, "tp @p 460.5 -50 500.5 0 0");
		world.getServer().runOnServer(server -> TemporaryBuilds.expireAll(server.overworld()));
		context.waitTicks(60);
		log("castle_vanishes", world.getServer().computeOnServer(server -> {
			boolean clean = BlockPos.betweenClosedStream(483, -60, 505, 517, -45, 540)
					.allMatch(pos -> server.overworld().getBlockState(pos).isAir());
			boolean ground = BlockPos.betweenClosedStream(483, -61, 505, 517, -61, 540)
					.allMatch(pos -> server.overworld().getBlockState(pos).is(Blocks.GRASS_BLOCK));
			return clean && ground;
		}));
		newChecks(context, world);
	}
}
