/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.wrapper;

import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.kzjy.mobackup.core.PickupContext;
import com.kzjy.mobackup.core.RSBridge;
import com.kzjy.mobackup.mixin.ExperienceOrbAccessor;
import com.kzjy.mobackup.mixin.ItemEntityAccessor;
import com.kzjy.mobackup.upgrade.IPriorityRoutingUpgrade;
import com.kzjy.mobackup.util.RSRoutingHelper;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import net.p3pp3rf1y.sophisticatedcore.inventory.IItemHandlerSimpleInserter;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.XpHelper;

public class DimensionalMagnetUpgradeWrapper extends MagnetUpgradeWrapper implements IPriorityRoutingUpgrade {

    private static final String PREVENT_REMOTE_MOVEMENT = "PreventRemoteMovement";
    private static final String ALLOW_MACHINE_MOVEMENT = "AllowMachineRemoteMovement";
    private static final int COOLDOWN_TICKS = 10;
    private static final int FULL_COOLDOWN_TICKS = 40;
    private BlockPos currentBlockPos = null;

    public DimensionalMagnetUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public boolean getDefaultNetworkFirst() {
        return true;
    }

    @Override
    public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
        if (level.isClientSide() || isInCooldownCustom(level, entity)) {
            return;
        }

        this.currentBlockPos = pos.immutable();
        Player player = entity instanceof Player p ? p : null;

        int cooldown = shouldPickupItems() ? pickupItems(entity, level, pos) : COOLDOWN_TICKS;

        if (shouldPickupXp()) {
            cooldown = Math.min(cooldown, pickupXpOrbsCustom(entity, player, level, pos));
        }

