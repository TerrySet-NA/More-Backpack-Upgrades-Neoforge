package com.kzjy.mobackup;

import java.util.Objects;

import com.kzjy.mobackup.client.gui.*;
import com.kzjy.mobackup.compat.tacz.TaczCompatInit;
import com.kzjy.mobackup.core.PickupContext;
import com.kzjy.mobackup.core.RSBridge;
import com.kzjy.mobackup.item.IRSLinkedItem;
import com.kzjy.mobackup.network.ClientTaczAmmoCache;
import com.kzjy.mobackup.network.TaczAmmoSyncPayload;
import com.kzjy.mobackup.registry.ModCreativeModeTabs;
import com.kzjy.mobackup.registry.ModDataComponents;
import com.kzjy.mobackup.registry.ModItems;
import com.kzjy.mobackup.upgrade.AmmoUpgradeContainer;
import com.kzjy.mobackup.wrapper.AmmoUpgradeWrapper;
import com.kzjy.mobackup.wrapper.DimensionalDepositUpgradeWrapper;
import com.kzjy.mobackup.wrapper.DimensionalRestockUpgradeWrapper;
import com.refinedmods.refinedstorage.api.network.Network;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.refill.RefillUpgradeContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.refill.RefillUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.restock.RestockUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeGuiManager;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerRegistry;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ContentsFilteredUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.alchemy.AlchemyUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.alchemy.AlchemyUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryInventoryControl;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pump.PumpUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pump.PumpUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.XpPumpUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.XpPumpUpgradeWrapper;

@Mod(MoBackup.MOD_ID)
public class MoBackup {
    public static final String MOD_ID = "mobackup";

    public MoBackup(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeModeTabs.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.register(this);

        if (ModList.get().isLoaded("tacz")) {
            TaczCompatInit.init();
        }
    }

