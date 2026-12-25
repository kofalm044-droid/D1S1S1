package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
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

import java.util.Comparator;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public class ModActions {
    public static void resetAirHelper() {
        ExampleModClient.airCooldown = 0;
        ExampleModClient.sprintBlockTicks = 0;
        ExampleModClient.actionPauseTicks = 0;
        ExampleModClient.rotAttackDelayTicks = 0;
        ExampleModClient.hitThisFall = false;
    }

    public static void resetTriggerBot() {
        ExampleModClient.triggerCooldown = 0;
        ExampleModClient.triggerHitThisFall = false;
    }

    private static void blockSprintAfterHit(Minecraft client, Player player, int ticks) {
        ExampleModClient.sprintBlockTicks = Math.max(ExampleModClient.sprintBlockTicks, ticks);
        player.setSprinting(false);
        if (client.options != null && client.options.keySprint != null && client.options.keySprint.isDown()) {
            client.options.keySprint.setDown(false);
        }
    }

    public static void tickTriggerBot(Minecraft client, Player player) {
        if (ExampleModClient.triggerCooldown > 0) ExampleModClient.triggerCooldown--;
        if (player.onGround()) ExampleModClient.triggerHitThisFall = false;
        if (client.gameMode == null || client.screen != null || ExampleModClient.actionPauseTicks > 0) return;
        if (ExampleModClient.airHelperEnabled && ExampleModClient.airMode == ExampleModClient.AirMode.LOCK_HIT
                && ExampleModClient.rotAttackDelayTicks > 0) return;
        LivingEntity target = getCrosshairLivingTarget(client, player, ExampleModClient.TRIGGER_RANGE);
        if (target == null || ExampleModClient.triggerCooldown > 0 || player.swingTime > 0) return;
        boolean readyToHit = switch (ExampleModClient.triggerMode) {
            case CRITS_ONLY -> !player.onGround() && !ExampleModClient.triggerHitThisFall
                    && player.getAttackStrengthScale(0.92F) >= 0.92F && canCritStrike(player);
            case SMART_CRITS -> !player.onGround() && !ExampleModClient.triggerHitThisFall
                    && player.getAttackStrengthScale(0.88F) >= 0.88F && canCritStrike(player);
            case ANY_READY -> player.getAttackStrengthScale(0.94F) >= 0.94F;
        };
        if (!readyToHit) return;
        if (player.isSprinting()) player.setSprinting(false);
        client.gameMode.attack(player, target);
        player.swing(InteractionHand.MAIN_HAND);
        blockSprintAfterHit(client, player, 7);
        ExampleModClient.triggerHitThisFall = true;
        ExampleModClient.hitThisFall = true;
        ExampleModClient.triggerCooldown = weaponCooldown(player.getMainHandItem());
    }

    public static void tickAirHelper(Minecraft client, Player player, boolean aimOnlyForTrigger) {
        if (ExampleModClient.airCooldown > 0) ExampleModClient.airCooldown--;
        if (player.onGround()) ExampleModClient.hitThisFall = false;
        if (client.level == null || client.gameMode == null || client.screen != null
                || ExampleModClient.actionPauseTicks > 0) return;
        LivingEntity crosshairTarget = getCrosshairLivingTarget(client, player, ExampleModClient.AIR_RANGE);
        LivingEntity target = crosshairTarget != null ? crosshairTarget : findNearestTarget(client, player);
        if (target == null) return;
        AABB box = target.getBoundingBox();
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        Vec3 aimPoint = new Vec3(
                (box.minX + box.maxX) * 0.5 + rng.nextDouble(-0.05, 0.05),
                Mth.lerp(rng.nextDouble(0.48, 0.66), box.minY, box.maxY),
                (box.minZ + box.maxZ) * 0.5 + rng.nextDouble(-0.05, 0.05));
        if (aimOnlyForTrigger) {
            if (crosshairTarget == target) return;
            if (gentleAssistIfClose(player, aimPoint, 30.0F, 0.28F)) ExampleModClient.rotAttackDelayTicks = 1;
            return;
        }
        if (player.onGround() || ExampleModClient.hitThisFall || ExampleModClient.airCooldown > 0
                || player.swingTime > 0 || player.getAttackStrengthScale(0.92F) < 0.92F
                || !canCritStrike(player)) return;
        if (ExampleModClient.airMode == ExampleModClient.AirMode.MATRIX_SNAP) {
            if (gentleAssistIfClose(player, aimPoint, 26.0F, 0.22F)) {
                ExampleModClient.rotAttackDelayTicks = 1;
                return;
            }
        } else if (ExampleModClient.airMode == ExampleModClient.AirMode.SNAP) {
            if (gentleAssistIfClose(player, aimPoint, 32.0F, 0.35F)) {
                ExampleModClient.rotAttackDelayTicks = 1;
                return;
            }
        }
        if (ExampleModClient.rotAttackDelayTicks > 0) return;
        if (crosshairTarget == null && !isTargetInView(client, player, target)) return;
        if (player.isSprinting()) player.setSprinting(false);
        client.gameMode.attack(player, target);
        player.swing(InteractionHand.MAIN_HAND);
        blockSprintAfterHit(client, player, 8);
        ExampleModClient.hitThisFall = true;
        ExampleModClient.triggerHitThisFall = true;
        ExampleModClient.airCooldown = weaponCooldown(player.getMainHandItem());
    }

    private static LivingEntity getCrosshairLivingTarget(Minecraft client, Player player, double maxRange) {
        if (!(client.hitResult instanceof EntityHitResult entityHit)) return null;
        Entity entity = entityHit.getEntity();
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || living == player) return null;
        if (living.distanceToSqr(player) > maxRange * maxRange) return null;
        return living;
    }

    private static LivingEntity findNearestTarget(Minecraft client, Player player) {
        double rangeSq = ExampleModClient.AIR_RANGE * ExampleModClient.AIR_RANGE;
        return client.level.getEntitiesOfClass(
                        LivingEntity.class, player.getBoundingBox().inflate(ExampleModClient.AIR_RANGE),
                        entity -> entity.isAlive() && entity != player
                                && entity.distanceToSqr(player) <= rangeSq
                                && player.hasLineOfSight(entity)
                                && isTargetInView(client, player, entity))
                .stream().min(Comparator.comparingDouble(entity -> entity.distanceToSqr(player))).orElse(null);
    }

    private static boolean gentleAssistIfClose(Player player, Vec3 targetPos, float maxConeDeg, float factor) {
        Vec3 eyePos = player.getEyePosition(1.0F);
        double dx = targetPos.x - eyePos.x, dy = targetPos.y - eyePos.y, dz = targetPos.z - eyePos.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        if (horiz < 0.65) return false;
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = Mth.clamp((float) (-Math.toDegrees(Math.atan2(dy, horiz))), -80.0F, 80.0F);
        float yawDiff = Mth.wrapDegrees(targetYaw - player.getYRot());
        float pitchDiff = Mth.wrapDegrees(targetPitch - player.getXRot());
        if (Math.abs(yawDiff) > maxConeDeg || Math.abs(pitchDiff) > maxConeDeg) return false;
        if (Math.abs(yawDiff) < 1.2F && Math.abs(pitchDiff) < 1.2F) return false;
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        float yawStep = Mth.clamp(yawDiff * factor, -ExampleModClient.MAX_STEP_YAW, ExampleModClient.MAX_STEP_YAW)
                + rng.nextFloat(-0.6F, 0.6F);
        float pitchStep = Mth.clamp(pitchDiff * factor, -ExampleModClient.MAX_STEP_PITCH, ExampleModClient.MAX_STEP_PITCH)
                + rng.nextFloat(-0.4F, 0.4F);
        player.setYRot(player.getYRot() + yawStep);
        player.setXRot(Mth.clamp(player.getXRot() + pitchStep, -85.0F, 85.0F));
        return true;
    }

    private static boolean isTargetInView(Minecraft client, Player player, LivingEntity target) {
        Vec3 eyePos = player.getEyePosition(1.0F);
        Vec3 lookVec = player.getLookAngle().normalize();
        double fovDeg = client.options.fov().get();
        double halfFovRad = Math.toRadians(Mth.clamp(fovDeg * 0.45, 22.0, 70.0));
        double minDot = Math.cos(halfFovRad);
        AABB box = target.getBoundingBox();
        Vec3[] checkPoints = new Vec3[] {
                box.getCenter(),
                new Vec3((box.minX + box.maxX) * 0.5, box.minY + 0.15, (box.minZ + box.maxZ) * 0.5),
                new Vec3((box.minX + box.maxX) * 0.5, box.maxY - 0.15, (box.minZ + box.maxZ) * 0.5)
        };
        for (Vec3 point : checkPoints) {
            Vec3 toPoint = point.subtract(eyePos);
            double lenSq = toPoint.lengthSqr();
            if (lenSq < 1.0e-6) return true;
            if (lookVec.dot(toPoint.scale(1.0 / Math.sqrt(lenSq))) >= minDot) return true;
        }
        return false;
    }

    private static boolean canCritStrike(Player player) {
        return !player.isInWater() && !player.isInLava() && !player.onClimbable()
                && !player.isPassenger() && !player.isFallFlying()
                && player.getDeltaMovement().y < -0.02 && player.fallDistance > 0.0F;
    }

    private static int weaponCooldown(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 5;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
        if (id.contains("netherite_axe") || id.contains("diamond_axe")) return 13;
        if (id.endsWith("_axe")) return 15;
        if (id.endsWith("_sword")) return 8;
        if (id.contains("trident") || id.contains("spear")) return 11;
        if (id.endsWith("_pickaxe") || id.endsWith("_shovel")) return 12;
        return 7;
    }

    public static void autoSwap(Minecraft client) {
        if (client.player == null || client.gameMode == null) return;
        ItemStack offhand = client.player.getOffhandItem();
        boolean wantSphere, wantTalisman;
        switch (ExampleModClient.swapMode) {
            case TALISMAN_TO_SPHERE -> {
                if (isTalisman(offhand)) { wantSphere = true; wantTalisman = false; }
                else { wantSphere = false; wantTalisman = true; }
            }
            case TALISMAN_TO_TALISMAN -> { wantSphere = false; wantTalisman = true; }
            case SPHERE_TO_SPHERE -> { wantSphere = true; wantTalisman = false; }
            default -> { return; }
        }
        int target = findSlot(client, wantSphere, wantTalisman, offhand);
        if (target < 0) {
            ExampleModClient.action(client, wantSphere
                    ? "AutoSwap: сфера не найдена в инвентаре"
                    : "AutoSwap: талисман не найден в инвентаре");
            return;
        }
        int syncSlot = target < 9 ? target + 36 : target;
        client.gameMode.handleInventoryMouseClick(client.player.inventoryMenu.containerId,
                syncSlot, 40, ClickType.SWAP, client.player);
    }

    private static int findSlot(Minecraft client, boolean preferSphere, boolean preferTalisman, ItemStack exclude) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            if (stack.isEmpty() || ItemStack.isSameItemSameComponents(stack, exclude)) continue;
            if (preferSphere && isSphere(stack)) return i;
            if (preferTalisman && isTalisman(stack)) return i;
        }
        return -1;
    }

    private static boolean isTalisman(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        return name.contains("талисман") || name.contains("talisman") || name.contains("талик");
    }

    private static boolean isSphere(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        return name.contains("сфер") || name.contains("sphere") || name.contains("орб");
    }

    public static void usePearlFromInventory(Minecraft client) {
        if (client.player == null || client.gameMode == null) return;
        int previous = client.player.getInventory().getSelectedSlot();
        for (int slot = 0; slot < 9; slot++) {
            if (client.player.getInventory().getItem(slot).is(Items.ENDER_PEARL)) {
                client.player.getInventory().setSelectedSlot(slot);
                client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
                if (ExampleModClient.pearlReturnSlot) client.player.getInventory().setSelectedSlot(previous);
                return;
            }
        }
        int inventorySlot = -1;
        for (int slot = 9; slot < 36; slot++) {
            if (client.player.getInventory().getItem(slot).is(Items.ENDER_PEARL)) {
                inventorySlot = slot;
                break;
            }
        }
        if (inventorySlot < 0) {
            ExampleModClient.action(client, "Перл не найден в инвентаре");
            return;
        }
        int container = client.player.inventoryMenu.containerId;
        client.gameMode.handleInventoryMouseClick(container, inventorySlot, previous, ClickType.SWAP, client.player);
        client.player.getInventory().setSelectedSlot(previous);
        client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        if (ExampleModClient.pearlReturnSlot) {
            client.gameMode.handleInventoryMouseClick(container, inventorySlot, previous, ClickType.SWAP, client.player);
            client.player.getInventory().setSelectedSlot(previous);
        }
    }

    public static void useFunTimeItem(Minecraft client, String... keywords) {
        if (client.player == null || client.gameMode == null) return;
        int found = -1;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = client.player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            for (String keyword : keywords) {
                if (name.contains(keyword.toLowerCase(Locale.ROOT))) { found = slot; break; }
            }
            if (found >= 0) break;
        }
        if (found < 0) {
            ExampleModClient.action(client, "Предмет FunTime не найден в хотбаре");
            return;
        }
        client.player.getInventory().setSelectedSlot(found);
        client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
    }
}
