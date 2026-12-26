/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.wrapper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import javax.annotation.Nullable;

import com.kzjy.mobackup.core.RSBridge;
import com.kzjy.mobackup.upgrade.IPriorityRoutingUpgrade;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.wrappers.BucketPickupHandlerWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageFluidHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointData;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pump.PumpUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.CapabilityHelper;
import net.p3pp3rf1y.sophisticatedcore.util.CoreFakePlayer;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;

public class DimensionalPumpUpgradeWrapper extends PumpUpgradeWrapper implements IPriorityRoutingUpgrade {

    private static final int DID_NOTHING_COOLDOWN_TIME = 40;
    private static final int HAND_INTERACTION_COOLDOWN_TIME = 3;
    private static final int WORLD_INTERACTION_COOLDOWN_TIME = 20;
    private static final int FLUID_HANDLER_INTERACTION_COOLDOWN_TIME = 20;
    private static final int PLAYER_SEARCH_RANGE = 3;
    private static final int PUMP_IN_WORLD_RANGE = 4;
    private static final int PUMP_IN_WORLD_RANGE_SQR = PUMP_IN_WORLD_RANGE * PUMP_IN_WORLD_RANGE;
    private BlockPos currentBlockPos = null;

    private long lastHandActionTime = -1;

    public DimensionalPumpUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public void save() {
        super.save();
    }

    @Override
    public boolean getDefaultNetworkFirst() {
        return true; // 泵升級預設 RS 網路優先
    }

    private static FluidResource toResource(FluidStack stack) {
        return new FluidResource(stack.getFluid(), stack.getComponentsPatch());
    }

    private static FluidStack toFluidStack(FluidResource resource, long amount) {
        int safeAmount = (int) Math.min(Integer.MAX_VALUE, amount);
        if (safeAmount <= 0) {
            return FluidStack.EMPTY;
        }
        if (resource.components().isEmpty()) {
            return new FluidStack(resource.fluid(), safeAmount);
        }
        return new FluidStack(BuiltInRegistries.FLUID.wrapAsHolder(resource.fluid()), safeAmount, resource.components());
    }

    // =========================================================================
    // 一鍵 背包儲罐 ⇄ RS 網路 傳輸
    // =========================================================================

    public void performQuickTankDepositToRs(Player messageTarget, Level safeLevel) {
        if (RSBridge.getCoordinate(getUpgradeStack()) == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.network_card.not_found"), true);
            return;
        }

        IStorageFluidHandler backpackTank = storageWrapper.getFluidHandler().orElse(null);
        if (backpackTank == null) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_fluid_to_deposit"), true);
            return;
        }

        Network linkedNetwork = RSBridge.getNetwork(safeLevel, getUpgradeStack(), messageTarget, messageTarget.blockPosition(), BuiltinPermission.INSERT, storageWrapper);
        if (linkedNetwork == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.no_permission.insert"), true);
            return;
        }

