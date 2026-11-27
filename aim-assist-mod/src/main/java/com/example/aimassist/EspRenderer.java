package com.example.aimassist;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class EspRenderer {

    private static final double MAX_DISTANCE = 128.0;

    public void onRender(WorldRenderContext context) {
        if (!AimAssistMod.isEnabled()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        MatrixStack matrices = context.matrixStack();
        Camera camera = context.camera();
        Vec3d camPos = camera.getPos();

        // Настройки OpenGL для рендера через стены
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.lineWidth(2.0f);

        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player) continue;
            if (!(entity instanceof LivingEntity)) continue;
            if (!(entity instanceof HostileEntity) && !(entity instanceof PlayerEntity)) continue;
            if (((LivingEntity) entity).isDead()) continue;

            double dist = entity.squaredDistanceTo(client.player);
            if (dist > MAX_DISTANCE * MAX_DISTANCE) continue;

            // Цвет: красный для игроков, оранжевый для мобов
            float r, g, b;
            if (entity instanceof PlayerEntity) {
                r = 1.0f; g = 0.0f; b = 0.0f;  // Красный
            } else {
                r = 1.0f; g = 0.5f; b = 0.0f;  // Оранжевый
            }

            drawBox(matrices, entity.getBoundingBox().offset(-camPos.x, -camPos.y, -camPos.z), r, g, b, 0.8f);
        }

        // Возвращаем настройки
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1.0f);
    }

    private void drawBox(MatrixStack matrices, Box box, float r, float g, float b, float alpha) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;
        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        // 12 рёбер куба
        addLine(buffer, matrix, x1, y1, z1, x2, y1, z1, r, g, b, alpha);
        addLine(buffer, matrix, x2, y1, z1, x2, y1, z2, r, g, b, alpha);
        addLine(buffer, matrix, x2, y1, z2, x1, y1, z2, r, g, b, alpha);
        addLine(buffer, matrix, x1, y1, z2, x1, y1, z1, r, g, b, alpha);

        addLine(buffer, matrix, x1, y2, z1, x2, y2, z1, r, g, b, alpha);
        addLine(buffer, matrix, x2, y2, z1, x2, y2, z2, r, g, b, alpha);
        addLine(buffer, matrix, x2, y2, z2, x1, y2, z2, r, g, b, alpha);
        addLine(buffer, matrix, x1, y2, z2, x1, y2, z1, r, g, b, alpha);

        addLine(buffer, matrix, x1, y1, z1, x1, y2, z1, r, g, b, alpha);
        addLine(buffer, matrix, x2, y1, z1, x2, y2, z1, r, g, b, alpha);
        addLine(buffer, matrix, x2, y1, z2, x2, y2, z2, r, g, b, alpha);
        addLine(buffer, matrix, x1, y1, z2, x1, y2, z2, r, g, b, alpha);

        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private void addLine(BufferBuilder buffer, Matrix4f matrix,
                         float x1, float y1, float z1,
                         float x2, float y2, float z2,
                         float r, float g, float b, float a) {
        buffer.vertex(matrix, x1, y1, z1).color(r, g, b, a);
        buffer.vertex(matrix, x2, y2, z2).color(r, g, b, a);
    }
}
