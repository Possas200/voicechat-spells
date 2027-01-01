package com.voicechatspells.network;

import com.voicechatspells.VoicechatSpells;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Um "impact frame" da arquimagia, na cor do feitico. */
public record ImpactPayload(int color) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ImpactPayload> TYPE =
			new CustomPacketPayload.Type<>(VoicechatSpells.id("impact"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ImpactPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, ImpactPayload::color,
			ImpactPayload::new);

	@Override
	public CustomPacketPayload.Type<ImpactPayload> type() {
		return TYPE;
	}
}
