/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.compat.tacz;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javax.annotation.Nullable;

import com.kzjy.mobackup.core.RSBridge;
import com.kzjy.mobackup.upgrade.IAmmoSupplyUpgrade;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.gun.AbstractGunItem;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;

public final class TaczAmmoAdapter {

    private static final int RS_QUERY_CAP = 999_999;

    public record AmmoQueryResult(int count, boolean creative) {}

    private TaczAmmoAdapter() {}

    public static boolean hasAnyActiveAmmoUpgrade(Player player) {
        AtomicBoolean found = new AtomicBoolean(false);
        PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, invName, identifier, slotIdx) -> {
            IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
            if (wrapper != null && findActiveAmmoUpgrade(wrapper) != null) {
                found.set(true);
                return true;
            }
            return false;
        });
        return found.get();
    }

    public static boolean hasAmmoInBackpacksOrRs(Player player, ItemStack gunStack) {
        ResourceLocation ammoId = resolveAmmoId(gunStack);
        ItemResource ammoResource = ammoId != null ? buildAmmoResource(ammoId) : null;
        AtomicBoolean found = new AtomicBoolean(false);
        Set<Network> checkedNetworks = new HashSet<>();

        PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, invName, identifier, slotIdx) -> {
            IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
            if (wrapper == null) return false;

            IAmmoSupplyUpgrade upgrade = findActiveAmmoUpgrade(wrapper);
            if (upgrade == null) return false;

            if (hasAmmoInInventoryHandler(wrapper.getInventoryHandler(), gunStack)) {
                found.set(true);
                return true;
            }

            if (ammoResource != null && upgrade.supportsNetwork()) {
                Network network = RSBridge.getNetwork(player.level(), upgrade.getUpgradeStack(), player, player.blockPosition(), BuiltinPermission.EXTRACT);
                if (network != null && checkedNetworks.add(network)) {
                    StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
                    if (storage != null && storage.extract(ammoResource, 1, Action.SIMULATE, RSBridge.getActor(player)) > 0) {
                        found.set(true);
                        return true;
                    }
                }
            }
            return false;
        });

        return found.get();
    }

    public static AmmoQueryResult countAmmoInBackpacksAndRs(Player player, ItemStack gunStack, ResourceLocation ammoId) {
        ItemResource ammoResource = buildAmmoResource(ammoId);
        AtomicInteger total = new AtomicInteger(0);
        AtomicBoolean foundCreative = new AtomicBoolean(false);
        Set<Network> countedNetworks = new HashSet<>();

        PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, invName, identifier, slotIdx) -> {
            IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
            if (wrapper == null) return false;

            IAmmoSupplyUpgrade upgrade = findActiveAmmoUpgrade(wrapper);
            if (upgrade == null) return false;

            InventoryHandler inv = wrapper.getInventoryHandler();
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.isEmpty()) continue;

                if (stack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunStack, stack)) {
                    if (ammoBox.isAllTypeCreative(stack) || ammoBox.isCreative(stack)) {
                        foundCreative.set(true);
                        return true;
                    }
                    total.addAndGet(Math.max(0, ammoBox.getAmmoCount(stack)));
                    continue;
                }

                IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
                if (ammo != null && ammo.isAmmoOfGun(gunStack, stack)) {
                    total.addAndGet(stack.getCount());
                }
            }

            if (upgrade.supportsNetwork()) {
                Network network = RSBridge.getNetwork(player.level(), upgrade.getUpgradeStack(), player, player.blockPosition(), BuiltinPermission.EXTRACT);
                if (network != null && countedNetworks.add(network)) {
                    StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
                    if (storage != null) {
                        long available = storage.extract(ammoResource, RS_QUERY_CAP, Action.SIMULATE, RSBridge.getActor(player));
                        if (available > 0) {
                            total.set((int) Math.min((long) total.get() + available, RS_QUERY_CAP));
                        }
                    }
                }
            }
            return false;
        });

        return new AmmoQueryResult(total.get(), foundCreative.get());
    }

    public static int consumeAmmoWithPriority(Player player, AbstractGunItem gunItem, ItemStack gunStack, int needed) {
        if (needed <= 0) return 0;

        int priority = resolvePrimaryPriority(player);
        int remaining = needed;

        switch (priority) {
            case IAmmoSupplyUpgrade.PRIORITY_NETWORK -> {
                remaining -= consumeFromRsNetworks(player, gunStack, remaining);
                remaining -= consumeFromPlayerInventory(player, gunItem, gunStack, remaining);
                remaining -= consumeFromBackpacks(player, gunStack, remaining);
            }
            case IAmmoSupplyUpgrade.PRIORITY_INVENTORY -> {
                remaining -= consumeFromPlayerInventory(player, gunItem, gunStack, remaining);
                remaining -= consumeFromBackpacks(player, gunStack, remaining);
                remaining -= consumeFromRsNetworks(player, gunStack, remaining);
            }
            default -> { // PRIORITY_BACKPACK
                remaining -= consumeFromBackpacks(player, gunStack, remaining);
                remaining -= consumeFromPlayerInventory(player, gunItem, gunStack, remaining);
                remaining -= consumeFromRsNetworks(player, gunStack, remaining);
            }
        }

        return needed - remaining;
    }

    private static int consumeFromPlayerInventory(Player player, AbstractGunItem gunItem, ItemStack gunStack, int needed) {
        if (needed <= 0) return 0;
        IItemHandler cap = player.getCapability(Capabilities.ItemHandler.ENTITY, null);
        if (cap == null) return 0;
        return gunItem.findAndExtractInventoryAmmo(cap, gunStack, needed);
    }

    private static int consumeFromRsNetworks(Player player, ItemStack gunStack, int needed) {
        if (needed <= 0) return 0;
        ResourceLocation ammoId = resolveAmmoId(gunStack);
        if (ammoId == null) return 0;

        ItemResource ammoResource = buildAmmoResource(ammoId);
        AtomicInteger remainingNeed = new AtomicInteger(needed);
        Set<Network> triedNetworks = new HashSet<>();

        PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, invName, identifier, slotIdx) -> {
            if (remainingNeed.get() <= 0) return true;

            IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
            if (wrapper == null) return false;

            IAmmoSupplyUpgrade upgrade = findActiveAmmoUpgrade(wrapper);
            if (upgrade == null || !upgrade.supportsNetwork()) return false;

            Network network = RSBridge.getNetwork(player.level(), upgrade.getUpgradeStack(), player, player.blockPosition(), BuiltinPermission.EXTRACT);
            if (network == null || !triedNetworks.add(network)) return false;

            StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
            if (storage == null) return false;

            long extracted = storage.extract(ammoResource, remainingNeed.get(), Action.EXECUTE, RSBridge.getActor(player));
            if (extracted > 0) {
                remainingNeed.addAndGet(-(int) extracted);
            }
            return remainingNeed.get() <= 0;
        });

        return needed - remainingNeed.get();
    }

    private static int consumeFromBackpacks(Player player, ItemStack gunStack, int needed) {
        if (needed <= 0) return 0;

        AtomicInteger remainingNeed = new AtomicInteger(needed);

        // 依精妙背包自身優先級遍歷背包，內部依 TACZ 原版格子順序扣除
        PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, invName, identifier, slotIdx) -> {
            if (remainingNeed.get() <= 0) return true;

            IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
            if (wrapper == null || findActiveAmmoUpgrade(wrapper) == null) return false;

            InventoryHandler inv = wrapper.getInventoryHandler();

            for (int i = 0; i < inv.getSlots() && remainingNeed.get() > 0; i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.isEmpty()) continue;

                IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
                if (ammo != null && ammo.isAmmoOfGun(gunStack, stack)) {
                    while (remainingNeed.get() > 0) {
                        ItemStack extracted = inv.extractItem(i, remainingNeed.get(), false);
                        if (extracted.isEmpty()) {
                            break;
                        }
                        remainingNeed.addAndGet(-extracted.getCount());
                    }
                    continue;
                }

                if (stack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunStack, stack)) {
                    if (ammoBox.isAllTypeCreative(stack) || ammoBox.isCreative(stack)) {
                        remainingNeed.set(0);
                        return true;
                    }
                    int boxCount = ammoBox.getAmmoCount(stack);
                    if (boxCount > 0) {
                        int take = Math.min(boxCount, remainingNeed.get());
                        int remainCount = boxCount - take;
                        ItemStack modifiedBox = stack.copy();
                        ammoBox.setAmmoCount(modifiedBox, remainCount);
                        if (remainCount <= 0) {
                            ammoBox.setAmmoId(modifiedBox, DefaultAssets.EMPTY_AMMO_ID);
                        }
                        inv.setStackInSlot(i, modifiedBox);
                        remainingNeed.addAndGet(-take);
                    }
                }
            }

            return remainingNeed.get() <= 0;
        });

        return needed - remainingNeed.get();
    }

    private static int resolvePrimaryPriority(Player player) {
        AtomicInteger chosen = new AtomicInteger(IAmmoSupplyUpgrade.PRIORITY_BACKPACK);
        AtomicBoolean foundAny = new AtomicBoolean(false);

        PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, invName, identifier, slotIdx) -> {
            IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
            if (wrapper == null) return false;

            IAmmoSupplyUpgrade upgrade = findActiveAmmoUpgrade(wrapper);
            if (upgrade == null) return false;

            if (upgrade.supportsNetwork()) {
                chosen.set(upgrade.getPriorityMode());
                return true;
            }
            if (!foundAny.get()) {
                chosen.set(upgrade.getPriorityMode());
                foundAny.set(true);
            }
            return false;
        });

        return chosen.get();
    }

    private static boolean hasAmmoInInventoryHandler(InventoryHandler inv, ItemStack gunStack) {
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) continue;

            if (stack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunStack, stack)) {
                if (ammoBox.isAllTypeCreative(stack) || ammoBox.isCreative(stack) || ammoBox.getAmmoCount(stack) > 0) {
                    return true;
                }
                continue;
            }

            IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
            if (ammo != null && ammo.isAmmoOfGun(gunStack, stack)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private static IAmmoSupplyUpgrade findActiveAmmoUpgrade(IBackpackWrapper wrapper) {
        List<IAmmoSupplyUpgrade> upgrades = wrapper.getUpgradeHandler().getWrappersThatImplement(IAmmoSupplyUpgrade.class);
        for (IAmmoSupplyUpgrade upgrade : upgrades) {
            if (upgrade.isEnabled()) {
                return upgrade;
            }
        }
        return null;
    }

    @Nullable
    private static ResourceLocation resolveAmmoId(ItemStack gunStack) {
        IGun iGun = IGun.getIGunOrNull(gunStack);
        if (iGun == null) return null;
        return TimelessAPI.getCommonGunIndex(iGun.getGunId(gunStack))
                .map(index -> index.getGunData().getAmmoId())
                .orElse(null);
    }

    private static ItemResource buildAmmoResource(ResourceLocation ammoId) {
        ItemStack sample = AmmoItemBuilder.create().setId(ammoId).setCount(1).build();
        return ItemResource.ofItemStack(sample);
    }
}