/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.item;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;

/**
 * 所有 MoBackup 模組自訂升級卡的基礎標記介面
 */
public interface IMoBackupUpgrade {
    static List<UpgradeItemBase.UpgradeConflictDefinition> singleConflict(Class<?> targetClass, String statusKey) {
        return List.of(new UpgradeItemBase.UpgradeConflictDefinition(
                targetClass::isInstance, 0, Component.translatable("gui.mobackup.status." + statusKey)
        ));
    }
}