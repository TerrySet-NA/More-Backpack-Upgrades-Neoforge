/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.mixin;

import com.kzjy.mobackup.item.IMoBackupUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = UpgradeItemBase.class, remap = false)
public abstract class UpgradeItemBaseMixin {

    @Inject(method = "getUpgradesPerStorage", at = @At("HEAD"), cancellable = true)
    private void mobackup$bypassUpgradesPerStorage(String storageType, CallbackInfoReturnable<Integer> cir) {
        if (this instanceof IMoBackupUpgrade) {
            cir.setReturnValue(Integer.MAX_VALUE);
        }
    }

    @Inject(method = "getUpgradesInGroupPerStorage", at = @At("HEAD"), cancellable = true)
    private void mobackup$bypassUpgradesInGroupPerStorage(String storageType, CallbackInfoReturnable<Integer> cir) {
        if (this instanceof IMoBackupUpgrade) {
            cir.setReturnValue(Integer.MAX_VALUE);
        }
    }
}