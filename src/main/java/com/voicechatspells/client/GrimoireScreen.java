package com.voicechatspells.client;

import com.voicechatspells.Config;
import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.client.voice.SpellMatcher;
import com.voicechatspells.client.voice.VoiceManager;
import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.PlayerMagic;
import com.voicechatspells.magic.SkillTree;
import com.voicechatspells.magic.Spell;
import com.voicechatspells.magic.Waypoint;
import com.voicechatspells.network.GrimoirePayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** O livro: feiticos, arvore de talentos, portais, arquimagia e lingua dos encantamentos. */
public class GrimoireScreen extends Screen {
	public enum Tab {
		SPELLS, TREE, PORTALS, ARCH, LANGUAGE
	}

	private static final int BOOK_WIDTH = 360;
	private static final int BOOK_HEIGHT = 198;
	private static final int PAGE_WIDTH = 180;
	private static final int INK = 0xFF3B2A1A;
	private static final int TITLE = 0xFF4B1C6E;
	private static final int FADED = 0xFF8A7A60;
	private static final int INCANTATION = 0xFF8B1A9A;
	private static final int WARNING = 0xFFB02020;
	private static final Identifier CIRCLE = VoicechatSpells.id("textures/gui/circle.png");

	private static Tab tab = Tab.SPELLS;
	private static Spell selected = Spell.MAGIC_MISSILE;
	private static String friend = "";
	private int scroll;
	private long turnedAt;
	private PlayerMagic magic = new PlayerMagic();
	private EditBox waypointName;
	private final List<Spot> spots = new ArrayList<>();

	private record Spot(int x0, int y0, int x1, int y1, Runnable action) {
	}

	public GrimoireScreen() {
		super(Component.translatable("screen.voicechat_spells.grimoire"));
	}

	private int left() {
		return (this.width - BOOK_WIDTH) / 2;
	}

	private int top() {
		return (this.height - BOOK_HEIGHT) / 2 + 6;
	}

	@Override
	protected void init() {
		waypointName = new EditBox(this.font, left() + 10, top() + 20, 112, 14, Component.translatable("screen.voicechat_spells.waypoint_name"));
		waypointName.setMaxLength(24);
		if (tab == Tab.PORTALS) {
			addRenderableWidget(waypointName);
		}
	}

	public void show(Tab next) {
		if (tab != next) {
			tab = next;
			scroll = 0;
			turnedAt = System.currentTimeMillis();
			if (next == Tab.ARCH && !selected.isArchmagic()) {
				selected = Spell.APOCALYPSE;
			} else if (next == Tab.SPELLS && selected.isArchmagic()) {
				selected = Spell.MAGIC_MISSILE;
			}
		}
		if (waypointName != null) {
			// A caixa do nome so existe na aba dos portais.
			rebuildWidgets();
		}
	}

	private static void send(String action, String argument) {
		ClientPlayNetworking.send(new GrimoirePayload(action, argument));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		PlayerMagic peeked = Magic.peek(this.minecraft.player);
		if (peeked != null) {
			magic = peeked;
		}
		spots.clear();
		int left = left();
		int top = top();
		tabs(graphics, left, top);
		book(graphics, left, top);
		switch (tab) {
			case SPELLS, ARCH -> spellPages(graphics, left, top);
			case TREE -> treePages(graphics, left, top);
			case PORTALS -> portalPages(graphics, left, top);
			case LANGUAGE -> languagePages(graphics, left, top);
		}
		pageTurn(graphics, left, top);
		super.extractRenderState(graphics);
	}

	private void tabs(GuiGraphicsExtractor graphics, int left, int top) {
		for (Tab each : Tab.values()) {
			int x = left + 4 + each.ordinal() * 71;
			boolean open = each == tab;
			int y = top - (open ? 23 : 20);
			int color = each == Tab.ARCH ? (open ? 0xFFC0392B : 0xFF7A1F1F) : (open ? 0xFF23808C : 0xFF0F4650);
			graphics.fill(x, y, x + 68, top - 8, color);
			graphics.fill(x, y, x + 68, y + 1, 0xFFC9D2DC);
			graphics.centeredText(this.font, Component.translatable("screen.voicechat_spells.tab." + each.name().toLowerCase()),
					x + 34, y + 3, open ? 0xFFFFF0C0 : 0xFFB8DCE0);
			spots.add(new Spot(x, y, x + 68, top - 8, () -> show(each)));
		}
	}

