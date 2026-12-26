/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.core;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;

import com.kzjy.mobackup.wrapper.DimensionalNetworkUpgradeWrapper;

import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;

public final class DimensionalNetworkHelper {

    private DimensionalNetworkHelper() {}

    public static boolean hasActiveDimensionalNetwork(@Nullable IStorageWrapper storageWrapper) {
        if (storageWrapper == null) {
            return false;
        }
        List<DimensionalNetworkUpgradeWrapper> upgrades = storageWrapper.getUpgradeHandler()
                .getWrappersThatImplement(DimensionalNetworkUpgradeWrapper.class);
        for (DimensionalNetworkUpgradeWrapper upgrade : upgrades) {
            if (upgrade.isEnabled()) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasActiveDimensionalNetwork(@Nullable Player player) {
        if (player == null) {
            return false;
        }

        AtomicBoolean found = new AtomicBoolean(false);
        PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, invName, identifier, slotIdx) -> {
            IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
            if (hasActiveDimensionalNetwork(wrapper)) {
                found.set(true);
                return true;
            }
            return false;
        });

        return found.get();
    }
}
