package com.voicechatspells.network;

import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.magic.Magic;
import com.voicechatspells.magic.PlayerMagic;
import com.voicechatspells.magic.Spell;
import com.voicechatspells.magic.SpellData;
import com.voicechatspells.magic.SpellCasting;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public record CastSpellPayload(int spell, boolean shouted) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<CastSpellPayload> TYPE =
			new CustomPacketPayload.Type<>(VoicechatSpells.id("cast_spell"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CastSpellPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CastSpellPayload::spell,
			ByteBufCodecs.BOOL, CastSpellPayload::shouted,
			CastSpellPayload::new);

	@Override
	public CustomPacketPayload.Type<CastSpellPayload> type() {
		return TYPE;
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
		PayloadTypeRegistry.serverboundPlay().register(GrimoirePayload.TYPE, GrimoirePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CircleFxPayload.TYPE, CircleFxPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(GrimoirePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			PlayerMagic magic = Magic.get(player);
			if (!magic.isAwakened()) {
				return;
			}
			if (payload.action().equals("learn_all")) {
				if (player.getAbilities().instabuild) {
					for (Spell spell : Spell.values()) {
						magic.unlock(spell);
					}
				}
			} else {
				SpellData.of(player).putString("voicechat_spells_friend", payload.action());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> {
			Spell spell = Spell.byOrdinal(payload.spell());
			if (spell != null) {
				SpellCasting.handleCastRequest(context.player(), spell, payload.shouted());
			}
		});
	}
}