	/** Livro em perspectiva: capa mais larga em baixo, folhas empilhadas e paginas curvas. */
	private void book(GuiGraphicsExtractor graphics, int left, int top) {
		int rows = BOOK_HEIGHT + 16;
		graphics.fill(left - 8, top + BOOK_HEIGHT + 10, left + BOOK_WIDTH + 18, top + BOOK_HEIGHT + 17, 0x50000000);
		for (int row = 0; row < rows; row += 2) {
			int flare = row * 10 / rows;
			int shade = 0xFF000000 | mix(0x07262E, 0x17606B, row / (float)rows);
			graphics.fill(left - 6 - flare, top - 8 + row, left + BOOK_WIDTH + 6 + flare, top - 6 + row, shade);
		}
		graphics.fill(left - 14, top + BOOK_HEIGHT + 8, left + BOOK_WIDTH + 14, top + BOOK_HEIGHT + 9, 0xFFC9D2DC);
		for (int column = 0; column < BOOK_WIDTH; column += 2) {
			float t = Math.abs(column + 1 - PAGE_WIDTH) / (float)PAGE_WIDTH;
			int lift = (int)Math.round(6.0 * Math.sin(Math.PI * Math.sqrt(t)));
			int x = left + column;
			for (int i = 7; i >= 1; i -= 2) {
				graphics.fill(x, top + BOOK_HEIGHT - lift + i - 2, x + 2, top + BOOK_HEIGHT - lift + i, i % 4 == 1 ? 0xFFC9B585 : 0xFFEADBB2);
			}
			float shadow = Math.max(0.0F, 1.0F - t * 6.0F);
			int paper = 0xFF000000 | mix(mix(0xF4E8C9, 0xFFF8E4, lift / 6.0F), 0x9C855C, shadow);
			graphics.fill(x, top - lift, x + 2, top + BOOK_HEIGHT - lift, paper);
		}
		for (int[] corner : new int[][] {{left - 9, top - 7}, {left + BOOK_WIDTH - 3, top - 7},
				{left - 9, top + BOOK_HEIGHT - 3}, {left + BOOK_WIDTH - 3, top + BOOK_HEIGHT - 3}}) {
			graphics.fill(corner[0], corner[1], corner[0] + 12, corner[1] + 12, 0xFFC9D2DC);
			graphics.fill(corner[0] + 3, corner[1] + 3, corner[0] + 9, corner[1] + 9, 0xFFC0304A);
		}
	}

	private void pageTurn(GuiGraphicsExtractor graphics, int left, int top) {
		float turn = (System.currentTimeMillis() - turnedAt) / 260.0F;
		if (turn < 1.0F) {
			int tip = left + PAGE_WIDTH + (int)(Math.cos(turn * Math.PI) * PAGE_WIDTH);
			int lift = (int)(Math.sin(turn * Math.PI) * 7);
			graphics.fill(Math.min(tip, left + PAGE_WIDTH), top - lift, Math.max(tip, left + PAGE_WIDTH), top + BOOK_HEIGHT - lift, 0xFFFBF1D6);
			graphics.fill(tip - 1, top - lift, tip + 1, top + BOOK_HEIGHT - lift, 0xFFB89F72);
		}
	}

	private List<Spell> listed() {
		boolean arch = tab == Tab.ARCH;
		return Arrays.stream(Spell.values()).filter(spell -> spell.isArchmagic() == arch).toList();
	}

	private static String seconds(int ticks) {
		int seconds = (ticks + 19) / 20;
		return seconds >= 60 ? seconds / 60 + "m" + String.format("%02d", seconds % 60) : seconds + "s";
	}

