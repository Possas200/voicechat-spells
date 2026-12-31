package com.voicechatspells.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.PlayerMagic;
import com.voicechatspells.magic.Spell;
import java.util.Collection;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class SpellCommands {
	private SpellCommands() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("voicechat_spells")
						.requires(PermissionPredicates.require(VoicechatSpells.id("command"), PermissionLevel.GAMEMASTERS))
						.then(Commands.literal("unlock")
								.then(spells(Commands.argument("targets", EntityArgument.players()), true)))
						.then(Commands.literal("lock")
								.then(spells(Commands.argument("targets", EntityArgument.players()), false)))
						.then(Commands.literal("refill")
								.then(Commands.argument("targets", EntityArgument.players())
										.executes(SpellCommands::refill)))));
	}

	/** Um subcomando por feitico, mais "all". */
	private static <T extends com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, T>> T spells(T node, boolean unlock) {
		node.then(option("all", List.of(Spell.values()), unlock));
		for (Spell spell : Spell.values()) {
			node.then(option(spell.id(), List.of(spell), unlock));
		}
		return node;
	}

	private static LiteralArgumentBuilder<CommandSourceStack> option(String name, List<Spell> spells, boolean unlock) {
		return Commands.literal(name).executes(context -> setLearned(context, spells, unlock));
	}

	private static int setLearned(CommandContext<CommandSourceStack> context, List<Spell> spells, boolean unlock)
			throws CommandSyntaxException {
		Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
		for (ServerPlayer player : targets) {
			PlayerMagic magic = Magic.get(player);
			for (Spell spell : spells) {
				if (unlock) {
					magic.setAwakened(true);
					Magic.learn(player, spell);
				} else {
					magic.lock(spell);
				}
			}
		}
		String key = "commands.voicechat_spells." + (unlock ? "unlock" : "lock") + ".success";
		context.getSource().sendSuccess(() -> Component.translatable(key, spells.size(), targets.size()), true);
		return targets.size();
	}

	private static int refill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
		for (ServerPlayer player : targets) {
			PlayerMagic magic = Magic.get(player);
			magic.setMana(magic.getMaxMana());
			magic.clearCooldowns();
		}
		context.getSource().sendSuccess(
				() -> Component.translatable("commands.voicechat_spells.refill.success", targets.size()), true);
		return targets.size();
	}
}
