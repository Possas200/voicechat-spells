package com.voicechatspells.network;

import com.voicechatspells.VoicechatSpells;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Accoes do grimorio: "learn_all" (so criativo) ou o UUID do amigo escolhido (vazio = o mais proximo). */
public record GrimoirePayload(String action) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<GrimoirePayload> TYPE =
			new CustomPacketPayload.Type<>(VoicechatSpells.id("grimoire_action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, GrimoirePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, GrimoirePayload::action, GrimoirePayload::new);

	@Override
	public CustomPacketPayload.Type<GrimoirePayload> type() {
		return TYPE;
	}
}
