/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.network;

import java.util.HashMap;
import java.util.Map;

import com.kzjy.mobackup.MoBackup;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TaczAmmoSyncPayload(Map<ResourceLocation, AmmoEntry> ammoCounts) implements CustomPacketPayload {

    public record AmmoEntry(int count, boolean creative) {
        public static final StreamCodec<ByteBuf, AmmoEntry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, AmmoEntry::count,
                ByteBufCodecs.BOOL, AmmoEntry::creative,
                AmmoEntry::new
        );
    }

    public static final Type<TaczAmmoSyncPayload> TYPE =
            new Type<>(MoBackup.rl("tacz_ammo_sync"));

    public static final StreamCodec<ByteBuf, TaczAmmoSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, AmmoEntry.STREAM_CODEC),
            TaczAmmoSyncPayload::ammoCounts,
            TaczAmmoSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(TaczAmmoSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientTaczAmmoCache.updateAll(payload.ammoCounts()));
    }
}