/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.item;

import java.util.List;

import com.kzjy.mobackup.wrapper.DimensionalXpPumpUpgradeWrapper;

import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.XpPumpUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.XpPumpUpgradeWrapper;

public class DimensionalXpPumpUpgradeItem extends XpPumpUpgradeItem implements IRSLinkedItem {

    public static final UpgradeType<XpPumpUpgradeWrapper> TYPE = new UpgradeType<>(
            DimensionalXpPumpUpgradeWrapper::new);

    public DimensionalXpPumpUpgradeItem() {
        super(Config.SERVER.xpPumpUpgrade, Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<XpPumpUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return IMoBackupUpgrade.singleConflict(XpPumpUpgradeItem.class, "xp_pump_only_one_allowed");
    }
}