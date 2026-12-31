package com.voicechatspells.test;

import com.voicechatspells.client.GrimoireScreen;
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
			context.waitTicks(20);
			// Todos os feiticos, um a um, com uma criatura a frente como alvo.
			world.getServer().runCommand("gamemode creative @a");
			for (Spell spell : Spell.values()) {
				world.getServer().runCommand("execute at @a run summon minecraft:zombie ^ ^ ^5 {NoAI:1b,PersistenceRequired:1b}");
				context.waitTicks(2);
				world.getServer().runCommand("voicechat_spells refill @a");
				context.runOnClient(client -> ClientPlayNetworking.send(new CastSpellPayload(spell.ordinal(), spell.ordinal() % 2 == 0)));
				context.waitTicks(25);
				if (spell == Spell.MAGIC_MISSILE || spell == Spell.TIME_STOP || spell == Spell.ARCANE_SHELTER) {
					context.takeScreenshot(spell.id());
				}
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
