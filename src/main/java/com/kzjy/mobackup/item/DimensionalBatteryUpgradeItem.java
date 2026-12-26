/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.item;

import java.util.List;

import com.kzjy.mobackup.wrapper.DimensionalBatteryUpgradeWrapper;

import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;

public class DimensionalBatteryUpgradeItem extends BatteryUpgradeItem implements IRSLinkedItem {

    public static final UpgradeType<BatteryUpgradeWrapper> TYPE = new UpgradeType<>(
            DimensionalBatteryUpgradeWrapper::new);

    public DimensionalBatteryUpgradeItem() {
        super(Config.SERVER.batteryUpgrade, Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<BatteryUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return IMoBackupUpgrade.singleConflict(BatteryUpgradeItem.class, "battery_only_one_allowed");
    }
}