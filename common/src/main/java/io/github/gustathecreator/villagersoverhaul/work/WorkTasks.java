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
        Item tool = disabled(v.getVillagerData().getProfession()) ? null : toolFor(v.getVillagerData().getProfession());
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
        effect(level, v, site, CRAFTS.get(v.getVillagerData().getProfession()));
    }

    /** What a profession holds and shows while working: tool, particle, optional sound. */
    private record Craft(Item tool, net.minecraft.core.particles.SimpleParticleType particle, int count, double yOffset, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {}

    private static final java.util.Map<VillagerProfession, Craft> CRAFTS = new java.util.HashMap<>();

    static {
        CRAFTS.put(VillagerProfession.FARMER, new Craft(Items.IRON_HOE, ParticleTypes.HAPPY_VILLAGER, 2, 1.1, null, 0, 0));
        CRAFTS.put(VillagerProfession.LIBRARIAN, new Craft(Items.BOOK, ParticleTypes.ENCHANT, 6, 1.2, SoundEvents.BOOK_PAGE_TURN, 0.6f, 1.0f));
        CRAFTS.put(VillagerProfession.CARTOGRAPHER, new Craft(Items.MAP, ParticleTypes.ENCHANT, 4, 1.2, SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.2f));
        Craft smith = new Craft(Items.IRON_PICKAXE, ParticleTypes.LAVA, 2, 1.0, SoundEvents.ANVIL_USE, 0.3f, 1.4f);
        CRAFTS.put(VillagerProfession.ARMORER, smith);
        CRAFTS.put(VillagerProfession.WEAPONSMITH, smith);
        CRAFTS.put(VillagerProfession.TOOLSMITH, smith);
        CRAFTS.put(VillagerProfession.MASON, new Craft(Items.IRON_PICKAXE, ParticleTypes.CLOUD, 3, 1.0, SoundEvents.STONE_BREAK, 0.4f, 1.0f));
        CRAFTS.put(VillagerProfession.BUTCHER, new Craft(Items.IRON_AXE, ParticleTypes.CRIT, 3, 1.0, null, 0, 0));
        CRAFTS.put(VillagerProfession.FLETCHER, new Craft(Items.BOW, ParticleTypes.CRIT, 2, 1.0, null, 0, 0));
        CRAFTS.put(VillagerProfession.SHEPHERD, new Craft(Items.SHEARS, ParticleTypes.CLOUD, 2, 1.0, SoundEvents.SHEEP_SHEAR, 0.4f, 1.0f));
        CRAFTS.put(VillagerProfession.FISHERMAN, new Craft(Items.FISHING_ROD, ParticleTypes.SPLASH, 4, 1.1, SoundEvents.FISHING_BOBBER_SPLASH, 0.3f, 1.0f));
        CRAFTS.put(VillagerProfession.LEATHERWORKER, new Craft(Items.LEATHER, ParticleTypes.CRIT, 2, 1.0, null, 0, 0));
        CRAFTS.put(VillagerProfession.CLERIC, new Craft(Items.POTION, ParticleTypes.WITCH, 3, 1.2, null, 0, 0));
    }

    private static void effect(ServerLevel level, Villager v, GlobalPos site, Craft craft) {
        var p = site.pos();
        v.swing(InteractionHand.MAIN_HAND);
        int n = WorkFilter.scaled(craft.count(), Settings.workParticlePercent);
        if (n > 0) {
            level.sendParticles(craft.particle(), p.getX() + 0.5, p.getY() + craft.yOffset(), p.getZ() + 0.5, n, 0.3, 0.2, 0.3, 0.05);
        }
        if (craft.sound() != null) {
            level.playSound(null, p, craft.sound(), SoundSource.NEUTRAL, craft.volume(), craft.pitch());
        }
    }

    private static boolean disabled(VillagerProfession prof) {
        return !Settings.workDisabled.isEmpty()
                && WorkFilter.inList(Settings.workDisabled, net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof).getPath());
    }

    public static Item toolFor(VillagerProfession prof) {
        Craft c = CRAFTS.get(prof);
        return c == null ? null : c.tool();
    }

    private static boolean isOurTool(ItemStack s) {
        return CRAFTS.values().stream().anyMatch(c -> s.is(c.tool()));
    }
}
