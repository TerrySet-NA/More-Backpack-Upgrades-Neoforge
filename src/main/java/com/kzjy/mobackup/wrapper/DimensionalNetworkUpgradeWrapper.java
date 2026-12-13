package com.kzjy.mobackup.wrapper;

import java.util.function.Consumer;

import com.kzjy.mobackup.item.DimensionalNetworkUpgradeItem;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

public class DimensionalNetworkUpgradeWrapper extends UpgradeWrapperBase<DimensionalNetworkUpgradeWrapper, DimensionalNetworkUpgradeItem> {

    public DimensionalNetworkUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }
}