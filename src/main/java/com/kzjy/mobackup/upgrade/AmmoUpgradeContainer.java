package com.kzjy.mobackup.upgrade;

import com.kzjy.mobackup.wrapper.AdvancedAmmoUpgradeWrapper;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;

public class AmmoUpgradeContainer extends UpgradeContainerBase<AdvancedAmmoUpgradeWrapper, AmmoUpgradeContainer> {

    public static final String DATA_AMMO_PRIORITY = "mobackup:ammo_priority";

    public AmmoUpgradeContainer(Player player, int upgradeContainerId, AdvancedAmmoUpgradeWrapper upgradeWrapper,
                                UpgradeContainerType<AdvancedAmmoUpgradeWrapper, AmmoUpgradeContainer> type) {
        super(player, upgradeContainerId, upgradeWrapper, type);
    }

    @Override
    public void handlePacket(CompoundTag data) {
        if (data.contains(DATA_AMMO_PRIORITY)) {
            upgradeWrapper.setPriorityMode(data.getInt(DATA_AMMO_PRIORITY));
        }
    }
}