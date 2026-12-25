package com.example;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class ExampleMod implements ClientModInitializer {
    public enum Bind {
        PANIC("Panic hide / restore", GLFW.GLFW_KEY_PAGE_UP),
        AIR_HELPER("Air Helper toggle", GLFW.GLFW_KEY_H),
        TRIGGER_BOT("TriggerBot toggle", GLFW.GLFW_KEY_V),
        AUTO_SWAP("AutoSwap", GLFW.GLFW_KEY_R),
        PEARL("Pearl from inventory", GLFW.GLFW_KEY_GRAVE_ACCENT),
        TRAP("FunTime: Trap", GLFW.GLFW_KEY_Z),
        DESOR("FunTime: Disorient", GLFW.GLFW_KEY_X),
        PLAST("FunTime: Charka (Berestya)", GLFW.GLFW_KEY_C),
        EXTRA("FunTime: Extra item", GLFW.GLFW_KEY_B),
        VISUAL_MENU("Visual Menu", GLFW.GLFW_KEY_F6);

        public final String description;
        public final int defaultKey;
        public KeyMapping mapping;
        boolean wasDown;

        Bind(String description, int defaultKey) {
            this.description = description;
            this.defaultKey = defaultKey;
        }
    }

    public enum SwapMode { TALISMAN_TO_SPHERE, TALISMAN_TO_TALISMAN, SPHERE_TO_SPHERE }
    public enum AirMode { MATRIX, SNAP, MATRIX_SNAP, LOCK_HIT }
    public enum TriggerMode { CRITS_ONLY, SMART_CRITS, ANY_READY }

    private static final Map<Bind, KeyMapping> KEYS = new EnumMap<>(Bind.class);
    private static KeyMapping menuKey;
    private static KeyMapping menuKeyAlt;
    public static SwapMode swapMode = SwapMode.TALISMAN_TO_SPHERE;
    public static AirMode airMode = AirMode.MATRIX;
    public static TriggerMode triggerMode = TriggerMode.CRITS_ONLY;
    public static boolean airHelperEnabled;
    public static boolean triggerBotEnabled;
    public static boolean panicHidden;
    private static boolean savedAirHelper;
    private static boolean savedTriggerBot;
    private static int airCooldown;
    private static int triggerCooldown;
    private static int sprintBlockTicks;
    private static int actionPauseTicks;
    private static int rotAttackDelayTicks;
    private static boolean hitThisFall;
    private static boolean triggerHitThisFall;
    public static boolean pearlReturnSlot = true;
    public static boolean hudEnabled = true;
    private static final double AIR_RANGE = 3.25;
    private static final double TRIGGER_RANGE = 3.2;
    private static final float MAX_STEP_YAW = 12.0F;
    private static final float MAX_STEP_PITCH = 8.0F;

    @Override
    public void onInitializeClient() {
        loadConfig();

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.silenthud.open_menu", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        menuKeyAlt = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.silenthud.open_menu_p", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_P, KeyMapping.Category.MISC));

        for (Bind bind : Bind.values()) {
            KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                    "key.silenthud." + bind.name().toLowerCase(Locale.ROOT),
                    InputConstants.Type.KEYSYM,
                    bind.defaultKey,
                    KeyMapping.Category.MISC));
            bind.mapping = key;
            KEYS.put(bind, key);
        }

        VisualUi.registerHud();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (actionPauseTicks > 0) actionPauseTicks--;
            if (rotAttackDelayTicks > 0) rotAttackDelayTicks--;

            if (sprintBlockTicks > 0) {
                sprintBlockTicks--;
                if (client.player != null) client.player.setSprinting(false);
            }

            boolean openMenu = (menuKey != null && menuKey.consumeClick())
                    || (menuKeyAlt != null && menuKeyAlt.consumeClick());
            if (openMenu && client.screen == null) client.setScreen(new VisualUi.BindScreen());
            if (client.screen instanceof VisualUi.BindScreen || client.screen instanceof VisualUi.VisualMenuScreen) return;

            if (pressed(client, Bind.VISUAL_MENU) && client.screen == null) {
                client.setScreen(new VisualUi.VisualMenuScreen());
            }

            if (pressed(client, Bind.PANIC)) {
                panicHidden = !panicHidden;
                if (panicHidden) {
                    savedAirHelper = airHelperEnabled;
                    savedTriggerBot = triggerBotEnabled;
                    airHelperEnabled = false;
                    triggerBotEnabled = false;
                    resetAirHelper();
                    resetTriggerBot();
                    action(client, "Мод скрыт (PgUp — вернуть)");
                } else {
                    airHelperEnabled = savedAirHelper;
                    triggerBotEnabled = savedTriggerBot;
                    action(client, "Мод восстановлен");
                }
            }
            if (panicHidden) return;

            if (pressed(client, Bind.AIR_HELPER)) {
                airHelperEnabled = !airHelperEnabled;
                resetAirHelper();
                saveConfig();
                action(client, "Air Helper: " + (airHelperEnabled ? "ON" : "OFF") + " [" + VisualUi.airModeName() + "]");
            }
            if (pressed(client, Bind.TRIGGER_BOT)) {
                triggerBotEnabled = !triggerBotEnabled;
                resetTriggerBot();
                saveConfig();
                action(client, "TriggerBot: " + (triggerBotEnabled ? "ON" : "OFF") + " [" + VisualUi.triggerModeName() + "]");
            }
            if (pressed(client, Bind.AUTO_SWAP)) { actionPauseTicks = 4; autoSwap(client); }
            if (pressed(client, Bind.PEARL)) { actionPauseTicks = 5; usePearlFromInventory(client); }
            if (pressed(client, Bind.TRAP)) { actionPauseTicks = 3; useFunTimeItem(client, "трап", "trap", "огнебор"); }
            if (pressed(client, Bind.DESOR)) { actionPauseTicks = 3; useFunTimeItem(client, "дез", "дезориент", "disorient"); }
            if (pressed(client, Bind.PLAST)) { actionPauseTicks = 3; useFunTimeItem(client, "берест", "чарк", "berest", "charka"); }
            if (pressed(client, Bind.EXTRA)) { actionPauseTicks = 3; useFunTimeItem(client, "аура", "пыль", "стан", "взрыв"); }

            if (client.player == null || client.level == null) {
                resetAirHelper();
                resetTriggerBot();
                return;
            }

            boolean lockFeedsTrigger = airHelperEnabled && airMode == AirMode.LOCK_HIT;
            if (airHelperEnabled) tickAirHelper(client, client.player, lockFeedsTrigger);
            else resetAirHelper();
            if (triggerBotEnabled || lockFeedsTrigger) tickTriggerBot(client, client.player);
            else resetTriggerBot();
        });
    }
