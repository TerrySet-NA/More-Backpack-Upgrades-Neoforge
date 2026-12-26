/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.wrapper;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.annotation.Nullable;

import com.kzjy.mobackup.core.RSBridge;
import com.kzjy.mobackup.registry.ModDataComponents;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;

public class DimensionalBatteryUpgradeWrapper extends BatteryUpgradeWrapper {

    private static final long MIN_RS_ENERGY_RESERVE = 1000L;

    public DimensionalBatteryUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    public boolean isAutoChargeEnabled() {
        return isAutoChargeEnabled(getUpgradeStack());
    }

    public void setAutoChargeEnabled(boolean enabled) {
        setAutoChargeEnabled(getUpgradeStack(), enabled);
        save();
    }

    public static boolean isAutoChargeEnabled(ItemStack upgradeStack) {
        return upgradeStack.getOrDefault(ModDataComponents.AUTO_CHARGE.get(), true);
    }

    public static void setAutoChargeEnabled(ItemStack upgradeStack, boolean enabled) {
        upgradeStack.set(ModDataComponents.AUTO_CHARGE.get(), enabled);
    }

    private int getMaxInOutCustom() {
        double stackMultiplier = upgradeItem.getAdjustedStackMultiplier(storageWrapper);
        long baseInOut = (long) upgradeItem.getBatteryUpgradeConfig().maxInputOutput.get() * storageWrapper.getNumberOfSlotRows();
        double scaled = baseInOut * stackMultiplier;
        return scaled >= Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(1, (int) scaled);
    }

    private static long getAvailableRsEnergy(@Nullable EnergyNetworkComponent rsEnergy) {
        if (rsEnergy == null) {
            return 0L;
        }
        long stored = rsEnergy.getStored();
        long capacity = rsEnergy.getCapacity();
        if (stored <= 0L || capacity <= 0L) {
            return 0L;
        }
        // 保留至少 10%（最低 1000 FE，且不超過總容量一半）作為 RS 網路運作緩衝，避免抽乾斷網
        long reserve = Math.min(capacity / 2L, Math.max(MIN_RS_ENERGY_RESERVE, capacity / 10L));
        return Math.max(0L, stored - reserve);
    }

