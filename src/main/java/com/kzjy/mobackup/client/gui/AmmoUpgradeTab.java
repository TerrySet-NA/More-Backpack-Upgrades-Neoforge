/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.client.gui;

import com.kzjy.mobackup.upgrade.AmmoUpgradeContainer;
import com.kzjy.mobackup.upgrade.IAmmoSupplyUpgrade;

import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;

public class AmmoUpgradeTab extends UpgradeSettingsTab<AmmoUpgradeContainer> {

    public AmmoUpgradeTab(AmmoUpgradeContainer upgradeContainer, Position position, StorageScreenBase<?> screen) {
        super(upgradeContainer, position, screen,
                Component.translatable("gui.mobackup.upgrade." + (IAmmoSupplyUpgrade.supportsNetwork(upgradeContainer.getUpgradeStack()) ? "network_ammo" : "ammo")),
                Component.translatable("gui.mobackup.upgrade." + (IAmmoSupplyUpgrade.supportsNetwork(upgradeContainer.getUpgradeStack()) ? "network_ammo.tooltip" : "ammo.tooltip")));

        addHideableChild(ModGuiControls.createAmmoPriorityButton(new Position(x + 3, y + 24), getContainer()));
    }

    @Override
    protected void moveSlotsToTab() {
    }
}