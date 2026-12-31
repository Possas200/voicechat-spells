package com.voicechatspells.magic;

import net.minecraft.nbt.CompoundTag;

/** Um ponto marcado no grimorio. */
public record Waypoint(String name, String dimension, double x, double y, double z, float yaw) {
	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putString("Name", name);
		tag.putString("Dimension", dimension);
		tag.putDouble("X", x);
		tag.putDouble("Y", y);
		tag.putDouble("Z", z);
		tag.putFloat("Yaw", yaw);
		return tag;
	}

	public static Waypoint load(CompoundTag tag) {
		return new Waypoint(tag.getStringOr("Name", "?"), tag.getStringOr("Dimension", "minecraft:overworld"),
				tag.getDoubleOr("X", 0), tag.getDoubleOr("Y", 0), tag.getDoubleOr("Z", 0), tag.getFloatOr("Yaw", 0));
	}
}
