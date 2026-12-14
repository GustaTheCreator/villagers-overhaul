package io.github.gustathecreator.villagersoverhaul.village;

import net.minecraft.core.BlockPos;

/** A named village: its centre (the bell when there is one) and its name. */
public record Village(BlockPos center, String name) {}
