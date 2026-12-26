/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.compat.tacz;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.kzjy.mobackup.network.TaczAmmoSyncPayload;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class TaczServerEvents {

    private static final int SYNC_INTERVAL_TICKS = 5;

    private static final Map<UUID, Map<ResourceLocation, TaczAmmoSyncPayload.AmmoEntry>> LAST_SYNCED = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LAST_SELECTED_SLOT = new ConcurrentHashMap<>();

    private TaczServerEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        UUID uuid = player.getUUID();
        int currentSlot = player.getInventory().selected;
        Integer prevSlot = LAST_SELECTED_SLOT.put(uuid, currentSlot);
        boolean slotChanged = prevSlot == null || prevSlot != currentSlot;

        if (!slotChanged && player.tickCount % SYNC_INTERVAL_TICKS != 0) {
            return;
        }

        syncIfNeeded(player, false);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncIfNeeded(player, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        LAST_SYNCED.remove(uuid);
        LAST_SELECTED_SLOT.remove(uuid);
    }

    public static void forceSync(ServerPlayer player) {
        syncIfNeeded(player, true);
    }

    private static void syncIfNeeded(ServerPlayer player, boolean force) {
        Map<ResourceLocation, TaczAmmoSyncPayload.AmmoEntry> current = new HashMap<>();

        // 掃描快捷欄 0~8 與副手中的所有槍械，預先快取對應口徑
        for (int i = 0; i < 9; i++) {
            collectGunAmmo(player, player.getInventory().getItem(i), current);
        }
        collectGunAmmo(player, player.getOffhandItem(), current);

        UUID uuid = player.getUUID();
        Map<ResourceLocation, TaczAmmoSyncPayload.AmmoEntry> previous = LAST_SYNCED.get(uuid);
        if (force || !current.equals(previous)) {
            LAST_SYNCED.put(uuid, current);
            PacketDistributor.sendToPlayer(player, new TaczAmmoSyncPayload(current));
        }
    }

    private static void collectGunAmmo(ServerPlayer player, ItemStack stack,
                                       Map<ResourceLocation, TaczAmmoSyncPayload.AmmoEntry> out) {
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun == null) return;

        ResourceLocation ammoId = TimelessAPI.getCommonGunIndex(iGun.getGunId(stack))
                .map(index -> index.getGunData().getAmmoId())
                .orElse(null);
        if (ammoId == null || out.containsKey(ammoId)) return;

        TaczAmmoAdapter.AmmoQueryResult result = TaczAmmoAdapter.countAmmoInBackpacksAndRs(player, stack, ammoId);
        out.put(ammoId, new TaczAmmoSyncPayload.AmmoEntry(result.count(), result.creative()));
    }
}