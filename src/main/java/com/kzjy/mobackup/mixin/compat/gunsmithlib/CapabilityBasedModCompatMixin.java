/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.mixin.compat.gunsmithlib;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "mod.chloeprime.gunsmithlib.common.compat.CapabilityBasedModCompat", remap = false)
public abstract class CapabilityBasedModCompatMixin {

    @Redirect(
            method = "consumeAmmoFromPlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;getCapability(Lnet/neoforged/neoforge/capabilities/ItemCapability;)Ljava/lang/Object;"
            )
    )
    private static <T> T mobackup$skipSophisticatedBackpack(ItemStack invItem, ItemCapability<T, Void> capability) {
        if (invItem.getItem() instanceof BackpackItem) {
            return null;
        }
        return invItem.getCapability(capability);
    }
}
