package com.voicechatspells.magic;

import com.voicechatspells.Config;
import com.voicechatspells.registry.ModItems;
import com.voicechatspells.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public final class SpellCasting {
	private SpellCasting() {
	}

	public static void handleCastRequest(ServerPlayer player, Spell spell, boolean shouted) {
		handleCastRequest(player, spell, shouted, "");
	}

	public static void handleCastRequest(ServerPlayer player, Spell spell, boolean shouted, String variant) {
		if (player.isSpectator() || !player.isAlive()) {
			return;
		}
		if (SpellEffects.isTimeFrozen(player)) {
			return;
		}
		PlayerMagic magic = Magic.get(player);
		if (!magic.isAwakened()) {
			actionBar(player, Component.translatable("message.voicechat_spells.need_grimoire").withStyle(ChatFormatting.GRAY));
		} else if (!magic.isUnlocked(spell)) {
			if (Discovery.tryLearn(player, magic, spell, shouted)) {
				return;
			}
			actionBar(player, Component.translatable("message.voicechat_spells.not_learned", spell.displayName())
					.withStyle(ChatFormatting.GRAY));
		} else if (Config.get().requireWand && !player.getMainHandItem().is(ModItems.ARCANE_WAND)
				&& !player.getOffhandItem().is(ModItems.ARCANE_WAND)) {
			actionBar(player, Component.translatable("message.voicechat_spells.need_wand").withStyle(ChatFormatting.GRAY));
		} else if (magic.getCooldown(spell) > 0) {
			actionBar(player, Component.translatable("message.voicechat_spells.cooldown", spell.displayName(),
					String.format("%.1f", magic.getCooldown(spell) / 20.0F)).withStyle(ChatFormatting.GRAY));
		} else {
			cast(player, magic, spell, shouted, variant);
		}
	}

	private static void cast(ServerPlayer player, PlayerMagic magic, Spell spell, boolean shouted, String variant) {
		float power = shouted ? (float)Config.get().shoutPowerMultiplier : 1.0F;
		int base = magic.manaCost(spell);
		int cost = shouted ? (int)Math.ceil(base * Config.get().shoutCostMultiplier) : base;
		boolean free = player.getAbilities().instabuild;
		if (spell.isArchmagic()) {
			// Arquimagia: exige pelo menos 60% da mana maxima e gasta-a toda.
			cost = (int)Math.ceil(magic.getMaxMana() * 0.6);
		}
		if (!free && magic.getMana() < cost) {
			actionBar(player, Component.translatable("message.voicechat_spells.no_mana",
					spell.displayName(), (int)magic.getMana(), cost).withStyle(ChatFormatting.BLUE));
			sound(player, ModSounds.SPELL_FIZZLE);
			return;
		}
		if (!SpellEffects.cast(spell, player, power, variant)) {
			sound(player, ModSounds.SPELL_FIZZLE);
			return;
		}
		SpellFx.castCircle(player, spell, shouted);
		sound(player, shouted ? ModSounds.SPELL_EMPOWERED : ModSounds.SPELL_CAST);
		SpellSounds.play(player, spell);
		if (spell.isArchmagic()) {
			SpellFx.impactFrame(player, spell.color());
		}
		if (!free) {
			magic.spendMana(spell.isArchmagic() ? (int)Math.ceil(magic.getMana()) : cost);
		}
		if (magic.cooldownTicks(spell) > 0) {
			magic.setCooldown(spell, magic.cooldownTicks(spell));
		}
		actionBar(player, shouted
				? Component.translatable("message.voicechat_spells.cast_empowered", spell.displayName())
						.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
				: Component.translatable("message.voicechat_spells.cast", spell.displayName())
						.withStyle(ChatFormatting.LIGHT_PURPLE));
	}

	private static void sound(ServerPlayer player, SoundEvent sound) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	public static void actionBar(ServerPlayer player, Component message) {
		player.sendOverlayMessage(message);
	}
}
