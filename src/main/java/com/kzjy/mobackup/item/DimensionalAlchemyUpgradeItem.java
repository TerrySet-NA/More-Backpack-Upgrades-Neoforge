/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.item;

import com.kzjy.mobackup.wrapper.DimensionalAlchemyUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.alchemy.AlchemyUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.alchemy.AlchemyUpgradeWrapper;

import java.util.List;

public class DimensionalAlchemyUpgradeItem extends AlchemyUpgradeItem implements IRSLinkedItem {
    public static final UpgradeType<AlchemyUpgradeWrapper> TYPE = new UpgradeType<>(
            DimensionalAlchemyUpgradeWrapper::new);

    public DimensionalAlchemyUpgradeItem() {
        super(Config.SERVER.advancedAlchemyUpgrade.filterSlots::get, Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<AlchemyUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return IMoBackupUpgrade.singleConflict(AlchemyUpgradeItem.class, "alchemy_only_one_allowed");
    }
}