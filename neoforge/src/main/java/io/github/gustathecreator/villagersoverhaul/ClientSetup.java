package io.github.gustathecreator.villagersoverhaul;

import io.github.gustathecreator.villagersoverhaul.board.BoardMenus;
import io.github.gustathecreator.villagersoverhaul.board.BoardScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client only: binds the board menu to its screen. */
@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    static void screens(RegisterMenuScreensEvent e) {
        e.register(BoardMenus.type, BoardScreen::new);
    }
}
