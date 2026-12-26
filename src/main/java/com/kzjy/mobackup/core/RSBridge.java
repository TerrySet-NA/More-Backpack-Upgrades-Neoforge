/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.core;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;

import com.kzjy.mobackup.registry.ModDataComponents;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.node.GraphNetworkComponent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;
import com.refinedmods.refinedstorage.api.network.node.container.NetworkNodeContainer;
import com.refinedmods.refinedstorage.api.network.security.Permission;
import com.refinedmods.refinedstorage.api.network.security.SecurityActor;
import com.refinedmods.refinedstorage.api.network.security.SecurityNetworkComponent;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.security.SecurityHelper;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.support.network.NetworkNodeContainerProvider;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemPlayerValidator;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemTargetBlockEntity;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;

public class RSBridge {

    private static final int NETWORK_CACHE_TICKS = 20;

    private record NetworkCacheKey(ResourceKey<Level> dim, BlockPos pos, @Nullable UUID playerUuid, @Nullable Permission perm, boolean placedBlock) {}
    private record CachedNetworkEntry(@Nullable Network network, long timestamp) {}
    private static final Map<NetworkCacheKey, CachedNetworkEntry> CACHE_POOL = new ConcurrentHashMap<>();

    private static final SecurityActor EMPTY_ACTOR = new SecurityActor() {};

    public static void clearCache() {
        CACHE_POOL.clear();
    }

    public static void saveCoordinate(ItemStack stack, Level level, BlockPos pos) {
        stack.set(ModDataComponents.DESTINATION.get(), GlobalPos.of(level.dimension(), pos));
    }

    @Nullable
    public static GlobalPos getBoundTarget(ItemStack stack) {
        return stack.get(ModDataComponents.DESTINATION.get());
    }

    @Nullable
    public static BlockPos getCoordinate(ItemStack stack) {
        GlobalPos target = getBoundTarget(stack);
        return target != null ? target.pos() : null;
    }

    @Nullable
    public static Network getNetwork(Level level, ItemStack stack, @Nullable Player player, @Nullable Permission requiredPerm) {
        return getNetwork(level, stack, player, null, requiredPerm, null);
    }

    @Nullable
    public static Network getNetwork(Level level, ItemStack stack, @Nullable Player player, @Nullable BlockPos currentBlockPos, @Nullable Permission requiredPerm) {
        return getNetwork(level, stack, player, currentBlockPos, requiredPerm, null);
    }

    @Nullable
    public static Network getNetwork(Level level, ItemStack stack, @Nullable Player player, @Nullable BlockPos currentBlockPos,
                                     @Nullable Permission requiredPerm, @Nullable IStorageWrapper storageWrapper) {
        return getNetwork(level, stack, player, currentBlockPos, requiredPerm, storageWrapper, false);
    }

    @Nullable
    public static Network getNetwork(Level level, ItemStack stack, @Nullable Player player, @Nullable BlockPos currentBlockPos,
                                     @Nullable Permission requiredPerm, @Nullable IStorageWrapper storageWrapper, boolean isPlacedBlock) {
        if (level.isClientSide() || stack.isEmpty()) return null;

        GlobalPos target = getBoundTarget(stack);
        if (target == null) return null;

        BlockPos targetPos = target.pos();
        ResourceKey<Level> targetDim = target.dimension();

        Player effectivePlayer = isPlacedBlock ? player : (player != null ? player : PickupContext.current());
        boolean dimensional = isPlacedBlock
                ? DimensionalNetworkHelper.hasActiveDimensionalNetwork(storageWrapper)
                : (DimensionalNetworkHelper.hasActiveDimensionalNetwork(effectivePlayer)
                        || DimensionalNetworkHelper.hasActiveDimensionalNetwork(storageWrapper));

        long gameTime = level.getGameTime();
        UUID playerUuid = effectivePlayer != null ? effectivePlayer.getUUID() : null;
        NetworkCacheKey cacheKey = new NetworkCacheKey(targetDim, targetPos, playerUuid, requiredPerm, isPlacedBlock);

        CachedNetworkEntry entry = CACHE_POOL.get(cacheKey);
        Network resolvedNetwork;
        if (entry != null && gameTime >= entry.timestamp() && (gameTime - entry.timestamp() < NETWORK_CACHE_TICKS)
                && isNetworkPowered(entry.network())) {
            resolvedNetwork = entry.network();
        } else {
            resolvedNetwork = resolveAndValidateNetwork(level, targetDim, targetPos, effectivePlayer, requiredPerm, isPlacedBlock);
            if (resolvedNetwork != null) {
                CACHE_POOL.put(cacheKey, new CachedNetworkEntry(resolvedNetwork, gameTime));
            } else {
                CACHE_POOL.remove(cacheKey);
            }
            if (CACHE_POOL.size() > 256) {
                CACHE_POOL.entrySet().removeIf(e -> gameTime < e.getValue().timestamp() || (gameTime - e.getValue().timestamp()) > 100);
            }
        }

        if (resolvedNetwork == null) {
            return null;
        }

        if (!dimensional) {
            Vec3 posToCheck = isPlacedBlock
                    ? (currentBlockPos != null ? Vec3.atCenterOf(currentBlockPos) : null)
                    : (effectivePlayer != null
                            ? effectivePlayer.position()
                            : (currentBlockPos != null ? Vec3.atCenterOf(currentBlockPos) : null));

            if (posToCheck == null || !isInWirelessRange(resolvedNetwork, level.dimension(), posToCheck)) {
                return null;
            }
        }

        return resolvedNetwork;
    }

