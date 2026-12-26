/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.wrapper;

import java.util.function.Consumer;

import com.kzjy.mobackup.item.AmmoUpgradeItem;
import com.kzjy.mobackup.upgrade.IAmmoSupplyUpgrade;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

public class AmmoUpgradeWrapper extends UpgradeWrapperBase<AmmoUpgradeWrapper, AmmoUpgradeItem>
        implements IAmmoSupplyUpgrade {

    public AmmoUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public IStorageWrapper getBackpackStorageWrapper() {
        return storageWrapper;
    }

    @Override
    public boolean supportsNetwork() {
        return IAmmoSupplyUpgrade.supportsNetwork(upgrade);
    }

    @Override
    public int getPriorityMode() {
        return IAmmoSupplyUpgrade.getPriorityMode(upgrade);
    }

    @Override
    public void setPriorityMode(int mode) {
        IAmmoSupplyUpgrade.setPriorityMode(upgrade, mode);
        save();
    }

    @Override
    public void save() {
        super.save();
    }
}