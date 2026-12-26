/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.client.gui;

import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ToggleButton;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.alchemy.AlchemyUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.alchemy.AlchemyUpgradeTab;

public class DimensionalAlchemyUpgradeTab extends AlchemyUpgradeTab {
    private static final int BUTTON_ROW_Y = 24;

    public DimensionalAlchemyUpgradeTab(AlchemyUpgradeContainer upgradeContainer, Position position, StorageScreenBase<?> screen) {
        super(upgradeContainer, position, screen,
                Component.translatable("gui.mobackup.upgrade.network_alchemy"),
                Component.translatable("gui.mobackup.upgrade.network_alchemy.tooltip"),
                true);

        // 統一排列在父類預留的頂部按鈕列 (y + 24)，避免壓到 y + 44 起的藥水過濾槽
        int buttonX = x + 3;

        addHideableChild(ModGuiControls.createPriorityButton(new Position(buttonX, y + BUTTON_ROW_Y), getContainer()));
        buttonX += 18;

        addHideableChild(new ToggleButton<>(new Position(buttonX, y + BUTTON_ROW_Y), ANY_EFFECT_MISSING,
                button -> getContainer().toggleMatchAll(), () -> getContainer().shouldMatchAll()));
        buttonX += 18;

        addHideableChild(new ToggleButton<>(new Position(buttonX, y + BUTTON_ROW_Y), MATCH_DURATION,
                button -> getContainer().toggleMatchDuration(), () -> getContainer().shouldMatchDuration()));
        buttonX += 18;

        addHideableChild(new ToggleButton<>(new Position(buttonX, y + BUTTON_ROW_Y), MATCH_AMPLIFIER,
                button -> getContainer().toggleMatchAmplifier(), () -> getContainer().shouldMatchAmplifier()));
        buttonX += 18;

        if (getContainer().hasEntityMatchOption()) {
            addHideableChild(new ToggleButton<>(new Position(buttonX, y + BUTTON_ROW_Y), ENTITY_MATCH,
                    button -> getContainer().toggleEntityMatch(), () -> getContainer().getEntityMatch()));
        }
    }
}
