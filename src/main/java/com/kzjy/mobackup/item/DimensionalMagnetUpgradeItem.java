/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.item;

import com.kzjy.mobackup.wrapper.DimensionalMagnetUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;

import java.util.List;

@SuppressWarnings("null")
public class DimensionalMagnetUpgradeItem extends MagnetUpgradeItem implements IRSLinkedItem {
    public static final UpgradeType<MagnetUpgradeWrapper> TYPE = new UpgradeType<>(
            DimensionalMagnetUpgradeWrapper::new);

    public DimensionalMagnetUpgradeItem() {
        super(Config.SERVER.advancedMagnetUpgrade.magnetRange::get,
                    Config.SERVER.advancedMagnetUpgrade.filterSlots::get, 
                    Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<MagnetUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return IMoBackupUpgrade.singleConflict(MagnetUpgradeItem.class, "magnet_only_one_allowed");
    }
}