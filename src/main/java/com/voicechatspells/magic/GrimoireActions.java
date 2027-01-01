package com.voicechatspells.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** O que o grimorio pede ao servidor. Tudo e validado aqui. */
public final class GrimoireActions {
	private GrimoireActions() {
	}

	public static void handle(ServerPlayer player, String action, String argument) {
		PlayerMagic magic = Magic.get(player);
		if (!magic.isAwakened()) {
			return;
		}
		boolean creative = player.getAbilities().instabuild;
		switch (action) {
			case "learn_all" -> {
				if (creative) {
					for (Spell spell : Spell.values()) {
						magic.unlock(spell);
					}
				}
			}
			case "friend" -> SpellData.of(player).putString("voicechat_spells_friend", argument);
			case "unlock" -> {
				Spell spell = Spell.byId(argument);
				if (spell == null || magic.isUnlocked(spell)) {
					return;
				}
				Spell before = SkillTree.requirement(spell);
				if (before != null && !magic.isUnlocked(before)) {
					return;
				}
				if (pay(player, SkillTree.cost(spell))) {
					Magic.learn(player, spell);
				}
			}
			case "up_mana", "up_cooldown" -> {
				boolean mana = action.equals("up_mana");
				int room = PlayerMagic.MAX_UPGRADES - (mana ? magic.manaUpgrades() : magic.cooldownUpgrades());
				int amount = Math.min(Math.clamp(number(argument), 0, 10), room);
				if (amount > 0 && pay(player, amount)) {
					if (mana) {
						magic.addManaUpgrades(amount);
					} else {
						magic.addCooldownUpgrades(amount);
					}
				}
			}
			case "route_add" -> {
				String name = argument.strip();
				if (name.length() > 20) {
					name = name.substring(0, 20);
				}
				magic.addRoute(name.isEmpty() ? "Route " + (magic.routes().size() + 1) : name);
			}
			case "route_mark" -> {
				int code = number(argument);
				if (code >= 0 && code / 2 < magic.routes().size()) {
					String name = magic.routes().get(code / 2).name() + (code % 2 == 0 ? " A" : " B");
					magic.mark(code, new Waypoint(name, player.level().dimension().identifier().toString(), player.getX(), player.getY(),
							player.getZ(), player.getYRot()));
				}
			}
			case "route_pick" -> magic.pick(number(argument));
			case "route_del" -> magic.removeRoute(number(argument));
			default -> {
			}
		}
	}

	private static boolean pay(ServerPlayer player, int levels) {
		if (player.getAbilities().instabuild) {
			return true;
		}
		if (player.experienceLevel < levels) {
			SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_levels", levels)
					.withStyle(ChatFormatting.RED));
			return false;
		}
		player.giveExperienceLevels(-levels);
		return true;
	}

	private static int number(String text) {
		try {
			return Integer.parseInt(text);
		} catch (NumberFormatException e) {
			return -1;
		}
	}
}
