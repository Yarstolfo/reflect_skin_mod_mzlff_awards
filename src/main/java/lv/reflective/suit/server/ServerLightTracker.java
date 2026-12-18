package lv.reflective.suit.server;

import lv.reflective.suit.SuitConstants;
import lv.reflective.suit.net.SuitLightPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Samples the suit owner's effective light on the server (block light + sky light
 * adjusted for time of day and weather) and broadcasts it to every client that has
 * the mod. Packets are sent only when the value changes, or after someone joins.
 */
public final class ServerLightTracker {
    private static final int NO_VALUE = -1;

    private static int lastSent = NO_VALUE;
    private static boolean resendToAll = false;

    private ServerLightTracker() {
    }

    /** Ask for a re-broadcast on the next tick (a new player joined, owner relogged). */
    public static void requestResend() {
        resendToAll = true;
    }

    public static void reset() {
        lastSent = NO_VALUE;
        resendToAll = false;
    }

    public static void tick(MinecraftServer server) {
        ServerPlayer owner = server.getPlayerList().getPlayer(SuitConstants.TARGET_UUID);
        if (owner == null) {
            // Owner offline: nothing to show. Force a fresh send when they come back.
            lastSent = NO_VALUE;
            return;
        }

        Level level = owner.level();
        BlockPos pos = BlockPos.containing(
                owner.getX(),
                owner.getY() + owner.getBbHeight() * 0.5,
                owner.getZ());
        int light = Math.max(0, Math.min(15,
                level.getRawBrightness(pos, level.getSkyDarken())));

        if (light == lastSent && !resendToAll) {
            return;
        }
        lastSent = light;
        resendToAll = false;

        SuitLightPayload payload = new SuitLightPayload(owner.getUUID(), (byte) light);
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            // Vanilla clients / clients without the mod are simply skipped.
            if (ServerPlayNetworking.canSend(viewer, SuitLightPayload.TYPE)) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }
}
