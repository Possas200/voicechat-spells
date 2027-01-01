package com.voicechatspells.magic;

import com.voicechatspells.Config;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

public enum Spell {
   MAGIC_MISSILE("magic_missile", "magic missile", 8, 15),
   FEATHER_FALL("feather_fall", "feather fall", 15, 300),
   SWIFTNESS("swiftness", "quick feet", 20, 600, "sprint_dm", 10000, 10),
   FIRE_BALL("fire_ball", "fire ball", 15, 20, "burn_ticks", 200, 20),
   TELEKINESIS("telekinesis", "get over here", 15, 60, "fish_caught", 10, 1),
   VERDANT_BLOOM("verdant_bloom", "let it grow", 25, 0, "crops_harvested", 64, 1),
   MEND("mend", "mend my wounds", 25, 240),
   VENOM_CLOUD("venom_cloud", "poison cloud", 35, 300),
   GUST("gust", "gust of wind", 20, 80),
   POLYMORPH("polymorph", "you are a chicken", new String[]{"you are a chicken", "transform into a cow", "transform into a pig", "transform into a sheep", "transform into a horse", "transform into a chicken"}, 45, 500, "animals_bred", 10, 1),
   FROST_NOVA("frost_nova", "frost nova", 30, 200),
   CALL_THE_PACK("call_the_pack", "call the pack", 60, 1200, "wolves_tamed", 3, 1),
   TIDAL_BLESSING("tidal_blessing", "breath of the sea", 25, 1200),
   ARCANE_WARD("arcane_ward", "magic shield", 40, 900),
   VANISH("vanish", "fade away", 30, 800, "shadow_ticks", 600, 20),
   EARTHQUAKE("earthquake", "shake the earth", 40, 300),
   IRON_SKIN("iron_skin", "iron skin", 35, 800, "shield_blocks", 20, 1),
   JARONA("jarona", "JARONA!", new String[]{"ja rona", "ha rona", "yeah rona", "jaron a"}, 40, 200, "slime_bounces", 30, 1),
   LIFE_DRAIN("life_drain", "drain life", 30, 160),
   IRON_GUARDIAN("iron_guardian", "iron guardian", 80, 2400),
   ARCANE_BARRAGE("arcane_barrage", "arcane barrage", 45, 200, "spell_kills", 25, 1),
   SHADOW_STEP("shadow_step", "shadow step", 20, 0),
   WEATHER_CALL("weather_call", "change the weather", 60, 6000),
   THUNDER_STRIKE("thunder_strike", "thunder strike", 45, 240),
   DRAGON_SKIN("dragon_skin", "dragon skin", 30, 1200, "lava_ticks", 100, 20),
   TIME_STOP(
      "time_stop",
      "ZA WARUDO!",
      new String[]{"za wa rudo", "za war do", "za war rudo", "sa wa rudo", "so wa rudo", "wa rudo", "war rudo"},
      70,
      1200,
      null,
      0,
      1
   ),
   RECALL("recall", "take me home", 50, 2400),
   SONIC_BOOM("sonic_boom", "sonic boom", 60, 400),
   METEOR_STORM("meteor_storm", "meteor storm", 100, 1800),
   KAMEHAMEHA("kamehameha", "KAMEHAMEHA!", new String[]{"kamehameha"}, 90, 10000, null, 0, 1),
   FUS_RO_DAH("fus_ro_dah", "FUS RO DAH!", new String[]{"fuss row da", "fuss ro da", "first sorrow da", "for sorrow da"}, 40, 300, null, 0, 1),
   EXPELLIARMUS(
      "expelliarmus",
      "Expelliarmus!",
      new String[]{"expel he or miss", "expel a or miss", "expel your miss", "expel he are miss"},
      30,
      200,
      "armed_kills",
      10,
      1
   ),
   SHALL_NOT_PASS("shall_not_pass", "You shall not pass!", new String[]{"you shall not pass"}, 45, 600, "blazes_slain", 5, 1),
   UNLIMITED_POWER("unlimited_power", "UNLIMITED POWER!", new String[]{"unlimited power"}, 60, 500, null, 0, 1),
   BARREL_ROLL("barrel_roll", "Do a barrel roll!", new String[]{"do a barrel roll"}, 20, 100, null, 0, 1),
   HEY_LISTEN("hey_listen", "Hey, listen!", new String[]{"hey listen"}, 25, 600, null, 0, 1),
   I_AM_GROOT("i_am_groot", "I am Groot.", new String[]{"i am groot"}, 35, 400, "saplings_planted", 30, 1),
   INFINITY_AND_BEYOND("infinity_and_beyond", "To infinity and beyond!", new String[]{"to infinity and beyond"}, 40, 600, null, 0, 1),
   FALCON_PUNCH("falcon_punch", "FALCON PUNCH!", new String[]{"falcon punch"}, 40, 300, "fist_kills", 20, 1),
   ARCANE_SHELTER("arcane_shelter", "build a house", 50, 600),
   FRIEND_GATE("friend_gate", "take me to my friend", 40, 600),
   STAIRWAY("stairway", "stairway to heaven", 40, 400, "stone_mined", 200, 1),
   FROST_WALK("frost_walk", "frost walk", 25, 600, "on_ice", 600, 20),
   STRENGTH("strength", "give me strength", 30, 1200, "monsters", 50, 1),
   NIGHT_SIGHT("night_sight", "let me see", 20, 600, "sleeps", 3, 1),
   CLEANSE("cleanse", "clear my body", 25, 300),
   GRAND_TELEPORT("grand_teleport", "take me far away", 90, 1800, "travelled", 5000, 1),
   TWIN_GATES("twin_gates", "open the twin gates", 80, 1800),
   ONE_WAY_GATE("one_way_gate", "open a path", 50, 700, "pearls", 5, 1),
   DAYBREAK("daybreak", "let there be light", 60, 1200),
   NIGHTFALL("nightfall", "let the night fall", 60, 1200),
   VEIN_MINING("vein_mining", "vein mine", new String[]{"vein mine", "vein mining"}, 15, 0, null, 0, 1),
   TREE_FELLING("tree_felling", "fell the trees", 30, 0, "tree_logs", 32, 1),
   BLACK_HOLE("black_hole", "black hole", 70, 900),
   APOCALYPSE("apocalypse", "rain of the apocalypse", 0, 2400),
   JUDGEMENT("judgement", "judgement of heaven", 0, 2400),
   ABSOLUTE_ZERO("absolute_zero", "absolute zero", 0, 2400),
   SINGULARITY("singularity", "supermassive black hole", 0, 2400),
   EXCALIBUR("excalibur", "excalibur", 0, 2400),
   SANCTUARY("sanctuary", "holy sanctuary", 0, 2400),
   CHRONOS("chronos", "stop the world", 0, 2400),
   ROYAL_CASTLE("royal_castle", "build my castle", 0, 12000),
   ARCHMAGIC_VEIN_MINING("archmagic_vein_mining", "deep veins", new String[]{"deep veins", "deep vein"}, 0, 2400, null, 0, 1),
   ARCHMAGIC_TREE_FELLING("archmagic_tree_felling", "forest fall", 0, 900);

