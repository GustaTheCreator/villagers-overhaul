package io.github.gustathecreator.villagersoverhaul.work;

import io.github.gustathecreator.villagersoverhaul.Settings;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Visible work: while a villager is in the WORK activity next to its job site it holds the tool of its
 * trade and plays a profession effect. Vanilla already walks to the site and plays a work sound.
 */
public final class WorkTasks {
    private static final int INTERVAL = 20;
    private static final double SITE_RANGE_SQR = 3.0 * 3.0;

    private WorkTasks() {}

    public static void update(Villager v) {
        if (!Settings.workTasks || !(v.level() instanceof ServerLevel level) || (v.tickCount + v.getUUID().hashCode()) % INTERVAL != 0) {
            return;
        }
        if (v.getVillagerData().getProfession() == VillagerProfession.FARMER && v.getBrain().isActive(Activity.WORK)) {
            FarmerHauling.update(v, level);
        }
        Item tool = toolFor(v.getVillagerData().getProfession());
        GlobalPos site = v.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        boolean working = tool != null && site != null && site.dimension() == level.dimension()
                && v.getBrain().isActive(Activity.WORK)
                && site.pos().distToCenterSqr(v.position()) <= SITE_RANGE_SQR;

        ItemStack held = v.getItemBySlot(EquipmentSlot.MAINHAND);
        if (!working) {
            if (isOurTool(held)) {
                v.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            return;
        }
        if (held.isEmpty()) {
            v.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(tool));
        }
        effect(level, v, site, tool);
    }

    private static void effect(ServerLevel level, Villager v, GlobalPos site, Item tool) {
        var p = site.pos();
        v.swing(InteractionHand.MAIN_HAND);
        if (tool == Items.IRON_HOE) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 2, 0.3, 0.2, 0.3, 0);
        } else if (tool == Items.BOOK) {
            level.sendParticles(ParticleTypes.ENCHANT, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.5);
            level.playSound(null, p, SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 0.6f, 1.0f);
        } else {
            level.sendParticles(ParticleTypes.LAVA, p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0);
            level.playSound(null, p, SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.3f, 1.4f);
        }
    }

    static Item toolFor(VillagerProfession prof) {
        if (prof == VillagerProfession.FARMER) {
            return Items.IRON_HOE;
        }
        if (prof == VillagerProfession.LIBRARIAN) {
            return Items.BOOK;
        }
        if (prof == VillagerProfession.ARMORER || prof == VillagerProfession.WEAPONSMITH || prof == VillagerProfession.TOOLSMITH) {
            return Items.IRON_PICKAXE;
        }
        return null;
    }

    private static boolean isOurTool(ItemStack s) {
        return s.is(Items.IRON_HOE) || s.is(Items.BOOK) || s.is(Items.IRON_PICKAXE);
    }
}
