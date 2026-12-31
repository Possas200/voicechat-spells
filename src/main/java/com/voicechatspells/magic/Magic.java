package com.voicechatspells.magic;

import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.registry.ModEffects;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Dados de magia de cada jogador (substitui a capability do Forge). */
public final class Magic {
	private static final AttachmentType<PlayerMagic> TYPE = AttachmentRegistry.create(
			VoicechatSpells.id("player_magic"),
			builder -> builder
					.initializer(PlayerMagic::new)
					.persistent(CompoundTag.CODEC.xmap(PlayerMagic::fromTag, PlayerMagic::save))
					.copyOnDeath()
					.syncWith(ByteBufCodecs.COMPOUND_TAG.map(PlayerMagic::fromTag, PlayerMagic::save).cast(),
							AttachmentSyncPredicate.targetOnly()));

	private Magic() {
	}

	public static PlayerMagic get(ServerPlayer player) {
		return player.getAttachedOrCreate(TYPE);
	}

	/** Copia sincronizada no cliente; null enquanto nao chega do servidor. */
	public static PlayerMagic peek(Player player) {
		return player.getAttached(TYPE);
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				PlayerMagic magic = get(player);
				if (magic.isAwakened()) {
					magic.tick(player.hasEffect(ModEffects.MANA_SURGE));
				}
				if (magic.pollSync()) {
					player.setAttached(TYPE, magic);
				}
			}
		});
	}

	public static void learn(ServerPlayer player, Spell spell) {
		if (!get(player).unlock(spell)) {
			return;
		}
		player.sendSystemMessage(Component.translatable("message.voicechat_spells.learned",
				spell.displayName().withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
				Component.literal(spell.incantation()).withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC),
				Component.keybind("key.voicechat_spells.push_to_talk").withStyle(ChatFormatting.AQUA))
				.withStyle(ChatFormatting.GOLD));
		ServerLevel level = player.level();
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
		level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2, player.getZ(), 80, 0.6, 0.9, 0.6, 1.0);
	}
}