    @Nullable
    private static Network resolveAndValidateNetwork(Level level, ResourceKey<Level> dim, BlockPos pos,
                                                     @Nullable Player player, @Nullable Permission requiredPerm, boolean isPlacedBlock) {
        if (level.getServer() == null) return null;
        ServerLevel targetLevel = level.getServer().getLevel(dim);
        if (targetLevel == null || !targetLevel.isLoaded(pos)) return null;

        Network network = getRsNetworkAt(targetLevel, pos);
        if (network == null || !isNetworkPowered(network)) return null;

        if (isPlacedBlock) {
            if (!hasUnmannedPermission(network, requiredPerm)) return null;
            if (player != null && !hasPermission(network, player, requiredPerm)) return null;
        } else {
            if (!hasPermission(network, player, requiredPerm)) return null;
        }
        return network;
    }

    public static boolean validateClickedNetwork(@Nullable Network network, @Nullable Player player, @Nullable Permission requiredPerm) {
        if (network == null || !isNetworkPowered(network)) return false;
        return hasPermission(network, player, requiredPerm);
    }

    public static boolean isNetworkPowered(@Nullable Network network) {
        if (network == null) return false;
        if (!RefinedStorageApi.INSTANCE.isEnergyRequired()) return true;
        EnergyNetworkComponent energy = network.getComponent(EnergyNetworkComponent.class);
        return energy != null && energy.getStored() > 0;
    }

    public static boolean isInWirelessRange(@Nullable Network network, ResourceKey<Level> currentDim, Vec3 currentPos) {
        if (network == null) return false;
        NetworkItemPlayerValidator.PlayerCoordinates coordinates = new NetworkItemPlayerValidator.PlayerCoordinates(
                currentDim, currentPos
        );
        GraphNetworkComponent graph = network.getComponent(GraphNetworkComponent.class);
        if (graph == null) return false;
        return graph.getContainers(NetworkItemPlayerValidator.class).stream().anyMatch(validator -> validator.isValid(coordinates));
    }

    public static boolean hasUnmannedPermission(@Nullable Network network, @Nullable Permission permission) {
        if (network == null) return false;
        if (permission == null) return true;

        SecurityNetworkComponent security = network.getComponent(SecurityNetworkComponent.class);
        return security == null || security.isAllowed(permission, EMPTY_ACTOR);
    }

    public static boolean hasPermission(@Nullable Network network, @Nullable Player player, @Nullable Permission permission) {
        if (network == null) return false;
        if (permission == null) return true;

        if (player instanceof ServerPlayer serverPlayer) {
            return SecurityHelper.isAllowed(serverPlayer, permission, network);
        }

        return hasUnmannedPermission(network, permission);
    }

    public static boolean canInsert(@Nullable Network network, @Nullable Player player) {
        return hasPermission(network, player, BuiltinPermission.INSERT);
    }

    @Nullable
    public static Network getRsNetworkAt(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return null;
        if (be instanceof NetworkItemTargetBlockEntity targetBe) {
            Network network = targetBe.getNetworkForItem();
            if (network != null) return network;
        }
        if (be instanceof NetworkNodeContainerProvider provider) {
            for (NetworkNodeContainer container : provider.getContainers()) {
                NetworkNode node = container.getNode();
                if (node != null && node.getNetwork() != null) return node.getNetwork();
            }
        }
        return null;
    }

    public static Actor getActor(@Nullable Player player) {
        return player != null ? new PlayerActor(player) : Actor.EMPTY;
    }
}