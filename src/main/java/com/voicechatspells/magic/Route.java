package com.voicechatspells.magic;

import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;

/** Um trajeto: duas pontas, marcadas uma unica vez cada. */
public record Route(String name, @Nullable Waypoint a, @Nullable Waypoint b) {
	@Nullable
	public Waypoint end(int side) {
		return side == 0 ? a : b;
	}

	Route with(int side, Waypoint point) {
		return side == 0 ? new Route(name, point, b) : new Route(name, a, point);
	}

	CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putString("Name", name);
		if (a != null) {
			tag.put("A", a.save());
		}
		if (b != null) {
			tag.put("B", b.save());
		}
		return tag;
	}

	static Route load(CompoundTag tag) {
		return new Route(tag.getStringOr("Name", "?"), tag.contains("A") ? Waypoint.load(tag.getCompoundOrEmpty("A")) : null,
				tag.contains("B") ? Waypoint.load(tag.getCompoundOrEmpty("B")) : null);
	}
}
