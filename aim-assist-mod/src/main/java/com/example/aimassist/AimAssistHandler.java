package com.example.aimassist;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.List;

public class AimAssistHandler {
    private static final double MAX_DISTANCE = 64.0;
    private static final float SMOOTHING = 0.1f;

    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        Entity target = findClosestTarget(client);
        if (target == null) return;

        Vec3d targetPos = target.getPos().add(0, target.getHeight() / 2.0, 0);
        Vec3d playerPos = client.player.getEyePos();

        double dx = targetPos.x - playerPos.x;
        double dy = targetPos.y - playerPos.y;
        double dz = targetPos.z - playerPos.z;

        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
        float targetPitch = (float) -(Math.atan2(dy, horizontal) * 180.0 / Math.PI);

        float currentYaw = client.player.getYaw();
        float currentPitch = client.player.getPitch();

        float deltaYaw = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float deltaPitch = MathHelper.wrapDegrees(targetPitch - currentPitch);

        client.player.setYaw(currentYaw + deltaYaw * SMOOTHING);
        client.player.setPitch(MathHelper.clamp(currentPitch + deltaPitch * SMOOTHING, -90.0F, 90.0F));
    }

    private Entity findClosestTarget(MinecraftClient client) {
        Entity closest = null;
        double closestDist = MAX_DISTANCE;

        Box box = client.player.getBoundingBox().expand(MAX_DISTANCE, MAX_DISTANCE, MAX_DISTANCE);
        List<Entity> entities = client.world.getEntitiesByClass(Entity.class, box, e -> true);

        for (Entity entity : entities) {
            if (entity == client.player) continue;
            if (!(entity instanceof LivingEntity)) continue;
            if (!(entity instanceof HostileEntity) && !(entity instanceof PlayerEntity)) continue;
            if (((LivingEntity) entity).isDead()) continue;

            double dist = entity.distanceTo(client.player);
            if (dist < closestDist && client.player.canSee(entity)) {
                closest = entity;
                closestDist = dist;
            }
        }

        return closest;
    }
}
