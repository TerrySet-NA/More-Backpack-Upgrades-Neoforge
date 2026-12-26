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
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;

import com.kzjy.mobackup.core.RSBridge;
import com.kzjy.mobackup.upgrade.IPriorityRoutingUpgrade;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageFluidHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.AutomationDirection;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.XpPumpUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedcore.util.XpHelper;

public class DimensionalXpPumpUpgradeWrapper extends XpPumpUpgradeWrapper implements IPriorityRoutingUpgrade {

    private static final int COOLDOWN = 5;
    private static final int ALL_LEVELS = 10000;
    private static final int PLAYER_SEARCH_RANGE = 3;

    public DimensionalXpPumpUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public void save() {
        super.save();
    }

    @Override
    public boolean getDefaultNetworkFirst() {
        return true; // 預設 RS 網路優先
    }

    private static FluidResource xpResource() {
        return new FluidResource(ModFluids.XP_STILL.get(), DataComponentPatch.EMPTY);
    }

    private static FluidStack xpFluidStack(int amount) {
        return amount > 0 ? new FluidStack(ModFluids.XP_STILL.get(), amount) : FluidStack.EMPTY;
    }

    private static int xpPerPointLiquid() {
        return Math.max(1, XpHelper.experienceToLiquid(1));
    }

    private static int alignLiquid(int liquidAmount, int unit) {
        if (liquidAmount <= 0 || unit <= 1) {
            return Math.max(0, liquidAmount);
        }
        return (liquidAmount / unit) * unit;
    }

    private static int alignLiquidToWholeXp(int liquidAmount) {
        return alignLiquid(liquidAmount, xpPerPointLiquid());
    }

    private static int safeXpToLiquid(int xpPoints) {
        if (xpPoints <= 0) return 0;
        long perPoint = xpPerPointLiquid();
        return (int) Math.min(Integer.MAX_VALUE, (long) xpPoints * perPoint);
    }

    // =========================================================================
    // 一鍵 儲罐經驗 ⇄ RS 網路
    // =========================================================================

    public void performQuickXpDepositToRs(Player messageTarget, Level safeLevel) {
        if (RSBridge.getCoordinate(getUpgradeStack()) == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.network_card.not_found"), true);
            return;
        }

        IStorageFluidHandler backpackTank = storageWrapper.getFluidHandler().orElse(null);
        if (backpackTank == null) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_xp_to_deposit"), true);
            return;
        }

        Network linkedNetwork = RSBridge.getNetwork(safeLevel, getUpgradeStack(), messageTarget, messageTarget.blockPosition(), BuiltinPermission.INSERT, storageWrapper);
        if (linkedNetwork == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.no_permission.insert"), true);
            return;
        }

