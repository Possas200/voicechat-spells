package com.voicechatspells.network;

import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.magic.GrimoireActions;
import com.voicechatspells.magic.Spell;
import com.voicechatspells.magic.SpellCasting;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public record CastSpellPayload(int spell, boolean shouted, String variant) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<CastSpellPayload> TYPE =
			new CustomPacketPayload.Type<>(VoicechatSpells.id("cast_spell"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CastSpellPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CastSpellPayload::spell,
			ByteBufCodecs.BOOL, CastSpellPayload::shouted,
			ByteBufCodecs.STRING_UTF8, CastSpellPayload::variant,
			CastSpellPayload::new);

	public CastSpellPayload(int spell, boolean shouted) {
		this(spell, shouted, "");
	}

	@Override
	public CustomPacketPayload.Type<CastSpellPayload> type() {
		return TYPE;
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
		PayloadTypeRegistry.serverboundPlay().register(GrimoirePayload.TYPE, GrimoirePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CircleFxPayload.TYPE, CircleFxPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ImpactPayload.TYPE, ImpactPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(GrimoirePayload.TYPE,
				(payload, context) -> GrimoireActions.handle(context.player(), payload.action(), payload.argument()));
		ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> {
			Spell spell = Spell.byOrdinal(payload.spell());
			if (spell != null) {
				SpellCasting.handleCastRequest(context.player(), spell, payload.shouted(), payload.variant());
			}
		});
	}
}
