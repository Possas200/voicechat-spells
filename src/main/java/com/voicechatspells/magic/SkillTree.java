package com.voicechatspells.magic;

import static com.voicechatspells.magic.Spell.*;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** A arvore de talentos: cada ramo aprende-se por ordem e paga-se com niveis de experiencia. */
public final class SkillTree {
	public record Branch(String id, List<Spell> spells) {
	}

	public static final List<Branch> BRANCHES = List.of(
			new Branch("combat", List.of(MAGIC_MISSILE, FIRE_BALL, TELEKINESIS, LIFE_DRAIN, ARCANE_BARRAGE, THUNDER_STRIKE, SONIC_BOOM, METEOR_STORM, BLACK_HOLE)),
			new Branch("work", List.of(VEIN_MINING, TREE_FELLING, ARCHMAGIC_VEIN_MINING, ARCHMAGIC_TREE_FELLING)),
			new Branch("nature", List.of(VERDANT_BLOOM, MEND, VENOM_CLOUD, FROST_NOVA, EARTHQUAKE, WEATHER_CALL, I_AM_GROOT, POLYMORPH, TIDAL_BLESSING)),
			new Branch("body", List.of(FEATHER_FALL, SWIFTNESS, GUST, IRON_SKIN, DRAGON_SKIN, STRENGTH, NIGHT_SIGHT, CLEANSE, FROST_WALK)),
			new Branch("guard", List.of(ARCANE_WARD, VANISH, SHALL_NOT_PASS, CALL_THE_PACK, IRON_GUARDIAN, TIME_STOP, DAYBREAK, NIGHTFALL)),
			new Branch("space", List.of(SHADOW_STEP, ARCANE_SHELTER, STAIRWAY, FRIEND_GATE, RECALL, ONE_WAY_GATE, TWIN_GATES, GRAND_TELEPORT)),
			new Branch("legend", List.of(HEY_LISTEN, BARREL_ROLL, JARONA, EXPELLIARMUS, FUS_RO_DAH, FALCON_PUNCH, INFINITY_AND_BEYOND,
					UNLIMITED_POWER, KAMEHAMEHA)),
			new Branch("arch", List.of(APOCALYPSE, JUDGEMENT, ABSOLUTE_ZERO, SINGULARITY, EXCALIBUR, SANCTUARY, CHRONOS, ROYAL_CASTLE)));

	private SkillTree() {
	}

	/** O feitico que e preciso saber antes deste (null no inicio de um ramo). */
	@Nullable
	public static Spell requirement(Spell spell) {
		switch (spell) {
			case APOCALYPSE:
				return METEOR_STORM;
			case JUDGEMENT:
				return THUNDER_STRIKE;
			case ABSOLUTE_ZERO:
				return FROST_NOVA;
			case SINGULARITY:
				return BLACK_HOLE;
			case EXCALIBUR:
				return KAMEHAMEHA;
			case SANCTUARY:
				return MEND;
			case CHRONOS:
				return TIME_STOP;
			case ROYAL_CASTLE:
				return ARCANE_SHELTER;
			case ARCHMAGIC_VEIN_MINING:
				return VEIN_MINING;
			case ARCHMAGIC_TREE_FELLING:
				return TREE_FELLING;
			default:
				for (Branch branch : BRANCHES) {
					int index = branch.spells().indexOf(spell);
					if (index >= 0) {
						return index == 0 ? null : branch.spells().get(index - 1);
					}
				}
				return null;
		}
	}

	/** Niveis de experiencia para o aprender na arvore. */
	public static int cost(Spell spell) {
		if (spell.isArchmagic()) {
			return 30;
		}
		for (Branch branch : BRANCHES) {
			int index = branch.spells().indexOf(spell);
			if (index >= 0) {
				return Math.min(10, index + 1);
			}
		}
		return 5;
	}
}
