package com.voicechatspells.test;

import com.voicechatspells.client.GrimoireScreen;
import com.voicechatspells.client.VoiceHud;
import com.voicechatspells.magic.Magic;
import java.util.List;
import net.minecraft.client.CameraType;
import org.slf4j.LoggerFactory;
import com.voicechatspells.client.voice.VoiceManager;
import com.voicechatspells.magic.Spell;
import com.voicechatspells.network.CastSpellPayload;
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
			context.setScreen(() -> null);
			context.runOnClient(client -> VoiceHud.heard(Spell.FIRE_BALL));
			context.waitTicks(8);
			context.takeScreenshot("hud");
			context.waitTicks(60);

			// Todos os feiticos, um a um, com uma criatura a frente como alvo. O tempo de espera so fica activo se o lancamento resultar.
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			List<Spell> shots = List.of(Spell.MAGIC_MISSILE, Spell.ARCANE_SHELTER, Spell.THUNDER_STRIKE, Spell.ARCANE_WARD,
					Spell.METEOR_STORM, Spell.TIME_STOP, Spell.KAMEHAMEHA);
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
}
