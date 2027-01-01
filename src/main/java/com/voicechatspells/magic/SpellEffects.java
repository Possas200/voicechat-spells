package com.voicechatspells.magic;

import com.voicechatspells.registry.ModItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SpellEffects {
   public static final String SPIRIT_TAG = "voicechat_spells_spirit";
   public static final String SPIRIT_EXPIRE_KEY = "voicechat_spells_expire";
   public static final String METEOR_TAG = "voicechat_spells_meteor";
   public static final String FROZEN_TAG = "voicechat_spells_frozen";
   public static final String UNFREEZE_KEY = "voicechat_spells_unfreeze";
   public static final String POLYMORPH_TAG = "voicechat_spells_polymorph";
   public static final String POLYMORPH_DATA_KEY = "voicechat_spells_original";
   public static final String POLYMORPH_UNTIL_KEY = "voicechat_spells_polymorph_until";
   public static final String FROZEN_POS_KEY = "voicechat_spells_frozen_pos";
   public static final String OWNER_KEY = "voicechat_spells_owner";
   private static final double TIME_STOP_FX_RANGE = 32.0;

   private SpellEffects() {
   }

   public static boolean cast(Spell spell, ServerPlayer player, float power) {
      return cast(spell, player, power, "");
   }

   public static boolean cast(Spell spell, ServerPlayer player, float power, String variant) {
      return switch (spell) {
         case MAGIC_MISSILE -> magicMissile(player, power);
         case FEATHER_FALL -> featherFall(player, power);
         case SWIFTNESS -> swiftness(player, power);
         case FIRE_BALL -> fireBall(player, power);
         case TELEKINESIS -> telekinesis(player, power);
         case VERDANT_BLOOM -> verdantBloom(player, power);
         case MEND -> mend(player, power);
         case VENOM_CLOUD -> venomCloud(player, power);
         case GUST -> gust(player, power);
         case POLYMORPH -> polymorph(player, power, variant);
         case FROST_NOVA -> frostNova(player, power);
         case CALL_THE_PACK -> callThePack(player, power);
         case TIDAL_BLESSING -> tidalBlessing(player, power);
         case ARCANE_WARD -> arcaneWard(player, power);
         case VANISH -> vanish(player, power);
         case EARTHQUAKE -> earthquake(player, power);
         case IRON_SKIN -> ironSkin(player, power);
         case JARONA -> jarona(player, power);
         case LIFE_DRAIN -> lifeDrain(player, power);
         case IRON_GUARDIAN -> ironGuardian(player, power);
         case ARCANE_BARRAGE -> arcaneBarrage(player, power);
         case SHADOW_STEP -> shadowStep(player, power);
         case WEATHER_CALL -> weatherCall(player, power);
         case THUNDER_STRIKE -> thunderStrike(player, power);
         case DRAGON_SKIN -> dragonSkin(player, power);
         case TIME_STOP -> timeStop(player, power);
         case RECALL -> recall(player, power);
         case SONIC_BOOM -> sonicBoom(player, power);
         case METEOR_STORM -> meteorStorm(player, power);
         case KAMEHAMEHA -> kamehameha(player, power);
         case FUS_RO_DAH -> fusRoDah(player, power);
         case EXPELLIARMUS -> expelliarmus(player, power);
         case SHALL_NOT_PASS -> shallNotPass(player, power);
         case UNLIMITED_POWER -> unlimitedPower(player, power);
         case BARREL_ROLL -> barrelRoll(player, power);
         case HEY_LISTEN -> heyListen(player, power);
         case I_AM_GROOT -> iAmGroot(player, power);
         case INFINITY_AND_BEYOND -> infinityAndBeyond(player, power);
         case FALCON_PUNCH -> falconPunch(player, power);
         case ARCANE_SHELTER -> UtilitySpells.shelter(player);
         case FRIEND_GATE -> UtilitySpells.friendGate(player, power);
         case STAIRWAY -> NewSpells.stairway(player);
         case FROST_WALK -> NewSpells.frostWalk(player, power);
         case STRENGTH -> NewSpells.strength(player, power);
         case NIGHT_SIGHT -> NewSpells.nightSight(player, power);
         case CLEANSE -> NewSpells.cleanse(player);
         case GRAND_TELEPORT -> Portals.grandTeleport(player, power);
         case TWIN_GATES -> Portals.twinGates(player, power);
         case ONE_WAY_GATE -> Portals.oneWay(player, power);
         case VEIN_MINING -> MiningSpells.veinMine(player, false);
         case TREE_FELLING -> MiningSpells.fellTrees(player, false);
         case ARCHMAGIC_VEIN_MINING -> MiningSpells.veinMine(player, true);
         case ARCHMAGIC_TREE_FELLING -> MiningSpells.fellTrees(player, true);
         case SINGULARITY -> Archmagic.singularity(player, power);
         case APOCALYPSE -> Archmagic.apocalypse(player, power);
         case JUDGEMENT -> Archmagic.judgement(player, power);
         case ABSOLUTE_ZERO -> Archmagic.absoluteZero(player, power);
         case BLACK_HOLE -> Archmagic.blackHole(player, power);
         case EXCALIBUR -> Archmagic.excalibur(player, power);
         case SANCTUARY -> Archmagic.sanctuary(player, power);
         case CHRONOS -> Archmagic.chronos(player, power);
         case ROYAL_CASTLE -> Castle.build(player);
         case DAYBREAK -> NewSpells.setTime(player, Spell.DAYBREAK, "day");
         case NIGHTFALL -> NewSpells.setTime(player, Spell.NIGHTFALL, "night");
      };
   }

   private static boolean magicMissile(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      LivingEntity target = Homing.aim(player, 40.0);
      SpellFx.send(level, SpellFx.Kind.MISSILE, wandTip(player), target != null ? wandTip(player).add(player.getLookAngle()) : rayEnd(player, 32.0),
            power, 0, null);
      if (target != null) {
         Homing.bolt(player, target, wandTip(player), 1.4, ParticleTypes.WITCH, () -> {
            Vec3 push = target.position().subtract(player.position()).normalize();
            strike(player, target, 6.0F * power);
            target.knockback(0.35 * power, -push.x, -push.z, magicDamage(player), 1.0F);
            SpellFx.impact(level, target.getBoundingBox().getCenter(), Spell.MAGIC_MISSILE.color());
         });
      }
      return true;
   }

   private static boolean featherFall(ServerPlayer player, float power) {
      player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, (int)(400.0F * power), 0));
      Vec3 motion = player.getDeltaMovement();
      if (!player.onGround() && motion.y < 0.0) {
         player.setDeltaMovement(motion.x, 0.05, motion.z);
         sync(player);
      }

      player.resetFallDistance();
      SpellFx.send(player.level(), SpellFx.Kind.FEATHER_FALL, player.position(), power, 0, player);
      return true;
   }

   private static boolean fireBall(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      Vec3 look = player.getLookAngle();
      int count = power > 1.0F ? 3 : 1;

      for (int i = 0; i < count; i++) {
         float spread = i == 0 ? 0.0F : (i == 1 ? 0.2F : -0.2F);
         Vec3 dir = look.yRot(spread);
         SmallFireball fireball = new SmallFireball(level, player, dir.scale(1.3));
         fireball.setPos(player.getX() + dir.x, player.getEyeY() - 0.2 + dir.y, player.getZ() + dir.z);
         fireball.setDeltaMovement(dir.scale(1.3));
         level.addFreshEntity(fireball);
         LivingEntity seek = Homing.aim(player, 40.0);
         if (seek != null) {
            Homing.steer(fireball, seek, 1.3);
         }
      }

      SpellFx.send(level, SpellFx.Kind.FIRE_BALL, player.getEyePosition().add(look).add(0.0, -0.2, 0.0), look, power, count, player);
      return true;
   }

   private static boolean mend(ServerPlayer player, float power) {
      if (player.getHealth() >= player.getMaxHealth() && !player.isOnFire()) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.full_health").withStyle(ChatFormatting.GRAY));
         return false;
      } else {
         player.heal(8.0F * power);
         player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, (int)(100.0F * power), 0));
         player.clearFire();
         SpellFx.send(player.level(), SpellFx.Kind.MEND, player.position(), power, 0, player);
         return true;
      }
   }

   private static boolean gust(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      Vec3 look = player.getLookAngle();
      Vec3 eye = player.getEyePosition();
      if (player.getXRot() > 60.0F) {
         Vec3 motion = player.getDeltaMovement();
         player.setDeltaMovement(motion.x, 1.0 * Math.sqrt(power) + 0.1, motion.z);
         sync(player);
         player.resetFallDistance();
         SpellFx.send(level, SpellFx.Kind.GUST_JUMP, player.position(), power, 0, player);
         return true;
      }

      double range = 8.0F * power;

      for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(range), e -> e.isAlive() && !e.isSpectator())) {
         Vec3 toEntity = entity.position().add(0.0, entity.getBbHeight() / 2.0F, 0.0).subtract(eye);
         double distance = toEntity.length();
         if (!(distance > range) && !(distance < 0.01) && !(toEntity.normalize().dot(look) < 0.55)) {
            if (entity instanceof Projectile projectile) {
               projectile.setDeltaMovement(look.scale(1.6));
               projectile.setOwner(player);

               sync(projectile);
            } else {
               if (entity instanceof LivingEntity living) {
                  if (isAlly(player, living)) {
                     continue;
                  }

                  if (!(living instanceof ArmorStand)) {
                     strike(player, living, 2.0F * power);
                  }
               }

               double strength = (1.0 - distance / range) * 1.6 * power + 0.6;
               entity.setDeltaMovement(
                  entity.getDeltaMovement().add(look.x * strength, Math.max(0.35, look.y * strength * 0.5 + 0.3), look.z * strength)
               );
               sync(entity);
            }
         }
      }

      SpellFx.send(level, SpellFx.Kind.GUST, eye, look, power, 0, player);
      return true;
   }

   private static boolean frostNova(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      double radius = power > 1.0F ? 8.0 : 6.0;
      int duration = (int)(100.0F * power);

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class,
         player.getBoundingBox().inflate(radius, 3.0, radius),
         e -> e != player && e.isAlive() && !isAlly(player, e) && !(e instanceof ArmorStand)
      )) {
         if (!(target.distanceToSqr(player) > radius * radius)) {
            strike(player, target, 4.0F * power);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 3));
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + duration));
         }
      }

      BlockPos center = player.blockPosition();
      int r = (int)radius;
      RandomSource random = player.getRandom();

      for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 0, r))) {
         if (!(pos.distSqr(center) > radius * radius)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.WATER) && state.getFluidState().isSource() && level.getBlockState(pos.above()).isAir()) {
               BlockPos immutable = pos.immutable();
               level.setBlockAndUpdate(immutable, Blocks.FROSTED_ICE.defaultBlockState());
               level.scheduleTick(immutable, Blocks.FROSTED_ICE, Mth.nextInt(random, 60, 120));
            }
         }
      }

      SpellFx.send(level, SpellFx.Kind.FROST_NOVA, player.position(), power, r, player);
      return true;
   }

   private static boolean callThePack(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      int count = power > 1.0F ? 5 : 3;
      long expireAt = level.getGameTime() + 600L;

      for (int i = 0; i < count; i++) {
         Wolf wolf = (Wolf)EntityTypes.WOLF.create(level, EntitySpawnReason.MOB_SUMMONED);
         if (wolf != null) {
            double angle = (Math.PI * 2) * i / count;
            Vec3 pos = player.position().add(Math.cos(angle) * 2.0, 0.0, Math.sin(angle) * 2.0);
            wolf.snapTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
            if (!level.noCollision(wolf)) {
               wolf.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
            }

            wolf.setTame(true, true);
            wolf.setOwner(player);
            SpellData.of(wolf).store("voicechat_spells_owner", UUIDUtil.CODEC, player.getUUID());
            wolf.setHealth(wolf.getMaxHealth());
            wolf.setCustomName(Component.translatable("entity.voicechat_spells.spirit_wolf").withStyle(ChatFormatting.AQUA));
            wolf.addTag("voicechat_spells_spirit");
            SpellData.of(wolf).putLong("voicechat_spells_expire", expireAt);
            wolf.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 1));
            wolf.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 1));
            level.addFreshEntity(wolf);
            MagicEvents.track(wolf);
            SpellFx.send(level, SpellFx.Kind.SUMMON_SPIRIT, wolf.position(), power, i, null);
         }
      }

      return true;
   }

   private static boolean earthquake(ServerPlayer player, float power) {
      if (!player.onGround()) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.not_on_ground").withStyle(ChatFormatting.GRAY));
         return false;
      }

      ServerLevel level = player.level();
      double radius = power > 1.0F ? 9.0 : 7.0;

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class,
         player.getBoundingBox().inflate(radius, 2.0, radius),
         e -> e != player && e.isAlive() && e.onGround() && !isAlly(player, e) && !(e instanceof ArmorStand)
      )) {
         double distance = target.distanceTo(player);
         if (!(distance > radius)) {
            strike(player, target, 7.0F * power);
            Vec3 away = target.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() > 1.0E-4 ? away.normalize() : Vec3.ZERO;
            target.setDeltaMovement(target.getDeltaMovement().add(away.x * 0.4, 0.75, away.z * 0.4));
            sync(target);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
         }
      }

      SpellFx.send(level, SpellFx.Kind.EARTHQUAKE, player.position(), power, (int)radius, player);
      return true;
   }

   private static boolean ironSkin(ServerPlayer player, float power) {
      int duration = (int)(300.0F * power);
      player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, duration, 1));
      player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration, 1));
      SpellFx.send(player.level(), SpellFx.Kind.IRON_SKIN, player.position(), power, 0, player);
      return true;
   }

   private static boolean shadowStep(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      double range = 16.0F * power;
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getLookAngle();
      BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
      Vec3 destination = null;
      if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() != Direction.UP && hit.getDirection() != Direction.DOWN) {
         Direction into = hit.getDirection().getOpposite();
         BlockPos wall = hit.getBlockPos();
         Vec3 behind = Vec3.atBottomCenterOf(wall.relative(into));
         for (int dy = 0; dy >= -1 && destination == null; dy--) {
            Vec3 feet = new Vec3(behind.x, wall.getY() + dy, behind.z);
            if (fits(player, feet)) {
               destination = feet;
            }
         }
      }
      if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP && fits(player, hit.getLocation())) {
         destination = hit.getLocation();
      }

      if (destination == null) {
         double distance = hit.getType() == HitResult.Type.MISS ? range : hit.getLocation().distanceTo(eye) - 0.5;

         for (double d = distance; d > 1.0 && destination == null; d -= 0.5) {
            Vec3 point = eye.add(look.scale(d));

            for (double dy : new double[]{-player.getEyeHeight(), -1.0, -0.5, 0.0}) {
               Vec3 feet = point.add(0.0, dy, 0.0);
               if (fits(player, feet)) {
                  destination = feet;
                  break;
               }
            }
         }
      }

      if (destination == null) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_room").withStyle(ChatFormatting.GRAY));
         return false;
      }

      Vec3 origin = player.position();
      if (player.isPassenger()) {
         player.stopRiding();
      }

      player.teleportTo(destination.x, destination.y, destination.z);
      player.resetFallDistance();
      SpellFx.send(level, SpellFx.Kind.SHADOW_STEP, origin, destination, power, 0, player);
      return true;
   }

   private static boolean thunderStrike(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      LivingEntity marked = Homing.aim(player, 48.0);
      Vec3 target = marked != null ? marked.position() : findTargetPoint(player, 48.0);
      if (target == null) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_target").withStyle(ChatFormatting.GRAY));
         return false;
      }

      int bolts = power > 1.0F ? 3 : 1;
      RandomSource random = player.getRandom();

      for (int i = 0; i < bolts; i++) {
         LightningBolt bolt = (LightningBolt)EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.MOB_SUMMONED);
         if (bolt != null) {
            Vec3 at = i == 0 ? target : target.add((random.nextDouble() - 0.5) * 6.0, 0.0, (random.nextDouble() - 0.5) * 6.0);
            bolt.snapTo(at);
            bolt.setCause(player);
            level.addFreshEntity(bolt);
         }
      }

      SpellFx.send(level, SpellFx.Kind.THUNDER_STRIKE, wandTip(player), target, power, bolts, player);
      return true;
   }

   private static boolean recall(final ServerPlayer player, float power) {
      final int channelTicks = power > 1.0F ? 30 : 60;
      final Vec3 start = player.position();
      SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.recall_start").withStyle(ChatFormatting.LIGHT_PURPLE));
      SpellFx.send(player.level(), SpellFx.Kind.RECALL_CHANNEL, start, power, channelTicks, player);
      ServerScheduler.add(new ServerScheduler.Task() {
         private int ticks;
         private float lastHealth = player.getHealth();

         @Override
         public boolean tick() {
            if (!player.isRemoved() && player.isAlive()) {
               if (!(player.position().distanceToSqr(start) > 1.0) && !(player.getHealth() < this.lastHealth - 0.01F)) {
                  this.lastHealth = player.getHealth();
                  if (++this.ticks >= channelTicks) {
                     SpellEffects.teleportHome(player);
                     return true;
                  } else {
                     return false;
                  }
               } else {
                  SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.recall_interrupted").withStyle(ChatFormatting.RED));
                  SpellFx.send(player.level(), SpellFx.Kind.RECALL_CANCEL, player.position(), 1.0F, 0, player);
                  return true;
               }
            } else {
               return true;
            }
         }
      });
      return true;
   }

   private static boolean meteorStorm(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      LivingEntity marked = Homing.aim(player, 64.0);
      Vec3 target = marked != null ? marked.position() : findTargetPoint(player, 64.0);
      if (target == null) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_target").withStyle(ChatFormatting.GRAY));
         return false;
      }

      int meteors = power > 1.0F ? 12 : 8;
      RandomSource random = player.getRandom();
      SpellFx.send(level, SpellFx.Kind.METEOR_MARK, target, player.position(), power, meteors, player);

      for (int i = 0; i < meteors; i++) {
         ServerScheduler.schedule(10 + i * 4, () -> {
            if (!player.isRemoved()) {
               Vec3 spawn = target.add((random.nextDouble() - 0.5) * 12.0, 30.0 + random.nextDouble() * 8.0, (random.nextDouble() - 0.5) * 12.0);
               LargeFireball meteor = new LargeFireball(level, player, new Vec3(0.0, -1.0, 0.0), 2);
               meteor.setPos(spawn.x, spawn.y, spawn.z);
               meteor.setDeltaMovement((random.nextDouble() - 0.5) * 0.2, -1.6, (random.nextDouble() - 0.5) * 0.2);
               meteor.addTag("voicechat_spells_meteor");
               level.addFreshEntity(meteor);
            }
         });
      }

      return true;
   }

   private static boolean swiftness(ServerPlayer player, float power) {
      int duration = (int)(400.0F * power);
      player.addEffect(new MobEffectInstance(MobEffects.SPEED, duration, 2));
      player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, duration, 1));
      SpellFx.send(player.level(), SpellFx.Kind.SWIFTNESS, player.position(), power, 0, player);
      return true;
   }

   private static boolean telekinesis(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      Vec3 eye = player.getEyePosition();
      Entity target = findEntityOnRay(
         player,
         eye,
         rayEnd(player, 32.0),
         0.5,
         Entity.class,
         e -> e.isAlive()
            && !e.isSpectator()
            && !(e instanceof EnderDragonPart)
            && !e.getType().builtInRegistryHolder().is(ConventionalEntityTypeTags.BOSSES)
            && !(e instanceof Player other && !player.canHarmPlayer(other))
      );
      if (target == null) {
         target = Homing.aim(player, 32.0);
      }
      if (target == null) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_target").withStyle(ChatFormatting.GRAY));
         return false;
      }

      if (target.isPassenger()) {
         target = target.getRootVehicle();
      }

      Vec3 toCaster = eye.subtract(target.position());
      double distance = toCaster.length();
      double speed = Math.min(2.5, 0.4 + distance * 0.1) * power;
      target.setDeltaMovement(toCaster.normalize().scale(speed).add(0.0, 0.25 + Math.min(0.4, distance * 0.02), 0.0));
      sync(target);
      SpellFx.send(level, SpellFx.Kind.TELEKINESIS, target.getBoundingBox().getCenter(), wandTip(player), power, 0, target);
      return true;
   }

   private static boolean verdantBloom(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      int radius = power > 1.0F ? 6 : 4;
      BlockPos center = player.blockPosition();
      int grown = 0;

      for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius))) {
         if (!(pos.distSqr(center) > (radius + 0.5) * (radius + 0.5))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock
               && !state.is(Blocks.GRASS_BLOCK)
               && !state.is(Blocks.MOSS_BLOCK)
               && !state.is(Blocks.ROOTED_DIRT)
               && !state.is(BlockTags.FLOWERS)) {
               BlockPos immutable = pos.immutable();
               boolean grew = false;
               for (int i = 0; i < 5; i++) {
                  grew |= BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, immutable);
               }
               if (grew) {
                  level.levelEvent(1505, immutable, 0);
                  grown++;
               }
            }
         }
      }

      if (grown == 0) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.nothing_to_grow").withStyle(ChatFormatting.GRAY));
         return false;
      } else {
         SpellFx.send(level, SpellFx.Kind.VERDANT_BLOOM, player.position(), power, radius, player);
         return true;
      }
   }

   private static boolean venomCloud(final ServerPlayer player, float power) {
      final ServerLevel level = player.level();
      final LivingEntity marked = Homing.aim(player, 32.0);
      final Vec3 target = marked != null ? marked.position() : findTargetPoint(player, 32.0);
      if (target == null) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_target").withStyle(ChatFormatting.GRAY));
         return false;
      } else {
         final float radius = power > 1.0F ? 4.5F : 3.0F;
         final int duration = 200;
         final AreaEffectCloud cloud = new AreaEffectCloud(level, target.x, target.y, target.z);
         cloud.setOwner(player);
         cloud.setRadius(radius);
         cloud.setDuration(duration);
         cloud.setWaitTime(0);
         
         level.addFreshEntity(cloud);
         ServerScheduler.add(
            new ServerScheduler.Task() {
               private int ticks;

               @Override
               public boolean tick() {
                  if (this.ticks % 20 == 0) {
                     AABB area = new AABB(target, target).inflate(radius, 1.5, radius).expandTowards(0.0, 1.0, 0.0);

                     for (LivingEntity victim : level.getEntitiesOfClass(
                        LivingEntity.class,
                        area,
                        e -> e.isAlive()
                           && !(e instanceof ArmorStand)
                           && e.position().subtract(target).horizontalDistanceSqr() <= radius * radius
                           && !SpellEffects.isAlly(player, e)
                     )) {
                        victim.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), player);
                        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0), player);
                     }
                  }

                  return ++this.ticks >= duration || !cloud.isAlive();
               }
            }
         );
         SpellFx.send(level, SpellFx.Kind.VENOM_CLOUD, wandTip(player), target, power, Math.round(radius * 10.0F), player);
         return true;
      }
   }

   private static boolean polymorph(ServerPlayer player, float power, String variant) {
      ServerLevel level = player.level();
      String form = variant.isEmpty() ? "chicken" : variant;
      Mob target = Homing.aim(player, 32.0, Mob.class, e -> !BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals(form)
            && !e.getType().builtInRegistryHolder().is(ConventionalEntityTypeTags.BOSSES)
            && !e.entityTags().contains("voicechat_spells_polymorph")
            && e.getMaxHealth() <= 100.0F);
      if (target == null) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_polymorph_target").withStyle(ChatFormatting.GRAY));
         return false;
      } else {
         target.ejectPassengers();
         target.stopRiding();
         TagValueOutput original = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
         Mob transformed = switch (variant) {
            case "cow" -> EntityTypes.COW.create(level, EntitySpawnReason.MOB_SUMMONED);
            case "pig" -> EntityTypes.PIG.create(level, EntitySpawnReason.MOB_SUMMONED);
            case "sheep" -> EntityTypes.SHEEP.create(level, EntitySpawnReason.MOB_SUMMONED);
            case "horse" -> EntityTypes.HORSE.create(level, EntitySpawnReason.MOB_SUMMONED);
            default -> EntityTypes.CHICKEN.create(level, EntitySpawnReason.MOB_SUMMONED);
         };
         if (transformed != null && target.save(original)) {
            transformed.snapTo(target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
            transformed.setCustomName(Component.translatable("entity.voicechat_spells.polymorphed", target.getName()).withStyle(ChatFormatting.YELLOW));
            transformed.setPersistenceRequired();
            transformed.addTag("voicechat_spells_polymorph");
            SpellData.of(transformed).put("voicechat_spells_original", original.buildResult());
            SpellData.of(transformed).putString("voicechat_spells_type", BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
            SpellData.of(transformed).putLong("voicechat_spells_polymorph_until", level.getGameTime() + (long)(400.0F * power));
            target.discard();
            level.addFreshEntity(transformed);
            MagicEvents.track(transformed);
            SpellFx.send(level, SpellFx.Kind.POLYMORPH, transformed.position(), wandTip(player), power, 0, player);
            return true;
         } else {
            return false;
         }
      }
   }

   private static boolean tidalBlessing(ServerPlayer player, float power) {
      int duration = (int)(1200.0F * power);
      player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, duration, 0));
      player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, duration, 0));
      player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, duration, 0));
      SpellFx.send(player.level(), SpellFx.Kind.TIDAL_BLESSING, player.position(), power, player.isInWater() ? 1 : 0, player);
      return true;
   }

   private static boolean arcaneWard(ServerPlayer player, float power) {
      int charges = power > 1.0F ? 5 : 3;
      Magic.get(player).setWard(charges, 600);
      SpellFx.send(player.level(), SpellFx.Kind.ARCANE_WARD, player.getBoundingBox().getCenter(), power, charges, player);
      return true;
   }

   private static boolean vanish(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, (int)(400.0F * power), 0, false, false, true));

      for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0))) {
         if (mob.getTarget() == player) {
            mob.setTarget(null);
         }

         if (mob instanceof NeutralMob neutral && mob.getTarget() == null) {
            neutral.stopBeingAngry();
         }
      }

      SpellFx.send(level, SpellFx.Kind.VANISH, player.position(), power, 0, player);
      return true;
   }

   private static boolean lifeDrain(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      Vec3 eye = player.getEyePosition();
      LivingEntity target = Homing.aim(player, 32.0);
      if (target == null) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_target").withStyle(ChatFormatting.GRAY));
         return false;
      }

      float before = target.getHealth();
      strike(player, target, 5.0F * power);
      float drained = Math.max(0.0F, before - Math.max(0.0F, target.getHealth()));
      if (drained > 0.0F) {
         player.heal(drained);
      }

      SpellFx.send(level, SpellFx.Kind.LIFE_DRAIN, target.getBoundingBox().getCenter(), player.position().add(0.0, 1.1, 0.0), power, 0, player);
      return true;
   }

   private static boolean ironGuardian(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      IronGolem golem = (IronGolem)EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.MOB_SUMMONED);
      if (golem == null) {
         return false;
      }

      Vec3 forward = player.getLookAngle().multiply(1.0, 0.0, 1.0);
      forward = forward.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : forward.normalize();
      Vec3 pos = player.position().add(forward.scale(2.5));
      golem.snapTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
      if (!level.noCollision(golem)) {
         golem.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
      }

      if (!level.noCollision(golem)) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_room").withStyle(ChatFormatting.GRAY));
         return false;
      } else {
         int lifetime = (int)(900.0F * power);
         golem.setPlayerCreated(false);
         golem.setCustomName(Component.translatable("entity.voicechat_spells.iron_guardian").withStyle(ChatFormatting.AQUA));
         golem.addTag("voicechat_spells_spirit");
         SpellData.of(golem).putLong("voicechat_spells_expire", level.getGameTime() + lifetime);
         SpellData.of(golem).store("voicechat_spells_owner", UUIDUtil.CODEC, player.getUUID());
         golem.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, lifetime, 0));
         level.addFreshEntity(golem);
         MagicEvents.track(golem);
         SpellFx.send(level, SpellFx.Kind.IRON_GUARDIAN, golem.position(), power, 0, null);
         return true;
      }
   }

   private static boolean arcaneBarrage(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      double range = 20.0;
      List<LivingEntity> targets = level.getEntitiesOfClass(
         LivingEntity.class,
         player.getBoundingBox().inflate(range),
         e -> e != player
            && e.isAlive()
            && !isAlly(player, e)
            && !(e instanceof ArmorStand)
            && isFoe(player, e)
            && e.distanceToSqr(player) <= range * range
            && player.hasLineOfSight(e)
      );
      if (targets.isEmpty()) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_enemies").withStyle(ChatFormatting.GRAY));
         return false;
      }

      targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
      int count = Math.min(power > 1.0F ? 8 : 5, targets.size());

      for (int i = 0; i < count; i++) {
         LivingEntity target = targets.get(i);
         int bolt = i;
         ServerScheduler.schedule(i * 3, () -> {
            if (target.isAlive() && !player.isRemoved() && target.level() == level) {
               strike(player, target, 5.0F * power);
               SpellFx.send(level, SpellFx.Kind.BARRAGE_BOLT, wandTip(player), target.getBoundingBox().getCenter(), power, bolt, player);
            }
         });
      }

      return true;
   }

   private static boolean weatherCall(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      if (level.dimension() != Level.OVERWORLD) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_sky").withStyle(ChatFormatting.GRAY));
         return false;
      }

      int mode;
      if (level.isRaining()) {
         level.getServer().setWeatherParameters(12000, 0, false, false);
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.weather_clear").withStyle(ChatFormatting.YELLOW));
         mode = 0;
      } else {
         boolean storm = power > 1.0F;
         level.getServer().setWeatherParameters(0, 6000, true, storm);
         SpellCasting.actionBar(
            player,
            Component.translatable(storm ? "message.voicechat_spells.weather_storm" : "message.voicechat_spells.weather_rain").withStyle(ChatFormatting.AQUA)
         );
         mode = storm ? 2 : 1;
      }

      SpellFx.send(level, SpellFx.Kind.WEATHER_CALL, player.position(), power, mode, player);
      return true;
   }

   private static boolean dragonSkin(ServerPlayer player, float power) {
      player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, (int)(1200.0F * power), 0));
      player.clearFire();
      SpellFx.send(player.level(), SpellFx.Kind.DRAGON_SKIN, player.position(), power, 0, player);
      return true;
   }

   private static boolean timeStop(ServerPlayer player, float power) {
      return freezeArea(player, power, power > 1.0F ? 16.0 : 12.0, (int)(100.0F * power));
   }

   static boolean freezeArea(ServerPlayer player, float power, double radius, int duration) {
      ServerLevel level = player.level();
      long until = level.getGameTime() + duration;
      AABB area = player.getBoundingBox().inflate(radius);
      int frozen = 0;

      for (Mob mob : level.getEntitiesOfClass(
         Mob.class,
         area,
         m -> m.isAlive() && !m.isNoAi() && !isAlly(player, m) && !m.getType().builtInRegistryHolder().is(ConventionalEntityTypeTags.BOSSES) && m.distanceToSqr(player) <= radius * radius
      )) {
         mob.setNoAi(true);
         mob.setDeltaMovement(Vec3.ZERO);
         mob.addTag("voicechat_spells_frozen");
         MagicEvents.track(mob);
         SpellData.of(mob).putLong("voicechat_spells_unfreeze", until);
         frozen++;
      }

      for (ServerPlayer victim : level.getEntitiesOfClass(
         ServerPlayer.class, area, p -> p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild && !isAlly(player, p) && p.distanceToSqr(player) <= radius * radius
      )) {
         freezePlayer(victim, until, duration);
         frozen++;
      }

      List<Projectile> projectiles = level.getEntitiesOfClass(
         Projectile.class, area, p -> p.isAlive() && !p.isNoGravity() && p.getOwner() != player && p.getDeltaMovement().lengthSqr() > 0.01
      );
      List<Vec3> saved = new ArrayList<>();
      for (Projectile projectile : projectiles) {
         saved.add(projectile.getDeltaMovement());
         projectile.setNoGravity(true);
         projectile.setDeltaMovement(Vec3.ZERO);
         projectile.needsSync = true;
      }
      if (!projectiles.isEmpty()) {
         ServerScheduler.schedule(duration, () -> {
            for (int i = 0; i < projectiles.size(); i++) {
               Projectile projectile = projectiles.get(i);
               if (projectile.isAlive()) {
                  projectile.setNoGravity(false);
                  projectile.setDeltaMovement(saved.get(i));
                  projectile.needsSync = true;
               }
            }
         });
      }

      if (frozen == 0 && projectiles.isEmpty()) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.nothing_to_freeze").withStyle(ChatFormatting.GRAY));
         return false;
      }

      SpellFx.send(level, SpellFx.Kind.TIME_STOP, player.position(), new Vec3(duration, radius, 0.0), power, frozen, player);
      return true;
   }

   private static boolean sonicBoom(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      double range = power > 1.0F ? 30.0 : 20.0;
      Vec3 eye = player.getEyePosition();
      LivingEntity marked = Homing.aim(player, range);
      Vec3 look = marked != null ? marked.getBoundingBox().getCenter().subtract(eye).normalize() : player.getLookAngle();
      Vec3 end = eye.add(look.scale(range));

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class, new AABB(eye, end).inflate(1.5), e -> e != player && e.isAlive() && !isAlly(player, e) && !(e instanceof ArmorStand)
      )) {
         AABB box = target.getBoundingBox().inflate(0.8);
         if (box.contains(eye) || !box.clip(eye, end).isEmpty()) {
            hurt(target, player.damageSources().sonicBoom(player), 10.0F * power);
            double resistance = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            target.push(look.x * 2.0 * resistance, 0.4 * resistance, look.z * 2.0 * resistance);
            sync(target);
         }
      }

      SpellFx.send(level, SpellFx.Kind.SONIC_BOOM, eye, end, power, 0, player);
      return true;
   }

   private static boolean jarona(final ServerPlayer player, final float power) {
      final ServerLevel level = player.level();
      LivingEntity first = Homing.aim(player, 32.0);
      if (first == null) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_target").withStyle(ChatFormatting.GRAY));
         return false;
      }

      final List<LivingEntity> chain = new ArrayList<>();
      chain.add(first);
      level.getEntitiesOfClass(
            LivingEntity.class,
            first.getBoundingBox().inflate(8.0),
            e -> e != first && e != player && e.isAlive() && !isAlly(player, e) && !(e instanceof ArmorStand) && isFoe(player, e)
         )
         .stream()
         .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(first)))
         .limit(power > 1.0F ? 4L : 2L)
         .forEach(chain::add);
      final Vec3 home = player.position();
      final float damage = 7.0F * power;
      if (player.isPassenger()) {
         player.stopRiding();
      }

      SpellFx.send(level, SpellFx.Kind.JARONA_LEAP, home, power, chain.size(), player);
      ServerScheduler.add(new ServerScheduler.Task() {
         private int index;
         private int leapTicks;
         private int pauseTicks;
         private int homeTicks = -1;

         @Override
         public boolean tick() {
            if (!player.isRemoved() && player.isAlive() && player.level() == level) {
               player.resetFallDistance();
               if (this.homeTicks >= 0) {
                  return ++this.homeTicks > 80 || this.homeTicks > 5 && player.onGround();
               }

               if (this.pauseTicks > 0) {
                  this.pauseTicks--;
                  return false;
               }

               while (this.index < chain.size() && !((LivingEntity)chain.get(this.index)).isAlive()) {
                  this.index++;
                  this.leapTicks = 0;
               }

               if (this.index >= chain.size()) {
                  this.springHome();
                  this.homeTicks = 0;
                  return false;
               }

               LivingEntity target = (LivingEntity)chain.get(this.index);
               Vec3 aim = new Vec3(target.getX(), target.getBoundingBox().maxY + 0.2, target.getZ());
               Vec3 toAim = aim.subtract(player.position());
               if (player.getBoundingBox().inflate(0.4).intersects(target.getBoundingBox()) || toAim.length() < 1.2) {
                  this.stomp(target);
                  this.index++;
                  this.leapTicks = 0;
                  this.pauseTicks = 4;
                  return false;
               }

               if (++this.leapTicks > 30) {
                  this.index++;
                  this.leapTicks = 0;
                  return false;
               }

               Vec3 velocity = toAim.normalize().scale(Math.min(1.5, 0.5 + toAim.length() * 0.35));
               if (this.leapTicks <= 3) {
                  velocity = velocity.add(0.0, 0.35, 0.0);
               }

               player.setDeltaMovement(velocity);
               sync(player);
               return false;
            } else {
               return true;
            }
         }

         private void stomp(LivingEntity target) {
            SpellEffects.strike(player, target, damage);
            target.knockback(0.6, player.getX() - target.getX(), player.getZ() - target.getZ(), magicDamage(player), 1.0F);
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x * 0.2, 0.9, motion.z * 0.2);
            sync(player);
            Vec3 top = new Vec3(target.getX(), target.getBoundingBox().maxY, target.getZ());
            SpellFx.send(level, SpellFx.Kind.JARONA_STOMP, top, power, this.index, target);
         }

         private void springHome() {
            Vec3 back = home.subtract(player.position()).multiply(1.0, 0.0, 1.0);
            double distance = back.length();
            double speed = Math.min(1.6, distance / 10.0);
            Vec3 direction = distance > 0.1 ? back.normalize() : Vec3.ZERO;
            player.setDeltaMovement(direction.x * speed, 0.9, direction.z * speed);
            sync(player);
            SpellFx.send(level, SpellFx.Kind.JARONA_HOME, player.position(), power, 0, player);
         }
      });
      return true;
   }

   private static boolean kamehameha(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      int charge = 30;
      player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, charge + 5, 3, false, false, false));
      SpellFx.send(level, SpellFx.Kind.KAMEHAMEHA_CHARGE, player.position(), power, charge, player);
      ServerScheduler.schedule(
         charge,
         () -> {
            if (!player.isRemoved() && player.isAlive() && player.level() == level) {
               Vec3 eye = player.getEyePosition();
               Vec3 look = player.getLookAngle();
               Vec3 end = eye.add(look.scale(power > 1.0F ? 80.0 : 64.0));
               Archmagic.carve(player, eye.add(look.scale(3.0)), end, power > 1.0F ? 3.2 : 2.4);

               for (LivingEntity target : level.getEntitiesOfClass(
                  LivingEntity.class, new AABB(eye, end).inflate(2.0), e -> e != player && e.isAlive() && !isAlly(player, e) && !(e instanceof ArmorStand)
               )) {
                  AABB box = target.getBoundingBox().inflate(1.0);
                  if ((box.contains(eye) || !box.clip(eye, end).isEmpty()) && strike(player, target, 30.0F * power)) {
                     double resistance = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                     target.push(look.x * 1.5 * resistance, 0.35 * resistance, look.z * 1.5 * resistance);
                     sync(target);
                  }
               }

               player.push(-look.x * 0.35, 0.05, -look.z * 0.35);
               sync(player);
               SpellFx.send(level, SpellFx.Kind.KAMEHAMEHA_BEAM, wandTip(player), end, power, 0, player);
            }
         }
      );
      return true;
   }

   private static boolean fusRoDah(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      Vec3 look = player.getLookAngle();
      Vec3 eye = player.getEyePosition();
      double range = power > 1.0F ? 14.0 : 10.0;

      for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(range), e -> e.isAlive() && !e.isSpectator())) {
         Vec3 toEntity = entity.getBoundingBox().getCenter().subtract(eye);
         double distance = toEntity.length();
         if (!(distance > range) && (!(distance > 1.5) || !(toEntity.normalize().dot(look) < 0.5))) {
            double resistance = 1.0;
            if (entity instanceof LivingEntity living) {
               if (isAlly(player, living)) {
                  continue;
               }

               strike(player, living, 2.0F * power);
               living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), player);
               living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), player);
               resistance = 1.0 - 0.5 * living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            }

            double strength = ((1.0 - distance / range) * 2.0 + 1.2) * power * resistance;
            entity.setDeltaMovement(look.x * strength, Math.max(0.5, look.y * strength * 0.5 + 0.55) * resistance, look.z * strength);
            sync(entity);
         }
      }

      SpellFx.send(level, SpellFx.Kind.FUS_RO_DAH, eye, look, power, (int)range, player);
      return true;
   }

   private static boolean expelliarmus(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      LivingEntity target = Homing.aim(player, 32.0);
      if (target == null) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_target").withStyle(ChatFormatting.GRAY));
         return false;
      }

      if (target.isHolding(ModItems.ARCANE_WAND)) {
         SpellCasting.actionBar(
            player, Component.translatable("message.voicechat_spells.expelliarmus_resisted", target.getDisplayName()).withStyle(ChatFormatting.GRAY)
         );
         return false;
      }

      int disarmed = 0;

      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
         ItemStack stack = target.getItemBySlot(slot);
         if (!stack.isEmpty()) {
            target.setItemSlot(slot, ItemStack.EMPTY);
            ItemEntity item = new ItemEntity(level, target.getX(), target.getEyeY() - 0.3, target.getZ(), stack);
            Vec3 toCaster = player.position().subtract(target.position());
            item.setDeltaMovement(toCaster.x / 17.0, 0.42, toCaster.z / 17.0);
            item.setPickUpDelay(30);
            level.addFreshEntity(item);
            disarmed++;
            if (power <= 1.0F) {
               break;
            }
         }
      }

      target.stopUsingItem();
      strike(player, target, 2.0F * power);
      Vec3 look = player.getLookAngle();
      target.knockback(0.5, -look.x, -look.z, magicDamage(player), 1.0F);
      SpellFx.send(level, SpellFx.Kind.EXPELLIARMUS, wandTip(player), target.getBoundingBox().getCenter(), power, disarmed, target);
      return true;
   }

   private static boolean shallNotPass(final ServerPlayer player, float power) {
      final ServerLevel level = player.level();
      final Vec3 forward = horizontalLook(player);
      final Vec3 side = new Vec3(-forward.z, 0.0, forward.x);
      final Vec3 center = player.position().add(forward.scale(3.0));
      final double halfWidth = power > 1.0F ? 6.5 : 4.5;
      final int duration = (int)(160.0F * power);
      final AABB area = new AABB(center, center).inflate(halfWidth + 4.0, 0.0, halfWidth + 4.0).expandTowards(0.0, 6.0, 0.0).expandTowards(0.0, -3.0, 0.0);
      SpellFx.send(level, SpellFx.Kind.SHALL_NOT_PASS, center, forward, power, duration, player);
      ServerScheduler.add(
         new ServerScheduler.Task() {
            private final Map<Integer, Integer> lastBlocked = new HashMap<>();
            private int ticks;

            @Override
            public boolean tick() {
               for (LivingEntity e : level.getEntitiesOfClass(
                  LivingEntity.class, area, ex -> ex.isAlive() && !ex.isSpectator() && !(ex instanceof ArmorStand) && !SpellEffects.isAlly(player, ex)
               )) {
                  Vec3 rel = e.position().subtract(center);
                  double across = rel.dot(forward);
                  if (!(Math.abs(rel.dot(side)) > halfWidth + 0.6)
                     && !(rel.y < -2.5)
                     && !(rel.y > 5.0)
                     && !(across > 1.2)
                     && !(across < -3.0)) {
                     e.setDeltaMovement(forward.x * 0.9, 0.3, forward.z * 0.9);
                     sync(e);
                     Integer last = (Integer)this.lastBlocked.get(e.getId());
                     if (last == null || this.ticks - last >= 10) {
                        this.lastBlocked.put(e.getId(), this.ticks);
                        SpellEffects.strike(player, e, 2.0F);
                        SpellFx.send(level, SpellFx.Kind.PASS_BLOCKED, e.position(), forward, 1.0F, 0, e);
                     }
                  }
               }

               for (Projectile projectile : level.getEntitiesOfClass(
                  Projectile.class,
                  area,
                  p -> p.isAlive() && p.getDeltaMovement().dot(forward) < 0.0 && (p.getOwner() == null || !SpellEffects.isAlly(player, p.getOwner()))
               )) {
                  Vec3 rel = projectile.position().subtract(center);
                  if (Math.abs(rel.dot(side)) <= halfWidth + 0.6 && Math.abs(rel.dot(forward)) < 1.2 && rel.y > -2.5 && rel.y < 5.0) {
                     SpellFx.send(level, SpellFx.Kind.PASS_BLOCKED, projectile.position(), forward, 1.0F, 1, null);
                     projectile.discard();
                  }
               }

               return ++this.ticks >= duration;
            }
         }
      );
      return true;
   }

   private static boolean unlimitedPower(final ServerPlayer player, final float power) {
      final ServerLevel level = player.level();
      final int maxTargets = power > 1.0F ? 5 : 3;
      final double range = power > 1.0F ? 16.0 : 12.0;
      if (lightningTargets(player, range, maxTargets).isEmpty()) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_enemies").withStyle(ChatFormatting.GRAY));
         return false;
      } else {
         final int channel = 40;
         player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, channel, 1, false, false, false));
         SpellFx.send(level, SpellFx.Kind.UNLIMITED_POWER, player.position(), power, channel, player);
         ServerScheduler.add(
            new ServerScheduler.Task() {
               private int ticks;

               @Override
               public boolean tick() {
                  if (!player.isRemoved() && player.isAlive() && player.level() == level) {
                     if (this.ticks % 10 == 0) {
                        for (LivingEntity target : SpellEffects.lightningTargets(player, range, maxTargets)) {
                           SpellEffects.strike(player, target, 3.0F * power);
                           target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 2), player);
                           SpellFx.send(
                              level, SpellFx.Kind.FORCE_LIGHTNING, SpellEffects.wandTip(player), target.getBoundingBox().getCenter(), power, this.ticks / 10, target
                           );
                        }
                     }

                     return ++this.ticks >= channel;
                  } else {
                     return true;
                  }
               }
            }
         );
         return true;
      }
   }

   private static boolean barrelRoll(ServerPlayer player, float power) {
      Vec3 dir = horizontalLook(player);
      double speed = power > 1.0F ? 2.0 : 1.5;
      if (player.isPassenger()) {
         player.stopRiding();
      }

      player.setDeltaMovement(dir.x * speed, Math.max(0.3, player.getDeltaMovement().y), dir.z * speed);
      sync(player);
      player.resetFallDistance();
      int ticks = (int)(12.0F * power);
      Magic.get(player).setRollTicks(ticks);
      SpellFx.send(player.level(), SpellFx.Kind.BARREL_ROLL, player.position(), dir, power, ticks, player);
      return true;
   }

   private static boolean heyListen(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      double range = power > 1.0F ? 64.0 : 48.0;
      int duration = (int)(300.0F * power);
      LivingEntity nearestFoe = null;
      int revealed = 0;

      for (LivingEntity e : level.getEntitiesOfClass(
         LivingEntity.class,
         player.getBoundingBox().inflate(range),
         ex -> ex != player && ex.isAlive() && !ex.isSpectator() && !(ex instanceof ArmorStand) && ex.distanceToSqr(player) <= range * range
      )) {
         e.addEffect(new MobEffectInstance(MobEffects.GLOWING, duration, 0, false, false), player);
         revealed++;
         if (!isAlly(player, e)) {
            if (e.distanceToSqr(player) <= 256.0) {
               e.removeEffect(MobEffects.INVISIBILITY);
            }

            if ((e instanceof Enemy || e instanceof Player) && (nearestFoe == null || e.distanceToSqr(player) < nearestFoe.distanceToSqr(player))) {
               nearestFoe = e;
            }
         }
      }

      SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.hey_listen", revealed).withStyle(ChatFormatting.AQUA));
      SpellFx.send(
         level,
         SpellFx.Kind.HEY_LISTEN,
         player.position(),
         nearestFoe != null ? nearestFoe.position() : player.position(),
         power,
         nearestFoe != null ? 1 : 0,
         player
      );
      return true;
   }

   private static boolean iAmGroot(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      double radius = power > 1.0F ? 10.0 : 8.0;
      int duration = (int)(60.0F * power);
      List<LivingEntity> targets = level.getEntitiesOfClass(
         LivingEntity.class,
         player.getBoundingBox().inflate(radius, 3.0, radius),
         e -> e != player && e.isAlive() && !e.isSpectator() && !isAlly(player, e) && !(e instanceof ArmorStand) && e.distanceToSqr(player) <= radius * radius
      );
      if (targets.isEmpty()) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_enemies").withStyle(ChatFormatting.GRAY));
         return false;
      }

      for (LivingEntity target : targets) {
         strike(player, target, 2.0F * power);
         target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 9, false, true), player);
         if (target instanceof Player) {
            target.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, duration, 250, false, false, false), player);
         }

         target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
         sync(target);
         SpellFx.send(level, SpellFx.Kind.GROOT_ROOTS, target.position(), power, duration, target);
      }

      player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
      SpellFx.send(level, SpellFx.Kind.GROOT, player.position(), power, (int)radius, player);
      return true;
   }

   private static boolean infinityAndBeyond(final ServerPlayer player, final float power) {
      final ServerLevel level = player.level();
      if (!level.noCollision(player, player.getBoundingBox().expandTowards(0.0, 4.0, 0.0))) {
         SpellCasting.actionBar(player, Component.translatable("message.voicechat_spells.no_headroom").withStyle(ChatFormatting.GRAY));
         return false;
      }

      if (player.isPassenger()) {
         player.stopRiding();
      }

      Vec3 motion = player.getDeltaMovement();
      player.setDeltaMovement(motion.x, power > 1.0F ? 2.8 : 2.3, motion.z);
      sync(player);
      player.resetFallDistance();
      final int apex = 18;
      final int glide = (int)(300.0F * power);
      SpellFx.send(level, SpellFx.Kind.INFINITY_LAUNCH, player.position(), power, apex + glide, player);
      ServerScheduler.add(new ServerScheduler.Task() {
         private int ticks;

         @Override
         public boolean tick() {
            if (!player.isRemoved() && player.isAlive() && player.level() == level) {
               player.resetFallDistance();
               if (++this.ticks < apex) {
                  return false;
               }

               if (this.ticks <= apex + 2 || !player.onGround() && !player.isInWater() && !player.isFallFlying()) {
                  if (this.ticks % 20 == apex % 20) {
                     player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false, true));
                  }

                  if (!player.isShiftKeyDown() && this.ticks % 2 == 0) {
                     Vec3 dir = SpellEffects.horizontalLook(player).scale(power > 1.0F ? 0.7 : 0.55);
                     player.setDeltaMovement(dir.x, -0.06, dir.z);
                     sync(player);
                  }

                  return this.ticks >= apex + glide;
               } else {
                  return true;
               }
            } else {
               return true;
            }
         }
      });
      return true;
   }

   private static boolean falconPunch(ServerPlayer player, float power) {
      ServerLevel level = player.level();
      int windup = 10;
      player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, windup + 2, 3, false, false, false));
      SpellFx.send(level, SpellFx.Kind.FALCON_WINDUP, player.position(), power, windup, player);
      ServerScheduler.schedule(
         windup,
         () -> {
            if (!player.isRemoved() && player.isAlive() && player.level() == level) {
               Vec3 look = player.getLookAngle();
               Vec3 dir = horizontalLook(player);
               Vec3 eye = player.getEyePosition();
               LivingEntity found = findEntityOnRay(
                  player,
                  eye,
                  rayEnd(player, power > 1.0F ? 8.0 : 6.0),
                  1.0,
                  LivingEntity.class,
                  e -> e.isAlive() && e.isPickable() && !isAlly(player, e) && !(e instanceof ArmorStand)
               );
               LivingEntity target = found != null ? found : Homing.aim(player, 8.0);
               player.setDeltaMovement(dir.x * 1.3, 0.1, dir.z * 1.3);
               sync(player);
               if (target != null && strike(player, target, 8.0F * power)) {
                  target.igniteForSeconds(4);
                  double resistance = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                  target.setDeltaMovement(dir.x * 2.2 * resistance, 0.6 * resistance, dir.z * 2.2 * resistance);
                  sync(target);
               }

               Vec3 at = target != null ? target.getBoundingBox().getCenter() : eye.add(look.scale(2.5));
               SpellFx.send(level, SpellFx.Kind.FALCON_PUNCH, at, dir, power, target != null ? 1 : 0, player);
            }
         }
      );
      return true;
   }

   private static List<LivingEntity> lightningTargets(ServerPlayer player, double range, int max) {
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getLookAngle();
      List<LivingEntity> found = player.level()
         .getEntitiesOfClass(
            LivingEntity.class,
            player.getBoundingBox().inflate(range),
            e -> e != player
               && e.isAlive()
               && !e.isSpectator()
               && !isAlly(player, e)
               && !(e instanceof ArmorStand)
               && e.distanceToSqr(player) <= range * range
               && player.hasLineOfSight(e)
               && e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.6
         );
      found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
      return found.size() > max ? found.subList(0, max) : found;
   }

   private static void freezePlayer(ServerPlayer victim, long until, int duration) {
      victim.addTag("voicechat_spells_frozen");
      SpellData.of(victim).putLong("voicechat_spells_unfreeze", until);
      CompoundTag pos = new CompoundTag();
      pos.putDouble("x", victim.getX());
      pos.putDouble("y", victim.getY());
      pos.putDouble("z", victim.getZ());
      SpellData.of(victim).put("voicechat_spells_frozen_pos", pos);
      MagicEvents.track(victim);
      victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 9, false, false, false));
      victim.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, duration, 250, false, false, false));
      victim.stopUsingItem();
      victim.setDeltaMovement(Vec3.ZERO);
      sync(victim);
   }

   public static boolean isTimeFrozen(Entity entity) {
      return entity.entityTags().contains("voicechat_spells_frozen");
   }

   /** Dano de um feitico de ataque: bastante forte contra criaturas, moderado contra jogadores. */
   static boolean strike(ServerPlayer player, LivingEntity target, float amount) {
      return rawStrike(player, target, target instanceof Player ? amount : amount * 3.0F);
   }

   /** Dano exacto, para os feiticos com um valor pensado (julgamento, excalibur, buracos negros). */
   static boolean rawStrike(ServerPlayer player, LivingEntity target, float amount) {
      boolean hurt = hurt(target, magicDamage(player), amount);
      if (hurt) {
         player.setLastHurtMob(target);
      }

      return hurt;
   }

   static boolean isFoe(ServerPlayer player, LivingEntity e) {
      return e instanceof Enemy
         || e == player.getLastHurtByMob()
         || e instanceof Mob mob && mob.getTarget() == player
         || e == player.getLastHurtMob() && player.tickCount - player.getLastHurtMobTimestamp() < 600;
   }

   static Vec3 horizontalLook(ServerPlayer player) {
      Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0);
      if (look.lengthSqr() < 1.0E-4) {
         look = Vec3.directionFromRotation(0.0F, player.getYRot());
      }

      return look.normalize();
   }

   private static void teleportHome(ServerPlayer player) {
      SpellFx.send(player.level(), SpellFx.Kind.RECALL_DEPART, player.position());
      if (player.isPassenger()) {
         player.stopRiding();
      }
      ServerPlayer moved = player.teleport(player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING));
      if (moved != null) {
         moved.resetFallDistance();
         SpellFx.send(moved.level(), SpellFx.Kind.RECALL_ARRIVE, moved.position());
      }
   }

   public static boolean isAlly(ServerPlayer caster, Entity entity) {
      if (entity == caster) {
         return true;
      } else if (entity instanceof TamableAnimal pet && pet.isOwnedBy(caster)) {
         return true;
      } else if (entity.entityTags().contains("voicechat_spells_spirit")
         && caster.getUUID().equals(SpellData.owner(entity))) {
         return true;
      } else {
         return entity instanceof Player other && !caster.canHarmPlayer(other) ? true : entity.isAlliedTo(caster);
      }
   }

   private static boolean hurt(LivingEntity target, DamageSource source, float amount) {
      return target.level() instanceof ServerLevel level && target.hurtServer(level, source, amount);
   }

   /** Marca a nova velocidade para ser enviada; os jogadores precisam de a receber. */
   private static void sync(Entity entity) {
      entity.needsSync = true;
      if (entity instanceof ServerPlayer player) {
         player.connection.send(new ClientboundSetEntityMotionPacket(player));
      }
   }

   private static DamageSource magicDamage(ServerPlayer player) {
      return player.damageSources().indirectMagic(player, player);
   }

   private static boolean fits(ServerPlayer player, Vec3 feet) {
      AABB box = player.getBoundingBox().move(feet.subtract(player.position()));
      return !player.level().noCollision(player, box) ? false : !player.level().getFluidState(BlockPos.containing(feet)).is(FluidTags.LAVA);
   }

   static Vec3 rayEnd(ServerPlayer player, double range) {
      Vec3 eye = player.getEyePosition();
      Vec3 end = eye.add(player.getLookAngle().scale(range));
      BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
      return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
   }

   @Nullable
   static Vec3 findTargetPoint(ServerPlayer player, double range) {
      Vec3 eye = player.getEyePosition();
      Vec3 end = eye.add(player.getLookAngle().scale(range));
      BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
      Vec3 stop = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
      LivingEntity entity = findEntityOnRay(player, eye, stop, 0.3);
      if (entity != null) {
         return entity.position();
      } else {
         return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
      }
   }

   @Nullable
   static LivingEntity findEntityOnRay(ServerPlayer player, Vec3 from, Vec3 to, double inflate) {
      return findEntityOnRay(player, from, to, inflate, LivingEntity.class, e -> e.isAlive() && !e.isSpectator() && e.isPickable());
   }

   @Nullable
   static <T extends Entity> T findEntityOnRay(ServerPlayer player, Vec3 from, Vec3 to, double inflate, Class<T> type, Predicate<T> filter) {
      AABB search = new AABB(from, to).inflate(inflate + 1.0);
      T best = null;
      double bestDistance = Double.MAX_VALUE;

      for (T candidate : player.level().getEntitiesOfClass(type, search, e -> e != player && filter.test(e))) {
         AABB box = candidate.getBoundingBox().inflate(inflate + candidate.getPickRadius());
         Optional<Vec3> hit = box.clip(from, to);
         if (box.contains(from)) {
            return candidate;
         }

         if (hit.isPresent()) {
            double distance = from.distanceToSqr((Vec3)hit.get());
            if (distance < bestDistance) {
               bestDistance = distance;
               best = candidate;
            }
         }
      }

      return best;
   }

   static Vec3 wandTip(ServerPlayer player) {
      Vec3 look = player.getLookAngle();
      Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
      right = right.lengthSqr() < 1.0E-4 ? Vec3.ZERO : right.normalize();
      return player.getEyePosition().add(look.scale(0.8)).add(right.scale(0.3)).add(0.0, -0.3, 0.0);
   }
}
