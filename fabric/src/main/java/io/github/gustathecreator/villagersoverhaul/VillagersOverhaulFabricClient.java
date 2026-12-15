package io.github.gustathecreator.villagersoverhaul;

import io.github.gustathecreator.villagersoverhaul.board.BoardMenus;
import io.github.gustathecreator.villagersoverhaul.board.BoardScreen;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

/** Client only: binds the board menu to its screen. */
public class VillagersOverhaulFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(BoardMenus.type, BoardScreen::new);
    }
}
