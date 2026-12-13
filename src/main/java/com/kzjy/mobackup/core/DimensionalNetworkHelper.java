package com.kzjy.mobackup.core;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;

import com.kzjy.mobackup.wrapper.DimensionalNetworkUpgradeWrapper;

import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;

public final class DimensionalNetworkHelper {

    private DimensionalNetworkHelper() {}

    public static boolean hasActiveDimensionalNetwork(@Nullable Player player) {
        if (player == null) {
            return false;
        }

        AtomicBoolean found = new AtomicBoolean(false);
        PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, invName, identifier, slotIdx) -> {
            IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
            if (wrapper == null) {
                return false;
            }
            List<DimensionalNetworkUpgradeWrapper> upgrades = wrapper.getUpgradeHandler()
                    .getWrappersThatImplement(DimensionalNetworkUpgradeWrapper.class);
            for (DimensionalNetworkUpgradeWrapper upgrade : upgrades) {
                if (upgrade.isEnabled()) {
                    found.set(true);
                    return true;
                }
            }
            return false;
        });

        return found.get();
    }
}