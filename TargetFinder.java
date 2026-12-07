package com.example.triggerbot.core;

import com.example.triggerbot.config.ProfileSettings;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Crosshair'in tam uzerindeki gecerli OYUNCUYU bulur. Tek raycast (hafif). */
public final class TargetFinder {
    private TargetFinder() {}

    public static Entity find(ClientPlayerEntity player, ClientWorld world, ProfileSettings cfg) {
        double reach = cfg.reach;
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d end = eye.add(look.multiply(reach));
        Box searchBox = player.getBoundingBox().stretch(look.multiply(reach)).expand(1.0);

        EntityHitResult hit = ProjectileUtil.raycast(
                player, eye, end, searchBox,
                e -> !e.isSpectator() && e.canHit()
                        && PlayerTargets.isValid(player, e, cfg.ignoreInvisible, cfg.ignoreTeammates),
                reach * reach
        );
        if (hit == null) return null;

        if (cfg.blockCheck) {
            BlockHitResult block = world.raycast(new RaycastContext(
                    eye, hit.getPos(),
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    player));
            if (block.getType() != HitResult.Type.MISS) return null;
        }
        return hit.getEntity();
    }
}
