package com.example.aimassist;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AimAssistHandler {
    // === НАСТРОЙКИ ===
    private static final double MAX_DISTANCE = 64.0;     // Макс. дистанция
    private static final float SMOOTHING = 0.4f;         // Скорость наведения (0.1 = плавно, 1.0 = мгновенно)
    private static final float FOV = 60.0f;              // Угол обзора для фильтра (градусы)
    private static final boolean PREFER_CROSSHAIR = true; // Приоритет цели в перекрестии

    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        Entity target = findBestTarget(client);
        if (target == null) return;

        Vec3d targetPos = target.getPos().add(0, target.getEyeHeight(target.getPose()) * 0.8, 0);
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

        // Плавное наведение
        float newYaw = currentYaw + deltaYaw * SMOOTHING;
        float newPitch = MathHelper.clamp(currentPitch + deltaPitch * SMOOTHING, -90.0F, 90.0F);

        client.player.setYaw(newYaw);
        client.player.setPitch(newPitch);
    }

    private Entity findBestTarget(MinecraftClient client) {
        Box box = client.player.getBoundingBox().expand(MAX_DISTANCE, MAX_DISTANCE, MAX_DISTANCE);
        List<Entity> entities = client.world.getEntitiesByClass(Entity.class, box, e -> true);

        List<Entity> valid = new ArrayList<>();
        for (Entity entity : entities) {
            if (entity == client.player) continue;
            if (!(entity instanceof LivingEntity)) continue;
            if (!(entity instanceof HostileEntity) && !(entity instanceof PlayerEntity)) continue;
            if (((LivingEntity) entity).isDead()) continue;
            if (!client.player.canSee(entity)) continue;

            // FOV фильтр
            if (PREFER_CROSSHAIR && !isInFov(client, entity, FOV)) continue;

            valid.add(entity);
        }

        if (valid.isEmpty()) return null;

        // Сортировка: ближайший к перекрестию
        valid.sort(Comparator.comparingDouble(e -> getAngleToCrosshair(client, e)));
        return valid.get(0);
    }

    private boolean isInFov(MinecraftClient client, Entity target, float fov) {
        float angle = getAngleToCrosshair(client, target);
        return angle <= fov / 2.0f;
    }

    private float getAngleToCrosshair(MinecraftClient client, Entity target) {
        Vec3d playerPos = client.player.getEyePos();
        Vec3d targetPos = target.getPos().add(0, target.getEyeHeight(target.getPose()) * 0.8, 0);

        Vec3d lookVec = client.player.getRotationVec(1.0f);
        Vec3d toTarget = targetPos.subtract(playerPos).normalize();

        double dot = lookVec.dotProduct(toTarget);
        dot = MathHelper.clamp(dot, -1.0, 1.0);
        return (float) Math.toDegrees(Math.acos(dot));
    }
}
