package lv.reflective.suit;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

public final class SuitLight {
    public static final UUID OWNER = UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");

    private SuitLight() {}

    public static int sample(Player player) {
        var level = player.level();
        var pos = BlockPos.containing(player.getX(), player.getY() + player.getBbHeight() * 0.5,
                player.getZ());
        return Math.clamp(level.getRawBrightness(pos, level.getSkyDarken()), 0, 15);
    }

    public static float smooth(float brightness, int light) {
        float target = light / 15.0F;
        double tau = target < brightness ? 0.15 : 0.35;
        return (float) (brightness + (target - brightness) * (1 - Math.exp(-0.05 / tau)));
    }
}
