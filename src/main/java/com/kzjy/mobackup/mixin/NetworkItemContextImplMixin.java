/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.mixin;

import com.kzjy.mobackup.core.DimensionalNetworkHelper;
import com.refinedmods.refinedstorage.api.network.Network;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.refinedmods.refinedstorage.common.support.network.item.NetworkItemContextImpl", remap = false)
public abstract class NetworkItemContextImplMixin {

    @Shadow
    @Final
    private Player player;

    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void mobackup$allowDimensionalNetwork(Network network, CallbackInfoReturnable<Boolean> cir) {
        if (DimensionalNetworkHelper.hasActiveDimensionalNetwork(this.player)) {
            cir.setReturnValue(true);
        }
    }
}