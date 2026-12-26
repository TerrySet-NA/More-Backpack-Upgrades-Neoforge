/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.registry;

import com.kzjy.mobackup.MoBackup;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@SuppressWarnings("null")
public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MoBackup.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MO_BACKUP_TAB = CREATIVE_MODE_TABS.register("mobackup_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.DIMENSIONAL_NETWORK_UPGRADE.get()))
                    .title(Component.translatable("creativetab.mobackup_tab"))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.DIMENSIONAL_NETWORK_UPGRADE.get());

                        output.accept(ModItems.NETWORK_MAGNET_UPGRADE.get());
                        output.accept(ModItems.NETWORK_PICKUP_UPGRADE.get());
                        output.accept(ModItems.NETWORK_DEPOSIT_UPGRADE.get());
                        output.accept(ModItems.NETWORK_FEEDING_UPGRADE.get());
                        output.accept(ModItems.NETWORK_REFILL_UPGRADE.get());
                        output.accept(ModItems.NETWORK_RESTOCK_UPGRADE.get());
                        output.accept(ModItems.NETWORK_PUMP_UPGRADE.get());
                        output.accept(ModItems.NETWORK_XP_PUMP_UPGRADE.get());
                        output.accept(ModItems.NETWORK_ALCHEMY_UPGRADE.get());

                        output.accept(ModItems.NETWORK_BATTERY_UPGRADE.get());

                        if (ModList.get().isLoaded("tacz")) {
                            output.accept(ModItems.AMMO_UPGRADE.get());
                            output.accept(ModItems.NETWORK_AMMO_UPGRADE.get());
                        }
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}