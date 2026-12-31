package com.voicechatspells.client;

import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.PlayerMagic;
import com.voicechatspells.magic.Spell;
import java.util.ArrayList;
import java.util.List;
import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.network.GrimoirePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Livro de duas paginas: lista de feiticos a esquerda, detalhes a direita. */
public class GrimoireScreen extends Screen {
	private static final int BOOK_WIDTH = 300;
	private static final int BOOK_HEIGHT = 232;
	private static final int PAGE_WIDTH = 150;
	private static final int ROWS = 15;
	private static final int INK = 0xFF3B2A1A;
	private static final int TITLE = 0xFF4B1C6E;
	private static final int FADED = 0xFF8A7A60;
	private static final int INCANTATION = 0xFF8B1A9A;
	private static final Spell[] SPELLS = Spell.values();
	private static final int PAGES = (SPELLS.length + ROWS - 1) / ROWS;
	private int selected;
	private int page;
	private long turnedAt;
	private int turnDirection = 1;
	private int friendRowsY = -1;
	private static String friend = "";
	private static final Identifier CIRCLE = VoicechatSpells.id("textures/gui/circle.png");

	public GrimoireScreen() {
		super(Component.translatable("screen.voicechat_spells.grimoire"));
	}

	private int left() {
		return (this.width - BOOK_WIDTH) / 2;
	}

	private int top() {
		return (this.height - BOOK_HEIGHT) / 2;
	}

