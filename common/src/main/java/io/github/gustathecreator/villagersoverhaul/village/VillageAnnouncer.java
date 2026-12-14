package io.github.gustathecreator.villagersoverhaul.village;

import io.github.gustathecreator.villagersoverhaul.Settings;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Shows "Welcome to" and the village name as a title when a player walks into a village. */
public final class VillageAnnouncer {
    private static final int INTERVAL = 40;
    private static final Map<UUID, String> LAST = new HashMap<>();

    private VillageAnnouncer() {}

    public static void update(ServerPlayer player) {
        if (!Settings.announceVillage || player.tickCount % INTERVAL != 0 || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        Village v = VillageRegistry.get(level).villageAt(player.blockPosition(), VillageRegistry.VILLAGE_RADIUS);
        String name = v == null ? null : v.name();
        if (Objects.equals(LAST.put(player.getUUID(), name), name) || name == null) {
            return;
        }
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Welcome to")));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(name)));
    }
}
