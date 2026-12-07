package com.example.triggerbot.core;

import com.example.triggerbot.config.AimSettings;
import com.example.triggerbot.config.TriggerBotConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;

/**
 * Hafif nisan yardimi (yalnizca oyuncu hedefleri). Trigger modullerinden bagimsizdir.
 *
 * Iki calisma bicimi:
 *  - Kilit KAPALI: nisangaha en yakin oyuncu secilir (histerezisle kararli).
 *  - Kilit ACIK:   yalnizca kullanicinin sectigi tek oyuncu takip edilir; otomatik hedef degistirme yoktur.
 *                  Hedef olurse, menzil/gorus disinda kalirsa (sure asimi) veya oyundan cikarsa kilit birakilir.
 */
public final class AimAssistModule {
    private static final float DEADZONE_DEG = 0.4f;
    private static final float USER_OVERRIDE_DEG = 6.0f;
    private static final int PAUSE_TICKS = 10;
    private static final float MOUSE_SCALE = 0.15f;

    private int targetId = -1;
    private int pauseTicks = 0;
    private boolean hasLast = false;
    private float lastYaw, lastPitch;

    /** Modul ici gecici durumu temizler. Hedef kilidini BIRAKMAZ (o kullanicinin kontrolundedir). */
    public void reset() {
        targetId = -1;
        pauseTicks = 0;
        hasLast = false;
    }

    public void tick(MinecraftClient mc) {
        AimSettings cfg = TriggerBotConfig.get().aim;
        ClientPlayerEntity player = mc.player;
        ClientWorld world = mc.world;

        if (!cfg.enabled || player == null || world == null
                || mc.currentScreen != null || mc.isPaused()
                || !player.isAlive() || player.isSpectator()) {
            reset();
            return;
        }

        // Oyuncu kameray kendisi hizlica oynattiysa yardim kisa sure durur.
        if (hasLast) {
            float userYaw = Math.abs(MathHelper.wrapDegrees(player.getYaw() - lastYaw));
            float userPitch = Math.abs(player.getPitch() - lastPitch);
            if (userYaw > USER_OVERRIDE_DEG || userPitch > USER_OVERRIDE_DEG) {
                pauseTicks = PAUSE_TICKS;
            }
        }
        hasLast = false;

        // Kilit durumu her tick izlenir (kaybolan hedef zamaninda birakilsin).
        Entity target = null;
        if (cfg.targetLock) {
            target = resolveLocked(mc, player, world, cfg);
        }

        if (pauseTicks > 0) {
            pauseTicks--;
            targetId = -1;
            return;
        }
        if (cfg.requireAttackKey && !mc.options.attackKey.isPressed()) {
            targetId = -1;
            return;
        }
        if (cfg.onlyMelee && !isMelee(player.getMainHandStack())) {
            targetId = -1;
            return;
        }
        if (player.isUsingItem()) return;

        if (!cfg.targetLock) {
            target = pickTarget(player, world, cfg, targetId);
        }
        if (target == null) {
            targetId = -1;
            return;
        }
        targetId = target.getId();

        Vec3d eye = player.getEyePos();
        Vec3d aim = aimPoint(target);
        double dx = aim.x - eye.x;
        double dy = aim.y - eye.y;
        double dz = aim.z - eye.z;

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));

        float deltaYaw = MathHelper.wrapDegrees(targetYaw - player.getYaw());
        float deltaPitch = targetPitch - player.getPitch();

        float stepYaw = step(deltaYaw, cfg.strength, cfg.maxStep);
        float stepPitch = cfg.adjustPitch ? step(deltaPitch, cfg.strength * 0.5f, cfg.maxStep * 0.5f) : 0f;

        if (stepYaw != 0f || stepPitch != 0f) {
            player.changeLookDirection(stepYaw / MOUSE_SCALE, stepPitch / MOUSE_SCALE);
        }
        lastYaw = player.getYaw();
        lastPitch = player.getPitch();
        hasLast = true;
    }

    /** Kullanici kilit istediginde nisangahtaki en uygun oyuncuyu dondurur (yoksa null). */
    public PlayerEntity pickForLock(MinecraftClient mc) {
        AimSettings cfg = TriggerBotConfig.get().aim;
        if (mc.player == null || mc.world == null) return null;
        Entity e = pickTarget(mc.player, mc.world, cfg, -1);
        return e instanceof PlayerEntity p ? p : null;
    }

    // ---- kilit takibi ----

    /** Kilitli oyuncuyu dondurur; gecersizse null. Olu hedefte kilidi hemen, diger durumlarda sure asiminda birakir. */
    private Entity resolveLocked(MinecraftClient mc, ClientPlayerEntity player, ClientWorld world, AimSettings cfg) {
        if (!TargetLock.isLocked()) return null;

        PlayerEntity locked = world.getPlayerByUuid(TargetLock.id());
        if (locked != null && !locked.isAlive()) {
            endLock(player, "msg.triggerbot.lock_dead");
            return null;
        }

        boolean valid = locked != null
                && PlayerTargets.isValid(player, locked, cfg.ignoreInvisible, cfg.ignoreTeammates)
                && player.distanceTo(locked) <= cfg.range
                && (!cfg.visibilityCheck || isVisible(world, player, locked));

        if (!valid) {
            if (TargetLock.addLostTick() > Math.round(cfg.lockLossSeconds * 20f)) {
                endLock(player, "msg.triggerbot.lock_lost");
            }
            return null;
        }
        TargetLock.clearLost();
        return locked;
    }

    private static void endLock(ClientPlayerEntity player, String messageKey) {
        String name = TargetLock.name();
        TargetLock.release();
        player.sendMessage(Text.translatable(messageKey, name).formatted(Formatting.YELLOW), true);
    }

    // ---- hedef secimi (kilit kapaliyken veya kilit icin aday secerken) ----

    private Entity pickTarget(ClientPlayerEntity player, ClientWorld world, AimSettings cfg, int preferredId) {
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F);
        Box box = player.getBoundingBox().expand(cfg.range);
        List<Entity> candidates = world.getOtherEntities(player, box,
                e -> PlayerTargets.isValid(player, e, cfg.ignoreInvisible, cfg.ignoreTeammates));

        Entity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : candidates) {
            Vec3d toTarget = aimPoint(e).subtract(eye);
            double dist = toTarget.length();
            if (dist < 1.0E-4 || dist > cfg.range) continue;

            double cos = MathHelper.clamp(look.dotProduct(toTarget.multiply(1.0 / dist)), -1.0, 1.0);
            double angle = Math.toDegrees(Math.acos(cos));

            boolean current = e.getId() == preferredId;
            double limit = current ? cfg.fov * 1.3 : cfg.fov;
            if (angle > limit) continue;

            if (cfg.visibilityCheck && !isVisible(world, player, e)) continue;

            double score = current ? angle - 5.0 : angle;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    private static boolean isVisible(ClientWorld world, ClientPlayerEntity player, Entity e) {
        var hit = world.raycast(new RaycastContext(player.getEyePos(), aimPoint(e),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.MISS;
    }

    private static float step(float delta, float strength, float maxStep) {
        if (Math.abs(delta) < DEADZONE_DEG) return 0f;
        return MathHelper.clamp(delta * strength, -maxStep, maxStep);
    }

    private static Vec3d aimPoint(Entity e) {
        return new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.75, e.getZ());
    }

    private static boolean isMelee(ItemStack stack) {
        return stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES);
    }
}