    private static int extractSafeFromRs(@Nullable EnergyNetworkComponent rsEnergy, int wanted) {
        if (rsEnergy == null || wanted <= 0) {
            return 0;
        }
        long available = getAvailableRsEnergy(rsEnergy);
        if (available <= 0L) {
            return 0;
        }
        long toExtract = Math.min(wanted, available);
        long extracted = rsEnergy.extract(toExtract);
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, extracted));
    }

    @Override
    public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }

        Player player = entity instanceof Player p ? p : null;
        BlockPos checkPos = player != null ? player.blockPosition() : pos;
        int maxTransfer = getMaxInOutCustom();

        // 1. 在保證 RS 網路電力充足的前提下，抽取餘量補滿背包電池
        EnergyNetworkComponent rsEnergy = getRsEnergyComponent(level, player, checkPos);
        if (rsEnergy != null && getEnergyStored() < getMaxEnergyStored()) {
            int canReceive = receiveEnergy(maxTransfer, true);
            if (canReceive > 0) {
                int extracted = extractSafeFromRs(rsEnergy, canReceive);
                if (extracted > 0) {
                    receiveEnergy(extracted, false);
                }
            }
        }

        // 2. 執行原版充／放電槽邏輯
        super.tick(entity, level, pos);

        // 3. 自動充電（背包內部物品 + 玩家裝備／Curios／主物品欄）
        if (isAutoChargeEnabled()) {
            int remainingBudget = maxTransfer;
            ItemStack selfBackpack = storageWrapper.getWrappedStorageStack();

            remainingBudget = chargeBackpackItems(selfBackpack, rsEnergy, remainingBudget);

            if (player != null && remainingBudget > 0) {
                chargePlayerItems(player, selfBackpack, rsEnergy, remainingBudget);
            }
        }
    }

    @Nullable
    private EnergyNetworkComponent getRsEnergyComponent(Level level, @Nullable Player player, BlockPos checkPos) {
        Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, checkPos, BuiltinPermission.EXTRACT, storageWrapper, player == null);
        if (network == null) {
            return null;
        }
        return network.getComponent(EnergyNetworkComponent.class);
    }

    private static boolean hasReceivableEnergy(ItemStack stack) {
        IEnergyStorage target = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return target != null && target.canReceive() && target.receiveEnergy(1, true) > 0;
    }

    private int chargeBackpackItems(ItemStack selfBackpack, @Nullable EnergyNetworkComponent rsEnergy, int remainingBudget) {
        InventoryHandler inv = storageWrapper.getInventoryHandler();
        for (int slot = 0; slot < inv.getSlots() && remainingBudget > 0; slot++) {
            ItemStack stack = inv.getStackInSlot(slot);
            if (stack.isEmpty() || stack == selfBackpack || !hasReceivableEnergy(stack)) {
                continue;
            }
            ItemStack copy = stack.copy();
            int supplied = tryChargeStack(copy, rsEnergy, remainingBudget);
            if (supplied > 0) {
                inv.setStackInSlot(slot, copy);
                remainingBudget -= supplied;
            }
        }
        return remainingBudget;
    }

    private void chargePlayerItems(Player player, ItemStack selfBackpack, @Nullable EnergyNetworkComponent rsEnergy, int maxBudget) {
        int remainingBudget = maxBudget;
        Set<ItemStack> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        boolean inventoryChanged = false;

        // 3.1 裝備欄與 Curios 飾品欄
        List<IItemHandler> equipmentHandlers = InventoryHelper.getEquipmentItemHandlersFromPlayer(player);
        for (IItemHandler handler : equipmentHandlers) {
            for (int slot = 0; slot < handler.getSlots() && remainingBudget > 0; slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (stack.isEmpty() || stack == selfBackpack || !visited.add(stack) || !hasReceivableEnergy(stack)) {
                    continue;
                }
                if (handler instanceof IItemHandlerModifiable modifiable) {
                    ItemStack copy = stack.copy();
                    int supplied = tryChargeStack(copy, rsEnergy, remainingBudget);
                    if (supplied > 0) {
                        modifiable.setStackInSlot(slot, copy);
                        visited.add(copy);
                        remainingBudget -= supplied;
                    }
                } else {
                    int supplied = tryChargeStack(stack, rsEnergy, remainingBudget);
                    if (supplied > 0) {
                        remainingBudget -= supplied;
                    }
                }
            }
            if (remainingBudget <= 0) {
                return;
            }
        }

        // 3.2 玩家主物品欄與快捷欄（跳過已在 3.1 充電過的裝備／副手／手持實例）
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && remainingBudget > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || stack == selfBackpack || !visited.add(stack) || !hasReceivableEnergy(stack)) {
                continue;
            }
            int supplied = tryChargeStack(stack, rsEnergy, remainingBudget);
            if (supplied > 0) {
                remainingBudget -= supplied;
                inventoryChanged = true;
            }
        }

        if (inventoryChanged) {
            inv.setChanged();
        }
    }

    private int tryChargeStack(ItemStack stack, @Nullable EnergyNetworkComponent rsEnergy, int maxTransfer) {
        if (stack.isEmpty() || maxTransfer <= 0) {
            return 0;
        }

        IEnergyStorage target = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (target == null || !target.canReceive()) {
            return 0;
        }

        int needed = target.receiveEnergy(maxTransfer, true);
        if (needed <= 0) {
            return 0;
        }

        int supplied = 0;

        // 優先在有安全餘量時從 RS 控制器抽電
        int fromRs = extractSafeFromRs(rsEnergy, needed);
        if (fromRs > 0) {
            supplied += target.receiveEnergy(fromRs, false);
        }

        // RS 電力不足安全線或未連線時，改由背包電池緩衝補上
        int stillNeeded = needed - supplied;
        if (stillNeeded > 0 && getEnergyStored() > 0) {
            int canExtract = extractEnergy(stillNeeded, true);
            if (canExtract > 0) {
                int accepted = target.receiveEnergy(canExtract, false);
                if (accepted > 0) {
                    extractEnergy(accepted, false);
                    supplied += accepted;
                }
            }
        }

        return supplied;
    }
}