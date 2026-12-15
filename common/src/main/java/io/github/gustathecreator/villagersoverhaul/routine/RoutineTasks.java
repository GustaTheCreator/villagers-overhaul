package io.github.gustathecreator.villagersoverhaul.routine;

import io.github.gustathecreator.villagersoverhaul.Settings;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Visible parts of the daily routine outside work: eating bread at breakfast and dinner, and chatting
 * with a neighbour while the village socialises. Sleeping and working stay with vanilla and WorkTasks.
 */
public final class RoutineTasks {
    private static final int INTERVAL = 20;
    private static final int BITE_EVERY = 8;
    private static final double CHAT_RANGE = 4;

    private RoutineTasks() {}

    public static void update(Villager v) {
        if (!Settings.routineTasks || !(v.level() instanceof ServerLevel level) || (v.tickCount + v.getUUID().hashCode()) % INTERVAL != 0) {
            return;
        }
        DailyRoutine phase = DailyRoutine.at(level.getDayTime());
        ItemStack held = v.getItemBySlot(EquipmentSlot.MAINHAND);
        boolean eating = phase.isMeal() && !v.isSleeping() && !v.isBaby();
        if (!eating) {
            if (held.is(Items.BREAD)) {
                v.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            if (phase == DailyRoutine.SOCIALISE && !v.isSleeping() && !v.isBaby()) {
                chat(level, v);
            }
            return;
        }
        if (held.isEmpty()) {
            v.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BREAD));
        } else if (!held.is(Items.BREAD)) {
            return; // busy with something else (a tool, a trade item)
        }
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BREAD)),
                v.getX(), v.getEyeY() - 0.2, v.getZ(), 5, 0.15, 0.1, 0.15, 0.05);
        if ((v.tickCount / INTERVAL) % BITE_EVERY == 0) { // a bite every few seconds, not every second
            level.playSound(null, v.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.25f, 1.0f);
        }
    }

    private static void chat(ServerLevel level, Villager v) {
        boolean neighbour = !level.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(CHAT_RANGE),
                o -> o != v && !o.isBaby() && !o.isSleeping()).isEmpty();
        if (neighbour && v.getRandom().nextInt(3) == 0) {
            level.sendParticles(ParticleTypes.NOTE, v.getX(), v.getEyeY() + 0.5, v.getZ(), 1, 0.2, 0.1, 0.2, 1);
            level.playSound(null, v.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.4f, 1.0f);
        }
    }
}