        StorageNetworkComponent storage = linkedNetwork.getComponent(StorageNetworkComponent.class);
        if (storage == null) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_fluid_to_deposit"), true);
            return;
        }

        Actor actor = RSBridge.getActor(messageTarget);
        long totalMoved = 0;

        for (int tank = 0; tank < backpackTank.getTanks(); tank++) {
            while (true) {
                FluidStack fluidInTank = backpackTank.getFluidInTank(tank);
                if (fluidInTank.isEmpty() || !getFluidFilterLogic().fluidMatches(fluidInTank)) {
                    break;
                }

                int beforeAmount = fluidInTank.getAmount();
                FluidStack simDrained = backpackTank.drain(fluidInTank.copy(), IFluidHandler.FluidAction.SIMULATE, true);
                if (simDrained.isEmpty()) {
                    break;
                }

                FluidResource resource = toResource(simDrained);
                long simInserted = storage.insert(resource, simDrained.getAmount(), Action.SIMULATE, actor);
                if (simInserted <= 0) {
                    break;
                }

                int safeAmount = (int) Math.min(simDrained.getAmount(), simInserted);
                FluidStack realDrained = backpackTank.drain(simDrained.copyWithAmount(safeAmount), IFluidHandler.FluidAction.EXECUTE, true);
                if (realDrained.isEmpty()) {
                    break;
                }

                long actuallyInserted = storage.insert(resource, realDrained.getAmount(), Action.EXECUTE, actor);
                if (actuallyInserted < realDrained.getAmount()) {
                    int leftover = realDrained.getAmount() - (int) actuallyInserted;
                    backpackTank.fill(realDrained.copyWithAmount(leftover), IFluidHandler.FluidAction.EXECUTE, true);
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
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.fluid_deposited", totalMoved), true);
        } else {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_fluid_to_deposit"), true);
        }
    }

    public void performQuickTankRestockFromRs(Player messageTarget, Level safeLevel) {
        if (RSBridge.getCoordinate(getUpgradeStack()) == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.network_card.not_found"), true);
            return;
        }

        IStorageFluidHandler backpackTank = storageWrapper.getFluidHandler().orElse(null);
        if (backpackTank == null) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_fluid_to_restock"), true);
            return;
        }

        Network linkedNetwork = RSBridge.getNetwork(safeLevel, getUpgradeStack(), messageTarget, messageTarget.blockPosition(), BuiltinPermission.EXTRACT, storageWrapper);
        if (linkedNetwork == null) {
            messageTarget.displayClientMessage(Component.translatable("misc.mobackup.no_permission.extract"), true);
            return;
        }

        StorageNetworkComponent storage = linkedNetwork.getComponent(StorageNetworkComponent.class);
        if (storage == null) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_fluid_to_restock"), true);
            return;
        }

        Actor actor = RSBridge.getActor(messageTarget);
        long totalMoved = 0;

        if (isFluidFilterEmpty()) {
            // 空濾網防呆：僅補滿儲罐中已存在的同種流體，不對空儲罐隨機灌入流體
            for (int tank = 0; tank < backpackTank.getTanks(); tank++) {
                FluidStack existing = backpackTank.getFluidInTank(tank);
                if (existing.isEmpty()) {
                    continue;
                }
                FluidResource resource = toResource(existing);
                FluidStack sample = existing.copyWithAmount(1);
                int remainingSpace = backpackTank.getTankCapacity(tank) - existing.getAmount();

                while (remainingSpace > 0) {
                    int moved = pullFluidFromRsToTank(storage, actor, backpackTank, resource, sample, remainingSpace);
                    if (moved <= 0) {
                        break;
                    }
                    totalMoved += moved;
                    remainingSpace -= moved;
                }
            }
        } else {
            for (ResourceAmount ra : new ArrayList<>(storage.getAll())) {
                if (ra.amount() <= 0 || !(ra.resource() instanceof FluidResource fr)) {
                    continue;
                }
                FluidStack sample = toFluidStack(fr, 1);
                if (sample.isEmpty() || !getFluidFilterLogic().fluidMatches(sample)) {
                    continue;
                }

                long remainingInRs = ra.amount();
                while (remainingInRs > 0) {
                    int want = (int) Math.min(Integer.MAX_VALUE, remainingInRs);
                    int moved = pullFluidFromRsToTank(storage, actor, backpackTank, fr, sample, want);
                    if (moved <= 0) {
                        break;
                    }
                    totalMoved += moved;
                    remainingInRs -= moved;
                }
            }
        }

        if (totalMoved > 0) {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.fluid_restocked", totalMoved), true);
        } else {
            messageTarget.displayClientMessage(Component.translatable("gui.mobackup.status.nothing_fluid_to_restock"), true);
        }
    }

    private int pullFluidFromRsToTank(StorageNetworkComponent storage, Actor actor, IStorageFluidHandler backpackTank,
                                      FluidResource resource, FluidStack sample, int maxAmount) {
        if (maxAmount <= 0) {
            return 0;
        }
        int simAccepted = backpackTank.fill(sample.copyWithAmount(maxAmount), IFluidHandler.FluidAction.SIMULATE, true);
        if (simAccepted <= 0) {
            return 0;
        }
        long simExtracted = storage.extract(resource, simAccepted, Action.SIMULATE, actor);
        if (simExtracted <= 0) {
            return 0;
        }
        long realExtracted = storage.extract(resource, (int) simExtracted, Action.EXECUTE, actor);
        if (realExtracted <= 0) {
            return 0;
        }
        int actuallyFilled = backpackTank.fill(sample.copyWithAmount((int) realExtracted), IFluidHandler.FluidAction.EXECUTE, true);
        if (actuallyFilled < realExtracted) {
            storage.insert(resource, realExtracted - actuallyFilled, Action.EXECUTE, actor);
        }
        return actuallyFilled;
    }

    private boolean isFluidFilterEmpty() {
        int slots = getFluidFilterLogic().getNumberOfFluidFilters();
        for (int i = 0; i < slots; i++) {
            if (!getFluidFilterLogic().getFluid(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
        if (level.isClientSide() || isInCooldown(level)) {
            return;
        }

        currentBlockPos = pos.immutable();

        IFluidHandler backpackTank = storageWrapper.getFluidHandler().orElse(null);
        Player player = entity instanceof Player p ? p : null;

        boolean hasLinkedRs = RSBridge.getCoordinate(getUpgradeStack()) != null;
        if (backpackTank == null && !hasLinkedRs) {
            setCooldown(level, DID_NOTHING_COOLDOWN_TIME);
            return;
        }

        boolean isPlacedBlock = !(entity instanceof Player);
        DimensionalFluidHandler fluidHandler = new DimensionalFluidHandler(level, backpackTank, player, isPlacedBlock, isNetworkFirst());
        setCooldown(level, tickInternal(fluidHandler, backpackTank, entity, level, pos));
    }

    private int tickInternal(DimensionalFluidHandler fluidHandler, @Nullable IFluidHandler backpackTank,
                             @Nullable Entity entity, Level level, BlockPos pos) {
        if (shouldInteractWithHand()) {
            if (entity instanceof Player player) {
                if (handleFluidContainerInHands(player, fluidHandler)) {
                    lastHandActionTime = level.getGameTime();
                    return HAND_INTERACTION_COOLDOWN_TIME;
                }
            } else if (handleFluidContainersInHandsOfNearbyPlayers(level, pos, backpackTank)) {
                lastHandActionTime = level.getGameTime();
                return HAND_INTERACTION_COOLDOWN_TIME;
            }
        }

        return handleInWorldInteractions(fluidHandler, entity, level, pos)
                .orElseGet(() -> lastHandActionTime + 10 * HAND_INTERACTION_COOLDOWN_TIME > level.getGameTime()
                        ? HAND_INTERACTION_COOLDOWN_TIME
                        : DID_NOTHING_COOLDOWN_TIME);
    }

    private Optional<Integer> handleInWorldInteractions(IFluidHandler fluidHandler, @Nullable Entity entity, Level level, BlockPos pos) {
        if (shouldInteractWithWorld()) {
            Optional<Integer> newCooldown = interactWithWorld(level, pos, fluidHandler, entity);
            if (newCooldown.isPresent()) {
                return newCooldown;
            }
        }
        if (shouldInteractWithFluidHandlers()) {
            return interactWithAttachedFluidHandlers(level, pos, fluidHandler, entity instanceof Player player ? player : null);
        }
        return Optional.empty();
    }

    private Optional<Integer> interactWithAttachedFluidHandlers(Level level, BlockPos pos, IFluidHandler fluidHandler, @Nullable Player player) {
        for (Direction dir : Direction.values()) {
            BlockPos offsetPos = pos.offset(dir.getNormal());
            if (player != null && !WorldHelper.playerMayInteract(player, level, offsetPos)) {
                continue;
            }

            boolean successful = WorldHelper.getBlockEntity(level, offsetPos)
                    .map(be -> CapabilityHelper.<Boolean>getFromFluidHandler(be, dir.getOpposite(), targetHandler -> {
                        if (isInput()) {
                            return fillFromFluidHandlerWithPriority(targetHandler, fluidHandler, getMaxInOut());
                        } else {
                            return fillFluidHandler(targetHandler, fluidHandler, getMaxInOut());
                        }
                    }, false)).orElse(false);

            if (successful) {
                return Optional.of(FLUID_HANDLER_INTERACTION_COOLDOWN_TIME);
            }
        }
        return Optional.empty();
    }

    private boolean fillFromFluidHandlerWithPriority(IFluidHandler sourceHandler, IFluidHandler fluidHandler, int maxDrain) {
        for (int tank = 0; tank < sourceHandler.getTanks(); tank++) {
            FluidStack fluidInTank = sourceHandler.getFluidInTank(tank);
            if (fluidInTank.isEmpty() || !getFluidFilterLogic().fluidMatches(fluidInTank)) {
                continue;
            }

            int toDrainProbe = Math.min(fluidInTank.getAmount(), maxDrain);
            FluidStack probeStack = fluidInTank.copyWithAmount(toDrainProbe);

            FluidStack simDrained = sourceHandler.drain(probeStack, IFluidHandler.FluidAction.SIMULATE);
            if (simDrained.isEmpty()) {
                continue;
            }

            int acceptable = fluidHandler.fill(simDrained, IFluidHandler.FluidAction.SIMULATE);
            if (acceptable <= 0) {
                continue;
            }

            FluidStack realDrained = sourceHandler.drain(simDrained.copyWithAmount(acceptable), IFluidHandler.FluidAction.EXECUTE);
            if (realDrained.isEmpty()) {
                continue;
            }

            int actuallyFilled = fluidHandler.fill(realDrained, IFluidHandler.FluidAction.EXECUTE);

            if (actuallyFilled < realDrained.getAmount()) {
                int leftover = realDrained.getAmount() - actuallyFilled;
                sourceHandler.fill(realDrained.copyWithAmount(leftover), IFluidHandler.FluidAction.EXECUTE);
            }

            if (actuallyFilled > 0) {
                return true;
            }
        }
        return false;
    }

    private int getMaxInOut() {
        return Math.max(FluidType.BUCKET_VOLUME, (int) Math.min(Integer.MAX_VALUE,
                (long) upgradeItem.getPumpUpgradeConfig().maxInputOutput.get() * storageWrapper.getFluidTransferScale() * getAdjustedStackMultiplier(storageWrapper)));
    }

    private Optional<Integer> interactWithWorld(Level level, BlockPos pos, IFluidHandler fluidHandler, @Nullable Entity entity) {
        Optional<Player> interactingPlayer = getInteractingPlayer(level, pos, entity);
        if (interactingPlayer.isEmpty()) {
            return Optional.empty();
        }

        Player player = interactingPlayer.get();
        if (isInput()) {
            return fillFromBlockInRange(level, pos, fluidHandler, player);
        } else {
            for (Direction dir : Direction.values()) {
                BlockPos offsetPos = pos.offset(dir.getNormal());
                if (placeFluidInWorld(level, fluidHandler, dir, offsetPos, player)) {
                    return Optional.of(WORLD_INTERACTION_COOLDOWN_TIME);
                }
            }
        }
        return Optional.empty();
    }

    private Optional<Player> getInteractingPlayer(Level level, BlockPos pos, @Nullable Entity entity) {
        if (entity instanceof Player player) {
            return Optional.of(player);
        }
        if (level instanceof ServerLevel serverLevel) {
            CoreFakePlayer fakePlayer = CoreFakePlayer.get(serverLevel);
            fakePlayer.setPosition(Vec3.atCenterOf(pos));
            return Optional.of(fakePlayer);
        }
        return Optional.empty();
    }

    private boolean placeFluidInWorld(Level level, IFluidHandler fluidHandler, Direction dir, BlockPos offsetPos, Player player) {
        if (dir != Direction.UP) {
            for (int tank = 0; tank < fluidHandler.getTanks(); tank++) {
                FluidStack tankFluid = fluidHandler.getFluidInTank(tank);
                if (!tankFluid.isEmpty() && tankFluid.getAmount() >= FluidType.BUCKET_VOLUME
                        && getFluidFilterLogic().fluidMatches(tankFluid)
                        && WorldHelper.playerMayInteract(player, offsetPos)
                        && isValidForFluidPlacement(level, offsetPos)
                        && FluidUtil.tryPlaceFluid(player, level, InteractionHand.MAIN_HAND, offsetPos, fluidHandler, tankFluid)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isValidForFluidPlacement(Level level, BlockPos offsetPos) {
        BlockState blockState = level.getBlockState(offsetPos);
        return blockState.isAir() || (!blockState.getFluidState().isEmpty() && !blockState.getFluidState().isSource());
    }

    private Optional<Integer> fillFromBlockInRange(Level level, BlockPos basePos, IFluidHandler fluidHandler, Player player) {
        LinkedList<BlockPos> nextPositions = new LinkedList<>();
        Set<BlockPos> searchedPositions = new HashSet<>();
        nextPositions.add(basePos);

        while (!nextPositions.isEmpty()) {
            BlockPos pos = nextPositions.poll();
            if (fillFromBlock(level, pos, fluidHandler, player)) {
                return Optional.of((int) (Math.max(1, Math.sqrt(basePos.distSqr(pos))) * WORLD_INTERACTION_COOLDOWN_TIME));
            }

            for (Direction dir : Direction.values()) {
                BlockPos offsetPos = pos.offset(dir.getNormal());
                if (!searchedPositions.contains(offsetPos)) {
                    searchedPositions.add(offsetPos);
                    if (basePos.distSqr(offsetPos) < PUMP_IN_WORLD_RANGE_SQR) {
                        nextPositions.add(offsetPos);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private boolean fillFromBlock(Level level, BlockPos pos, IFluidHandler fluidHandler, Player player) {
        if (!WorldHelper.playerMayInteract(player, pos)) {
            return false;
        }

        FluidState fluidState = level.getFluidState(pos);
        if (!fluidState.isEmpty() && fluidState.isSource()) {
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();
            IFluidHandler targetFluidHandler;
            if (block instanceof BucketPickup bucketPickup) {
                targetFluidHandler = new BucketPickupHandlerWrapper(player, bucketPickup, level, pos);
            } else {
                Optional<IFluidHandler> handlerOpt = FluidUtil.getFluidHandler(level, pos, null);
                if (handlerOpt.isEmpty()) {
                    return false;
                }
                targetFluidHandler = handlerOpt.get();
            }
            return fillFromFluidHandler(targetFluidHandler, fluidHandler, FluidType.BUCKET_VOLUME);
        }
        return false;
    }

    private boolean handleFluidContainersInHandsOfNearbyPlayers(Level level, BlockPos pos, @Nullable IFluidHandler backpackTank) {
        AABB searchBox = new AABB(pos).inflate(PLAYER_SEARCH_RANGE);
        for (Player player : level.players()) {
            if (searchBox.contains(player.getX(), player.getY(), player.getZ())) {
                // 放置背包對附近玩家手持容器互動時，須同時通過無玩家與該目標玩家的 RS 權限檢查
                DimensionalFluidHandler perPlayerHandler = new DimensionalFluidHandler(level, backpackTank, player, true, isNetworkFirst());
                if (handleFluidContainerInHands(player, perPlayerHandler)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean handleFluidContainerInHands(Player player, IFluidHandler fluidHandler) {
        return handleFluidContainerInHand(fluidHandler, player, InteractionHand.MAIN_HAND)
                || handleFluidContainerInHand(fluidHandler, player, InteractionHand.OFF_HAND);
    }

    private boolean handleFluidContainerInHand(IFluidHandler fluidHandler, Player player, InteractionHand hand) {
        ItemStack itemInHand = player.getItemInHand(hand);
        if (itemInHand.getCount() != 1 || itemInHand == storageWrapper.getWrappedStorageStack()) {
            return false;
        }
        LinkedStorageEndpointData endpoint = itemInHand.get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT);
        if (endpoint != null && storageWrapper.getContentsUuid().filter(endpoint.groupId()::equals).isPresent()) {
            return false;
        }
        return CapabilityHelper.getFromFluidHandler(itemInHand, itemFluidHandler -> {
            if (isInput()) {
                if (fillFromFluidHandler(itemFluidHandler, fluidHandler, FluidType.BUCKET_VOLUME)) {
                    player.setItemInHand(hand, itemFluidHandler.getContainer());
                    return true;
                }
                return false;
            } else {
                if (fillFluidHandler(itemFluidHandler, fluidHandler, FluidType.BUCKET_VOLUME)) {
                    player.setItemInHand(hand, itemFluidHandler.getContainer());
                    return true;
                }
                return false;
            }
        }, false);
    }

    private boolean fillFluidHandler(IFluidHandler targetHandler, IFluidHandler fluidHandler, int maxFill) {
        for (int tank = 0; tank < fluidHandler.getTanks(); tank++) {
            FluidStack tankFluid = fluidHandler.getFluidInTank(tank);
            if (!tankFluid.isEmpty() && getFluidFilterLogic().fluidMatches(tankFluid)
                    && !FluidUtil.tryFluidTransfer(targetHandler, fluidHandler, tankFluid.copyWithAmount(maxFill), true).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private boolean fillFromFluidHandler(IFluidHandler sourceHandler, IFluidHandler fluidHandler, int maxDrain) {
        FluidStack containedFluid = sourceHandler.drain(maxDrain, IFluidHandler.FluidAction.SIMULATE);
        if (!containedFluid.isEmpty() && getFluidFilterLogic().fluidMatches(containedFluid)) {
            return !FluidUtil.tryFluidTransfer(fluidHandler, sourceHandler, containedFluid, true).isEmpty();
        }
        return false;
    }

    // =========================================================================
    // 次元複合流體處理器
    // =========================================================================

    private class DimensionalFluidHandler implements IFluidHandler {
        private final Level level;
        private final @Nullable IFluidHandler backpackTank;
        private final @Nullable Player player;
        private final boolean isPlacedBlock;
        private final boolean networkFirst;

        private List<FluidStack> cachedFluids = null;

        public DimensionalFluidHandler(Level level, @Nullable IFluidHandler backpackTank, @Nullable Player player,
                                       boolean isPlacedBlock, boolean networkFirst) {
            this.level = level;
            this.backpackTank = backpackTank;
            this.player = player;
            this.isPlacedBlock = isPlacedBlock;
            this.networkFirst = networkFirst;
        }

        private void invalidateCache() {
            this.cachedFluids = null;
        }

        private List<FluidStack> getAvailableFluids() {
            if (cachedFluids != null) {
                return cachedFluids;
            }

            Map<FluidResource, Long> fluidMap = new LinkedHashMap<>();

            if (networkFirst) {
                collectRsFluids(fluidMap);
                collectBackpackFluids(fluidMap);
            } else {
                collectBackpackFluids(fluidMap);
                collectRsFluids(fluidMap);
            }

            List<FluidStack> fluids = new ArrayList<>();
            for (Map.Entry<FluidResource, Long> entry : fluidMap.entrySet()) {
                FluidStack stack = toFluidStack(entry.getKey(), entry.getValue());
                if (!stack.isEmpty()) {
                    fluids.add(stack);
                }
            }
            this.cachedFluids = fluids;
            return fluids;
        }

        private void collectRsFluids(Map<FluidResource, Long> map) {
            Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, currentBlockPos, BuiltinPermission.EXTRACT, storageWrapper, isPlacedBlock);
            if (network == null) return;

            StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
            if (storage == null) return;

            for (ResourceAmount ra : new ArrayList<>(storage.getAll())) {
                if (ra.amount() > 0 && ra.resource() instanceof FluidResource fr) {
                    FluidStack sample = toFluidStack(fr, 1);
                    if (!sample.isEmpty() && getFluidFilterLogic().fluidMatches(sample)) {
                        map.merge(fr, ra.amount(), Long::sum);
                    }
                }
            }
        }

        private void collectBackpackFluids(Map<FluidResource, Long> map) {
            if (backpackTank == null) return;
            for (int i = 0; i < backpackTank.getTanks(); i++) {
                FluidStack fs = backpackTank.getFluidInTank(i);
                if (!fs.isEmpty() && getFluidFilterLogic().fluidMatches(fs)) {
                    FluidResource fr = toResource(fs);
                    map.merge(fr, (long) fs.getAmount(), Long::sum);
                }
            }
        }

        @Override
        public int getTanks() {
            return Math.max(1, getAvailableFluids().size());
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            List<FluidStack> fluids = getAvailableFluids();
            return tank >= 0 && tank < fluids.size() ? fluids.get(tank) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return getFluidFilterLogic().fluidMatches(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) {
                return 0;
            }

            int filled;
            if (networkFirst) {
                int simRs = fillRs(resource, FluidAction.SIMULATE);
                int remaining = resource.getAmount() - simRs;
                int simBackpack = remaining > 0 ? fillBackpack(resource.copyWithAmount(remaining), FluidAction.SIMULATE) : 0;
                int totalAccepted = simRs + simBackpack;

                if (action.simulate() || totalAccepted <= 0) {
                    return totalAccepted;
                }

                int filledRs = simRs > 0 ? fillRs(resource.copyWithAmount(simRs), FluidAction.EXECUTE) : 0;
                int toFillBackpack = Math.min(resource.getAmount() - filledRs, simBackpack);
                int filledBackpack = toFillBackpack > 0 ? fillBackpack(resource.copyWithAmount(toFillBackpack), FluidAction.EXECUTE) : 0;
                filled = filledRs + filledBackpack;
            } else {
                int simBackpack = fillBackpack(resource, FluidAction.SIMULATE);
                int remaining = resource.getAmount() - simBackpack;
                int simRs = remaining > 0 ? fillRs(resource.copyWithAmount(remaining), FluidAction.SIMULATE) : 0;
                int totalAccepted = simBackpack + simRs;

                if (action.simulate() || totalAccepted <= 0) {
                    return totalAccepted;
                }

                int filledBackpack = simBackpack > 0 ? fillBackpack(resource.copyWithAmount(simBackpack), FluidAction.EXECUTE) : 0;
                int toFillRs = Math.min(resource.getAmount() - filledBackpack, simRs);
                int filledRs = toFillRs > 0 ? fillRs(resource.copyWithAmount(toFillRs), FluidAction.EXECUTE) : 0;
                filled = filledBackpack + filledRs;
            }

            if (filled > 0 && action.execute()) {
                invalidateCache();
            }
            return filled;
        }

        private int fillRs(FluidStack stack, FluidAction action) {
            if (stack.isEmpty()) return 0;
            Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, currentBlockPos, BuiltinPermission.INSERT, storageWrapper, isPlacedBlock);
            if (network == null) return 0;

            StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
            if (storage == null) return 0;

            FluidResource resource = toResource(stack);
            Action rsAction = action.execute() ? Action.EXECUTE : Action.SIMULATE;
            Actor actor = RSBridge.getActor(isPlacedBlock ? null : player);
            return (int) storage.insert(resource, stack.getAmount(), rsAction, actor);
        }

        private int fillBackpack(FluidStack stack, FluidAction action) {
            return backpackTank != null && !stack.isEmpty() ? backpackTank.fill(stack, action) : 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return FluidStack.EMPTY;

            FluidStack drained;
            if (networkFirst) {
                FluidStack drainedRs = drainRs(resource, action);
                int needed = resource.getAmount() - drainedRs.getAmount();
                if (needed <= 0) {
                    drained = drainedRs;
                } else {
                    FluidStack drainedBackpack = drainBackpack(resource.copyWithAmount(needed), action);
                    int total = drainedRs.getAmount() + drainedBackpack.getAmount();
                    drained = total > 0 ? resource.copyWithAmount(total) : FluidStack.EMPTY;
                }
            } else {
                FluidStack drainedBackpack = drainBackpack(resource, action);
                int needed = resource.getAmount() - drainedBackpack.getAmount();
                if (needed <= 0) {
                    drained = drainedBackpack;
                } else {
                    FluidStack drainedRs = drainRs(resource.copyWithAmount(needed), action);
                    int total = drainedBackpack.getAmount() + drainedRs.getAmount();
                    drained = total > 0 ? resource.copyWithAmount(total) : FluidStack.EMPTY;
                }
            }

            if (!drained.isEmpty() && action.execute()) {
                invalidateCache();
            }
            return drained;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) return FluidStack.EMPTY;
            for (FluidStack fluid : getAvailableFluids()) {
                if (!fluid.isEmpty()) {
                    FluidStack drained = drain(fluid.copyWithAmount(maxDrain), action);
                    if (!drained.isEmpty()) {
                        return drained;
                    }
                }
            }
            return FluidStack.EMPTY;
        }

        private FluidStack drainRs(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return FluidStack.EMPTY;
            Network network = RSBridge.getNetwork(level, getUpgradeStack(), player, currentBlockPos, BuiltinPermission.EXTRACT, storageWrapper, isPlacedBlock);
            if (network == null) return FluidStack.EMPTY;

            StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
            if (storage == null) return FluidStack.EMPTY;

            FluidResource res = toResource(resource);
            Action rsAction = action.execute() ? Action.EXECUTE : Action.SIMULATE;
            Actor actor = RSBridge.getActor(isPlacedBlock ? null : player);
            long extracted = storage.extract(res, resource.getAmount(), rsAction, actor);
            return extracted > 0 ? resource.copyWithAmount((int) extracted) : FluidStack.EMPTY;
        }

        private FluidStack drainBackpack(FluidStack resource, FluidAction action) {
            return backpackTank != null && !resource.isEmpty() ? backpackTank.drain(resource, action) : FluidStack.EMPTY;
        }
    }
}