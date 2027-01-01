package com.voicechatspells.client;

import com.voicechatspells.Config;
import com.voicechatspells.client.voice.SpellMatcher;
import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.PlayerMagic;
import com.voicechatspells.magic.SkillTree;
import com.voicechatspells.magic.Spell;
import com.voicechatspells.network.GrimoirePayload;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Menu da skill tree: um ramo de cada cor, um icone por feitico e a tarefa que o desbloqueia. */
public class SkillTreeScreen extends Screen {
	private static final int WIDTH = 412;
	private static final int TREE_WIDTH = 7 * 31;
	private static final int[] BRANCH_COLORS = {0xFFE0463C, 0xFF4FBF4A, 0xFFF08A2E, 0xFF3E8EE0, 0xFFA65CE0, 0xFFE8C23C, 0xFFE8609A};
	private static final Map<Spell, String> ICONS = new EnumMap<>(Spell.class);

	static {
		String[] icons = ("magic_missile=amethyst_shard feather_fall=feather swiftness=sugar fire_ball=fire_charge telekinesis=fishing_rod "
				+ "verdant_bloom=bone_meal mend=golden_apple venom_cloud=pufferfish gust=phantom_membrane polymorph=egg frost_nova=snowball "
				+ "call_the_pack=bone tidal_blessing=heart_of_the_sea arcane_ward=shield vanish=glass_bottle earthquake=cracked_stone_bricks "
				+ "iron_skin=iron_chestplate jarona=slime_ball life_drain=fermented_spider_eye iron_guardian=carved_pumpkin "
				+ "arcane_barrage=spectral_arrow shadow_step=ender_pearl weather_call=water_bucket thunder_strike=lightning_rod "
				+ "dragon_skin=magma_cream time_stop=clock recall=recovery_compass sonic_boom=echo_shard meteor_storm=magma_block "
				+ "kamehameha=end_crystal fus_ro_dah=goat_horn expelliarmus=stick shall_not_pass=blaze_rod unlimited_power=beacon "
				+ "barrel_roll=elytra hey_listen=glowstone_dust i_am_groot=oak_sapling infinity_and_beyond=firework_rocket "
				+ "falcon_punch=blaze_powder arcane_shelter=oak_door friend_gate=lead stairway=cobblestone_stairs frost_walk=packed_ice "
				+ "strength=netherite_sword night_sight=golden_carrot cleanse=milk_bucket grand_teleport=compass twin_gates=crying_obsidian "
				+ "one_way_gate=ender_eye daybreak=sunflower nightfall=ink_sac apocalypse=dragon_head judgement=trident "
				+ "absolute_zero=blue_ice black_hole=obsidian excalibur=golden_sword sanctuary=totem_of_undying chronos=nether_star "
				+ "royal_castle=chiseled_stone_bricks vein_mining=diamond_ore tree_felling=iron_axe "
				+ "archmagic_vein_mining=ancient_debris archmagic_tree_felling=netherite_axe").split(" ");
		for (String entry : icons) {
			String[] pair = entry.split("=");
			Spell spell = Spell.byId(pair[0]);
			if (spell != null) {
				ICONS.put(spell, pair[1]);
			}
		}
	}

	private static Spell selected = Spell.MAGIC_MISSILE;
	private PlayerMagic magic = new PlayerMagic();
	private final List<Spot> spots = new ArrayList<>();

	private record Spot(int x0, int y0, int x1, int y1, Runnable action) {
	}

	public SkillTreeScreen() {
		super(Component.translatable("screen.voicechat_spells.skill_tree"));
	}

