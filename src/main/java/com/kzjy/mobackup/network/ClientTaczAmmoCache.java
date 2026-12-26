/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;

import net.minecraft.resources.ResourceLocation;

public final class ClientTaczAmmoCache {

    private static final Map<ResourceLocation, TaczAmmoSyncPayload.AmmoEntry> CACHE = new ConcurrentHashMap<>();

    private ClientTaczAmmoCache() {}

    public static void updateAll(Map<ResourceLocation, TaczAmmoSyncPayload.AmmoEntry> entries) {
        CACHE.clear();
        CACHE.putAll(entries);
    }

    public static void clear() {
        CACHE.clear();
    }

    public static int getCount(@Nullable ResourceLocation ammoId) {
        if (ammoId == null) return 0;
        TaczAmmoSyncPayload.AmmoEntry entry = CACHE.get(ammoId);
        if (entry == null) return 0;
        return entry.creative() ? Integer.MAX_VALUE : entry.count();
    }

    public static boolean isCreative(@Nullable ResourceLocation ammoId) {
        if (ammoId == null) return false;
        TaczAmmoSyncPayload.AmmoEntry entry = CACHE.get(ammoId);
        return entry != null && entry.creative();
    }
}