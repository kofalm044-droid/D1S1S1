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
        public boolean keyPressed(KeyEvent event) {
            if (event.key() == GLFW.GLFW_KEY_F6 || event.key() == GLFW.GLFW_KEY_ESCAPE) {
                onClose();
                return true;
            }
            return super.keyPressed(event);
        }

        @Override
        public void onClose() {
            Minecraft.getInstance().setScreen(null);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    public static final class BindScreen extends Screen {
        private ExampleModClient.Bind waitingFor;
        private final Map<ExampleModClient.Bind, Button> bindButtons = new EnumMap<>(ExampleModClient.Bind.class);

        public BindScreen() { super(Component.literal("Бинды")); }

        @Override
        protected void init() {
            bindButtons.clear();
            int panelWidth = 310, rowHeight = 25;
            int panelHeight = 183 + ExampleModClient.Bind.values().length * rowHeight + 34;
            int left = (this.width - panelWidth) / 2;
            int top = (this.height - panelHeight) / 2;

            addRenderableWidget(Button.builder(
                    Component.literal("Air Helper: " + (ExampleModClient.airHelperEnabled ? "ON" : "OFF")), button -> {
                        ExampleModClient.airHelperEnabled = !ExampleModClient.airHelperEnabled;
                        ModConfig.saveConfig();
                        button.setMessage(Component.literal("Air Helper: " + (ExampleModClient.airHelperEnabled ? "ON" : "OFF")));
                    }).bounds(left + 12, top + 35, (panelWidth - 30) / 2, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal("Pearl Return: " + (ExampleModClient.pearlReturnSlot ? "ON" : "OFF")), button -> {
                        ExampleModClient.pearlReturnSlot = !ExampleModClient.pearlReturnSlot;
                        ModConfig.saveConfig();
                        button.setMessage(Component.literal("Pearl Return: " + (ExampleModClient.pearlReturnSlot ? "ON" : "OFF")));
                    }).bounds(left + 18 + (panelWidth - 30) / 2, top + 35, (panelWidth - 30) / 2, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal("TriggerBot: " + (ExampleModClient.triggerBotEnabled ? "ON" : "OFF")), button -> {
                        ExampleModClient.triggerBotEnabled = !ExampleModClient.triggerBotEnabled;
                        ModConfig.saveConfig();
                        button.setMessage(Component.literal("TriggerBot: " + (ExampleModClient.triggerBotEnabled ? "ON" : "OFF")));
                    }).bounds(left + 12, top + 60, panelWidth - 24, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal("Trigger Mode: " + triggerModeName()), button -> {
                        ExampleModClient.triggerMode = ExampleModClient.TriggerMode.values()[
                                (ExampleModClient.triggerMode.ordinal() + 1) % ExampleModClient.TriggerMode.values().length];
                        ModConfig.saveConfig();
                        button.setMessage(Component.literal("Trigger Mode: " + triggerModeName()));
                    }).bounds(left + 12, top + 85, panelWidth - 24, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal(swapModeName()), button -> {
                        ExampleModClient.swapMode = ExampleModClient.SwapMode.values()[
                                (ExampleModClient.swapMode.ordinal() + 1) % ExampleModClient.SwapMode.values().length];
                        ModConfig.saveConfig();
                        button.setMessage(Component.literal(swapModeName()));
                    }).bounds(left + 12, top + 110, panelWidth - 24, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal("Air Mode: " + airModeName()), button -> {
                        ExampleModClient.airMode = ExampleModClient.AirMode.values()[
                                (ExampleModClient.airMode.ordinal() + 1) % ExampleModClient.AirMode.values().length];
                        ModConfig.saveConfig();
                        button.setMessage(Component.literal("Air Mode: " + airModeName()));
                    }).bounds(left + 12, top + 135, panelWidth - 24, 20).build());

            int y = top + 164;
            for (ExampleModClient.Bind bind : ExampleModClient.Bind.values()) {
                final ExampleModClient.Bind selected = bind;
                addRenderableWidget(Button.builder(
                        Component.literal(bind.description), button -> {
                            waitingFor = selected;
                            refreshButtons();
                        }).bounds(left + 12, y, 190, 21).build());
                Button keyButton = addRenderableWidget(Button.builder(
                        Component.literal(keyName(bind)), button -> {
                            waitingFor = selected;
                            refreshButtons();
                        }).bounds(left + 208, y, 90, 21).build());
                bindButtons.put(bind, keyButton);
                y += rowHeight;
            }

            addRenderableWidget(Button.builder(Component.literal("Закрыть"), button -> onClose())
                    .bounds(left + panelWidth - 102, top + panelHeight - 29, 90, 20).build());
            refreshButtons();
        }

        private void refreshButtons() {
            for (ExampleModClient.Bind bind : ExampleModClient.Bind.values()) {
                Button button = bindButtons.get(bind);
                if (button != null) {
                    button.setMessage(Component.literal(waitingFor == bind ? "Нажми клавишу…" : keyName(bind)));
                }
            }
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            this.renderBackground(graphics, mouseX, mouseY, partialTick);
            int panelWidth = 310;
            int panelHeight = 183 + ExampleModClient.Bind.values().length * 25 + 34;
            int left = (this.width - panelWidth) / 2;
            int top = (this.height - panelHeight) / 2;
            graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xF0181818);
            graphics.fill(left, top, left + panelWidth, top + 2, 0xFFFFFFFF);
            graphics.drawCenteredString(this.font, "KEYBINDS", this.width / 2, top + 12, 0xFFFFFFFF);
            graphics.drawCenteredString(this.font, "PROFILES & MODES", this.width / 2, top + 25, 0xFFB8B8B8);
            graphics.drawCenteredString(this.font, waitingFor == null
                    ? "Нажми на клавишу справа, чтобы изменить бинт"
                    : "Нажми новую клавишу (ESC — отмена)", this.width / 2, top + panelHeight - 43, 0xFFB8B8B8);
            super.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            int keyCode = event.key();
            if (waitingFor != null) {
                if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                    waitingFor = null;
                    refreshButtons();
                    return true;
                }
                waitingFor.mapping.setKey(InputConstants.getKey(event));
                KeyMapping.resetMapping();
                Minecraft.getInstance().options.save();
                waitingFor = null;
                refreshButtons();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT || keyCode == GLFW.GLFW_KEY_P || keyCode == GLFW.GLFW_KEY_ESCAPE) {
                onClose();
                return true;
            }
            return super.keyPressed(event);
        }

        @Override
        public void onClose() {
            ModConfig.saveConfig();
            Minecraft.getInstance().setScreen(null);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        private static String keyName(ExampleModClient.Bind bind) {
            return bind.mapping == null ? "—" : bind.mapping.getTranslatedKeyMessage().getString();
        }
    }
}package com.example.client;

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