	private static ItemStack icon(Spell spell) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(ICONS.getOrDefault(spell, "paper"))));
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
		int left = (this.width - WIDTH) / 2;
		int top = Math.max(2, (this.height - 232) / 2);
		graphics.fill(left - 4, top - 2, left + WIDTH + 4, top + 232, 0xE8101018);
		graphics.fill(left - 4, top - 2, left + WIDTH + 4, top - 1, 0xFFC9D2DC);
		graphics.fill(left - 4, top + 231, left + WIDTH + 4, top + 232, 0xFFC9D2DC);
		if (!magic.isAwakened()) {
			graphics.centeredText(this.font, Component.translatable("screen.voicechat_spells.read_first"), this.width / 2, top + 110, 0xFFFFFFFF);
			super.extractRenderState(graphics);
			return;
		}
		tree(graphics, left, top);
		details(graphics, left + TREE_WIDTH + 6, top + 4, WIDTH - TREE_WIDTH - 10);
		super.extractRenderState(graphics);
	}

	private void tree(GuiGraphicsExtractor graphics, int left, int top) {
		for (int column = 0; column < SkillTree.BRANCHES.size(); column++) {
			SkillTree.Branch branch = SkillTree.BRANCHES.get(column);
			int color = BRANCH_COLORS[column];
			int cx = left + 15 + column * 31;
			graphics.fill(cx - 14, top + 2, cx + 14, top + 14, color);
			Component title = Component.translatable("screen.voicechat_spells.branch." + branch.id());
			String text = this.font.plainSubstrByWidth(title.getString(), 27);
			graphics.centeredText(this.font, text, cx, top + 4, 0xFFFFFFFF);
			for (int row = 0; row < branch.spells().size(); row++) {
				Spell spell = branch.spells().get(row);
				int y = top + 18 + row * 23;
				boolean known = magic.isUnlocked(spell);
				Spell before = SkillTree.requirement(spell);
				boolean open = !known && (before == null || magic.isUnlocked(before));
				if (row > 0) {
					graphics.fill(cx - 1, y - 5, cx + 1, y, known ? color : 0xFF50505A);
				}
				if (spell == selected) {
					graphics.fill(cx - 12, y - 2, cx + 12, y + 20, 0xFFFFFFFF);
				}
				graphics.fill(cx - 10, y, cx + 10, y + 18, known || open ? color : 0xFF50505A);
				// Aprendido: fundo claro; disponivel: fundo escuro; bloqueado: cinzento.
				graphics.fill(cx - 9, y + 1, cx + 9, y + 17, known ? mix(color, 0xFFFFFFFF, 0.55F) : open ? 0xFF24242E : 0xFF3A3A40);
				graphics.fakeItem(icon(spell), cx - 8, y + 1);
				if (known) {
					graphics.fill(cx + 5, y + 13, cx + 11, y + 19, 0xFF30D050);
				}
				spots.add(new Spot(cx - 11, y - 1, cx + 11, y + 19, () -> selected = spell));
			}
		}
	}

	private void details(GuiGraphicsExtractor graphics, int x, int top, int width) {
		Spell spell = selected;
		int column = 0;
		for (int i = 0; i < SkillTree.BRANCHES.size(); i++) {
			if (SkillTree.BRANCHES.get(i).spells().contains(spell)) {
				column = i;
			}
		}
		int color = BRANCH_COLORS[column];
		boolean known = magic.isUnlocked(spell);
		graphics.fill(x - 2, top, x - 1, top + 222, color);
		graphics.pose().pushMatrix();
		graphics.pose().translate(x + 4, top);
		graphics.pose().scale(2.0F, 2.0F);
		graphics.fakeItem(icon(spell), 0, 0);
		graphics.pose().popMatrix();
		graphics.text(this.font, Component.translatable("screen.voicechat_spells.xp_levels", this.minecraft.player.experienceLevel),
				x + 42, top + 2, 0xFF80FF60, false);
		graphics.text(this.font, Component.translatable("screen.voicechat_spells.branch." + SkillTree.BRANCHES.get(column).id()),
				x + 42, top + 13, color, false);
		int y = wrapped(graphics, spell.displayName().copy().withStyle(ChatFormatting.BOLD), x + 4, top + 36, width, color) + 1;
		y = wrapped(graphics, Component.literal("\"" + SpellMatcher.words(spell, Config.get().language) + "\""), x + 4, y, width, 0xFFD8A0FF) + 2;
		y = wrapped(graphics, spell.description(), x + 4, y, width, 0xFFC8C8D0) + 4;

		graphics.text(this.font, Component.translatable("screen.voicechat_spells.task"), x + 4, y, 0xFFFFD860, false);
		y = wrapped(graphics, spell.unlockHint(), x + 4, y + 10, width, 0xFFFFFFFF) + 2;
		String key = spell.progressKey();
		if (key != null && spell.progressGoal() > 1) {
			int goal = spell.progressGoal();
			int done = known ? goal : Math.min(goal, magic.getProgress(key));
			graphics.fill(x + 4, y, x + width, y + 10, 0xFF303038);
			graphics.fill(x + 4, y, x + 4 + (width - 4) * done / goal, y + 10, color);
			graphics.centeredText(this.font, done / spell.progressDivisor() + " / " + goal / spell.progressDivisor(), x + width / 2, y + 1,
					0xFFFFFFFF);
			y += 13;
		}

		Spell before = SkillTree.requirement(spell);
		boolean creative = this.minecraft.player.getAbilities().instabuild;
		if (known) {
			graphics.text(this.font, Component.translatable("screen.voicechat_spells.learned_already"), x + 4, y + 2, 0xFF30D050, false);
		} else if (before != null && !magic.isUnlocked(before)) {
			wrapped(graphics, Component.translatable("screen.voicechat_spells.requires", before.displayName()), x + 4, y + 2, width, 0xFFFF7060);
		} else {
			int cost = SkillTree.cost(spell);
			graphics.text(this.font, Component.translatable("screen.voicechat_spells.or_levels"), x + 4, y + 2, 0xFF9090A0, false);
			button(graphics, Component.translatable("screen.voicechat_spells.unlock", cost), x + 4, y + 12,
					creative || this.minecraft.player.experienceLevel >= cost, () -> send("unlock", spell.id()));
		}
		boolean affordable = creative || this.minecraft.player.experienceLevel >= 1;
		upgradeRow(graphics, x, top + 200, width, "screen.voicechat_spells.upgrade_mana", magic.manaUpgrades(), "up_mana", affordable);
		upgradeRow(graphics, x, top + 213, width, "screen.voicechat_spells.upgrade_cooldown", magic.cooldownUpgrades(), "up_cooldown",
				affordable);
		graphics.text(this.font, Component.translatable("screen.voicechat_spells.upgrade_price"), x + 4, top + 189, 0xFF9090A0, false);
	}

	private void upgradeRow(GuiGraphicsExtractor graphics, int x, int y, int width, String key, int count, String action, boolean affordable) {
		graphics.text(this.font, Component.translatable(key, String.format("%.1f", count * 0.5)), x + 4, y + 2, 0xFFFFFFFF, false);
		boolean room = count < PlayerMagic.MAX_UPGRADES;
		button(graphics, Component.literal("+0.5"), x + width - 52, y, room && affordable, () -> send(action, "1"));
		button(graphics, Component.literal("+5"), x + width - 18, y, room && affordable, () -> send(action, "10"));
	}

	private void button(GuiGraphicsExtractor graphics, Component label, int x, int y, boolean active, Runnable action) {
		int width = this.font.width(label) + 8;
		graphics.fill(x, y, x + width, y + 11, active ? 0xFF23808C : 0xFF505058);
		graphics.text(this.font, label, x + 4, y + 2, 0xFFFFFFFF, false);
		if (active) {
			spots.add(new Spot(x, y, x + width, y + 11, action));
		}
	}

	private int wrapped(GuiGraphicsExtractor graphics, Component text, int x, int y, int width, int color) {
		for (FormattedCharSequence line : this.font.split(text, width - 4)) {
			graphics.text(this.font, line, x, y, color, false);
			y += 10;
		}
		return y;
	}

	private static int mix(int from, int to, float amount) {
		int result = 0xFF000000;
		for (int shift = 0; shift <= 16; shift += 8) {
			int a = from >> shift & 0xFF;
			int b = to >> shift & 0xFF;
			result |= Math.round(a + (b - a) * amount) << shift;
		}
		return result;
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
	public boolean isPauseScreen() {
		return false;
	}
}
