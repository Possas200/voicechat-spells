package com.voicechatspells.network;

import com.voicechatspells.VoicechatSpells;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Um circulo magico: centro, orientacao (pitch 90 = no chao), raio, cor, duracao e desenho. */
public record CircleFxPayload(double x, double y, double z, float yaw, float pitch, float radius, int color, int ticks,
		int style, float spin, int follow) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<CircleFxPayload> TYPE =
			new CustomPacketPayload.Type<>(VoicechatSpells.id("circle_fx"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CircleFxPayload> CODEC =
			CustomPacketPayload.codec(CircleFxPayload::write, CircleFxPayload::new);

	private CircleFxPayload(RegistryFriendlyByteBuf buf) {
		this(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
				buf.readInt(), buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readInt());
	}

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeDouble(x);
		buf.writeDouble(y);
		buf.writeDouble(z);
		buf.writeFloat(yaw);
		buf.writeFloat(pitch);
		buf.writeFloat(radius);
		buf.writeInt(color);
		buf.writeVarInt(ticks);
		buf.writeVarInt(style);
		buf.writeFloat(spin);
		buf.writeInt(follow);
	}

	@Override
	public CustomPacketPayload.Type<CircleFxPayload> type() {
		return TYPE;
	}
}
