/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.wrapper;

import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.annotation.Nullable;

import com.kzjy.mobackup.core.RSBridge;
import com.kzjy.mobackup.upgrade.IPriorityRoutingUpgrade;
import com.kzjy.mobackup.util.SafetyRollbackHelper;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.refill.RefillUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.CapabilityHelper;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;

public class DimensionalRefillUpgradeWrapper extends RefillUpgradeWrapper implements IPriorityRoutingUpgrade {
    private static final int REFILL_RANGE = 3;
    private static final int COOLDOWN = 5;
    private BlockPos currentBlockPos = null;

    public DimensionalRefillUpgradeWrapper(IStorageWrapper backpackWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(backpackWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public void save() {
        super.save();
    }

    @Override
    public boolean getDefaultNetworkFirst() {
        return false; // 補貨升級預設背包優先
    }

    @Override
    public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
        if (isInCooldown(level)) {
            return;
        }

        currentBlockPos = pos.immutable();

        if (entity instanceof Player carrierPlayer) {
            refillItemForCustom(carrierPlayer, false);
        } else {
            level.getEntities(EntityType.PLAYER, new AABB(pos).inflate(REFILL_RANGE), p -> true)
                    .forEach(nearbyPlayer -> refillItemForCustom(nearbyPlayer, true));
        }
        setCooldown(level, COOLDOWN);
    }

    private void refillItemForCustom(Player targetPlayer, boolean isPlacedBlock) {
        CapabilityHelper.runOnItemHandler(targetPlayer, playerInvHandler -> InventoryHelper.iterate(getFilterLogic().getFilterHandler(), (slot, filter) -> {
            if (filter.isEmpty()) return;
            tryRefillFilterCustom(targetPlayer, isPlacedBlock, playerInvHandler, filter, getTargetSlots().getOrDefault(slot, TargetSlot.ANY));
        }));
    }

    private void tryRefillFilterCustom(Player targetPlayer, boolean isPlacedBlock, IItemHandler playerInvHandler, ItemStack filter, TargetSlot targetSlot) {
        int missingCount = getMissingCountCustom(targetSlot, targetPlayer, playerInvHandler, filter);
        if (ItemStack.isSameItemSameComponents(targetPlayer.containerMenu.getCarried(), filter)) {
            missingCount -= Math.min(missingCount, targetPlayer.containerMenu.getCarried().getCount());
        }
        if (missingCount <= 0) return;

        if (isNetworkFirst()) {
            int filledFromRs = refillFromRs(targetPlayer, isPlacedBlock, playerInvHandler, filter, targetSlot, missingCount);
            missingCount -= filledFromRs;

            if (missingCount > 0) {
                refillFromBackpack(targetPlayer, playerInvHandler, filter, targetSlot, missingCount);
            }
        } else {
            int filledFromBackpack = refillFromBackpack(targetPlayer, playerInvHandler, filter, targetSlot, missingCount);
            missingCount -= filledFromBackpack;

            if (missingCount > 0) {
                refillFromRs(targetPlayer, isPlacedBlock, playerInvHandler, filter, targetSlot, missingCount);
            }
        }
    }

    private int refillFromRs(Player targetPlayer, boolean isPlacedBlock, IItemHandler playerInvHandler, ItemStack filter, TargetSlot targetSlot, int maxCount) {
        Network network = RSBridge.getNetwork(targetPlayer.level(), getUpgradeStack(), targetPlayer, currentBlockPos, BuiltinPermission.EXTRACT, storageWrapper, isPlacedBlock);
        if (network == null) return 0;

        StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
        if (storage == null) return 0;

        ItemResource resource = ItemResource.ofItemStack(filter);
        Actor actor = RSBridge.getActor(isPlacedBlock ? null : targetPlayer);

        long simExtracted = storage.extract(resource, maxCount, Action.SIMULATE, actor);
        if (simExtracted <= 0) return 0;

        ItemStack probeStack = filter.copyWithCount((int) simExtracted);
        int canAccept = simulateFillTargetSlot(targetSlot, targetPlayer, playerInvHandler, probeStack);
        if (canAccept <= 0) return 0;

        long actuallyExtracted = storage.extract(resource, canAccept, Action.EXECUTE, actor);
        if (actuallyExtracted <= 0) return 0;

        ItemStack toFill = filter.copyWithCount((int) actuallyExtracted);
        ItemStack remaining = executeFillTargetSlot(targetSlot, targetPlayer, playerInvHandler, toFill);

        if (!remaining.isEmpty()) {
            long refunded = storage.insert(resource, remaining.getCount(), Action.EXECUTE, actor);
            if (refunded < remaining.getCount()) {
                ItemStack lost = remaining.copyWithCount(remaining.getCount() - (int) refunded);
                SafetyRollbackHelper.fallbackToBackpackOrPlayer(lost, storageWrapper, targetPlayer);
            }
        }

        return (int) actuallyExtracted - remaining.getCount();
    }

    private int refillFromBackpack(Player targetPlayer, IItemHandler playerInvHandler, ItemStack filter, TargetSlot targetSlot, int maxCount) {
        IItemHandler backpackInv = storageWrapper.getInventoryForUpgradeProcessing();

        ItemStack probeExtract = filter.copyWithCount(maxCount);
        ItemStack simExtracted = InventoryHelper.extractFromInventory(probeExtract, backpackInv, true);
        if (simExtracted.isEmpty()) return 0;

        int canAccept = simulateFillTargetSlot(targetSlot, targetPlayer, playerInvHandler, simExtracted);
        if (canAccept <= 0) return 0;

        ItemStack toExtract = filter.copyWithCount(canAccept);
        ItemStack actuallyExtracted = InventoryHelper.extractFromInventory(toExtract, backpackInv, false);
        if (actuallyExtracted.isEmpty()) return 0;

        ItemStack remaining = executeFillTargetSlot(targetSlot, targetPlayer, playerInvHandler, actuallyExtracted);

        if (!remaining.isEmpty()) {
            ItemStack backRemainder = ItemHandlerHelper.insertItem(backpackInv, remaining, false);
            if (!backRemainder.isEmpty()) {
                SafetyRollbackHelper.fallbackToBackpackOrPlayer(backRemainder, storageWrapper, targetPlayer);
            }
        }

        return actuallyExtracted.getCount() - remaining.getCount();
    }

    @Override
    public boolean pickBlock(Player player, ItemStack filter) {
        if (!upgradeItem.supportsBlockPick()) return false;

        if (isNetworkFirst()) {
            if (pickBlockFromRs(player, filter)) return true;
            return super.pickBlock(player, filter);
        } else {
            if (super.pickBlock(player, filter)) return true;
            return pickBlockFromRs(player, filter);
        }
    }

    private boolean pickBlockFromRs(Player player, ItemStack filter) {
        Network network = RSBridge.getNetwork(player.level(), getUpgradeStack(), player, currentBlockPos, BuiltinPermission.EXTRACT, storageWrapper);
        if (network == null) return false;

        StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
        if (storage == null) return false;

        ItemResource resource = ItemResource.ofItemStack(filter);
        Actor actor = RSBridge.getActor(player);

        long simExtracted = storage.extract(resource, filter.getMaxStackSize(), Action.SIMULATE, actor);
        if (simExtracted <= 0) return false;

        int targetHotbarSlot = player.getInventory().getSuitableHotbarSlot();
        ItemStack selectedItem = player.getInventory().getItem(targetHotbarSlot);

        if (!selectedItem.isEmpty()) {
            // 先完整模擬是否能收納整個 selectedItem，避免部分插入後回傳 false 導致複製或吞物品
            boolean canStashAll = canStashSelectedItem(selectedItem, network, storage, actor, player, targetHotbarSlot);
            if (!canStashAll) {
                return false;
            }
        }

        long actuallyExtracted = storage.extract(resource, simExtracted, Action.EXECUTE, actor);
        if (actuallyExtracted <= 0) {
            return false;
        }

        ItemStack toStash = selectedItem.isEmpty() ? ItemStack.EMPTY : selectedItem.copy();
        player.getInventory().setItem(targetHotbarSlot, filter.copyWithCount((int) actuallyExtracted));
        player.getInventory().selected = targetHotbarSlot;

        if (!toStash.isEmpty()) {
            executeStashSelectedItem(toStash, network, storage, actor, player);
        }

        return true;
    }

    private boolean canStashSelectedItem(ItemStack selectedItem, Network network, StorageNetworkComponent storage,
                                         Actor actor, Player player, int targetHotbarSlot) {
        int remaining = selectedItem.getCount();
        boolean canInsertRs = RSBridge.canInsert(network, player);

        if (isNetworkFirst() && canInsertRs) {
            ItemResource selectedRes = ItemResource.ofItemStack(selectedItem);
            long simRs = storage.insert(selectedRes, remaining, Action.SIMULATE, actor);
            remaining -= (int) Math.min(remaining, simRs);
            if (remaining <= 0) return true;
        }

        ItemStack simBackpackRem = storageWrapper.getInventoryForUpgradeProcessing().insertItem(selectedItem.copyWithCount(remaining), true);
        remaining = simBackpackRem.getCount();
        if (remaining <= 0) return true;

        if (canMoveSelectedToInventoryCustom(player, selectedItem.copyWithCount(remaining), targetHotbarSlot)) {
            return true;
        }

        if (!isNetworkFirst() && canInsertRs) {
            ItemResource selectedRes = ItemResource.ofItemStack(selectedItem);
            long simRs = storage.insert(selectedRes, remaining, Action.SIMULATE, actor);
            remaining -= (int) Math.min(remaining, simRs);
            if (remaining <= 0) return true;
        }

        return false;
    }

    private void executeStashSelectedItem(ItemStack toStash, Network network, StorageNetworkComponent storage,
                                          Actor actor, Player player) {
        ItemStack remaining = toStash;
        boolean canInsertRs = RSBridge.canInsert(network, player);

        if (isNetworkFirst() && canInsertRs && !remaining.isEmpty()) {
            ItemResource selectedRes = ItemResource.ofItemStack(remaining);
            long inserted = storage.insert(selectedRes, remaining.getCount(), Action.EXECUTE, actor);
            remaining = inserted >= remaining.getCount() ? ItemStack.EMPTY : remaining.copyWithCount(remaining.getCount() - (int) inserted);
        }

        if (!remaining.isEmpty()) {
            remaining = storageWrapper.getInventoryForUpgradeProcessing().insertItem(remaining, false);
        }

        if (!remaining.isEmpty()) {
            player.getInventory().add(remaining);
        }

        if (!remaining.isEmpty() && !isNetworkFirst() && canInsertRs) {
            ItemResource selectedRes = ItemResource.ofItemStack(remaining);
            long inserted = storage.insert(selectedRes, remaining.getCount(), Action.EXECUTE, actor);
            remaining = inserted >= remaining.getCount() ? ItemStack.EMPTY : remaining.copyWithCount(remaining.getCount() - (int) inserted);
        }

        if (!remaining.isEmpty()) {
            SafetyRollbackHelper.fallbackToBackpackOrPlayer(remaining, storageWrapper, player);
        }
    }

    private boolean canMoveSelectedToInventoryCustom(Player player, ItemStack stackToMove, int targetSlot) {
        int countToAdd = stackToMove.getCount();
        for (int slot = 0; slot < player.getInventory().getContainerSize() - 5; slot++) {
            if (slot == targetSlot) continue;
            ItemStack slotStack = player.getInventory().getItem(slot);
            if (slotStack.isEmpty()) {
                return true;
            } else if (ItemStack.isSameItemSameComponents(slotStack, stackToMove)) {
                countToAdd -= (slotStack.getMaxStackSize() - slotStack.getCount());
                if (countToAdd <= 0) return true;
            }
        }
        return false;
    }

    private int getMissingCountCustom(TargetSlot slot, Player player, IItemHandler playerInvHandler, ItemStack filter) {
        if (slot == TargetSlot.ANY) {
            return InventoryHelper.getCountMissingInHandler(playerInvHandler, filter, filter.getMaxStackSize());
        } else if (slot == TargetSlot.MAIN_HAND) {
            return getMissingCountInSlot(player.getMainHandItem(), filter);
        } else if (slot == TargetSlot.OFF_HAND) {
            return getMissingCountInSlot(player.getOffhandItem(), filter);
        } else {
            int toolbarIndex = slot.ordinal() - TargetSlot.TOOLBAR_1.ordinal();
            if (toolbarIndex >= 0 && toolbarIndex < 9) {
                return getMissingCountInSlot(player.getInventory().getItem(toolbarIndex), filter);
            }
        }
        return 0;
    }

    private static int getMissingCountInSlot(ItemStack stack, ItemStack filter) {
        if (stack.isEmpty()) {
            return filter.getMaxStackSize();
        }
        if (ItemStack.isSameItemSameComponents(stack, filter)) {
            return filter.getMaxStackSize() - stack.getCount();
        }
        return 0;
    }

    private int simulateFillTargetSlot(TargetSlot slot, Player player, IItemHandler playerInvHandler, ItemStack stackToAdd) {
        if (slot == TargetSlot.ANY) {
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(playerInvHandler, stackToAdd, true);
            return stackToAdd.getCount() - remainder.getCount();
        } else if (slot == TargetSlot.MAIN_HAND) {
            return simulateFillSingleSlot(player.getMainHandItem(), stackToAdd);
        } else if (slot == TargetSlot.OFF_HAND) {
            return simulateFillSingleSlot(player.getOffhandItem(), stackToAdd);
        } else {
            int toolbarIndex = slot.ordinal() - TargetSlot.TOOLBAR_1.ordinal();
            if (toolbarIndex >= 0 && toolbarIndex < 9) {
                return simulateFillSingleSlot(player.getInventory().getItem(toolbarIndex), stackToAdd);
            }
        }
        return 0;
    }

    private static int simulateFillSingleSlot(ItemStack slotStack, ItemStack stackToAdd) {
        int maxStackSize = stackToAdd.getMaxStackSize();
        if (slotStack.isEmpty()) {
            return Math.min(stackToAdd.getCount(), maxStackSize);
        }
        if (ItemStack.isSameItemSameComponents(slotStack, stackToAdd)) {
            return Math.min(stackToAdd.getCount(), maxStackSize - slotStack.getCount());
        }
        return 0;
    }

    private ItemStack executeFillTargetSlot(TargetSlot slot, Player player, IItemHandler playerInvHandler, ItemStack stackToAdd) {
        if (slot == TargetSlot.ANY) {
            return ItemHandlerHelper.insertItemStacked(playerInvHandler, stackToAdd, false);
        } else if (slot == TargetSlot.MAIN_HAND) {
            return executeFillSingleSlot(player::getMainHandItem, s -> player.setItemInHand(InteractionHand.MAIN_HAND, s), stackToAdd);
        } else if (slot == TargetSlot.OFF_HAND) {
            return executeFillSingleSlot(player::getOffhandItem, s -> player.setItemInHand(InteractionHand.OFF_HAND, s), stackToAdd);
        } else {
            int toolbarIndex = slot.ordinal() - TargetSlot.TOOLBAR_1.ordinal();
            if (toolbarIndex >= 0 && toolbarIndex < 9) {
                return executeFillSingleSlot(() -> player.getInventory().getItem(toolbarIndex), s -> player.getInventory().setItem(toolbarIndex, s), stackToAdd);
            }
        }
        return stackToAdd;
    }

    private static ItemStack executeFillSingleSlot(Supplier<ItemStack> getSlot, Consumer<ItemStack> setSlot, ItemStack stackToAdd) {
        ItemStack current = getSlot.get();
        int max = stackToAdd.getMaxStackSize();
        if (current.isEmpty()) {
            int toPut = Math.min(stackToAdd.getCount(), max);
            setSlot.accept(stackToAdd.copyWithCount(toPut));
            return stackToAdd.getCount() > toPut ? stackToAdd.copyWithCount(stackToAdd.getCount() - toPut) : ItemStack.EMPTY;
        }
        if (ItemStack.isSameItemSameComponents(current, stackToAdd)) {
            int space = max - current.getCount();
            int toGrow = Math.min(stackToAdd.getCount(), space);
            current.grow(toGrow);
            return stackToAdd.getCount() > toGrow ? stackToAdd.copyWithCount(stackToAdd.getCount() - toGrow) : ItemStack.EMPTY;
        }
        return stackToAdd;
    }
}