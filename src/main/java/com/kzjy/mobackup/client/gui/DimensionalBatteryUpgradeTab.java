/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.client.gui;

import java.util.List;

import com.kzjy.mobackup.mixin.SlotAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;

public class DimensionalBatteryUpgradeTab extends UpgradeSettingsTab<BatteryUpgradeContainer> {

    public DimensionalBatteryUpgradeTab(BatteryUpgradeContainer upgradeContainer, Position position, StorageScreenBase<?> screen) {
        super(upgradeContainer, position, screen,
                Component.translatable("gui.mobackup.upgrade.network_battery"),
                Component.translatable("gui.mobackup.upgrade.network_battery.tooltip"));

        openTabDimension = new Dimension(48, 68);

        // 第一排：自動充電開關 (x + 3, y + 24)
        addHideableChild(ModGuiControls.createAutoChargeButton(new Position(x + 3, y + 24), getContainer()));
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, Minecraft minecraft, int mouseX, int mouseY) {
        super.renderBg(guiGraphics, minecraft, mouseX, mouseY);
        if (getContainer().isOpen()) {
            GuiHelper.renderSlotsBackground(guiGraphics, x + 3, y + 44, 1, 1);
            GuiHelper.renderSlotsBackground(guiGraphics, x + 24, y + 44, 1, 1);
        }
    }

    @Override
    protected void moveSlotsToTab() {
        List<Slot> slots = getContainer().getSlots();
        positionSlot(slots.get(BatteryUpgradeWrapper.INPUT_SLOT), screen.getGuiLeft(), screen.getGuiTop(), 4);
        positionSlot(slots.get(BatteryUpgradeWrapper.OUTPUT_SLOT), screen.getGuiLeft(), screen.getGuiTop(), 25);
    }

    private void positionSlot(Slot slot, int screenGuiLeft, int screenGuiTop, int xOffset) {
        SlotAccessor accessor = (SlotAccessor) slot;
        accessor.mobackup$setX(x - screenGuiLeft + xOffset);
        accessor.mobackup$setY(y - screenGuiTop + 45);
    }
}