    private void registerPayloads(final RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(MOD_ID);
        registrar.playToClient(
                TaczAmmoSyncPayload.TYPE,
                TaczAmmoSyncPayload.STREAM_CODEC,
                TaczAmmoSyncPayload::handleClient
        );
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            registerUpgrade(ModItems.NETWORK_MAGNET_UPGRADE.getId(), MAGNET_TYPE);
            registerUpgrade(ModItems.NETWORK_PICKUP_UPGRADE.getId(), PICKUP_TYPE);
            registerUpgrade(ModItems.NETWORK_DEPOSIT_UPGRADE.getId(), DEPOSIT_TYPE);
            registerUpgrade(ModItems.NETWORK_FEEDING_UPGRADE.getId(), FEEDING_TYPE);
            registerUpgrade(ModItems.NETWORK_REFILL_UPGRADE.getId(), REFILL_TYPE);
            registerUpgrade(ModItems.NETWORK_RESTOCK_UPGRADE.getId(), RESTOCK_TYPE);
            registerUpgrade(ModItems.NETWORK_PUMP_UPGRADE.getId(), PUMP_TYPE);
            registerUpgrade(ModItems.NETWORK_XP_PUMP_UPGRADE.getId(), XP_PUMP_TYPE);
            registerUpgrade(ModItems.NETWORK_ALCHEMY_UPGRADE.getId(), ALCHEMY_TYPE);
            registerUpgrade(ModItems.NETWORK_BATTERY_UPGRADE.getId(), BATTERY_TYPE);

            registerUpgrade(ModItems.AMMO_UPGRADE.getId(), AMMO_TYPE);
            registerUpgrade(ModItems.NETWORK_AMMO_UPGRADE.getId(), AMMO_TYPE);
        });
    }

    private static void registerUpgrade(ResourceLocation id, UpgradeContainerType<?, ?> type) {
        UpgradeContainerRegistry.register(Objects.requireNonNull(id), type);
    }

    public static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static final UpgradeContainerType<PickupUpgradeWrapper, ContentsFilteredUpgradeContainer<PickupUpgradeWrapper>> PICKUP_TYPE =
            new UpgradeContainerType<>(ContentsFilteredUpgradeContainer::new);
    public static final UpgradeContainerType<MagnetUpgradeWrapper, MagnetUpgradeContainer> MAGNET_TYPE =
            new UpgradeContainerType<>(MagnetUpgradeContainer::new);
    public static final UpgradeContainerType<DepositUpgradeWrapper, DepositUpgradeContainer> DEPOSIT_TYPE =
            new UpgradeContainerType<>(DepositUpgradeContainer::new);
    public static final UpgradeContainerType<FeedingUpgradeWrapper, FeedingUpgradeContainer> FEEDING_TYPE =
            new UpgradeContainerType<>(FeedingUpgradeContainer::new);
    public static final UpgradeContainerType<RefillUpgradeWrapper, RefillUpgradeContainer> REFILL_TYPE =
            new UpgradeContainerType<>(RefillUpgradeContainer::new);
    public static final UpgradeContainerType<RestockUpgradeWrapper, ContentsFilteredUpgradeContainer<RestockUpgradeWrapper>> RESTOCK_TYPE =
            new UpgradeContainerType<>(ContentsFilteredUpgradeContainer::new);
    public static final UpgradeContainerType<PumpUpgradeWrapper, PumpUpgradeContainer> PUMP_TYPE =
            new UpgradeContainerType<>(PumpUpgradeContainer::new);
    public static final UpgradeContainerType<XpPumpUpgradeWrapper, XpPumpUpgradeContainer> XP_PUMP_TYPE =
            new UpgradeContainerType<>(XpPumpUpgradeContainer::new);
    public static final UpgradeContainerType<AlchemyUpgradeWrapper, AlchemyUpgradeContainer> ALCHEMY_TYPE =
            new UpgradeContainerType<>(AlchemyUpgradeContainer::new);
    public static final UpgradeContainerType<AmmoUpgradeWrapper, AmmoUpgradeContainer> AMMO_TYPE =
            new UpgradeContainerType<>(AmmoUpgradeContainer::new);
    public static final UpgradeContainerType<BatteryUpgradeWrapper, BatteryUpgradeContainer> BATTERY_TYPE =
            new UpgradeContainerType<>(BatteryUpgradeContainer::new);

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPickupPrePush(ItemEntityPickupEvent.Pre event) {
        PickupContext.push(event.getPlayer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPickupPrePop(ItemEntityPickupEvent.Pre event) {
        PickupContext.pop();
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        RSBridge.clearCache();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        Player player = event.getEntity();
        if (player == null || !player.isShiftKeyDown()) return;

        ItemStack held = event.getItemStack();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();

        // 統一處理所有 IRSLinkedItem 的 RS 綁定（取代各 Item 的 useOn）
        if (held.getItem() instanceof IRSLinkedItem linked) {
            if (linked.tryBind(level, pos, held)) {
                if (level.isClientSide()) {
                    player.swing(event.getHand());
                } else {
                    player.swing(event.getHand(), false);
                }
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
                event.setCanceled(true);
            }
            return;
        }

        if (!(held.getItem() instanceof BackpackItem)) return;

        if (!IRSLinkedItem.isRsBlock(level, pos)) return;

        // 客戶端無法從 BackpackWrapper 讀取伺服器端 BackpackStorage 內的升級卡，
        // 因此只要對 RS 方塊 Shift+右鍵，客戶端先攔截放置動作，交由伺服端判斷是否執行卸貨/取貨
        if (level.isClientSide()) {
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
            return;
        }

        if (level instanceof ServerLevel serverLevel) {
            Network network = RSBridge.getRsNetworkAt(serverLevel, pos);
            if (network == null) {
                return;
            }

            IBackpackWrapper backpackWrapper = BackpackWrapper.fromStack(held);
            if (backpackWrapper == null) return;

            var depositWrappers = backpackWrapper.getUpgradeHandler().getWrappersThatImplement(DimensionalDepositUpgradeWrapper.class);
            var restockWrappers = backpackWrapper.getUpgradeHandler().getWrappersThatImplement(DimensionalRestockUpgradeWrapper.class);
            if (depositWrappers.isEmpty() && restockWrappers.isEmpty()) return;

            for (DimensionalDepositUpgradeWrapper depositWrapper : depositWrappers) {
                depositWrapper.performDepositAndNotify(network, player);
            }

            for (DimensionalRestockUpgradeWrapper restockWrapper : restockWrappers) {
                restockWrapper.performRestockAndNotify(network, player);
            }

            player.swing(event.getHand(), true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void clientSetup(final FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                UpgradeGuiManager.registerTab(PICKUP_TYPE, DimensionalPickupUpgradeTab::new);
                UpgradeGuiManager.registerTab(MAGNET_TYPE, DimensionalMagnetUpgradeTab::new);
                UpgradeGuiManager.registerTab(DEPOSIT_TYPE, DimensionalDepositUpgradeTab::new);
                UpgradeGuiManager.registerTab(FEEDING_TYPE, DimensionalFeedingUpgradeTab::new);
                UpgradeGuiManager.registerTab(REFILL_TYPE, DimensionalRefillUpgradeTab::new);
                UpgradeGuiManager.registerTab(RESTOCK_TYPE, DimensionalRestockUpgradeTab::new);
                UpgradeGuiManager.registerTab(PUMP_TYPE, DimensionalPumpUpgradeTab::new);
                UpgradeGuiManager.registerTab(ALCHEMY_TYPE, DimensionalAlchemyUpgradeTab::new);
                UpgradeGuiManager.registerTab(AMMO_TYPE, AmmoUpgradeTab::new);
                UpgradeGuiManager.registerTab(XP_PUMP_TYPE, DimensionalXpPumpUpgradeTab::new);
                UpgradeGuiManager.registerTab(BATTERY_TYPE, DimensionalBatteryUpgradeTab::new);
                UpgradeGuiManager.registerInventoryControl(BATTERY_TYPE, BatteryInventoryControl::new);

                registerLinkedItemProperties();
            });
        }

        private static void registerLinkedItemProperties() {
            for (var entry : ModItems.ITEMS.getEntries()) {
                Item item = entry.get();
                if (item instanceof IRSLinkedItem) {
                    ItemProperties.register(
                            item,
                            MoBackup.rl("linked"),
                            (stack, level, entity, seed) -> RSBridge.getBoundTarget(stack) != null ? 1.0F : 0.0F
                    );
                }
            }
        }
    }

    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static class ClientGameEvents {
        @SubscribeEvent
        public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientTaczAmmoCache.clear();
        }

        @SubscribeEvent
        public static void onItemTooltip(ItemTooltipEvent event) {
            ItemStack stack = event.getItemStack();
            if (stack.getItem() instanceof IRSLinkedItem linked) {
                linked.appendHoverText(stack, event.getToolTip());
            }
        }
    }
}