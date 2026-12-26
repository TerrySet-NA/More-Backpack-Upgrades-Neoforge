/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.upgrade;

import com.kzjy.mobackup.wrapper.AmmoUpgradeWrapper;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;

public class AmmoUpgradeContainer extends UpgradeContainerBase<AmmoUpgradeWrapper, AmmoUpgradeContainer> {

    public static final String DATA_AMMO_PRIORITY = "mobackup:ammo_priority";

    public AmmoUpgradeContainer(Player player, int upgradeContainerId, AmmoUpgradeWrapper upgradeWrapper,
                                UpgradeContainerType<AmmoUpgradeWrapper, AmmoUpgradeContainer> type) {
        super(player, upgradeContainerId, upgradeWrapper, type);
    }

    @Override
    public void handlePacket(CompoundTag data) {
        if (data.contains(DATA_AMMO_PRIORITY)) {
            upgradeWrapper.setPriorityMode(data.getInt(DATA_AMMO_PRIORITY));
        }
    }
}