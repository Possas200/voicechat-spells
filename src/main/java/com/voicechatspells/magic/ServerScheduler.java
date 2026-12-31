package com.voicechatspells.magic;

import com.voicechatspells.VoicechatSpells;
import java.util.ArrayList;
import java.util.List;

public final class ServerScheduler {
   private static final List<ServerScheduler.Task> TASKS = new ArrayList<>();
   private static final List<ServerScheduler.Task> PENDING = new ArrayList<>();

   private ServerScheduler() {
   }

   public static void add(ServerScheduler.Task task) {
      PENDING.add(task);
   }

   public static void schedule(final int delayTicks, final Runnable action) {
      add(new ServerScheduler.Task() {
         private int remaining = delayTicks;

         @Override
         public boolean tick() {
            if (this.remaining-- > 0) {
               return false;
            }

            action.run();
            return true;
         }
      });
   }

   static void tick() {
      TASKS.addAll(PENDING);
      PENDING.clear();
      TASKS.removeIf(task -> {
         try {
            return task.tick();
         } catch (Exception e) {
            VoicechatSpells.LOGGER.error("[Voicechat: Spells] Scheduled spell task failed", e);
            return true;
         }
      });
   }

   static void clear() {
      TASKS.clear();
      PENDING.clear();
   }

   public interface Task {
      boolean tick();
   }
}
