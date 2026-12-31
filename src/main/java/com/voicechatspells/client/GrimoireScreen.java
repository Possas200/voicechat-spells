package com.voicechatspells.client;

import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.PlayerMagic;
import com.voicechatspells.magic.Spell;
import java.util.List;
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
	private static final int BOOK_HEIGHT = 220;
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
		this.extractBackground(graphics);
		int left = left();
		int top = top();
		graphics.fill(left - 6, top - 6, left + BOOK_WIDTH + 6, top + BOOK_HEIGHT + 6, 0xFF5A2D14);
		graphics.fill(left, top, left + BOOK_WIDTH, top + BOOK_HEIGHT, 0xFFF1E4C3);
		graphics.fill(left + PAGE_WIDTH - 1, top, left + PAGE_WIDTH + 1, top + BOOK_HEIGHT, 0xFFB89F72);

		graphics.text(this.font, this.title, left + 10, top + 8, TITLE, false);
		for (int row = 0; row < ROWS && page * ROWS + row < SPELLS.length; row++) {
			int index = page * ROWS + row;
			Spell spell = SPELLS[index];
			int y = top + 22 + row * 10;
			if (index == selected) {
				graphics.fill(left + 6, y - 1, left + PAGE_WIDTH - 8, y + 9, 0x406E3CA8);
			}
			Component label = known(spell) ? spell.displayName() : Component.literal("?????????");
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
		Component name = known ? spell.displayName() : Component.translatable("screen.voicechat_spells.unknown");
		y = wrapped(graphics, name.copy().withStyle(ChatFormatting.BOLD), x, y, width, TITLE) + 6;
		if (known) {
			y = wrapped(graphics, Component.literal("\"" + spell.incantation() + "\""), x, y, width, INCANTATION) + 6;
			y = wrapped(graphics, spell.description(), x, y, width, INK) + 6;
			y = wrapped(graphics, Component.translatable("screen.voicechat_spells.mana_cost", spell.manaCost()), x, y, width, INK);
			wrapped(graphics, Component.translatable("screen.voicechat_spells.speak_tip",
					VoicechatSpellsClient.pushToTalk.getTranslatedKeyMessage()), x, y + 6, width, FADED);
		} else {
			y = wrapped(graphics, Component.translatable("screen.voicechat_spells.how_to_learn"), x, y, width, FADED) + 4;
			wrapped(graphics, spell.unlockHint(), x, y, width, INK);
		}
		super.extractRenderState(graphics);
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
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
