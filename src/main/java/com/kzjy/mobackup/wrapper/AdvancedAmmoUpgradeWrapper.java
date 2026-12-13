package com.kzjy.mobackup.wrapper;

import java.util.function.Consumer;

import com.kzjy.mobackup.item.AdvancedAmmoUpgradeItem;
import com.kzjy.mobackup.upgrade.IAmmoSupplyUpgrade;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

public class AdvancedAmmoUpgradeWrapper extends UpgradeWrapperBase<AdvancedAmmoUpgradeWrapper, AdvancedAmmoUpgradeItem>
        implements IAmmoSupplyUpgrade {

    public AdvancedAmmoUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public IStorageWrapper getBackpackStorageWrapper() {
        return storageWrapper;
    }

    @Override
    public boolean supportsNetwork() {
        return IAmmoSupplyUpgrade.supportsNetwork(upgrade);
    }

    @Override
    public int getPriorityMode() {
        return IAmmoSupplyUpgrade.getPriorityMode(upgrade);
    }

    @Override
    public void setPriorityMode(int mode) {
        IAmmoSupplyUpgrade.setPriorityMode(upgrade, mode);
        save();
    }

    @Override
    public void save() {
        super.save();
    }
}