	private void spellPages(GuiGraphicsExtractor graphics, int left, int top) {
		List<Spell> spells = listed();
		int rows = 17;
		scroll = Math.clamp(scroll, 0, Math.max(0, spells.size() - rows));
		graphics.text(this.font, Component.translatable(tab == Tab.ARCH ? "screen.voicechat_spells.tab.arch" : "screen.voicechat_spells.grimoire"),
				left + 10, top + 7, TITLE, false);
		graphics.text(this.font, magic.unlockedCount() + "/" + Spell.values().length, left + PAGE_WIDTH - 40, top + 7, FADED, false);
		for (int row = 0; row < rows && scroll + row < spells.size(); row++) {
			Spell spell = spells.get(scroll + row);
			int y = top + 20 + row * 10;
			if (spell == selected) {
				graphics.fill(left + 6, y - 1, left + PAGE_WIDTH - 12, y + 9, 0x406E3CA8);
			}
			graphics.text(this.font, spell.displayName(), left + 10, y, magic.isUnlocked(spell) ? INK : FADED, false);
			int cooldown = magic.getCooldown(spell);
			if (cooldown > 0) {
				String text = seconds(cooldown);
				graphics.text(this.font, text, left + PAGE_WIDTH - 14 - this.font.width(text), y, WARNING, false);
			}
			spots.add(new Spot(left + 6, y - 1, left + PAGE_WIDTH - 12, y + 9, () -> selected = spell));
		}
		scrollbar(graphics, left + PAGE_WIDTH - 9, top + 20, rows * 10, spells.size(), rows);

		Spell spell = selected;
		boolean known = magic.isUnlocked(spell);
		int x = left + PAGE_WIDTH + 10;
		int width = PAGE_WIDTH - 20;
		int y = wrapped(graphics, spell.displayName().copy().withStyle(ChatFormatting.BOLD), x, top + 7, width, TITLE) + 2;
		if (spell != Spell.FRIEND_GATE) {
			graphics.pose().pushMatrix();
			graphics.pose().translate(x + width / 2.0F, y + 24);
			graphics.pose().rotate(System.currentTimeMillis() / 2500.0F);
			graphics.blit(GuiPipeline.TEXTURED, CIRCLE, -34, -34, 0.0F, 0.0F, 68, 68, 68, 68,
					(known ? 0x90000000 : 0x40000000) | spell.color() & 0xFFFFFF);
			graphics.pose().popMatrix();
			graphics.blit(GuiPipeline.TEXTURED, VoicechatSpells.id("textures/gui/spells/" + spell.id() + ".png"),
					x + 20, y, 0.0F, 0.0F, 120, 52, 120, 52, known ? 0xFFFFFFFF : 0xFF605848);
			y += 55;
		}
		if (!known) {
			y = wrapped(graphics, Component.translatable("screen.voicechat_spells.how_to_learn"), x, y, width, FADED) + 2;
			y = wrapped(graphics, spell.unlockHint(), x, y, width, INK) + 4;
			wrapped(graphics, Component.translatable("screen.voicechat_spells.or_tree", SkillTree.cost(spell)), x, y, width, INCANTATION);
			return;
		}
		y = wrapped(graphics, Component.literal("\"" + SpellMatcher.words(spell, Config.get().language) + "\""), x, y, width, INCANTATION) + 2;
		y = wrapped(graphics, spell.description(), x, y, width, INK) + 2;
		y = wrapped(graphics, spell.isArchmagic()
				? Component.translatable("screen.voicechat_spells.mana_all", (int)Math.ceil(magic.getMaxMana() * 0.6))
				: Component.translatable("screen.voicechat_spells.mana_cost", magic.manaCost(spell)), x, y, width, INK);
		int remaining = magic.getCooldown(spell);
		wrapped(graphics, Component.translatable("screen.voicechat_spells.cooldown", seconds(magic.cooldownTicks(spell))), x, y, width, INK);
		if (remaining > 0) {
			Component ready = Component.translatable("screen.voicechat_spells.ready_in", seconds(remaining));
			graphics.text(this.font, ready, x + width - this.font.width(ready), y, WARNING, false);
		}
		y += 10;
		if (spell == Spell.FRIEND_GATE) {
			y = wrapped(graphics, Component.translatable("screen.voicechat_spells.friend"), x, y + 4, width, TITLE);
			for (Choice choice : friends()) {
				boolean picked = choice.id().equals(friend);
				spots.add(new Spot(x, y, x + width, y + 10, () -> {
					friend = choice.id();
					send("friend", choice.id());
				}));
				y = wrapped(graphics, Component.literal(picked ? "> " : "  ").append(choice.name()), x, y, width, picked ? INCANTATION : INK);
			}
		}
	}

	private void scrollbar(GuiGraphicsExtractor graphics, int x, int y, int height, int total, int visible) {
		if (total <= visible) {
			return;
		}
		graphics.fill(x, y, x + 3, y + height, 0x30000000);
		int size = Math.max(8, height * visible / total);
		int at = y + (height - size) * scroll / (total - visible);
		graphics.fill(x, at, x + 3, at + size, 0xFF8A3CB0);
	}

