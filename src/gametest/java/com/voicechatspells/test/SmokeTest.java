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
			context.waitTicks(900);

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
