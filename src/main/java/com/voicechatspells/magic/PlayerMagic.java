package com.voicechatspells.magic;

import com.voicechatspells.Config;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

public class PlayerMagic {
   private static final int SPELL_COUNT = Spell.values().length;
   private boolean awakened;
   private float mana = -1.0F;
   private final EnumSet<Spell> unlocked = EnumSet.noneOf(Spell.class);
   private final int[] cooldowns = new int[SPELL_COUNT];
   private final Map<String, Integer> progress = new HashMap<>();
   float lastFallDistance;
   double lastX;
   double lastY;
   double lastZ;
   double lastDy;
   boolean hasLastPosition;
   private int wardCharges;
   private int wardTicks;
   private int rollTicks;
   private boolean dirty = true;
   public static final int MAX_UPGRADES = 100;
   public static final int MAX_WAYPOINTS = 64;
   private int manaUpgrades;
   private int cooldownUpgrades;
   private final List<Waypoint> waypoints = new ArrayList<>();
   private int pointA = -1;
   private int pointB = -1;
   private int syncDelay;
   private int lastSyncedMana = Integer.MIN_VALUE;

   public int manaUpgrades() {
      return this.manaUpgrades;
   }

   public int cooldownUpgrades() {
      return this.cooldownUpgrades;
   }

   public void addManaUpgrades(int amount) {
      this.manaUpgrades = Math.clamp(this.manaUpgrades + amount, 0, MAX_UPGRADES);
      this.dirty = true;
   }

   public void addCooldownUpgrades(int amount) {
      this.cooldownUpgrades = Math.clamp(this.cooldownUpgrades + amount, 0, MAX_UPGRADES);
      this.dirty = true;
   }

   /** Custo depois dos melhoramentos (0,5% cada). */
   public int manaCost(Spell spell) {
      return (int)Math.ceil(spell.manaCost() * (1.0 - this.manaUpgrades * 0.005) - 1.0E-6);
   }

   public int cooldownTicks(Spell spell) {
      return (int)Math.round(spell.cooldownTicks() * (1.0 - this.cooldownUpgrades * 0.005));
   }

   public List<Waypoint> waypoints() {
      return Collections.unmodifiableList(this.waypoints);
   }

   public int pointA() {
      return this.pointA;
   }

   public int pointB() {
      return this.pointB;
   }

   public Waypoint waypointA() {
      return this.pointA >= 0 && this.pointA < this.waypoints.size() ? this.waypoints.get(this.pointA) : null;
   }

   public Waypoint waypointB() {
      return this.pointB >= 0 && this.pointB < this.waypoints.size() ? this.waypoints.get(this.pointB) : null;
   }

   public void addWaypoint(Waypoint point) {
      if (this.waypoints.size() < MAX_WAYPOINTS) {
         this.waypoints.add(point);
         this.dirty = true;
      }
   }

   public void removeWaypoint(int index) {
      if (index >= 0 && index < this.waypoints.size()) {
         this.waypoints.remove(index);
         this.pointA = this.pointA == index ? -1 : this.pointA > index ? this.pointA - 1 : this.pointA;
         this.pointB = this.pointB == index ? -1 : this.pointB > index ? this.pointB - 1 : this.pointB;
         this.dirty = true;
      }
   }

   public void selectA(int index) {
      this.pointA = index;
      this.dirty = true;
   }

   public void selectB(int index) {
      this.pointB = index;
      this.dirty = true;
   }

   public boolean isAwakened() {
      return this.awakened;
   }

   public void setAwakened(boolean awakened) {
      this.awakened = awakened;
      this.dirty = true;
   }

   public int getMaxMana() {
      return Config.get().baseMaxMana + Config.get().manaPerSpellLearned * this.unlocked.size();
   }

   public float getMana() {
      if (this.mana < 0.0F) {
         this.mana = this.getMaxMana();
      }

      return this.mana;
   }

   public void setMana(float value) {
      this.mana = Math.clamp(value, 0.0F, (float)this.getMaxMana());
   }

   public void spendMana(int amount) {
      this.setMana(this.getMana() - amount);
      this.dirty = true;
   }

   public boolean isUnlocked(Spell spell) {
      return this.unlocked.contains(spell);
   }

   public boolean unlock(Spell spell) {
      boolean added = this.unlocked.add(spell);
      if (added) {
         this.dirty = true;
      }

      return added;
   }

   public boolean lock(Spell spell) {
      boolean removed = this.unlocked.remove(spell);
      if (removed) {
         this.setMana(this.getMana());
         this.dirty = true;
      }

      return removed;
   }

   public int unlockedCount() {
      return this.unlocked.size();
   }

   public long unlockedMask() {
      long mask = 0L;

      for (Spell spell : this.unlocked) {
         mask |= 1L << spell.ordinal();
      }

      return mask;
   }

   public int getWardCharges() {
      return this.wardCharges;
   }

   public void setWard(int charges, int durationTicks) {
      this.wardCharges = charges;
      this.wardTicks = durationTicks;
      this.dirty = true;
   }

   public int consumeWardCharge() {
      if (this.wardCharges > 0) {
         this.wardCharges--;
      }

      if (this.wardCharges == 0) {
         this.wardTicks = 0;
      }

      this.dirty = true;
      return this.wardCharges;
   }

   public int getRollTicks() {
      return this.rollTicks;
   }

   public void setRollTicks(int ticks) {
      this.rollTicks = Math.max(0, ticks);
   }

   public int getCooldown(Spell spell) {
      return this.cooldowns[spell.ordinal()];
   }

   public void setCooldown(Spell spell, int ticks) {
      this.cooldowns[spell.ordinal()] = Math.max(0, ticks);
      this.dirty = true;
   }