   private static final Spell[] VALUES = values();
   private final String id;
   private final String incantation;
   private final List<String> spokenForms;
   private final int baseManaCost;
   private final int baseCooldownTicks;
   @Nullable
   private final String progressKey;
   private final int progressGoal;
   private final int progressDivisor;

   Spell(String id, String incantation, int baseManaCost, int baseCooldownTicks) {
      this(id, incantation, baseManaCost, baseCooldownTicks, null, 0, 1);
   }

   Spell(String id, String incantation, int baseManaCost, int baseCooldownTicks, @Nullable String progressKey, int progressGoal, int progressDivisor) {
      this(id, incantation, new String[]{incantation}, baseManaCost, baseCooldownTicks, progressKey, progressGoal, progressDivisor);
   }

   Spell(
      String id,
      String incantation,
      String[] spokenForms,
      int baseManaCost,
      int baseCooldownTicks,
      @Nullable String progressKey,
      int progressGoal,
      int progressDivisor
   ) {
      this.id = id;
      this.incantation = incantation;
      this.spokenForms = List.of(spokenForms);
      this.baseManaCost = baseManaCost;
      this.baseCooldownTicks = baseCooldownTicks;
      this.progressKey = progressKey;
      this.progressGoal = progressGoal;
      this.progressDivisor = progressDivisor;
   }

   public String id() {
      return this.id;
   }

   public String incantation() {
      return this.incantation;
   }

   public List<String> spokenForms() {
      return this.spokenForms;
   }

   /** Arquimagia: gasta toda a mana e tem um tempo de espera enorme. */
   public boolean isArchmagic() {
      return this.ordinal() >= APOCALYPSE.ordinal();
   }

   public int manaCost() {
      return (int)Math.round(this.baseManaCost * 1.2 * Config.get().manaCostMultiplier);
   }

