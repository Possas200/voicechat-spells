package com.voicechatspells.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** Feiticos que se descobrem dizendo as palavras no sitio ou momento certo. */
final class Discovery {
	private Discovery() {
	}

	static boolean tryLearn(ServerPlayer player, PlayerMagic magic, Spell spell, boolean shouted) {
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition();
		boolean overworld = level.dimension() == Level.OVERWORLD;
		boolean found = switch (spell) {
			case KAMEHAMEHA -> shouted && magic.getMana() >= magic.getMaxMana() - 0.5F && player.experienceLevel >= 30;
			case FUS_RO_DAH -> shouted && overworld && pos.getY() >= 150 && level.canSeeSky(pos.above())
					&& level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.SNOW;
			case BARREL_ROLL -> player.isFallFlying() || player.fallDistance >= 8.0;
			case RECALL -> level.dimension() == Level.NETHER;
			case THUNDER_STRIKE -> level.isThundering() && player.getY() >= 120.0 && level.canSeeSky(pos.above());
			case TIME_STOP -> {
				long time = level.getDefaultClockTime() % 24000L;
				yield overworld && time >= 17500L && time <= 18500L
						&& (player.getMainHandItem().is(Items.CLOCK) || player.getOffhandItem().is(Items.CLOCK));
			}
			case WEATHER_CALL -> overworld && !level.getBiome(pos).value().hasPrecipitation() && level.canSeeSky(pos.above());
			default -> false;
		};
		if (found) {
			Magic.learn(player, spell);
		}
		return found;
	}
}
