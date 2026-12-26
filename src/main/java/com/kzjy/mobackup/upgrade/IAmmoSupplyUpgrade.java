/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.upgrade;

import com.kzjy.mobackup.item.IRSLinkedItem;
import com.kzjy.mobackup.registry.ModDataComponents;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;

public interface IAmmoSupplyUpgrade extends IUpgradeWrapper {

    int PRIORITY_BACKPACK = 0;
    int PRIORITY_INVENTORY = 1;
    int PRIORITY_NETWORK = 2;

    IStorageWrapper getBackpackStorageWrapper();

    boolean supportsNetwork();

    int getPriorityMode();

    void setPriorityMode(int mode);

    static boolean supportsNetwork(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof IRSLinkedItem;
    }

    static int getPriorityMode(ItemStack stack) {
        boolean hasNetwork = supportsNetwork(stack);
        int defaultMode = hasNetwork ? PRIORITY_NETWORK : PRIORITY_BACKPACK;
        int mode = stack.getOrDefault(ModDataComponents.AMMO_PRIORITY.get(), defaultMode);
        if (!hasNetwork && mode == PRIORITY_NETWORK) {
            return PRIORITY_BACKPACK;
        }
        return (mode >= PRIORITY_BACKPACK && mode <= PRIORITY_NETWORK) ? mode : defaultMode;
    }

    static void setPriorityMode(ItemStack stack, int mode) {
        boolean hasNetwork = supportsNetwork(stack);
        if (mode < PRIORITY_BACKPACK || mode > PRIORITY_NETWORK || (!hasNetwork && mode == PRIORITY_NETWORK)) {
            mode = hasNetwork ? PRIORITY_NETWORK : PRIORITY_BACKPACK;
        }
        stack.set(ModDataComponents.AMMO_PRIORITY.get(), mode);
    }

    static int nextPriorityMode(ItemStack stack) {
        int current = getPriorityMode(stack);
        if (supportsNetwork(stack)) {
            return switch (current) {
                case PRIORITY_NETWORK -> PRIORITY_BACKPACK;
                case PRIORITY_BACKPACK -> PRIORITY_INVENTORY;
                default -> PRIORITY_NETWORK;
            };
        }
        return current == PRIORITY_BACKPACK ? PRIORITY_INVENTORY : PRIORITY_BACKPACK;
    }
}