	private boolean known(Spell spell) {
		PlayerMagic magic = Magic.peek(this.minecraft.player);
		return magic != null && magic.isUnlocked(spell);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		int left = left();
		int top = top();
		// Livro em perspectiva, visto um pouco de cima: capa mais larga em baixo, maco de folhas e paginas curvas.
		graphics.fill(left - 8, top + BOOK_HEIGHT + 12, left + BOOK_WIDTH + 20, top + BOOK_HEIGHT + 20, 0x50000000);
		int rows = BOOK_HEIGHT + 20;
		for (int row = 0; row < rows; row += 2) {
			int flare = row * 12 / rows;
			int shade = 0xFF000000 | mix(0x3A1454, 0x6E2C8C, row / (float)rows);
			graphics.fill(left - 6 - flare, top - 8 + row, left + BOOK_WIDTH + 6 + flare, top - 6 + row, shade);
		}
		graphics.fill(left - 18, top + BOOK_HEIGHT + 12, left + BOOK_WIDTH + 18, top + BOOK_HEIGHT + 15, 0xFF2A0C40);
		graphics.fill(left - 17, top + BOOK_HEIGHT + 12, left + BOOK_WIDTH + 17, top + BOOK_HEIGHT + 13, 0xFFD4AA46);
		for (int column = 0; column < BOOK_WIDTH; column += 2) {
			float t = Math.abs(column + 1 - PAGE_WIDTH) / (float)PAGE_WIDTH;
			int lift = (int)Math.round(7.0 * Math.sin(Math.PI * Math.sqrt(t)));
			int x = left + column;
			// folhas empilhadas por baixo de cada pagina
			for (int i = 8; i >= 2; i -= 2) {
				graphics.fill(x, top + BOOK_HEIGHT - lift + i - 2, x + 2, top + BOOK_HEIGHT - lift + i, i % 4 == 0 ? 0xFFC9B585 : 0xFFEADBB2);
			}
			float shadow = Math.max(0.0F, 1.0F - t * 5.0F);
			int paper = 0xFF000000 | mix(mix(0xF4E8C9, 0xFFF8E4, lift / 7.0F), 0x9C855C, shadow);
			graphics.fill(x, top - lift, x + 2, top + BOOK_HEIGHT - lift, paper);
		}

		for (int[] corner : new int[][] {{left - 9, top - 7}, {left + BOOK_WIDTH - 3, top - 7},
				{left - 9, top + BOOK_HEIGHT - 3}, {left + BOOK_WIDTH - 3, top + BOOK_HEIGHT - 3}}) {
			graphics.fill(corner[0], corner[1], corner[0] + 12, corner[1] + 12, 0xFFD4AA46);
			graphics.fill(corner[0] + 3, corner[1] + 3, corner[0] + 9, corner[1] + 9, 0xFF56C8E8);
		}

		graphics.text(this.font, this.title, left + 10, top + 8, TITLE, false);
		for (int row = 0; row < ROWS && page * ROWS + row < SPELLS.length; row++) {
			int index = page * ROWS + row;
			Spell spell = SPELLS[index];
			int y = top + 22 + row * 10;
			if (index == selected) {
				graphics.fill(left + 6, y - 1, left + PAGE_WIDTH - 8, y + 9, 0x406E3CA8);
			}
			Component label = spell.displayName();
			graphics.text(this.font, label, left + 10, y, known(spell) ? INK : FADED, false);
		}
		graphics.text(this.font, "<", left + 14, top + 180, TITLE, false);
		graphics.text(this.font, Component.translatable("screen.voicechat_spells.page", page + 1, PAGES), left + 45, top + 180, FADED, false);
		graphics.text(this.font, ">", left + PAGE_WIDTH - 22, top + 180, TITLE, false);

		Spell spell = SPELLS[selected];
		boolean known = known(spell);
		int x = left + PAGE_WIDTH + 10;
		int width = PAGE_WIDTH - 20;
		int y = top + 8;
		Component name = spell.displayName();
		y = wrapped(graphics, name.copy().withStyle(ChatFormatting.BOLD), x, y, width, TITLE) + 4;
		graphics.pose().pushMatrix();
		graphics.pose().translate(x + width / 2.0F, y + 26);
		graphics.pose().rotate(System.currentTimeMillis() / 2500.0F);
		graphics.blit(GuiPipeline.TEXTURED, CIRCLE, -38, -38, 0.0F, 0.0F, 76, 76, 76, 76,
				(known ? 0x90000000 : 0x40000000) | spell.color() & 0xFFFFFF);
		graphics.pose().popMatrix();
		graphics.blit(GuiPipeline.TEXTURED, VoicechatSpells.id("textures/gui/spells/" + spell.id() + ".png"),
				x + 5, y, 0.0F, 0.0F, 120, 52, 120, 52, known ? 0xFFFFFFFF : 0xFF605848);
		y += 58;
		if (known) {
			y = wrapped(graphics, Component.literal("\"" + spell.incantation() + "\""), x, y, width, INCANTATION) + 6;
			y = wrapped(graphics, spell.description(), x, y, width, INK) + 6;
			y = wrapped(graphics, Component.translatable("screen.voicechat_spells.mana_cost", spell.manaCost()), x, y, width, INK);
			if (spell == Spell.FRIEND_GATE) {
				y = wrapped(graphics, Component.translatable("screen.voicechat_spells.friend"), x, y + 4, width, TITLE);
				friendRowsY = y - top;
				for (Choice choice : friends()) {
					boolean picked = choice.id().equals(friend);
					y = wrapped(graphics, Component.literal(picked ? "> " : "  ").append(choice.name()), x, y, width, picked ? INCANTATION : INK);
				}
			} else {
				wrapped(graphics, Component.translatable("screen.voicechat_spells.speak_tip",
						VoicechatSpellsClient.pushToTalk.getTranslatedKeyMessage()), x, y + 6, width, FADED);
			}
		} else {
			y = wrapped(graphics, Component.translatable("screen.voicechat_spells.how_to_learn"), x, y, width, FADED) + 4;
			wrapped(graphics, spell.unlockHint(), x, y, width, INK);
		}
		if (this.minecraft.player.getAbilities().instabuild) {
			graphics.text(this.font, Component.translatable("screen.voicechat_spells.learn_all"), left + 10, top + BOOK_HEIGHT - 14, INCANTATION, false);
		}
		// Folha a virar.
		float turn = (System.currentTimeMillis() - turnedAt) / 260.0F;
		if (turn < 1.0F) {
			float edge = (float)Math.cos(turn * Math.PI) * turnDirection;
			int tip = left + PAGE_WIDTH + (int)(edge * PAGE_WIDTH);
			int from = Math.min(tip, left + PAGE_WIDTH);
			int to = Math.max(tip, left + PAGE_WIDTH);
			int lift = (int)(Math.sin(turn * Math.PI) * 7);
			graphics.fill(from, top - lift, to, top + BOOK_HEIGHT - lift, 0xFFFBF1D6);
			graphics.fill(tip - 1, top - lift, tip + 1, top + BOOK_HEIGHT - lift, 0xFFB89F72);
		}
		super.extractRenderState(graphics);
	}

