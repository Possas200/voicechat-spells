package com.voicechatspells.magic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

final class MiningSpells {
   private MiningSpells() {}
   private static boolean refuse(ServerPlayer p, String key) {
      SpellCasting.actionBar(p, Component.translatable(key).withStyle(ChatFormatting.GRAY));
      return false;
   }
   private static BlockPos target(ServerPlayer p) {
      var eye=p.getEyePosition();
      var hit=p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(24.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
      return hit.getType()==HitResult.Type.BLOCK && hit instanceof BlockHitResult b ? b.getBlockPos().immutable() : null;
   }
   static boolean veinMining(ServerPlayer p, boolean arch) {
      if(!p.mayBuild()) return refuse(p,"message.voicechat_spells.no_build");
      ServerLevel level=p.level(); BlockPos origin=target(p);
      if(origin==null) return refuse(p,"message.voicechat_spells.no_mining_target");
      BlockState first=level.getBlockState(origin);
      String id=BuiltInRegistries.BLOCK.getKey(first.getBlock()).getPath();
      if(!(id.endsWith("_ore") || (arch && (id.equals("ancient_debris") || id.equals("obsidian")))))
         return refuse(p,"message.voicechat_spells.no_ore_target");
      List<BlockPos> vein=connected(level,origin,pos->{
         BlockState s=level.getBlockState(pos);
         String path=BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
         return s.getBlock()==first.getBlock() && (path.endsWith("_ore") || (arch && (path.equals("ancient_debris") || path.equals("obsidian"))));
      },25,12,25,arch?128:32);
      if(vein==null) return refuse(p,"message.voicechat_spells.vein_too_large");
      int broken=0;
      for(BlockPos pos:vein) if(canBreak(p,level,pos) && level.destroyBlock(pos,true,p)) broken++;
      if(broken==0) return refuse(p,"message.voicechat_spells.no_ore_target");
      SpellCasting.actionBar(p,Component.translatable("message.voicechat_spells.vein_mined",broken).withStyle(ChatFormatting.GOLD));
      return true;
   }
   static boolean treeFelling(ServerPlayer p, boolean arch) {
      if(!p.mayBuild()) return refuse(p,"message.voicechat_spells.no_build");
      ServerLevel level=p.level(); BlockPos origin=target(p);
      if(origin==null || !level.getBlockState(origin).is(BlockTags.LOGS)) return refuse(p,"message.voicechat_spells.no_log_target");
      int width=arch?25:10;
      List<BlockPos> logs=connected(level,origin,pos->{ BlockState state=level.getBlockState(pos); return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES); },width,32,width,arch?4096:1024);
      if(logs==null) return refuse(p,"message.voicechat_spells.tree_too_large");
      int broken=0;
      for(BlockPos pos:logs) if(canBreak(p,level,pos) && level.destroyBlock(pos,true,p)) broken++;
      if(broken==0) return refuse(p,"message.voicechat_spells.no_log_target");
      SpellCasting.actionBar(p,Component.translatable("message.voicechat_spells.logs_felled",broken).withStyle(ChatFormatting.GREEN));
      return true;
   }
   private static boolean canBreak(ServerPlayer p,ServerLevel level,BlockPos pos) {
      BlockState s=level.getBlockState(pos);
      return level.hasChunkAt(pos) && !s.isAir() && !s.hasBlockEntity() && level.mayInteract(p,pos);
   }
   private static List<BlockPos> connected(ServerLevel level,BlockPos origin,java.util.function.Predicate<BlockPos> matches,
         int widthX,int yr,int widthZ,int cap) {
      int minX=origin.getX()-widthX/2, maxX=minX+widthX-1;
      int minZ=origin.getZ()-widthZ/2, maxZ=minZ+widthZ-1;
      ArrayDeque<BlockPos> queue=new ArrayDeque<>(); Set<BlockPos> seen=new HashSet<>(); List<BlockPos> out=new ArrayList<>();
      queue.add(origin); seen.add(origin);
      while(!queue.isEmpty()) {
         BlockPos pos=queue.removeFirst();
         if(!level.hasChunkAt(pos) || !matches.test(pos)) continue;
         out.add(pos); if(out.size()>cap) return null;
         for(int dx=-1;dx<=1;dx++) for(int dy=-1;dy<=1;dy++) for(int dz=-1;dz<=1;dz++) {
            if(dx==0 && dy==0 && dz==0) continue;
            BlockPos next=pos.offset(dx,dy,dz);
            if(next.getX()<minX || next.getX()>maxX || Math.abs(next.getY()-origin.getY())>yr || next.getZ()<minZ || next.getZ()>maxZ) continue;
            if(seen.add(next)) queue.addLast(next);
         }
      }
      return out;
   }
}