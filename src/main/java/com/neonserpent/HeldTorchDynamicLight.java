package com.neonserpent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side dynamic torch light.
 *
 * The brightness mixin uses this light source when Minecraft calculates block
 * lightmaps. Nearby render sections are rebuilt when the source moves so the
 * lighting follows the player without placing or changing any world blocks.
 */
public final class HeldTorchDynamicLight {
    private static final double MAX_RADIUS = 7.75;
    private static final double MAX_RADIUS_SQUARED = MAX_RADIUS * MAX_RADIUS;

    private static ClientLevel lastWorld;
    private static Vec3 lastPosition;
    private static int lastLuminance;

    private HeldTorchDynamicLight() {
    }

    static void tick(Minecraft client) {
        ClientLevel world = client.level;
        LocalPlayer player = client.player;

        if (world == null || player == null) {
            lastWorld = null;
            lastPosition = null;
            lastLuminance = 0;
            return;
        }

        if (lastWorld != world) {
            lastWorld = world;
            lastPosition = null;
            lastLuminance = 0;
        }

        int luminance = Math.max(
            luminance(player.getMainHandItem().getItem()),
            luminance(player.getOffhandItem().getItem())
        );

        if (luminance == 0) {
            if (lastPosition != null) {
                markAffectedSections(client, lastPosition);
            }
            lastPosition = null;
            lastLuminance = 0;
            return;
        }

        Vec3 position = new Vec3(
            player.getX(),
            player.getY() + player.getBbHeight() * 0.55,
            player.getZ()
        );

        boolean moved = lastPosition == null || lastPosition.distanceToSqr(position) > 0.04;
        boolean changed = lastLuminance != luminance;
        if (!moved && !changed) {
            return;
        }

        if (lastPosition != null) {
            markAffectedSections(client, lastPosition);
        }
        markAffectedSections(client, position);

        lastPosition = position;
        lastLuminance = luminance;
    }

    public static double getDynamicLightLevel(BlockAndTintGetter level, BlockPos blockPos) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || client.level == null || level != client.level) {
            return 0.0;
        }

        int luminance = Math.max(
            luminance(player.getMainHandItem().getItem()),
            luminance(player.getOffhandItem().getItem())
        );
        if (luminance == 0) {
            return 0.0;
        }

        double dx = blockPos.getX() + 0.5 - player.getX();
        double dy = blockPos.getY() + 0.5 - (player.getY() + player.getBbHeight() * 0.55);
        double dz = blockPos.getZ() + 0.5 - player.getZ();
        double distanceSquared = dx * dx + dy * dy + dz * dz;

        if (distanceSquared >= MAX_RADIUS_SQUARED) {
            return 0.0;
        }

        double distance = Math.sqrt(distanceSquared);
        return luminance * (1.0 - distance / MAX_RADIUS);
    }

    private static int luminance(Item item) {
        if (item == Items.TORCH) return 14;
        if (item == Items.SOUL_TORCH) return 10;
        if (item == Items.REDSTONE_TORCH) return 7;
        return 0;
    }

    private static void markAffectedSections(Minecraft client, Vec3 source) {
        if (client.levelRenderer == null) {
            return;
        }

        int minSectionX = (int) Math.floor((source.x - MAX_RADIUS) / 16.0);
        int maxSectionX = (int) Math.floor((source.x + MAX_RADIUS) / 16.0);
        int minSectionY = (int) Math.floor((source.y - MAX_RADIUS) / 16.0);
        int maxSectionY = (int) Math.floor((source.y + MAX_RADIUS) / 16.0);
        int minSectionZ = (int) Math.floor((source.z - MAX_RADIUS) / 16.0);
        int maxSectionZ = (int) Math.floor((source.z + MAX_RADIUS) / 16.0);

        for (int sectionX = minSectionX; sectionX <= maxSectionX; sectionX++) {
            double dx = distanceToSection(source.x, sectionX);
            for (int sectionY = minSectionY; sectionY <= maxSectionY; sectionY++) {
                double dy = distanceToSection(source.y, sectionY);
                for (int sectionZ = minSectionZ; sectionZ <= maxSectionZ; sectionZ++) {
                    double dz = distanceToSection(source.z, sectionZ);
                    if (dx * dx + dy * dy + dz * dz <= MAX_RADIUS_SQUARED) {
                        client.levelRenderer.setSectionDirty(sectionX, sectionY, sectionZ);
                    }
                }
            }
        }
    }

    private static double distanceToSection(double coordinate, int section) {
        double minimum = section * 16.0;
        double maximum = minimum + 16.0;
        if (coordinate < minimum) return minimum - coordinate;
        if (coordinate > maximum) return coordinate - maximum;
        return 0.0;
    }
}
