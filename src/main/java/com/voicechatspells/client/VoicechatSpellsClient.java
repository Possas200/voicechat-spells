package com.voicechatspells.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.voicechatspells.Config;
import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.client.voice.SpellMatcher;
import com.voicechatspells.client.voice.VoiceManager;
import com.voicechatspells.item.GrimoireItem;
import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.PlayerMagic;
import com.voicechatspells.magic.Spell;
import com.voicechatspells.network.CastSpellPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class VoicechatSpellsClient implements ClientModInitializer {
	private static final int RELEASE_GRACE_TICKS = 6;
	public static KeyMapping pushToTalk;
	private static KeyMapping toggleOpenMic;
	private int releaseGrace;
	private boolean warned;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(VoicechatSpells.id("main"));
		pushToTalk = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.voicechat_spells.push_to_talk", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, category));
		toggleOpenMic = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.voicechat_spells.toggle_open_mic", InputConstants.UNKNOWN.getValue(), category));
		GrimoireItem.openScreen = () -> Minecraft.getInstance().gui.setScreen(new GrimoireScreen());
		VoiceManager.get().start();
		MagicCircles.init();
		VoiceHud.init();
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void tick(Minecraft client) {
		VoiceManager voice = VoiceManager.get();
		if (client.player == null || client.level == null) {
			voice.setMicActive(false);
			voice.setListening(false);
			releaseGrace = 0;
			warned = false;
			return;
		}
		while (toggleOpenMic.consumeClick()) {
			Config.get().openMic = !Config.get().openMic;
			Config.save();
			overlay(client, Component.translatable(Config.get().openMic
					? "message.voicechat_spells.open_mic_on" : "message.voicechat_spells.open_mic_off")
					.withStyle(ChatFormatting.LIGHT_PURPLE));
		}
		PlayerMagic magic = Magic.peek(client.player);
		boolean awakened = magic != null && magic.isAwakened();
		boolean inGame = client.gui.screen() == null;
		boolean pressed = pushToTalk.isDown() && inGame;
		if (pressed) {
			releaseGrace = RELEASE_GRACE_TICKS;
		} else if (releaseGrace > 0) {
			releaseGrace--;
		}
		voice.setMicActive(awakened);
		voice.setListening(awakened && (Config.get().openMic && inGame || pressed || releaseGrace > 0));
		if (pressed && (!awakened || voice.getStatus() != VoiceManager.Status.READY || !voice.isMicWorking())) {
			showStatus(client, voice, magic, awakened);
		}
		VoiceManager.Utterance utterance;
		while ((utterance = voice.pollResult()) != null) {
			Spell spell = SpellMatcher.match(utterance.text(), Config.get().language);
			if (spell != null) {
				VoiceHud.heard(spell);
				boolean shouted = Config.get().shoutingEnabled && utterance.peakDb() >= Config.get().shoutThresholdDb;
				ClientPlayNetworking.send(new CastSpellPayload(spell.ordinal(), shouted));
			} else if (!Config.get().openMic) {
				overlay(client, Component.translatable("hud.voicechat_spells.not_understood").withStyle(ChatFormatting.GRAY));
			}
		}
		// Sem HUD ainda: avisa uma vez se a voz falhar.
		if (!warned && voice.getStatus() == VoiceManager.Status.ERROR) {
			warned = true;
			overlay(client, Component.translatable("message.voicechat_spells.voice_error", voice.getErrorMessage())
					.withStyle(ChatFormatting.RED));
		}
	}

	/** Enquanto a tecla esta premida, mostra o estado do microfone por cima da barra de itens. */
	private static void showStatus(Minecraft client, VoiceManager voice, PlayerMagic magic, boolean awakened) {
		Component message;
		if (!awakened) {
			message = Component.translatable("message.voicechat_spells.need_grimoire").withStyle(ChatFormatting.GRAY);
		} else {
			message = switch (voice.getStatus()) {
				case DOWNLOADING -> Component.translatable("message.voicechat_spells.voice_downloading",
						(int)(voice.getDownloadProgress() * 100));
				case ERROR -> Component.translatable("message.voicechat_spells.voice_error", voice.getErrorMessage());
				case READY -> !voice.getMicError().isEmpty()
						? Component.translatable("message.voicechat_spells.mic_error", voice.getMicError())
						: voice.isMicWorking()
								? Component.translatable("message.voicechat_spells.listening", (int)magic.getMana(), magic.getMaxMana())
								: null;
				default -> Component.translatable("message.voicechat_spells.voice_loading");
			};
		}
		if (message != null) {
			overlay(client, message);
		}
	}

	private static void overlay(Minecraft client, Component message) {
		client.player.sendOverlayMessage(message);
	}
}
