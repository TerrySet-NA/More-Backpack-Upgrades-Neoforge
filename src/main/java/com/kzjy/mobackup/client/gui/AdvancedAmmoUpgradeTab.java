package com.kzjy.mobackup.client.gui;

import com.kzjy.mobackup.core.RSBridge;
import com.kzjy.mobackup.upgrade.AmmoUpgradeContainer;
import com.kzjy.mobackup.upgrade.IAmmoSupplyUpgrade;

import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;

public class AdvancedAmmoUpgradeTab extends UpgradeSettingsTab<AmmoUpgradeContainer> {

    public AdvancedAmmoUpgradeTab(AmmoUpgradeContainer upgradeContainer, Position position, StorageScreenBase<?> screen) {
        super(upgradeContainer, position, screen,
                Component.translatable("gui.mobackup.upgrade." + (IAmmoSupplyUpgrade.supportsNetwork(upgradeContainer.getUpgradeStack()) ? "network_ammo" : "advanced_ammo")),
                Component.translatable("gui.mobackup.upgrade." + (IAmmoSupplyUpgrade.supportsNetwork(upgradeContainer.getUpgradeStack()) ? "network_ammo.tooltip" : "advanced_ammo.tooltip")));

        addHideableChild(ModGuiControls.createAmmoPriorityButton(new Position(x + 3, y + 24), getContainer()));
    }

    @Override
    protected void moveSlotsToTab() {
    }
}