   public void clearCooldowns() {
      Arrays.fill(this.cooldowns, 0);
      this.dirty = true;
   }

   public int[] cooldownsCopy() {
      return (int[])this.cooldowns.clone();
   }

   public int getProgress(String key) {
      return (Integer)this.progress.getOrDefault(key, 0);
   }

   public int addProgress(String key, int amount) {
      return (Integer)this.progress.merge(key, amount, Integer::sum);
   }

   public void resetProgress(String key) {
      if (this.progress.remove(key) != null) {
         this.dirty = true;
      }
   }

   public Map<String, Integer> progressView() {
      return Collections.unmodifiableMap(this.progress);
   }

   public void markDirty() {
      this.dirty = true;
   }

   public void tick(boolean manaSurge) {
      float max = this.getMaxMana();
      double regen = Config.get().manaRegenPerSecond
         * Config.get().manaRegenMultiplier
         * (manaSurge ? Config.get().manaPotionRegenMultiplier : 1.0);
      if (this.getMana() < max) {
         this.setMana(this.getMana() + (float)(regen / 20.0));
      } else if (this.mana > max) {
         this.setMana(max);
      }

      for (int i = 0; i < this.cooldowns.length; i++) {
         if (this.cooldowns[i] > 0) {
            this.cooldowns[i]--;
         }
      }

      if (this.wardTicks > 0 && --this.wardTicks == 0 && this.wardCharges > 0) {
         this.wardCharges = 0;
         this.dirty = true;
      }
   }

   public boolean pollSync() {
      if (this.syncDelay > 0) {
         this.syncDelay--;
      }

      int shownMana = (int)this.getMana();
      // Enquanto ha tempos de espera, o grimorio precisa de os ver a descer.
      if (this.syncDelay == 0 && Arrays.stream(this.cooldowns).anyMatch(c -> c > 0)) {
         this.dirty = true;
      }
      if (!this.dirty && (this.syncDelay != 0 || shownMana == this.lastSyncedMana)) {
         return false;
      }

      this.dirty = false;
      this.syncDelay = 10;
      this.lastSyncedMana = shownMana;
      return true;
   }

   public void copyFrom(PlayerMagic other, boolean wasDeath) {
      this.awakened = other.awakened;
      this.mana = other.mana;
      this.unlocked.clear();
      this.unlocked.addAll(other.unlocked);
      this.progress.clear();
      this.progress.putAll(other.progress);
      this.manaUpgrades = other.manaUpgrades;
      this.cooldownUpgrades = other.cooldownUpgrades;
      this.waypoints.clear();
      this.waypoints.addAll(other.waypoints);
      this.pointA = other.pointA;
      this.pointB = other.pointB;
      if (wasDeath) {
         this.progress.remove("burn_ticks");
         this.progress.remove("lava_ticks");
         this.progress.remove("shadow_ticks");
      } else {
         System.arraycopy(other.cooldowns, 0, this.cooldowns, 0, this.cooldowns.length);
      }

      this.dirty = true;
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putBoolean("Awakened", this.awakened);
      tag.putFloat("Mana", this.getMana());
      ListTag spells = new ListTag();
      for (Spell spell : this.unlocked) {
         spells.add(StringTag.valueOf(spell.id()));
      }
      tag.put("Unlocked", spells);
      CompoundTag cds = new CompoundTag();
      for (Spell spell : Spell.values()) {
         if (this.cooldowns[spell.ordinal()] > 0) {
            cds.putInt(spell.id(), this.cooldowns[spell.ordinal()]);
         }
      }
      tag.put("Cooldowns", cds);
      CompoundTag prog = new CompoundTag();
      this.progress.forEach(prog::putInt);
      tag.put("Progress", prog);
      tag.putInt("ManaUpgrades", this.manaUpgrades);
      tag.putInt("CooldownUpgrades", this.cooldownUpgrades);
      tag.putInt("PointA", this.pointA);
      tag.putInt("PointB", this.pointB);
      ListTag points = new ListTag();
      this.waypoints.forEach(point -> points.add(point.save()));
      tag.put("Waypoints", points);
      return tag;
   }

   public void load(CompoundTag tag) {
      this.awakened = tag.getBooleanOr("Awakened", false);
      this.mana = tag.getFloatOr("Mana", -1.0F);
      this.unlocked.clear();
      ListTag spells = tag.getListOrEmpty("Unlocked");
      for (int i = 0; i < spells.size(); i++) {
         Spell spell = Spell.byId(spells.getStringOr(i, ""));
         if (spell != null) {
            this.unlocked.add(spell);
         }
      }
      Arrays.fill(this.cooldowns, 0);
      CompoundTag cds = tag.getCompoundOrEmpty("Cooldowns");
      for (Spell spell : Spell.values()) {
         this.cooldowns[spell.ordinal()] = cds.getIntOr(spell.id(), 0);
      }
      this.progress.clear();
      CompoundTag prog = tag.getCompoundOrEmpty("Progress");
      for (String key : prog.keySet()) {
         this.progress.put(key, prog.getIntOr(key, 0));
      }
      this.manaUpgrades = tag.getIntOr("ManaUpgrades", 0);
      this.cooldownUpgrades = tag.getIntOr("CooldownUpgrades", 0);
      this.pointA = tag.getIntOr("PointA", -1);
      this.pointB = tag.getIntOr("PointB", -1);
      this.waypoints.clear();
      ListTag points = tag.getListOrEmpty("Waypoints");
      for (int i = 0; i < points.size(); i++) {
         this.waypoints.add(Waypoint.load(points.getCompoundOrEmpty(i)));
      }
      this.dirty = true;
   }

   public static PlayerMagic fromTag(CompoundTag tag) {
      PlayerMagic magic = new PlayerMagic();
      magic.load(tag);
      return magic;
   }
}
