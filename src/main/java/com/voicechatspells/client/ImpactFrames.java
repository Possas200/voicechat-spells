package com.voicechatspells.client;

import com.voicechatspells.Config;
import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.network.ImpactPayload;
import java.util.Random;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Impact frames ao estilo anime: um instante branco com riscos negros, o negativo e um rasto de cor. */
public final class ImpactFrames {
	private static final long WHITE = 90;
	private static final long DARK = 190;
	private static final long END = 550;
	private static long start;
	private static int color;

	private ImpactFrames() {
	}

	static void init() {
		ClientPlayNetworking.registerGlobalReceiver(ImpactPayload.TYPE, (payload, context) -> trigger(payload.color()));
		HudElementRegistry.addLast(VoicechatSpells.id("impact_frames"), ImpactFrames::render);
	}

	public static void trigger(int rgb) {
		long now = System.currentTimeMillis();
		// Nunca mais de um clarao por segundo, por conforto e seguranca.
		if (Config.get().impactFrames && now - start > 1000) {
			start = now;
			color = rgb;
		}
	}

	private static void render(GuiGraphicsExtractor graphics) {
		long time = System.currentTimeMillis() - start;
		if (time >= END) {
			return;
		}
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		if (time < WHITE) {
			graphics.fill(0, 0, width, height, 0xF0FFFFFF);
			lines(graphics, width, height, 0xFF000000, 1);
		} else if (time < DARK) {
			graphics.fill(0, 0, width, height, 0xE0000000);
			lines(graphics, width, height, 0xFF000000 | color, 2);
		} else {
			int alpha = (int)(200 * (END - time) / (float)(END - DARK));
			lines(graphics, width, height, alpha << 24 | color, 3);
			graphics.fillGradient(0, 0, width, height / 4, alpha / 2 << 24 | color, color);
			graphics.fillGradient(0, height * 3 / 4, width, height, color, alpha / 2 << 24 | color);
		}
	}

	/** Riscos de velocidade a convergir para o centro, mais grossos por fora. */
	private static void lines(GuiGraphicsExtractor graphics, int width, int height, int argb, long seed) {
		Random random = new Random(start + seed);
		float far = (float)Math.hypot(width, height) / 2.0F;
		for (int i = 0; i < 70; i++) {
			float angle = random.nextFloat() * (float)(Math.PI * 2);
			float inner = far * (0.22F + random.nextFloat() * 0.35F);
			int thickness = 1 + random.nextInt(4);
			graphics.pose().pushMatrix();
			graphics.pose().translate(width / 2.0F, height / 2.0F);
			graphics.pose().rotate(angle);
			float length = far - inner;
			for (int step = 0; step < 3; step++) {
				int from = (int)(inner + length * step / 3.0F);
				int to = (int)(inner + length * (step + 1) / 3.0F);
				int half = Math.max(1, thickness * (step + 1) / 2);
				graphics.fill(from, -half / 2, to, -half / 2 + half, argb);
			}
			graphics.pose().popMatrix();
		}
	}
}
