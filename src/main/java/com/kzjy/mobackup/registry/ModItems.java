/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.registry;

import com.kzjy.mobackup.MoBackup;
import com.kzjy.mobackup.item.AmmoUpgradeItem;
import com.kzjy.mobackup.item.DimensionalAlchemyUpgradeItem;
import com.kzjy.mobackup.item.DimensionalBatteryUpgradeItem;
import com.kzjy.mobackup.item.DimensionalDepositUpgradeItem;
import com.kzjy.mobackup.item.DimensionalFeedingUpgradeItem;
import com.kzjy.mobackup.item.DimensionalMagnetUpgradeItem;
import com.kzjy.mobackup.item.DimensionalNetworkUpgradeItem;
import com.kzjy.mobackup.item.DimensionalPickupUpgradeItem;
import com.kzjy.mobackup.item.DimensionalPumpUpgradeItem;
import com.kzjy.mobackup.item.DimensionalRefillUpgradeItem;
import com.kzjy.mobackup.item.DimensionalRestockUpgradeItem;
import com.kzjy.mobackup.item.DimensionalXpPumpUpgradeItem;
import com.kzjy.mobackup.item.NetworkAmmoUpgradeItem;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@SuppressWarnings("null")
public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MoBackup.MOD_ID);

    public static final DeferredItem<DimensionalNetworkUpgradeItem> DIMENSIONAL_NETWORK_UPGRADE = ITEMS.register(
            "dimensional_network_upgrade",
            DimensionalNetworkUpgradeItem::new);

    public static final DeferredItem<AmmoUpgradeItem> AMMO_UPGRADE = ITEMS.register(
            "ammo_upgrade",
            AmmoUpgradeItem::new);

    public static final DeferredItem<NetworkAmmoUpgradeItem> NETWORK_AMMO_UPGRADE = ITEMS.register(
            "network_ammo_upgrade",
            NetworkAmmoUpgradeItem::new);

    public static final DeferredItem<DimensionalMagnetUpgradeItem> NETWORK_MAGNET_UPGRADE = ITEMS.register(
            "network_magnet_upgrade",
            () -> new DimensionalMagnetUpgradeItem());

    public static final DeferredItem<DimensionalPickupUpgradeItem> NETWORK_PICKUP_UPGRADE = ITEMS.register(
            "network_pickup_upgrade",
            () -> new DimensionalPickupUpgradeItem());

    public static final DeferredItem<DimensionalDepositUpgradeItem> NETWORK_DEPOSIT_UPGRADE = ITEMS.register(
            "network_deposit_upgrade",
            () -> new DimensionalDepositUpgradeItem());

    public static final DeferredItem<DimensionalFeedingUpgradeItem> NETWORK_FEEDING_UPGRADE = ITEMS.register(
            "network_feeding_upgrade",
            () -> new DimensionalFeedingUpgradeItem());

    public static final DeferredItem<DimensionalRefillUpgradeItem> NETWORK_REFILL_UPGRADE = ITEMS.register(
            "network_refill_upgrade",
            () -> new DimensionalRefillUpgradeItem());

    public static final DeferredItem<DimensionalRestockUpgradeItem> NETWORK_RESTOCK_UPGRADE = ITEMS.register(
            "network_restock_upgrade",
            () -> new DimensionalRestockUpgradeItem());

    public static final DeferredItem<DimensionalPumpUpgradeItem> NETWORK_PUMP_UPGRADE = ITEMS.register(
            "network_pump_upgrade",
            () -> new DimensionalPumpUpgradeItem());

    public static final DeferredItem<DimensionalXpPumpUpgradeItem> NETWORK_XP_PUMP_UPGRADE = ITEMS.register(
            "network_xp_pump_upgrade",
            () -> new DimensionalXpPumpUpgradeItem());

    public static final DeferredItem<DimensionalAlchemyUpgradeItem> NETWORK_ALCHEMY_UPGRADE = ITEMS.register(
            "network_alchemy_upgrade",
            () -> new DimensionalAlchemyUpgradeItem());

    public static final DeferredItem<DimensionalBatteryUpgradeItem> NETWORK_BATTERY_UPGRADE = ITEMS.register(
            "network_battery_upgrade",
            () -> new DimensionalBatteryUpgradeItem());

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}