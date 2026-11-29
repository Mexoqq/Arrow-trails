package com.example.arrowtrails;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class TrailManager {
    private record Point(Vec3d pos, long time) {}

    private static class Trail {
        final ArrayDeque<Point> points = new ArrayDeque<>();
        PersistentProjectileEntity arrow;
        double topSpeed;
    }

    private final Map<Integer, Trail> trails = new HashMap<>();
    private ClientWorld world;
    private long time;

    public void tick(MinecraftClient client) {
        if (client.world != world) {
            trails.clear();
            world = client.world;
        }
        if (world == null || client.isPaused()) return;
        if (!ArrowTrailsClient.config.enabled) {
            trails.clear();
            return;
        }
        time++;

        for (Trail trail : trails.values()) trail.arrow = null;

        // Arrows are tracked whatever the filter says, so changing it applies at once.
        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof PersistentProjectileEntity arrow) || entity instanceof TridentEntity) continue;

            Trail trail = trails.computeIfAbsent(arrow.getId(), id -> new Trail());
            trail.arrow = arrow;
            trail.topSpeed = Math.max(trail.topSpeed, arrow.getVelocity().length());

            // The previous position keeps the line behind the arrow as drawn on screen.
            Vec3d pos = new Vec3d(arrow.lastX, arrow.lastY, arrow.lastZ);
            Point last = trail.points.peekLast();
            if (last == null || last.pos().squaredDistanceTo(pos) > 0.0025) {
                trail.points.addLast(new Point(pos, time));
            }
        }

        long maxAge = ArrowTrailsClient.config.seconds * 20L;
        Iterator<Trail> it = trails.values().iterator();
        while (it.hasNext()) {
            Trail trail = it.next();
            // Keep the newest point of a live arrow so a stuck arrow is not redrawn.
            int keep = trail.arrow == null ? 0 : 1;
            while (trail.points.size() > keep && time - trail.points.peekFirst().time() > maxAge) {
                trail.points.removeFirst();
            }
            if (trail.arrow == null && trail.points.isEmpty()) it.remove();
        }
    }

    public void render(WorldRenderContext context) {
        TrailConfig config = ArrowTrailsClient.config;
        if (!config.enabled || trails.isEmpty() || context.consumers() == null || context.matrices() == null) return;

        Vec3d camera = context.worldState().cameraRenderState.pos;
        MatrixStack.Entry matrix = context.matrices().peek();
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayers.lines());
        float tickDelta = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
        long maxAge = config.seconds * 20L;

        for (Trail trail : trails.values()) {
            boolean railgun = trail.topSpeed >= config.railgunSpeed;
            if (config.filter == TrailConfig.Filter.RAILGUN_ONLY && !railgun) continue;
            if (config.filter == TrailConfig.Filter.NOT_RAILGUN && railgun) continue;

            Point previous = null;
            for (Point point : trail.points) {
                if (previous != null && time - previous.time() <= maxAge) {
                    line(buffer, matrix, previous.pos(), point.pos(), camera, config.color);
                }
                previous = point;
            }
            // Last bit, up to where the arrow is right now (only while it moves).
            if (previous != null && trail.arrow != null && time - previous.time() <= maxAge) {
                line(buffer, matrix, previous.pos(), trail.arrow.getLerpedPos(tickDelta), camera, config.color);
            }
        }
    }

    private static void line(VertexConsumer buffer, MatrixStack.Entry matrix, Vec3d from, Vec3d to,
                             Vec3d camera, int color) {
        Vec3d direction = to.subtract(from);
        if (direction.lengthSquared() < 1.0e-6) return;
        Vec3d normal = direction.normalize();
        vertex(buffer, matrix, from.subtract(camera), normal, color);
        vertex(buffer, matrix, to.subtract(camera), normal, color);
    }

    private static void vertex(VertexConsumer buffer, MatrixStack.Entry matrix, Vec3d pos, Vec3d normal, int color) {
        buffer.vertex(matrix.getPositionMatrix(), (float) pos.x, (float) pos.y, (float) pos.z)
                .color((color >> 16) & 255, (color >> 8) & 255, color & 255, 255)
                .normal(matrix, (float) normal.x, (float) normal.y, (float) normal.z)
                .lineWidth(3.0f);
    }
}
