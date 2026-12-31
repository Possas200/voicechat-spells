package com.voicechatspells.item;

import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.PlayerMagic;
import com.voicechatspells.magic.Spell;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class GrimoireItem extends Item {
	public GrimoireItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			PlayerMagic magic = Magic.get(serverPlayer);
			if (!magic.isAwakened()) {
				magic.setAwakened(true);
				serverPlayer.sendSystemMessage(Component.translatable("message.voicechat_spells.awakened")
						.withStyle(ChatFormatting.LIGHT_PURPLE));
			}
			Magic.learn(serverPlayer, Spell.MAGIC_MISSILE);
		}
		return InteractionResult.SUCCESS;
	}
}