        StorageNetworkComponent storage = linkedNetwork.getComponent(StorageNetworkComponent.class);
        if (storage == null) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_xp_to_deposit"), true);
            return;
        }

        FluidResource xpRes = xpResource();
        Actor actor = RSBridge.getActor(messageTarget);
        long totalMoved = 0;

        for (int tank = 0; tank < backpackTank.getTanks(); tank++) {
            while (true) {
                FluidStack fluidInTank = backpackTank.getFluidInTank(tank);
                if (fluidInTank.isEmpty() || !fluidInTank.is(ModFluids.XP_STILL.get())) {
                    break;
                }

                int beforeAmount = fluidInTank.getAmount();
                FluidStack simDrained = backpackTank.drain(xpFluidStack(beforeAmount), IFluidHandler.FluidAction.SIMULATE, true);
                if (simDrained.isEmpty()) {
                    break;
                }

                long simInserted = storage.insert(xpRes, simDrained.getAmount(), Action.SIMULATE, actor);
                if (simInserted <= 0) {
                    break;
                }

                int safeAmount = (int) Math.min(simDrained.getAmount(), simInserted);
                FluidStack realDrained = backpackTank.drain(xpFluidStack(safeAmount), IFluidHandler.FluidAction.EXECUTE, true);
                if (realDrained.isEmpty()) {
                    break;
                }

                long actuallyInserted = storage.insert(xpRes, realDrained.getAmount(), Action.EXECUTE, actor);
                if (actuallyInserted < realDrained.getAmount()) {
                    int leftover = realDrained.getAmount() - (int) actuallyInserted;
                    backpackTank.fill(xpFluidStack(leftover), IFluidHandler.FluidAction.EXECUTE, true);
                }

                totalMoved += actuallyInserted;

                FluidStack afterFluid = backpackTank.getFluidInTank(tank);
                if (actuallyInserted < realDrained.getAmount() || simInserted < simDrained.getAmount()
                        || (!afterFluid.isEmpty() && afterFluid.getAmount() >= beforeAmount)) {
                    break;
                }
            }
        }

        if (totalMoved > 0) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.xp_deposited", totalMoved), true);
        } else {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_xp_to_deposit"), true);
        }
    }

    public void performQuickXpRestockFromRs(Player messageTarget, Level safeLevel) {
        if (RSBridge.getCoordinate(getUpgradeStack()) == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.network_card.not_found"), true);
            return;
        }

        IStorageFluidHandler backpackTank = storageWrapper.getFluidHandler().orElse(null);
        if (backpackTank == null) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_xp_to_restock"), true);
            return;
        }

        Network linkedNetwork = RSBridge.getNetwork(safeLevel, getUpgradeStack(), messageTarget, messageTarget.blockPosition(), BuiltinPermission.EXTRACT, storageWrapper);
        if (linkedNetwork == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.no_permission.extract"), true);
            return;
        }

        StorageNetworkComponent storage = linkedNetwork.getComponent(StorageNetworkComponent.class);
        if (storage == null) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_xp_to_restock"), true);
            return;
        }

        FluidResource xpRes = xpResource();
        Actor actor = RSBridge.getActor(messageTarget);
        long totalMoved = 0;

        while (true) {
            int simAccepted = backpackTank.fill(xpFluidStack(Integer.MAX_VALUE), IFluidHandler.FluidAction.SIMULATE, true);
            if (simAccepted <= 0) {
                break;
            }

            long simExtracted = storage.extract(xpRes, simAccepted, Action.SIMULATE, actor);
            if (simExtracted <= 0) {
                break;
            }

            long realExtracted = storage.extract(xpRes, (int) simExtracted, Action.EXECUTE, actor);
            if (realExtracted <= 0) {
                break;
            }

            int actuallyFilled = backpackTank.fill(xpFluidStack((int) realExtracted), IFluidHandler.FluidAction.EXECUTE, true);
            if (actuallyFilled < realExtracted) {
                storage.insert(xpRes, realExtracted - actuallyFilled, Action.EXECUTE, actor);
            }

            if (actuallyFilled <= 0) {
                break;
            }
            totalMoved += actuallyFilled;
        }

        if (totalMoved > 0) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.xp_restocked", totalMoved), true);
        } else {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_xp_to_restock"), true);
        }
    }

    // =========================================================================
    // Tick 與自動化（RS 網路 + 背包儲罐）
    // =========================================================================

    @Override
    public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
        if (level.isClientSide() || isInCooldownCustom(level, entity)) {
            return;
        }

        if (entity instanceof Player player) {
            interactWithPlayer(player, false, level, player.blockPosition());
            mendItems(player, false, level, player.blockPosition());
        } else {
            AABB searchBox = new AABB(pos).inflate(PLAYER_SEARCH_RANGE);
            for (Player player : level.players()) {
                if (searchBox.contains(player.getX(), player.getY(), player.getZ())) {
                    interactWithPlayer(player, true, level, pos);
                    mendItems(player, true, level, pos);
                }
            }
            setCooldown(level, COOLDOWN);
        }
    }

    private boolean isInCooldownCustom(Level level, @Nullable Entity entity) {
        if (!(entity instanceof Player)) {
            return super.isInCooldown(level);
        }
        return level.getGameTime() % COOLDOWN != 0;
    }

    private void interactWithPlayer(Player targetPlayer, boolean isPlacedBlock, Level level, BlockPos checkPos) {
        int targetLevel = getLevel();
        AutomationDirection direction = getDirection();
        if (direction == AutomationDirection.OFF) {
            return;
        }

        if ((direction == AutomationDirection.INPUT || direction == AutomationDirection.KEEP)
                && (targetLevel < targetPlayer.experienceLevel || (targetLevel == targetPlayer.experienceLevel && targetPlayer.experienceProgress > 0))) {
            tryStorePlayerExperience(targetPlayer, isPlacedBlock, level, checkPos, targetLevel, false);
        } else if ((direction == AutomationDirection.OUTPUT || direction == AutomationDirection.KEEP) && targetLevel > targetPlayer.experienceLevel) {
            tryGivePlayerExperience(targetPlayer, isPlacedBlock, level, checkPos, targetLevel, false);
        }
    }

    private void mendItems(Player targetPlayer, boolean isPlacedBlock, Level level, BlockPos checkPos) {
        if (Boolean.FALSE.equals(upgradeItem.getXpPumpUpgradeConfig().mendingOn.get()) || !shouldMendItems()) {
            return;
        }

        getRandomDamagedItemWithMending(targetPlayer).ifPresent(itemStack -> {
            float repairRatio = itemStack.getXpRepairRatio();
            if (!itemStack.isEmpty() && itemStack.isDamaged() && repairRatio > 0) {
                float xpToTryDrain = Math.min(
                        upgradeItem.getXpPumpUpgradeConfig().maxXpPointsPerMending.get(),
                        itemStack.getDamageValue() / repairRatio
                );
                if (xpToTryDrain > 0) {
                    int liquidPerDurability = Math.max(1, (int) Math.ceil(xpPerPointLiquid() / repairRatio));
                    int liquidNeeded = Math.max(liquidPerDurability, XpHelper.experienceToLiquid(xpToTryDrain));
                    int drained = drainXpFluid(targetPlayer, isPlacedBlock, level, checkPos, liquidNeeded, false, liquidPerDurability);
                    if (drained > 0) {
                        float xpDrained = XpHelper.liquidToExperience(drained);
                        int durabilityToRepair = (int) (xpDrained * repairRatio);
                        if (durabilityToRepair > 0) {
                            itemStack.setDamageValue(Math.max(0, itemStack.getDamageValue() - durabilityToRepair));
                        }
                    }
                }
            }
        });
    }

    private Optional<ItemStack> getRandomDamagedItemWithMending(Player player) {
        List<ItemStack> matchingItems = new ArrayList<>();
        List<IItemHandler> equipmentHandlers = InventoryHelper.getEquipmentItemHandlersFromPlayer(player);

        for (IItemHandler handler : equipmentHandlers) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack itemStack = handler.getStackInSlot(slot);
                if (itemStack.isDamaged()) {
                    ItemEnchantments enchantments = itemStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                    for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                        Holder<Enchantment> enchantmentHolder = entry.getKey();
                        Enchantment enchantment = enchantmentHolder.value();
                        if (enchantment.effects().has(EnchantmentEffectComponents.REPAIR_WITH_XP)) {
                            matchingItems.add(itemStack);
                        }
                    }
                }
            }
        }

        return Util.getRandomSafe(matchingItems, player.getRandom());
    }

    // =========================================================================
    // 手動按鈕覆寫
    // =========================================================================

    @Override
    public void takeLevelsFromPlayer(Player player) {
        tryStorePlayerExperience(player, false, player.level(), player.blockPosition(), Math.max(player.experienceLevel - getLevelsToStore(), 0), true);
    }

    @Override
    public void takeAllExperienceFromPlayer(Player player) {
        tryStorePlayerExperience(player, false, player.level(), player.blockPosition(), 0, true);
    }

    @Override
    public void giveLevelsToPlayer(Player player) {
        tryGivePlayerExperience(player, false, player.level(), player.blockPosition(), player.experienceLevel + getLevelsToTake(), true);
    }

    @Override
    public void giveAllExperienceToPlayer(Player player) {
        tryGivePlayerExperience(player, false, player.level(), player.blockPosition(), ALL_LEVELS, true);
    }

    // =========================================================================
    // 核心雙端存取實作（依 NETWORK_FIRST 優先級）
    // =========================================================================

    private void tryStorePlayerExperience(Player targetPlayer, boolean isPlacedBlock, Level level, BlockPos checkPos, int stopAtLevel, boolean ignoreInOutLimit) {
        int maxXpPointsToTake = XpHelper.getPlayerTotalExperience(targetPlayer) - XpHelper.getExperienceForLevel(stopAtLevel);
        if (maxXpPointsToTake <= 0) {
            return;
        }

        int maxLiquid = safeXpToLiquid(maxXpPointsToTake);
        int filled = fillXpFluid(targetPlayer, isPlacedBlock, level, checkPos, maxLiquid, ignoreInOutLimit);
        if (filled > 0) {
            int xpPointsTaken = filled / xpPerPointLiquid();
            if (xpPointsTaken > 0) {
                targetPlayer.giveExperiencePoints(-xpPointsTaken);
            }
        }
    }

    private void tryGivePlayerExperience(Player targetPlayer, boolean isPlacedBlock, Level level, BlockPos checkPos, int stopAtLevel, boolean ignoreInOutLimit) {
        int maxXpPointsToGive = XpHelper.getExperienceForLevel(stopAtLevel) - XpHelper.getPlayerTotalExperience(targetPlayer);
        if (maxXpPointsToGive <= 0) {
            return;
        }

        int maxLiquid = safeXpToLiquid(maxXpPointsToGive);
        int drained = drainXpFluid(targetPlayer, isPlacedBlock, level, checkPos, maxLiquid, ignoreInOutLimit, xpPerPointLiquid());
        if (drained > 0) {
            int xpPointsGiven = drained / xpPerPointLiquid();
            if (xpPointsGiven > 0) {
                targetPlayer.giveExperiencePoints(xpPointsGiven);
            }
        }
    }

    private int fillXpFluid(Player targetPlayer, boolean isPlacedBlock, Level level, BlockPos checkPos, int maxLiquid, boolean ignoreInOutLimit) {
        if (maxLiquid <= 0) return 0;

        int filled = 0;
        if (isNetworkFirst()) {
            filled += fillXpToRs(targetPlayer, isPlacedBlock, level, checkPos, maxLiquid);
            int remaining = maxLiquid - filled;
            if (remaining > 0) {
                filled += fillXpToBackpack(remaining, ignoreInOutLimit);
            }
        } else {
            filled += fillXpToBackpack(maxLiquid, ignoreInOutLimit);
            int remaining = maxLiquid - filled;
            if (remaining > 0) {
                filled += fillXpToRs(targetPlayer, isPlacedBlock, level, checkPos, remaining);
            }
        }
        return filled;
    }

    private int drainXpFluid(Player targetPlayer, boolean isPlacedBlock, Level level, BlockPos checkPos, int maxLiquid, boolean ignoreInOutLimit, int alignUnit) {
        if (maxLiquid <= 0) return 0;

        int drained = 0;
        if (isNetworkFirst()) {
            drained += drainXpFromRs(targetPlayer, isPlacedBlock, level, checkPos, maxLiquid, alignUnit);
            int remaining = maxLiquid - drained;
            if (remaining > 0) {
                drained += drainXpFromBackpack(remaining, ignoreInOutLimit, alignUnit);
            }
        } else {
            drained += drainXpFromBackpack(maxLiquid, ignoreInOutLimit, alignUnit);
            int remaining = maxLiquid - drained;
            if (remaining > 0) {
                drained += drainXpFromRs(targetPlayer, isPlacedBlock, level, checkPos, remaining, alignUnit);
            }
        }
        return drained;
    }

    private int fillXpToRs(Player targetPlayer, boolean isPlacedBlock, Level level, BlockPos checkPos, int maxLiquid) {
        if (maxLiquid <= 0) return 0;
        Network network = RSBridge.getNetwork(level, getUpgradeStack(), targetPlayer, checkPos, BuiltinPermission.INSERT, storageWrapper, isPlacedBlock);
        if (network == null) return 0;

        StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
        if (storage == null) return 0;

        FluidResource xpRes = xpResource();
        Actor actor = RSBridge.getActor(isPlacedBlock ? null : targetPlayer);
        long simInserted = storage.insert(xpRes, maxLiquid, Action.SIMULATE, actor);
        int aligned = alignLiquidToWholeXp((int) Math.min(Integer.MAX_VALUE, simInserted));
        if (aligned <= 0) return 0;

        return (int) storage.insert(xpRes, aligned, Action.EXECUTE, actor);
    }

    private int drainXpFromRs(Player targetPlayer, boolean isPlacedBlock, Level level, BlockPos checkPos, int maxLiquid, int alignUnit) {
        if (maxLiquid <= 0) return 0;
        Network network = RSBridge.getNetwork(level, getUpgradeStack(), targetPlayer, checkPos, BuiltinPermission.EXTRACT, storageWrapper, isPlacedBlock);
        if (network == null) return 0;

        StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
        if (storage == null) return 0;

        FluidResource xpRes = xpResource();
        Actor actor = RSBridge.getActor(isPlacedBlock ? null : targetPlayer);
        long simExtracted = storage.extract(xpRes, maxLiquid, Action.SIMULATE, actor);
        int toExtract = alignLiquid((int) Math.min(Integer.MAX_VALUE, simExtracted), alignUnit);
        if (toExtract <= 0) return 0;

        return (int) storage.extract(xpRes, toExtract, Action.EXECUTE, actor);
    }

    private int fillXpToBackpack(int maxLiquid, boolean ignoreInOutLimit) {
        IStorageFluidHandler tank = storageWrapper.getFluidHandler().orElse(null);
        if (tank == null || maxLiquid <= 0) return 0;

        int simFilled = tank.fill(xpFluidStack(maxLiquid), IFluidHandler.FluidAction.SIMULATE, ignoreInOutLimit);
        int aligned = alignLiquidToWholeXp(simFilled);
        if (aligned <= 0) return 0;

        return tank.fill(xpFluidStack(aligned), IFluidHandler.FluidAction.EXECUTE, ignoreInOutLimit);
    }

    private int drainXpFromBackpack(int maxLiquid, boolean ignoreInOutLimit, int alignUnit) {
        IStorageFluidHandler tank = storageWrapper.getFluidHandler().orElse(null);
        if (tank == null || maxLiquid <= 0) return 0;

        FluidStack simDrained = tank.drain(xpFluidStack(maxLiquid), IFluidHandler.FluidAction.SIMULATE, ignoreInOutLimit);
        int toDrain = alignLiquid(simDrained.getAmount(), alignUnit);
        if (toDrain <= 0) return 0;

        return tank.drain(xpFluidStack(toDrain), IFluidHandler.FluidAction.EXECUTE, ignoreInOutLimit).getAmount();
    }
}