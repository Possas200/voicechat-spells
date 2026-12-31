package com.voicechatspells.magic;

import com.voicechatspells.VoicechatSpells;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/** Dados guardados numa entidade (substitui o getPersistentData do Forge). */
public final class SpellData {
	private static final AttachmentType<CompoundTag> TYPE = AttachmentRegistry.create(VoicechatSpells.id("spell_data"),
			builder -> builder.initializer(CompoundTag::new).persistent(CompoundTag.CODEC).copyOnDeath());

	private SpellData() {
	}

	public static CompoundTag of(Entity entity) {
		return entity.getAttachedOrCreate(TYPE);
	}

	@Nullable
	public static UUID owner(Entity entity) {
		return of(entity).read("voicechat_spells_owner", UUIDUtil.CODEC).orElse(null);
	}
}