	private void treePages(GuiGraphicsExtractor graphics, int left, int top) {
		boolean creative = this.minecraft.player.getAbilities().instabuild;
		int levels = this.minecraft.player.experienceLevel;
		for (int column = 0; column < SkillTree.BRANCHES.size(); column++) {
			SkillTree.Branch branch = SkillTree.BRANCHES.get(column);
			int cx = left + 26 + column * 51 + (column == 3 ? -3 : 0);
			graphics.centeredText(this.font, Component.translatable("screen.voicechat_spells.branch." + branch.id()), cx, top + 6,
					branch.id().equals("arch") ? 0xFF8B1A1A : TITLE);
			for (int row = 0; row < branch.spells().size(); row++) {
				Spell spell = branch.spells().get(row);
				int y = top + 18 + row * 15;
				boolean known = magic.isUnlocked(spell);
				Spell before = SkillTree.requirement(spell);
				boolean open = !known && (before == null || magic.isUnlocked(before));
				if (row > 0 && !branch.id().equals("arch")) {
					graphics.fill(cx - 1, y - 4, cx + 1, y, known ? 0xFFC9D2DC : 0xFFB0A080);
				}
				int border = spell == selected ? 0xFFE0303F : known ? 0xFFC9D2DC : open ? 0xFF8A3CB0 : 0xFF9A8F78;
				graphics.fill(cx - 6, y - 1, cx + 6, y + 11, border);
				graphics.fill(cx - 4, y + 1, cx + 4, y + 9, 0xFF000000 | (known ? spell.color() : open ? mix(spell.color(), 0x806850, 0.5F) : 0x6E6450));
				spots.add(new Spot(cx - 8, y - 2, cx + 8, y + 12, () -> selected = spell));
			}
		}

		Spell spell = selected;
		Spell before = SkillTree.requirement(spell);
		graphics.fill(left + 6, top + 153, left + BOOK_WIDTH - 6, top + 154, 0x60000000);
		graphics.text(this.font, spell.displayName().copy().withStyle(ChatFormatting.BOLD), left + 10, top + 158, TITLE, false);
		int cost = SkillTree.cost(spell);
		if (magic.isUnlocked(spell)) {
			graphics.text(this.font, Component.translatable("screen.voicechat_spells.learned_already"), left + 190, top + 158, FADED, false);
		} else if (before != null && !magic.isUnlocked(before)) {
			graphics.text(this.font, Component.translatable("screen.voicechat_spells.needs", before.displayName()), left + 190, top + 158, WARNING, false);
		} else {
			button(graphics, Component.translatable("screen.voicechat_spells.unlock", cost), left + 190, top + 157,
					creative || levels >= cost, () -> send("unlock", spell.id()));
		}
		upgradeRow(graphics, left, top + 172, "screen.voicechat_spells.upgrade_mana", magic.manaUpgrades(), "up_mana", creative || levels >= 1);
		upgradeRow(graphics, left, top + 185, "screen.voicechat_spells.upgrade_cooldown", magic.cooldownUpgrades(), "up_cooldown",
				creative || levels >= 1);
	}

	private void upgradeRow(GuiGraphicsExtractor graphics, int left, int y, String key, int count, String action, boolean affordable) {
		graphics.text(this.font, Component.translatable(key, String.format("%.1f", count * 0.5)), left + 10, y, INK, false);
		boolean room = count < PlayerMagic.MAX_UPGRADES;
		button(graphics, Component.literal("+0.5%"), left + 190, y - 1, room && affordable, () -> send(action, "1"));
		button(graphics, Component.literal("+5%"), left + 230, y - 1, room && affordable, () -> send(action, "10"));
		graphics.text(this.font, Component.translatable("screen.voicechat_spells.upgrade_price"), left + 262, y, FADED, false);
	}

	private void button(GuiGraphicsExtractor graphics, Component label, int x, int y, boolean active, Runnable action) {
		int width = this.font.width(label) + 8;
		graphics.fill(x, y, x + width, y + 11, active ? 0xFF8A3CB0 : 0xFF9A8F78);
		graphics.fill(x, y + 10, x + width, y + 11, 0x60000000);
		graphics.text(this.font, label, x + 4, y + 2, 0xFFFFF4D0, false);
		if (active) {
			spots.add(new Spot(x, y, x + width, y + 11, action));
		}
	}

