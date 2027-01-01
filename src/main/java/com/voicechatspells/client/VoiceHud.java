package com.voicechatspells.client;

import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.client.voice.VoiceManager;
import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.PlayerMagic;
import com.voicechatspells.magic.Spell;
import com.voicechatspells.registry.ModItems;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** HUD: barra de mana e, enquanto ouve, um circulo magico a rodar com a onda da voz. */
public final class VoiceHud {
	private static final Identifier CIRCLE = VoicechatSpells.id("textures/gui/circle.png");
	private static final Identifier RUNES = VoicechatSpells.id("textures/gui/circle_runes.png");
	private static final float[] WAVE = new float[32];
	private static long lastSample;
	private static Spell heard;
	private static long heardAt;
	private static float open;

	private VoiceHud() {
	}

	static void init() {
		HudElementRegistry.addLast(VoicechatSpells.id("voice_hud"), VoiceHud::render);
	}

	public static void heard(Spell spell) {
		heard = spell;
		heardAt = System.currentTimeMillis();
	}

	private static void render(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		PlayerMagic magic = Magic.peek(client.player);
		if (magic == null || !magic.isAwakened()) {
			return;
		}
		Font font = client.font;
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		long now = System.currentTimeMillis();

		boolean holding = client.player.getMainHandItem().is(ModItems.ARCANE_WAND)
				|| client.player.getOffhandItem().is(ModItems.ARCANE_WAND)
				|| client.player.getMainHandItem().is(ModItems.GRIMOIRE);
		if (holding || magic.getMana() < magic.getMaxMana()) {
			manaBar(graphics, font, magic, 8, height - 22);
		}

		VoiceManager voice = VoiceManager.get();
		boolean listening = voice.isListening();
		boolean flash = heard != null && now - heardAt < 1800;
		open += ((listening || flash ? 1.0F : 0.0F) - open) * 0.2F;
		if (open < 0.05F) {
			return;
		}
		if (now - lastSample > 40) {
			lastSample = now;
			System.arraycopy(WAVE, 1, WAVE, 0, WAVE.length - 1);
			WAVE[WAVE.length - 1] = listening ? Math.clamp((voice.getLevelDb() + 55.0F) / 50.0F, 0.0F, 1.0F) : 0.0F;
		}
		float level = WAVE[WAVE.length - 1];
		int color = flash ? heard.color() : 0xB478FF;
		int cx = width / 2;
		int cy = height - 92;
		int size = (int)((64 + level * 22 + (flash ? 14 : 0)) * open);
		spinning(graphics, CIRCLE, cx, cy, size, now / 900.0F, argb((int)(230 * open), color));
		spinning(graphics, RUNES, cx, cy, size * 3 / 5, -now / 600.0F, argb((int)(200 * open), flash ? 0xFFF0B0 : 0xD8C0FF));

		for (int i = 0; i < WAVE.length; i++) {
			int bar = 1 + (int)(WAVE[i] * 18 * open);
			int alpha = (int)((80 + 175.0F * i / WAVE.length) * open);
			int offset = size / 2 + 4 + (WAVE.length - 1 - i) * 3;
			graphics.fill(cx - offset - 2, cy - bar / 2, cx - offset, cy + bar / 2 + 1, argb(alpha, color));
			graphics.fill(cx + offset, cy - bar / 2, cx + offset + 2, cy + bar / 2 + 1, argb(alpha, color));
		}
		Component line = flash ? heard.displayName() : Component.literal(com.voicechatspells.Config.get().language.equals("ja") ? "..." : voice.getPartialText().replace("[unk]", "...").trim());
		graphics.centeredText(font, line, cx, cy + size / 2 + 3, argb((int)(255 * open), 0xFFFFFF));
	}

	private static void manaBar(GuiGraphicsExtractor graphics, Font font, PlayerMagic magic, int x, int y) {
		int width = 92;
		int filled = magic.getMaxMana() == 0 ? 0 : (int)(width * Math.clamp(magic.getMana() / magic.getMaxMana(), 0.0F, 1.0F));
		graphics.fill(x - 2, y - 2, x + width + 2, y + 9, 0xC0180C2C);
		graphics.fill(x - 1, y - 1, x + width + 1, y + 8, 0xFF8A6A2A);
		graphics.fill(x, y, x + width, y + 7, 0xFF1C1030);
		graphics.fillGradient(x, y, x + filled, y + 7, 0xFF7FD8FF, 0xFF6A30C8);
		graphics.text(font, (int)magic.getMana() + " / " + magic.getMaxMana(), x, y - 12, 0xFFD8C8FF, true);
	}

	private static void spinning(GuiGraphicsExtractor graphics, Identifier texture, int cx, int cy, int size, float angle, int color) {
		if (size < 4) {
			return;
		}
		graphics.pose().pushMatrix();
		graphics.pose().translate(cx, cy);
		graphics.pose().rotate(angle);
		graphics.blit(GuiPipeline.TEXTURED, texture, -size / 2, -size / 2, 0.0F, 0.0F, size, size, size, size, color);
		graphics.pose().popMatrix();
	}

	private static int argb(int alpha, int rgb) {
		return Math.clamp(alpha, 4, 255) << 24 | rgb & 0xFFFFFF;
	}
}
