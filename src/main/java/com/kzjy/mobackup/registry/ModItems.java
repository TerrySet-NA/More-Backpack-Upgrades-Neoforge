package com.kzjy.mobackup.registry;

import com.kzjy.mobackup.MoBackup;
import com.kzjy.mobackup.item.AdvancedAmmoUpgradeItem;
import com.kzjy.mobackup.item.DimensionalAlchemyUpgradeItem;
import com.kzjy.mobackup.item.DimensionalDepositUpgradeItem;
import com.kzjy.mobackup.item.DimensionalFeedingUpgradeItem;
import com.kzjy.mobackup.item.DimensionalMagnetUpgradeItem;
import com.kzjy.mobackup.item.DimensionalNetworkUpgradeItem;
import com.kzjy.mobackup.item.DimensionalPickupUpgradeItem;
import com.kzjy.mobackup.item.DimensionalPumpUpgradeItem;
import com.kzjy.mobackup.item.DimensionalRefillUpgradeItem;
import com.kzjy.mobackup.item.DimensionalRestockUpgradeItem;
import com.kzjy.mobackup.item.NetworkAmmoUpgradeItem;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;

@SuppressWarnings("null")
public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MoBackup.MOD_ID);

    public static final DeferredItem<Item> ADVANCED_UPGRADE = ITEMS.register(
            "advanced_upgrade",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> NETWORK_UPGRADE = ITEMS.register(
            "network_upgrade",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<DimensionalNetworkUpgradeItem> DIMENSIONAL_NETWORK_UPGRADE = ITEMS.register(
            "dimensional_network_upgrade",
            DimensionalNetworkUpgradeItem::new);

    public static final DeferredItem<AdvancedAmmoUpgradeItem> ADVANCED_AMMO_UPGRADE = ITEMS.register(
            "advanced_ammo_upgrade",
            AdvancedAmmoUpgradeItem::new);

    public static final DeferredItem<NetworkAmmoUpgradeItem> NETWORK_AMMO_UPGRADE = ITEMS.register(
            "network_ammo_upgrade",
            NetworkAmmoUpgradeItem::new);

    public static final DeferredItem<DimensionalMagnetUpgradeItem> NETWORK_MAGNET_UPGRADE = ITEMS.register(
            "network_magnet_upgrade",
            () -> new DimensionalMagnetUpgradeItem(
                    Config.SERVER.advancedMagnetUpgrade.magnetRange::get,
                    Config.SERVER.advancedMagnetUpgrade.filterSlots::get,
                    false));

    public static final DeferredItem<DimensionalPickupUpgradeItem> NETWORK_PICKUP_UPGRADE = ITEMS.register(
            "network_pickup_upgrade",
            () -> new DimensionalPickupUpgradeItem(
                    Config.SERVER.advancedPickupUpgrade.filterSlots::get,
                    false));

    public static final DeferredItem<DimensionalDepositUpgradeItem> NETWORK_DEPOSIT_UPGRADE = ITEMS.register(
            "network_deposit_upgrade",
            () -> new DimensionalDepositUpgradeItem(false));

    public static final DeferredItem<DimensionalFeedingUpgradeItem> NETWORK_FEEDING_UPGRADE = ITEMS.register(
            "network_feeding_upgrade",
            () -> new DimensionalFeedingUpgradeItem(false));

    public static final DeferredItem<DimensionalRefillUpgradeItem> NETWORK_REFILL_UPGRADE = ITEMS.register(
            "network_refill_upgrade",
            () -> new DimensionalRefillUpgradeItem(false));

    public static final DeferredItem<DimensionalRestockUpgradeItem> NETWORK_RESTOCK_UPGRADE = ITEMS.register(
            "network_restock_upgrade",
            () -> new DimensionalRestockUpgradeItem(false));

    public static final DeferredItem<DimensionalPumpUpgradeItem> NETWORK_PUMP_UPGRADE = ITEMS.register(
            "network_pump_upgrade",
            () -> new DimensionalPumpUpgradeItem(false));

    public static final DeferredItem<DimensionalAlchemyUpgradeItem> NETWORK_ALCHEMY_UPGRADE = ITEMS.register(
            "network_alchemy_upgrade",
            () -> new DimensionalAlchemyUpgradeItem(
                    Config.SERVER.advancedAlchemyUpgrade.filterSlots::get,
                    false));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}