	/** O mais proximo e cada um dos outros jogadores ligados (no maximo 5). */
	private List<Choice> friends() {
		List<Choice> choices = new ArrayList<>();
		choices.add(new Choice("", Component.translatable("screen.voicechat_spells.nearest")));
		for (var info : this.minecraft.getConnection().getOnlinePlayers()) {
			if (choices.size() < 6 && !info.getProfile().id().equals(this.minecraft.player.getUUID())) {
				choices.add(new Choice(info.getProfile().id().toString(), Component.literal(info.getProfile().name())));
			}
		}
		return choices;
	}

	private record Choice(String id, Component name) {
	}

	private static int mix(int from, int to, float amount) {
		int result = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			int a = from >> shift & 0xFF;
			int b = to >> shift & 0xFF;
			result |= Math.round(a + (b - a) * amount) << shift;
		}
		return result;
	}

	private int wrapped(GuiGraphicsExtractor graphics, Component text, int x, int y, int width, int color) {
		List<FormattedCharSequence> lines = this.font.split(text, width);
		for (FormattedCharSequence line : lines) {
			graphics.text(this.font, line, x, y, color, false);
			y += 10;
		}
		return y;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double x = event.x() - left();
		double y = event.y() - top();
		if (this.minecraft.player.getAbilities().instabuild && x >= 8 && x < 140 && y >= BOOK_HEIGHT - 16 && y < BOOK_HEIGHT - 4) {
			ClientPlayNetworking.send(new GrimoirePayload("learn_all"));
			return true;
		}
		if (SPELLS[selected] == Spell.FRIEND_GATE && known(Spell.FRIEND_GATE) && x > PAGE_WIDTH && y >= friendRowsY) {
			List<Choice> choices = friends();
			int row = (int)((y - friendRowsY) / 10);
			if (row < choices.size()) {
				friend = choices.get(row).id();
				ClientPlayNetworking.send(new GrimoirePayload(friend));
				return true;
			}
		}
		if (x >= 6 && x < PAGE_WIDTH - 8 && y >= 21 && y < 21 + ROWS * 10) {
			int index = page * ROWS + (int)((y - 21) / 10);
			if (index < SPELLS.length) {
				selected = index;
				return true;
			}
		}
		if (y >= 176 && y < 192 && x >= 8 && x < 30) {
			turn(-1);
			return true;
		}
		if (y >= 176 && y < 192 && x >= PAGE_WIDTH - 28 && x < PAGE_WIDTH - 6) {
			turn(1);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		if (vertical != 0) {
			turn(vertical > 0 ? -1 : 1);
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == 265 || key == 264) {
			selected = (selected + (key == 265 ? SPELLS.length - 1 : 1)) % SPELLS.length;
			page = selected / ROWS;
			return true;
		}
		return super.keyPressed(event);
	}

	private void turn(int direction) {
		int target = Math.clamp(page + direction, 0, PAGES - 1);
		if (target != page) {
			page = target;
			selected = page * ROWS;
			turnedAt = System.currentTimeMillis();
			turnDirection = direction > 0 ? 1 : -1;
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
