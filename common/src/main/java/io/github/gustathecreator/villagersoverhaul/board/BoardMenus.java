package io.github.gustathecreator.villagersoverhaul.board;

import net.minecraft.world.inventory.MenuType;

/** The registered menu type of the Town Hall board; each loader creates it and stores it here. */
public final class BoardMenus {
    public static MenuType<BoardMenu> type;

    private BoardMenus() {}
}
