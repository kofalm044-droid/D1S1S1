package com.example.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

public class VisualUi {
    public static void registerHud() {
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                ResourceLocation.fromNamespaceAndPath("modid", "hud"),
                (graphics, tickCounter) -> renderHud(graphics)
        );
    }

    private static void renderHud(GuiGraphics graphics) {
        if (!ExampleModClient.hudEnabled) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui) return;
        int x = 4, y = 4, pink = 0xFFFF69B4;
        graphics.drawString(client.font, "Visual Client", x, y, pink, true);
        y += 12;
        var pos = client.player.blockPosition();
        graphics.drawString(client.font, String.format("XYZ: %d %d %d", pos.getX(), pos.getY(), pos.getZ()), x, y, 0xFFFFFFFF, true);
        y += 12;
        graphics.drawString(client.font, "FPS: " + client.getFps(), x, y, 0xFFFFFFFF, true);
    }

    public static String swapModeName() {
        return switch (ExampleModClient.swapMode) {
            case TALISMAN_TO_SPHERE -> "Талисман ↔ Сфера";
            case TALISMAN_TO_TALISMAN -> "Талисман ↔ Талисман";
            case SPHERE_TO_SPHERE -> "Сфера ↔ Сфера";
        };
    }

    public static String airModeName() {
        return switch (ExampleModClient.airMode) {
            case MATRIX -> "Matrix";
            case SNAP -> "Snap";
            case MATRIX_SNAP -> "Matrix + Snap";
            case LOCK_HIT -> "Lock + Hit";
        };
    }

    public static String triggerModeName() {
        return switch (ExampleModClient.triggerMode) {
            case CRITS_ONLY -> "Crits Only";
            case SMART_CRITS -> "Smart Crits";
            case ANY_READY -> "Any Ready";
        };
    }

    public static final class VisualMenuScreen extends Screen {
        public VisualMenuScreen() { super(Component.literal("Visual Menu")); }

        @Override
        protected void init() {
            int panelWidth = 260, panelHeight = 160;
            int left = (this.width - panelWidth) / 2;
            int top = (this.height - panelHeight) / 2;
            addRenderableWidget(Button.builder(
                    Component.literal("HUD: " + (ExampleModClient.hudEnabled ? "ON" : "OFF")), button -> {
                        ExampleModClient.hudEnabled = !ExampleModClient.hudEnabled;
                        ModConfig.saveConfig();
                        button.setMessage(Component.literal("HUD: " + (ExampleModClient.hudEnabled ? "ON" : "OFF")));
                    }).bounds(left + 20, top + 70, panelWidth - 40, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Закрыть"), button -> onClose())
                    .bounds(left + panelWidth - 102, top + panelHeight - 29, 90, 20).build());
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            this.renderBackground(graphics, mouseX, mouseY, partialTick);
            int panelWidth = 260, panelHeight = 160;
            int left = (this.width - panelWidth) / 2;
            int top = (this.height - panelHeight) / 2;
            graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xE0181818);
            graphics.fill(left, top, left + panelWidth, top + 2, 0xFFFF69B4);
            graphics.drawCenteredString(this.font, "VISUAL MENU", this.width / 2, top + 12, 0xFFFF69B4);
            graphics.drawCenteredString(this.font, "Celestial-style glass UI", this.width / 2, top + 28, 0xFFB8B8B8);
            super.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean keyPressed(KeyEvent event
