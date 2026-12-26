/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.item;

import com.kzjy.mobackup.wrapper.DimensionalPumpUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pump.PumpUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pump.PumpUpgradeWrapper;

import java.util.List;

public class DimensionalPumpUpgradeItem extends PumpUpgradeItem implements IRSLinkedItem {
    public static final UpgradeType<PumpUpgradeWrapper> TYPE = new UpgradeType<>(
            DimensionalPumpUpgradeWrapper::new);

    public DimensionalPumpUpgradeItem() {
        super(true, true, true,
                Config.SERVER.pumpUpgrade,
                Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<PumpUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return IMoBackupUpgrade.singleConflict(PumpUpgradeItem.class, "pump_only_one_allowed");
    }
}