package com.example.limbs;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Random;
import java.util.UUID;

// Призрак-галлюцинация: существует только на экране самого игрока,
// в мире его нет, поэтому он ни с чем не взаимодействует.
public final class GhostClient {
    private static final UUID GHOST_ID = UUID.nameUUIDFromBytes("limbs-ghost".getBytes());
    private static final Random RND = new Random();

    private static OtherClientPlayerEntity ghost;
    private static boolean active;
    private static int mode;
    private static double x, y, z, px, py, pz;
    private static float yaw, prevYaw;
    private static int hideTicks, swing;

    private GhostClient() {}

    public static void receive(GhostPayload p) {
        if (p.mode() < 0) { reset(); return; }
        if (!active) {
            active = true;
            x = px = p.x(); y = py = p.y(); z = pz = p.z();
            yaw = prevYaw = p.yaw();
        } else {
            px = x; py = y; pz = z; prevYaw = yaw;
            x = p.x(); y = p.y(); z = p.z();
            yaw = prevYaw + MathHelper.wrapDegrees(p.yaw() - prevYaw);
        }
        mode = p.mode();
    }

    public static void reset() {
        active = false;
        ghost = null;
        hideTicks = 0;
        swing = 0;
    }

    public static void tick(MinecraftClient mc) {
        if (!active || mc.world == null) return;
        // иногда мигает, как плохой сигнал
        if (hideTicks > 0) hideTicks--;
        else if (RND.nextInt(45) == 0) hideTicks = 2 + RND.nextInt(5);

        swing = mode == 2 ? swing + 1 : 0;
        if (ghost != null) {
            ghost.lastHandSwingProgress = ghost.handSwingProgress;
            ghost.handSwingProgress = mode == 2 ? (swing % 12) / 12f : 0f;
        }
        if (RND.nextInt(2) == 0 && hideTicks == 0) {
            mc.world.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    x + (RND.nextDouble() - 0.5) * 0.7, y + RND.nextDouble() * 1.9, z + (RND.nextDouble() - 0.5) * 0.7,
                    0, 0.02, 0);
        }
    }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!active || mc.world == null || hideTicks > 0 || ctx.consumers() == null) return;
        if (ghost == null || ghost.getWorld() != mc.world)
            ghost = new OtherClientPlayerEntity(mc.world, new GameProfile(GHOST_ID, "Призрак"));

        float t = mc.getRenderTickCounter().getTickDelta(false);
        double rx = MathHelper.lerp(t, px, x);
        double ry = MathHelper.lerp(t, py, y);
        double rz = MathHelper.lerp(t, pz, z);
        float ryaw = MathHelper.lerp(t, prevYaw, yaw);

        ghost.refreshPositionAndAngles(rx, ry, rz, ryaw, 0f);
        ghost.setHeadYaw(ryaw);
        ghost.setBodyYaw(ryaw);
        ghost.prevHeadYaw = ryaw;
        ghost.prevBodyYaw = ryaw;
        ghost.prevYaw = ryaw;

        Vec3d cam = ctx.camera().getPos();
        mc.getEntityRenderDispatcher().render(ghost, rx - cam.x, ry - cam.y, rz - cam.z, ryaw, t,
                ctx.matrixStack(), ctx.consumers(), LightmapTextureManager.MAX_LIGHT_COORDINATE);
    }
}
