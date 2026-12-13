package com.kzjy.mobackup.item;

import java.util.List;

import com.kzjy.mobackup.wrapper.DimensionalNetworkUpgradeWrapper;

import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

@SuppressWarnings("null")
public class DimensionalNetworkUpgradeItem extends UpgradeItemBase<DimensionalNetworkUpgradeWrapper> implements IMoBackupUpgrade {

    public static final UpgradeType<DimensionalNetworkUpgradeWrapper> TYPE =
            new UpgradeType<>(DimensionalNetworkUpgradeWrapper::new);

    public DimensionalNetworkUpgradeItem() {
        super(Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<DimensionalNetworkUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of(new UpgradeConflictDefinition(
                item -> item instanceof DimensionalNetworkUpgradeItem,
                0,
                Component.translatable("gui.mobackup.status.dimensional_network_only_one_allowed")
        ));
    }

    @Override
    public int getUpgradesPerStorage(String storageType) {
        return Integer.MAX_VALUE;
    }

    @Override
    public int getUpgradesInGroupPerStorage(String storageType) {
        return Integer.MAX_VALUE;
    }
}