	private void portalPages(GuiGraphicsExtractor graphics, int left, int top) {
		graphics.text(this.font, Component.translatable("screen.voicechat_spells.waypoints"), left + 10, top + 7, TITLE, false);
		button(graphics, Component.translatable("screen.voicechat_spells.mark"), left + 126, top + 22, true, () -> {
			send("wp_add", waypointName.getValue());
			waypointName.setValue("");
		});
		List<Waypoint> points = magic.waypoints();
		int rows = 12;
		scroll = Math.clamp(scroll, 0, Math.max(0, points.size() - rows));
		for (int row = 0; row < rows && scroll + row < points.size(); row++) {
			int index = scroll + row;
			int y = top + 40 + row * 13;
			graphics.text(this.font, this.font.plainSubstrByWidth(points.get(index).name(), 100), left + 10, y + 2, INK, false);
			pick(graphics, "A", left + 114, y, magic.pointA() == index, () -> send("wp_a", Integer.toString(index)));
			pick(graphics, "B", left + 130, y, magic.pointB() == index, () -> send("wp_b", Integer.toString(index)));
			pick(graphics, "x", left + 150, y, false, () -> send("wp_del", Integer.toString(index)));
		}
		scrollbar(graphics, left + PAGE_WIDTH - 10, top + 40, rows * 13, points.size(), rows);

		int x = left + PAGE_WIDTH + 10;
		int width = PAGE_WIDTH - 20;
		int y = top + 7;
		for (String end : new String[] {"A", "B"}) {
			Waypoint point = end.equals("A") ? magic.waypointA() : magic.waypointB();
			y = wrapped(graphics, Component.translatable("screen.voicechat_spells.point", end,
					point == null ? "-" : point.name()).withStyle(ChatFormatting.BOLD), x, y, width, TITLE);
			if (point != null) {
				y = wrapped(graphics, Component.literal((int)point.x() + " " + (int)point.y() + " " + (int)point.z() + "  "
						+ point.dimension().replace("minecraft:", "")), x, y, width, FADED);
			}
			y += 3;
		}
		for (Spell spell : new Spell[] {Spell.GRAND_TELEPORT, Spell.TWIN_GATES, Spell.ONE_WAY_GATE}) {
			Component text = Component.literal("\"" + SpellMatcher.words(spell, Config.get().language) + "\" ");
			y = wrapped(graphics, text, x, y + 3, width, magic.isUnlocked(spell) ? INCANTATION : FADED);
			y = wrapped(graphics, Component.translatable("screen.voicechat_spells.portal." + spell.id()), x, y, width, INK);
		}
	}

	private void pick(GuiGraphicsExtractor graphics, String label, int x, int y, boolean on, Runnable action) {
		graphics.fill(x, y, x + 12, y + 12, on ? 0xFF8A3CB0 : 0x30000000);
		graphics.centeredText(this.font, label, x + 6, y + 2, on ? 0xFFFFF4D0 : INK);
		spots.add(new Spot(x, y, x + 12, y + 12, action));
	}

	private void languagePages(GuiGraphicsExtractor graphics, int left, int top) {
		graphics.text(this.font, Component.translatable("screen.voicechat_spells.language_title"), left + 10, top + 7, TITLE, false);
		int y = top + 28;
		for (String language : SpellMatcher.LANGUAGES) {
			boolean on = language.equals(Config.get().language);
			graphics.fill(left + 12, y, left + PAGE_WIDTH - 14, y + 20, on ? 0xFF8A3CB0 : 0x30000000);
			graphics.text(this.font, Component.translatable("screen.voicechat_spells.language." + language), left + 20, y + 6,
					on ? 0xFFFFF4D0 : INK, false);
			spots.add(new Spot(left + 12, y, left + PAGE_WIDTH - 14, y + 20, () -> {
				Config.get().language = language;
				Config.save();
			}));
			y += 26;
		}
		int x = left + PAGE_WIDTH + 10;
		int width = PAGE_WIDTH - 20;
		int row = wrapped(graphics, Component.translatable("screen.voicechat_spells.language_help"), x, top + 7, width, INK) + 8;
		VoiceManager voice = VoiceManager.get();
		Component status = switch (voice.getStatus()) {
			case READY -> Component.translatable("screen.voicechat_spells.voice_ready");
			case DOWNLOADING -> Component.translatable("message.voicechat_spells.voice_downloading", (int)(voice.getDownloadProgress() * 100));
			case ERROR -> Component.translatable("message.voicechat_spells.voice_error", voice.getErrorMessage());
			default -> Component.translatable("message.voicechat_spells.voice_loading");
		};
		row = wrapped(graphics, status, x, row, width, voice.getStatus() == VoiceManager.Status.ERROR ? WARNING : TITLE) + 8;
		wrapped(graphics, Component.literal("\"" + SpellMatcher.words(Spell.MAGIC_MISSILE, Config.get().language) + "\""), x, row, width,
				INCANTATION);
		if (this.minecraft.player.getAbilities().instabuild) {
			button(graphics, Component.translatable("screen.voicechat_spells.learn_all"), left + 12, top + 170, true,
					() -> send("learn_all", ""));
		}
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
		for (Spot spot : spots) {
			if (event.x() >= spot.x0() && event.x() < spot.x1() && event.y() >= spot.y0() && event.y() < spot.y1()) {
				spot.action().run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		scroll -= (int)Math.signum(vertical) * 2;
		scroll = Math.max(0, scroll);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
