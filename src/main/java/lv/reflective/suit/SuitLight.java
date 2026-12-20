package lv.reflective.suit;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

public final class SuitLight {
    public static final UUID OWNER = UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");
    private static final Set<String> TEST_NAMES = Arrays.stream(
            System.getProperty("reflective_suit.test_names", "").split(","))
            .map(s -> s.trim().toLowerCase(Locale.ROOT))
            .filter(s -> !s.isEmpty()).collect(Collectors.toUnmodifiableSet());

    private SuitLight() {}

    public static boolean isOwner(UUID id, String name) {
        return OWNER.equals(id) || (name != null && TEST_NAMES.contains(name.toLowerCase(Locale.ROOT)));
    }

    public static Set<String> testNames() { return TEST_NAMES; }

    public static Player findOwner(ClientLevel level) {
        Player byUuid = level.getPlayerByUUID(OWNER);
        if (byUuid != null || TEST_NAMES.isEmpty()) return byUuid;
        for (Player candidate : level.players()) {
            if (isOwner(candidate.getUUID(), candidate.getGameProfile().getName())) return candidate;
        }
        return null;
    }

    public static int sample(Player player) {
        var level = player.level();
        var pos = BlockPos.containing(player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ());
        return Math.clamp(level.getRawBrightness(pos, level.getSkyDarken()), 0, 15);
    }

    public static float smooth(float brightness, int light) {
        float target = light / 15.0F;
        double tau = target < brightness ? 0.15 : 0.35;
        return (float) (brightness + (target - brightness) * (1 - Math.exp(-0.05 / tau)));
    }
}
