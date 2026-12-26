/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.item;

import com.kzjy.mobackup.wrapper.DimensionalRefillUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.refill.RefillUpgradeItem;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.refill.RefillUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

import java.util.List;

public class DimensionalRefillUpgradeItem extends RefillUpgradeItem implements IRSLinkedItem {
    public static final UpgradeType<RefillUpgradeWrapper> TYPE = new UpgradeType<>(
            DimensionalRefillUpgradeWrapper::new);

    public DimensionalRefillUpgradeItem() {
        super(Config.SERVER.advancedRefillUpgrade.filterSlots::get, true, true);
    }

    @Override
    public UpgradeType<RefillUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return IMoBackupUpgrade.singleConflict(RefillUpgradeItem.class, "refill_only_one_allowed");
    }
}