   public int cooldownTicks() {
      // Arquimagia mantem o tempo completo; os restantes foram reduzidos. Maximo 120 s, excepto o castelo.
      double factor = this.isArchmagic() ? 1.0 : 0.6;
      int ticks = (int)Math.round(this.baseCooldownTicks * factor * Config.get().cooldownMultiplier);
      return this == ROYAL_CASTLE ? ticks : Math.min(2400, ticks);
   }

   @Nullable
   public String progressKey() {
      return this.progressKey;
   }

   public int progressGoal() {
      return this.progressGoal;
   }

   public int progressDivisor() {
      return this.progressDivisor;
   }

   public int color() {
      return switch (this) {
         case MAGIC_MISSILE -> 11559167;
         case FEATHER_FALL -> 15267071;
         case SWIFTNESS -> 16769898;
         case FIRE_BALL -> 16742938;
         case TELEKINESIS -> 12611839;
         case VERDANT_BLOOM -> 8183882;
         case MEND -> 7339914;
         case VENOM_CLOUD -> 7327546;
         case GUST -> 14217471;
         case POLYMORPH -> 16747224;
         case FROST_NOVA -> 10216703;
         case CALL_THE_PACK -> 6285544;
         case TIDAL_BLESSING -> 3844351;
         case ARCANE_WARD -> 13144319;
         case VANISH -> 10128064;
         case EARTHQUAKE -> 14721104;
         case IRON_SKIN -> 14212328;
         case JARONA -> 16747208;
         case LIFE_DRAIN -> 14686250;
         case IRON_GUARDIAN -> 15261896;
         case ARCANE_BARRAGE -> 10506495;
         case SHADOW_STEP -> 10107624;
         case WEATHER_CALL -> 9090303;
         case THUNDER_STRIKE -> 16774304;
         case DRAGON_SKIN -> 16734746;
         case TIME_STOP -> 16767050;
         case RECALL -> 6344959;
         case SONIC_BOOM -> 2744299;
         case METEOR_STORM -> 16730640;
         case KAMEHAMEHA -> 3842303;
         case FUS_RO_DAH -> 13162736;
         case EXPELLIARMUS -> 16726586;
         case SHALL_NOT_PASS -> 16774872;
         case UNLIMITED_POWER -> 9071359;
         case BARREL_ROLL -> 8188104;
         case HEY_LISTEN -> 12121343;
         case I_AM_GROOT -> 10119738;
         case INFINITY_AND_BEYOND -> 9232442;
         case FALCON_PUNCH -> 16756768;
         case ARCANE_SHELTER -> 0xD9A45B;
         case FRIEND_GATE -> 0x6FE0C8;
         case STAIRWAY -> 0xC8B48A;
         case FROST_WALK -> 0x8FE3FF;
         case STRENGTH -> 0xFF5A3C;
         case NIGHT_SIGHT -> 0x7A6CFF;
         case CLEANSE -> 0xF4FFF4;
         case GRAND_TELEPORT -> 0x4FD8FF;
         case TWIN_GATES -> 0xB06CFF;
         case ONE_WAY_GATE -> 0xFF9A3C;
         case VEIN_MINING -> 0xD6B45A;
         case TREE_FELLING -> 0x5FAE52;
         case ARCHMAGIC_VEIN_MINING -> 0xA56BFF;
         case ARCHMAGIC_TREE_FELLING -> 0x54D6A0;
         case SINGULARITY -> 0xE040FF;
         case APOCALYPSE -> 0xFF3A20;
         case JUDGEMENT -> 0xFFE86A;
         case ABSOLUTE_ZERO -> 0xBFF4FF;
         case BLACK_HOLE -> 0x6A20B0;
         case EXCALIBUR -> 0xFFD24A;
         case SANCTUARY -> 0xFFF6C0;
         case CHRONOS -> 0xC9A0FF;
         case DAYBREAK -> 0xFFD860;
         case NIGHTFALL -> 0x4050C0;
         case ROYAL_CASTLE -> 0xFF9EC4;
      };
   }

   public MutableComponent displayName() {
      return Component.translatable("spell.voicechat_spells." + this.id);
   }

   public MutableComponent description() {
      return Component.translatable("spell.voicechat_spells." + this.id + ".desc");
   }

   public MutableComponent unlockHint() {
      return Component.translatable("spell.voicechat_spells." + this.id + ".hint");
   }

   @Nullable
   public static Spell byOrdinal(int ordinal) {
      return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : null;
   }

   @Nullable
   public static Spell byId(String id) {
      for (Spell spell : VALUES) {
         if (spell.id.equals(id)) {
            return spell;
         }
      }

      return null;
   }
}
