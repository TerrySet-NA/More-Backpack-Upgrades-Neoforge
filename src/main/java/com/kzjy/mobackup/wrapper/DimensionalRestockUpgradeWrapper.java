/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.wrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;

import com.kzjy.mobackup.core.RSBridge;
import com.kzjy.mobackup.upgrade.IPriorityRoutingUpgrade;
import com.kzjy.mobackup.util.SafetyRollbackHelper;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.restock.RestockUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemHandler;

public class DimensionalRestockUpgradeWrapper extends RestockUpgradeWrapper implements IPriorityRoutingUpgrade {

    public DimensionalRestockUpgradeWrapper(IStorageWrapper backpackWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(backpackWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public void save() {
        super.save();
    }

    public void performQuickRestockFromLinkedRs(Player messageTarget, Level safeLevel) {
        if (RSBridge.getCoordinate(getUpgradeStack()) == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.network_card.not_found"), true);
            return;
        }

        // 位置以正在操作 GUI 的玩家 (messageTarget) 為準檢測距離，身分以 actionPlayer 為準
        Network linkedNetwork = RSBridge.getNetwork(safeLevel, getUpgradeStack(), messageTarget, messageTarget.blockPosition(), BuiltinPermission.EXTRACT, storageWrapper);
        if (linkedNetwork == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.no_permission.extract"), true);
            return;
        }

        List<ItemStack> transferred = restockFromRsToBackpack(linkedNetwork, messageTarget);
        int count = transferred.size();
        String key = count > 0 ? "gui.sophisticatedbackpacks.status.stacks_restocked" : "gui.sophisticatedbackpacks.status.nothing_to_restock";
        messageTarget.displayClientMessage(Component.translatable(key, count), true);
    }

    @Override
    public void onHandlerInteract(IItemHandler itemHandler, @Nullable Player player) {
        if (player == null) return;
        List<ItemStack> transferred = restockFromHandlerWithPriority(itemHandler, player);
        int stacksRestocked = transferred.size();
        String translKey = stacksRestocked > 0 ? "gui.sophisticatedbackpacks.status.stacks_restocked" : "gui.sophisticatedbackpacks.status.nothing_to_restock";
        player.displayClientMessage(Component.translatable(translKey, stacksRestocked), true);
    }

    public List<ItemStack> restockFromHandlerWithPriority(IItemHandler sourceHandler, Player player) {
        List<ItemStack> transferred = new ArrayList<>();
        Level level = player.level();
        Network linkedNetwork = RSBridge.getNetwork(level, getUpgradeStack(), player, null, BuiltinPermission.INSERT, storageWrapper);
        StorageNetworkComponent targetStorage = linkedNetwork != null ? linkedNetwork.getComponent(StorageNetworkComponent.class) : null;

        ITrackedContentsItemHandler backpackInventory = storageWrapper.getInventoryForUpgradeProcessing();
        Actor actor = RSBridge.getActor(player);

        for (int slot = 0; slot < sourceHandler.getSlots(); slot++) {
            while (true) {
                ItemStack inSlot = sourceHandler.getStackInSlot(slot);
                if (inSlot.isEmpty() || !getFilterLogic().matchesFilter(inSlot)) break;

                int beforeCount = inSlot.getCount();
                ItemStack simExtract = sourceHandler.extractItem(slot, beforeCount, true);
                if (simExtract.isEmpty()) break;

                int availableCount = simExtract.getCount();
                int toRs = 0;
                int toBackpack = 0;

                if (isNetworkFirst()) {
                    if (targetStorage != null) {
                        ItemResource res = ItemResource.ofItemStack(simExtract);
                        long rsCanAccept = targetStorage.insert(res, availableCount, Action.SIMULATE, actor);
                        toRs = (int) Math.min(availableCount, rsCanAccept);
                    }
                    int leftoverForBackpack = availableCount - toRs;
                    if (leftoverForBackpack > 0) {
                        toBackpack = calculateAcceptableForBackpack(backpackInventory, simExtract, leftoverForBackpack);
                    }
                } else {
                    toBackpack = calculateAcceptableForBackpack(backpackInventory, simExtract, availableCount);
                    int leftoverForRs = availableCount - toBackpack;
                    if (leftoverForRs > 0 && targetStorage != null) {
                        ItemResource res = ItemResource.ofItemStack(simExtract);
                        long rsCanAccept = targetStorage.insert(res, leftoverForRs, Action.SIMULATE, actor);
                        toRs = (int) Math.min(leftoverForRs, rsCanAccept);
                    }
                }

                int totalToMove = toRs + toBackpack;
                if (totalToMove <= 0) break;

                ItemStack realExtracted = sourceHandler.extractItem(slot, totalToMove, false);
                if (realExtracted.isEmpty()) break;

                boolean stoppedEarly = totalToMove < availableCount;
                int remainingExtracted = realExtracted.getCount();

                // 1. 優先目標與備援目標依序注入
                if (isNetworkFirst()) {
                    if (toRs > 0 && targetStorage != null && remainingExtracted > 0) {
                        int countForRs = Math.min(toRs, remainingExtracted);
                        remainingExtracted -= countForRs;
                        if (!insertIntoTargetRs(targetStorage, sourceHandler, realExtracted, countForRs, actor, player, transferred)) {
                            stoppedEarly = true;
                        }
                    }
                    if (toBackpack > 0 && remainingExtracted > 0) {
                        int countForBackpack = Math.min(toBackpack, remainingExtracted);
                        if (!insertIntoBackpack(backpackInventory, sourceHandler, realExtracted, countForBackpack, player, transferred)) {
                            stoppedEarly = true;
                        }
                    }
                } else {
                    if (toBackpack > 0 && remainingExtracted > 0) {
                        int countForBackpack = Math.min(toBackpack, remainingExtracted);
                        remainingExtracted -= countForBackpack;
                        if (!insertIntoBackpack(backpackInventory, sourceHandler, realExtracted, countForBackpack, player, transferred)) {
                            stoppedEarly = true;
                        }
                    }
                    if (toRs > 0 && targetStorage != null && remainingExtracted > 0) {
                        int countForRs = Math.min(toRs, remainingExtracted);
                        if (!insertIntoTargetRs(targetStorage, sourceHandler, realExtracted, countForRs, actor, player, transferred)) {
                            stoppedEarly = true;
                        }
                    }
                }

                // 目標已滿，或來源為無限容器（抽出後數量未減少）時結束該格循環
                ItemStack afterSlot = sourceHandler.getStackInSlot(slot);
                if (stoppedEarly || (!afterSlot.isEmpty() && afterSlot.getCount() >= beforeCount)) {
                    break;
                }
            }
        }
        return transferred;
    }

    private boolean insertIntoBackpack(ITrackedContentsItemHandler backpackInventory, IItemHandler sourceHandler,
                                       ItemStack template, int count, Player player, List<ItemStack> transferred) {
        ItemStack stackForBackpack = template.copyWithCount(count);
        ItemStack backpackFailed = backpackInventory.insertItem(stackForBackpack, false);
        if (!backpackFailed.isEmpty()) {
            ItemStack containerRejected = ItemHandlerHelper.insertItem(sourceHandler, backpackFailed, false);
            if (!containerRejected.isEmpty()) fallbackSafety(containerRejected, player);
        }
        int backpackMoved = count - backpackFailed.getCount();
        if (backpackMoved > 0) transferred.add(template.copyWithCount(backpackMoved));
        return backpackFailed.isEmpty();
    }

    private boolean insertIntoTargetRs(StorageNetworkComponent targetStorage, IItemHandler sourceHandler,
                                       ItemStack template, int count, Actor actor, Player player, List<ItemStack> transferred) {
        ItemResource res = ItemResource.ofItemStack(template);
        long actuallyInserted = targetStorage.insert(res, count, Action.EXECUTE, actor);
        if (actuallyInserted < count) {
            int refund = count - (int) actuallyInserted;
            ItemStack refundStack = template.copyWithCount(refund);
            ItemStack containerRejected = ItemHandlerHelper.insertItem(sourceHandler, refundStack, false);
            if (!containerRejected.isEmpty()) fallbackSafety(containerRejected, player);
        }
        if (actuallyInserted > 0) transferred.add(template.copyWithCount((int) actuallyInserted));
        return actuallyInserted >= count;
    }

    public void performRestockAndNotify(Network clickedNetwork, @Nullable Player player) {
        if (player == null) return;
        Level level = player.level();

        if (!RSBridge.validateClickedNetwork(clickedNetwork, player, BuiltinPermission.EXTRACT)) {
            player.displayClientMessage(Component.translatable("misc.mobackup.no_permission.extract"), true);
            return;
        }

        List<ItemStack> transferredStacks = new ArrayList<>();

        if (isNetworkFirst()) {
            Network linkedNetwork = RSBridge.getNetwork(level, getUpgradeStack(), player, null, BuiltinPermission.INSERT, storageWrapper);
            if (linkedNetwork != null && !linkedNetwork.equals(clickedNetwork)) {
                transferredStacks.addAll(restockFromRsToTargetRs(clickedNetwork, linkedNetwork, player));
            } else {
                // 點擊的是自身綁定的 RS 網路（或無法存取其他綁定網路），直接從點擊的 RS 網路補貨到背包
                transferredStacks.addAll(restockFromRsToBackpack(clickedNetwork, player));
            }
        } else {
            transferredStacks.addAll(restockFromRsToBackpack(clickedNetwork, player));
        }

        int count = transferredStacks.size();
        String translKey = count > 0 ? "gui.sophisticatedbackpacks.status.stacks_restocked" : "gui.sophisticatedbackpacks.status.nothing_to_restock";
        player.displayClientMessage(Component.translatable(translKey, count), true);
    }

    public List<ItemStack> restockFromRsToBackpack(Network network, @Nullable Player player) {
        List<ItemStack> transferredStacks = new ArrayList<>();
        if (network == null) return transferredStacks;
        StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
        if (storage == null) return transferredStacks;

        ITrackedContentsItemHandler backpackInventory = storageWrapper.getInventoryForUpgradeProcessing();
        Actor actor = RSBridge.getActor(player);

        for (ResourceAmount resourceAmount : new ArrayList<>(storage.getAll())) {
            if (resourceAmount.amount() <= 0) continue;
            if (resourceAmount.resource() instanceof ItemResource itemResource) {
                ItemStack sample = itemResource.toItemStack(1);
                if (!getFilterLogic().matchesFilter(sample)) continue;

                int maxStack = sample.getMaxStackSize();
                while (true) {
                    ItemStack probeStack = itemResource.toItemStack(maxStack);
                    ItemStack remainder = backpackInventory.insertItem(probeStack, true);
                    int acceptable = maxStack - remainder.getCount();
                    if (acceptable <= 0) break;

                    long simExtracted = storage.extract(itemResource, acceptable, Action.SIMULATE, actor);
                    if (simExtracted <= 0) break;

                    int safeCount = (int) Math.min(acceptable, simExtracted);
                    long actuallyExtracted = storage.extract(itemResource, safeCount, Action.EXECUTE, actor);
                    if (actuallyExtracted <= 0) break;

                    ItemStack extractedStack = itemResource.toItemStack((int) actuallyExtracted);
                    ItemStack unhandled = backpackInventory.insertItem(extractedStack, false);

                    if (!unhandled.isEmpty()) {
                        long rsRefunded = storage.insert(ItemResource.ofItemStack(unhandled), unhandled.getCount(), Action.EXECUTE, actor);
                        if (rsRefunded < unhandled.getCount()) {
                            ItemStack ultimateLeftover = unhandled.copyWithCount(unhandled.getCount() - (int) rsRefunded);
                            fallbackSafety(ultimateLeftover, player);
                        }
                    }

                    int finalTransferred = (int) actuallyExtracted - unhandled.getCount();
                    if (finalTransferred > 0) transferredStacks.add(extractedStack.copyWithCount(finalTransferred));
                    if (finalTransferred < acceptable || !unhandled.isEmpty()) break;
                }
            }
        }
        return transferredStacks;
    }

    private List<ItemStack> restockFromRsToTargetRs(Network sourceNetwork, Network targetNetwork, @Nullable Player player) {
        List<ItemStack> transferredStacks = new ArrayList<>();
        if (sourceNetwork.equals(targetNetwork)) return transferredStacks;
        StorageNetworkComponent sourceStorage = sourceNetwork.getComponent(StorageNetworkComponent.class);
        StorageNetworkComponent targetStorage = targetNetwork.getComponent(StorageNetworkComponent.class);
        if (sourceStorage == null || targetStorage == null || sourceStorage == targetStorage) return transferredStacks;

        Actor actor = RSBridge.getActor(player);

        for (ResourceAmount ra : new ArrayList<>(sourceStorage.getAll())) {
            if (ra.amount() <= 0) continue;
            if (ra.resource() instanceof ItemResource itemResource) {
                ItemStack sample = itemResource.toItemStack(1);
                if (!getFilterLogic().matchesFilter(sample)) continue;

                long remainingBudget = ra.amount();
                while (remainingBudget > 0) {
                    long want = Math.min(remainingBudget, sample.getMaxStackSize());
                    long canInsert = targetStorage.insert(itemResource, want, Action.SIMULATE, actor);
                    if (canInsert <= 0) break;
                    long extracted = sourceStorage.extract(itemResource, canInsert, Action.EXECUTE, actor);
                    if (extracted <= 0) break;
                    remainingBudget -= extracted;

                    long actuallyInserted = targetStorage.insert(itemResource, extracted, Action.EXECUTE, actor);
                    if (actuallyInserted < extracted) {
                        long toRefund = extracted - actuallyInserted;
                        long refunded = sourceStorage.insert(itemResource, toRefund, Action.EXECUTE, actor);
                        if (refunded < toRefund) {
                            ItemStack lostStack = itemResource.toItemStack((int) Math.min(Integer.MAX_VALUE, toRefund - refunded));
                            fallbackSafety(lostStack, player);
                        }
                    }
                    if (actuallyInserted > 0) transferredStacks.add(itemResource.toItemStack((int) Math.min(Integer.MAX_VALUE, actuallyInserted)));
                    if (actuallyInserted < canInsert) break;
                }
            }
        }
        return transferredStacks;
    }

    private int calculateAcceptableForBackpack(ITrackedContentsItemHandler backpackInventory, ItemStack sample, int available) {
        ItemStack probeStack = sample.copyWithCount(available);
        ItemStack remainder = backpackInventory.insertItem(probeStack, true);
        return available - remainder.getCount();
    }

    private void fallbackSafety(ItemStack stack, @Nullable Player player) {
        SafetyRollbackHelper.fallbackToBackpackOrPlayer(stack, storageWrapper, player);
    }
}