        if (!(entity instanceof Player)) {
            setCooldown(level, cooldown);
        }
    }

    private boolean isInCooldownCustom(Level level, @Nullable Entity entity) {
        if (!(entity instanceof Player)) {
            return super.isInCooldown(level);
        }
        return level.getGameTime() % COOLDOWN_TICKS != 0;
    }

    private static FluidResource xpResource() {
        return new FluidResource(ModFluids.XP_STILL.get(), DataComponentPatch.EMPTY);
    }

    private static int xpPerPointLiquid() {
        return Math.max(1, XpHelper.experienceToLiquid(1));
    }

    private static int alignLiquidToWholeXp(int liquidAmount) {
        if (liquidAmount <= 0) return 0;
        int perPoint = xpPerPointLiquid();
        return (liquidAmount / perPoint) * perPoint;
    }

    private boolean canFillStorageWithXpCustom(Level level, @Nullable Player player) {
        boolean canFillTank = storageWrapper.getFluidHandler().map(fluidHandler ->
                fluidHandler.fill(new FluidStack(ModFluids.XP_STILL.get(), xpPerPointLiquid()), FluidAction.SIMULATE) >= xpPerPointLiquid()
        ).orElse(false);
        if (canFillTank) {
            return true;
        }

        Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, this.currentBlockPos, BuiltinPermission.INSERT, storageWrapper, player == null);
        if (network == null) {
            return false;
        }
        StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
        if (storage == null) {
            return false;
        }
        return storage.insert(xpResource(), xpPerPointLiquid(), Action.SIMULATE, RSBridge.getActor(player)) >= xpPerPointLiquid();
    }

    private int pickupXpOrbsCustom(@Nullable Entity entity, @Nullable Player player, Level level, BlockPos pos) {
        List<ExperienceOrb> xpEntities = level.getEntitiesOfClass(
                ExperienceOrb.class,
                new AABB(pos).inflate(((MagnetUpgradeItem) this.upgradeItem).getRadius()),
                e -> true
        );
        if (xpEntities.isEmpty()) {
            return COOLDOWN_TICKS;
        }
        if (!canFillStorageWithXpCustom(level, player)) {
            return FULL_COOLDOWN_TICKS;
        }

        int cooldown = COOLDOWN_TICKS;
        for (ExperienceOrb xpOrb : xpEntities) {
            if (xpOrb.isAlive() && !canNotPickupCustom(xpOrb, entity) && !tryToFillXpCustom(xpOrb, player, level)) {
                cooldown = FULL_COOLDOWN_TICKS;
                break;
            }
        }
        return cooldown;
    }

    private boolean tryToFillXpCustom(ExperienceOrb xpOrb, @Nullable Player player, Level level) {
        ExperienceOrbAccessor orbAccessor = (ExperienceOrbAccessor) xpOrb;
        int orbCount = Math.max(1, orbAccessor.mobackup$getCount());
        long totalXpPoints = (long) xpOrb.getValue() * orbCount;
        if (totalXpPoints <= 0) {
            return false;
        }

        int perPoint = xpPerPointLiquid();
        int amountToTransfer = (int) Math.min(Integer.MAX_VALUE, totalXpPoints * perPoint);
        if (amountToTransfer <= 0) {
            return false;
        }

        int amountAdded = 0;
        if (isNetworkFirst()) {
            amountAdded += fillXpToRs(level, player, amountToTransfer);
            int remaining = amountToTransfer - amountAdded;
            if (remaining > 0) {
                amountAdded += fillXpToTank(remaining);
            }
        } else {
            amountAdded += fillXpToTank(amountToTransfer);
            int remaining = amountToTransfer - amountAdded;
            if (remaining > 0) {
                amountAdded += fillXpToRs(level, player, remaining);
            }
        }

        if (amountAdded <= 0) {
            return false;
        }

        Vec3 pos = xpOrb.position();
        xpOrb.value = 0;
        orbAccessor.mobackup$setCount(0);
        xpOrb.discard();

        if (player != null) {
            playXpPickupSound(level, player);
        }

        long leftoverXp = totalXpPoints - (amountAdded / perPoint);
        while (leftoverXp > 0) {
            int spawnVal = (int) Math.min(Integer.MAX_VALUE, leftoverXp);
            level.addFreshEntity(new ExperienceOrb(level, pos.x(), pos.y(), pos.z(), spawnVal));
            leftoverXp -= spawnVal;
        }
        return true;
    }

    private int fillXpToRs(Level level, @Nullable Player player, int maxLiquid) {
        if (maxLiquid <= 0) return 0;
        Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, this.currentBlockPos, BuiltinPermission.INSERT, storageWrapper, player == null);
        if (network == null) return 0;

        StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
        if (storage == null) return 0;

        FluidResource xpRes = xpResource();
        Actor actor = RSBridge.getActor(player);
        long simInserted = storage.insert(xpRes, maxLiquid, Action.SIMULATE, actor);
        int aligned = alignLiquidToWholeXp((int) Math.min(Integer.MAX_VALUE, simInserted));
        if (aligned <= 0) return 0;

        return (int) storage.insert(xpRes, aligned, Action.EXECUTE, actor);
    }

    private int fillXpToTank(int maxLiquid) {
        if (maxLiquid <= 0) return 0;
        return storageWrapper.getFluidHandler().map(fluidHandler -> {
            int simFilled = fluidHandler.fill(new FluidStack(ModFluids.XP_STILL.get(), maxLiquid), FluidAction.SIMULATE);
            int aligned = alignLiquidToWholeXp(simFilled);
            if (aligned <= 0) return 0;
            return fluidHandler.fill(new FluidStack(ModFluids.XP_STILL.get(), aligned), FluidAction.EXECUTE);
        }).orElse(0);
    }

    private int pickupItems(@Nullable Entity entity, Level level, BlockPos pos) {
        List<ItemEntity> itemEntities = level.getEntitiesOfClass(
                ItemEntity.class,
                new AABB(pos).inflate(((MagnetUpgradeItem) this.upgradeItem).getRadius()),
                e -> true
        );
        if (itemEntities.isEmpty()) {
            return COOLDOWN_TICKS;
        }

        Player player = entity instanceof Player p ? p : null;
        int cooldown = FULL_COOLDOWN_TICKS;

        for (ItemEntity itemEntity : itemEntities) {
            int delay = ((ItemEntityAccessor) itemEntity).mobackup$getPickupDelay();
            if (itemEntity.isAlive() && delay != 32767 && this.getFilterLogic().matchesFilter(itemEntity.getItem())
                    && !this.canNotPickupCustom(itemEntity, entity) && this.tryToInsertItemCustom(player, itemEntity, level)) {
                if (player != null) {
                    playItemPickupSound(level, player);
                }
                cooldown = COOLDOWN_TICKS;
            }
        }
        return cooldown;
    }

    private boolean canNotPickupCustom(Entity pickedUpEntity, @Nullable Entity entity) {
        CompoundTag data = pickedUpEntity.getPersistentData();
        return entity instanceof Player ? data.contains(PREVENT_REMOTE_MOVEMENT)
                : data.contains(PREVENT_REMOTE_MOVEMENT) && !data.contains(ALLOW_MACHINE_MOVEMENT);
    }

    private boolean tryToInsertItemCustom(@Nullable Player player, ItemEntity itemEntity, Level level) {
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) return false;

        int originalCount = stack.getCount();
        Item item = stack.getItem();
        IItemHandlerSimpleInserter inventory = storageWrapper.getInventoryForUpgradeProcessing();

        if (isNetworkFirst()) {
            Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, this.currentBlockPos, BuiltinPermission.INSERT, storageWrapper, player == null);
            if (network != null) {
                stack = RSRoutingHelper.insertIntoRs(network, stack, false, player);
                if (stack.isEmpty()) {
                    itemEntity.setItem(ItemStack.EMPTY);
                    itemEntity.discard();
                    if (player != null) player.awardStat(Stats.ITEM_PICKED_UP.get(item), originalCount);
                    return true;
                }
                itemEntity.setItem(stack);
            }

            ItemStack remaining = inventory.insertItem(stack, false);
            itemEntity.setItem(remaining);

            int inserted = originalCount - remaining.getCount();
            if (inserted > 0) {
                if (remaining.isEmpty()) itemEntity.discard();
                if (player != null) player.awardStat(Stats.ITEM_PICKED_UP.get(item), inserted);
                return true;
            }
            return false;
        } else {
            ItemStack remaining = inventory.insertItem(stack, false);
            if (remaining.isEmpty()) {
                itemEntity.setItem(ItemStack.EMPTY);
                itemEntity.discard();
                if (player != null) player.awardStat(Stats.ITEM_PICKED_UP.get(item), originalCount);
                return true;
            }

            itemEntity.setItem(remaining);
            Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, this.currentBlockPos, BuiltinPermission.INSERT, storageWrapper, player == null);
            if (network != null) {
                ItemStack afterRs = RSRoutingHelper.insertIntoRs(network, remaining, false, player);
                itemEntity.setItem(afterRs);
                if (afterRs.isEmpty()) {
                    itemEntity.discard();
                    if (player != null) player.awardStat(Stats.ITEM_PICKED_UP.get(item), originalCount);
                    return true;
                }
            }

            int totalInserted = originalCount - itemEntity.getItem().getCount();
            if (totalInserted > 0) {
                if (player != null) player.awardStat(Stats.ITEM_PICKED_UP.get(item), totalInserted);
                return true;
            }
            return false;
        }
    }

    @Override
    public void save() {
        super.save();
    }

    @Override
    public ItemStack pickup(Level level, ItemStack stack, boolean simulate) {
        if (!shouldPickupItems() || !getFilterLogic().matchesFilter(stack)) {
            return stack;
        }

        Player player = PickupContext.current();
        BlockPos checkPos = player != null ? player.blockPosition() : this.currentBlockPos;
        var backpackInv = storageWrapper.getInventoryForUpgradeProcessing();

        if (isNetworkFirst()) {
            Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, checkPos, BuiltinPermission.INSERT, storageWrapper);
            if (network != null) {
                stack = RSRoutingHelper.insertIntoRs(network, stack, simulate, player);
                if (stack.isEmpty()) return ItemStack.EMPTY;
            }
            return backpackInv.insertItem(stack, simulate);
        } else {
            stack = backpackInv.insertItem(stack, simulate);
            if (stack.isEmpty()) return ItemStack.EMPTY;

            Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, checkPos, BuiltinPermission.INSERT, storageWrapper);
            if (network != null) {
                stack = RSRoutingHelper.insertIntoRs(network, stack, simulate, player);
            }
            return stack;
        }
    }

    private static void playItemPickupSound(Level level, @Nonnull Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS,
                0.2F, (level.random.nextFloat() - level.random.nextFloat()) * 1.4F + 2.0F);
    }

    private static void playXpPickupSound(Level level, @Nonnull Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.1F, (level.random.nextFloat() - level.random.nextFloat()) * 0.35F + 0.9F);
    }
}