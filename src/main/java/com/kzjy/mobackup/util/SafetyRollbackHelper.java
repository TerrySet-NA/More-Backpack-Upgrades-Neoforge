/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.util;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.CapabilityHelper;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;

public class SafetyRollbackHelper {

    public static void fallbackToBackpackOrPlayer(ItemStack leftover, IStorageWrapper storageWrapper, @Nullable Player player) {
        fallbackToBackpackOrWorld(leftover, storageWrapper, player,
                player != null ? player.level() : null,
                player != null ? player.blockPosition() : null);
    }

    public static void fallbackToBackpackOrWorld(ItemStack leftover, IStorageWrapper storageWrapper,
                                                 @Nullable Player player, @Nullable Level level, @Nullable BlockPos pos) {
        if (leftover == null || leftover.isEmpty()) return;

        int maxStack = Math.max(1, leftover.getMaxStackSize());
        int remainingTotal = leftover.getCount();

        while (remainingTotal > 0) {
            int chunk = Math.min(remainingTotal, maxStack);
            remainingTotal -= chunk;
            ItemStack piece = leftover.copyWithCount(chunk);

            // 1. 先嘗試塞回背包
            ItemStack remaining = storageWrapper.getInventoryForUpgradeProcessing().insertItem(piece, false);
            if (remaining.isEmpty()) continue;

            // 2. 背包塞不下且有玩家實體時，塞入玩家或掉落在玩家腳下
            if (player != null) {
                boolean[] handled = {false};
                CapabilityHelper.runOnCapability(player, Capabilities.ItemHandler.ENTITY, null, playerInv -> {
                    InventoryHelper.insertOrDropItem(player, remaining, playerInv);
                    handled[0] = true;
                });
                if (!handled[0]) {
                    player.drop(remaining, false);
                }
            } else if (level != null && !level.isClientSide() && pos != null) {
                // 3. 放置在地上的背包無玩家時，安全掉落在世界座標，避免物品消失
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, remaining);
            }
        }
    }
}
