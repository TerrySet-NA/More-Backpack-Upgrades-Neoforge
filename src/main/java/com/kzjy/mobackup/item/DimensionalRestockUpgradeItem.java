/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.item;

import com.kzjy.mobackup.wrapper.DimensionalRestockUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.restock.RestockUpgradeItem;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.restock.RestockUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

import java.util.List;

public class DimensionalRestockUpgradeItem extends RestockUpgradeItem implements IRSLinkedItem {
    public static final UpgradeType<RestockUpgradeWrapper> TYPE = new UpgradeType<>(
            DimensionalRestockUpgradeWrapper::new);

    public DimensionalRestockUpgradeItem() {
        super(Config.SERVER.advancedRestockUpgrade.filterSlots::get);
    }

    @Override
    public UpgradeType<RestockUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return IMoBackupUpgrade.singleConflict(RestockUpgradeItem.class, "restock_only_one_allowed");
    }
}