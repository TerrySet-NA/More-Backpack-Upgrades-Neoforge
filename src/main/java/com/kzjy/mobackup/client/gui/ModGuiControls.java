/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.client.gui;

import java.util.Map;

import com.kzjy.mobackup.MoBackup;
import com.kzjy.mobackup.upgrade.AmmoUpgradeContainer;
import com.kzjy.mobackup.upgrade.IAmmoSupplyUpgrade;
import com.kzjy.mobackup.upgrade.IPriorityRoutingUpgrade;
import com.kzjy.mobackup.wrapper.DimensionalBatteryUpgradeWrapper;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ButtonDefinition;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ButtonDefinitions;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.ToggleButton;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.TextureBlitData;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.UV;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerBase;

@SuppressWarnings("null")
public class ModGuiControls {

    public static final ResourceLocation RS_WIRELESS_GRID_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MoBackup.MOD_ID, "textures/button/icon.png");

    private static TextureBlitData customIcon(UV uv) {
        return new TextureBlitData(
                RS_WIRELESS_GRID_TEXTURE,
                new Position(1, 1),
                Dimension.SQUARE_256,
                uv,
                Dimension.SQUARE_16
        );
    }

    private static ButtonDefinition.Toggle<Boolean> createActionToggle(UV uv, String titleKey, ChatFormatting titleColor, String descKey) {
        ToggleButton.StateData state = new ToggleButton.StateData(
                customIcon(uv),
                Component.translatable(titleKey).withStyle(titleColor),
                Component.translatable(descKey).withStyle(ChatFormatting.GRAY)
        );
        return ButtonDefinitions.createToggleButtonDefinition(ButtonDefinitions.getBooleanStateData(state, state));
    }

    private static ToggleButton<Boolean> createActionButton(Position position, UpgradeContainerBase<?, ?> container,
                                                            ButtonDefinition.Toggle<Boolean> definition, String action) {
        return new ToggleButton<>(
                position,
                definition,
                button -> container.sendDataToServer(() -> {
                    CompoundTag tag = new CompoundTag();
                    tag.putString("mobackup:action", action);
                    return tag;
                }),
                () -> true
        );
    }

    public static final ButtonDefinition.Toggle<Boolean> PRIORITY_TOGGLE = ButtonDefinitions.createToggleButtonDefinition(
            ButtonDefinitions.getBooleanStateData(
                    new ToggleButton.StateData(
                            customIcon(new UV(16 * 2, 0)),
                            Component.translatable("gui.mobackup.button.priority_toggle_rs_1").withStyle(ChatFormatting.AQUA),
                            Component.translatable("gui.mobackup.button.priority_toggle_rs_2").withStyle(ChatFormatting.GRAY),
                            Component.translatable("gui.mobackup.button.priority_toggle_rs_3").withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.ITALIC)
                    ),
                    GuiHelper.getButtonStateData(new UV(16 * 4, 16 * 3), Dimension.SQUARE_16, new Position(1, 1),
                            Component.translatable("gui.mobackup.button.priority_toggle_backpack_1").withStyle(ChatFormatting.GOLD),
                            Component.translatable("gui.mobackup.button.priority_toggle_backpack_2").withStyle(ChatFormatting.GRAY),
                            Component.translatable("gui.mobackup.button.priority_toggle_backpack_3").withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.ITALIC))
            )
    );

    public static ToggleButton<Boolean> createPriorityButton(Position position, UpgradeContainerBase<?, ?> container) {
        boolean defaultNetworkFirst = container.getUpgradeWrapper() instanceof IPriorityRoutingUpgrade priorityUpgrade
                && priorityUpgrade.getDefaultNetworkFirst();
        return new ToggleButton<>(
                position,
                PRIORITY_TOGGLE,
                button -> {
                    ItemStack stack = container.getUpgradeStack();
                    boolean newMode = !IPriorityRoutingUpgrade.isNetworkFirst(stack, defaultNetworkFirst);
                    IPriorityRoutingUpgrade.setNetworkFirst(stack, newMode);
                    container.sendBooleanToServer("mobackup:priority", newMode);
                },
                () -> IPriorityRoutingUpgrade.isNetworkFirst(container.getUpgradeStack(), defaultNetworkFirst)
        );
    }

    public static final ButtonDefinition.Toggle<Integer> AMMO_PRIORITY_TOGGLE = ButtonDefinitions.createToggleButtonDefinition(
            Map.of(
                    IAmmoSupplyUpgrade.PRIORITY_BACKPACK,
                    GuiHelper.getButtonStateData(new UV(16 * 4, 16 * 3), Dimension.SQUARE_16, new Position(1, 1),
                            Component.translatable("gui.mobackup.button.priority_toggle_backpack_1").withStyle(ChatFormatting.GOLD),
                            Component.translatable("gui.mobackup.button.priority_toggle_backpack_2").withStyle(ChatFormatting.GRAY),
                            Component.translatable("gui.mobackup.button.priority_toggle_backpack_3").withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.ITALIC)),

                    IAmmoSupplyUpgrade.PRIORITY_INVENTORY,
                    GuiHelper.getButtonStateData(new UV(16 * 10, 16 * 6), Dimension.SQUARE_16, new Position(1, 1),
                            Component.translatable("gui.mobackup.button.priority_toggle_inventory_1").withStyle(ChatFormatting.GREEN),
                            Component.translatable("gui.mobackup.button.priority_toggle_inventory_2").withStyle(ChatFormatting.GRAY),
                            Component.translatable("gui.mobackup.button.priority_toggle_inventory_3").withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.ITALIC)),

                    IAmmoSupplyUpgrade.PRIORITY_NETWORK,
                    new ToggleButton.StateData(
                            customIcon(new UV(16 * 2, 0)),
                            Component.translatable("gui.mobackup.button.priority_toggle_rs_1").withStyle(ChatFormatting.AQUA),
                            Component.translatable("gui.mobackup.button.priority_toggle_rs_2").withStyle(ChatFormatting.GRAY),
                            Component.translatable("gui.mobackup.button.priority_toggle_rs_3").withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.ITALIC)
                    )
            )
    );

    public static ToggleButton<Integer> createAmmoPriorityButton(Position position, UpgradeContainerBase<?, ?> container) {
        return new ToggleButton<>(
                position,
                AMMO_PRIORITY_TOGGLE,
                button -> {
                    ItemStack stack = container.getUpgradeStack();
                    int nextMode = IAmmoSupplyUpgrade.nextPriorityMode(stack);
                    IAmmoSupplyUpgrade.setPriorityMode(stack, nextMode);
                    container.sendDataToServer(() -> {
                        CompoundTag tag = new CompoundTag();
                        tag.putInt(AmmoUpgradeContainer.DATA_AMMO_PRIORITY, nextMode);
                        return tag;
                    });
                },
                () -> IAmmoSupplyUpgrade.getPriorityMode(container.getUpgradeStack())
        );
    }

    public static final ButtonDefinition.Toggle<Boolean> QUICK_DEPOSIT_TOGGLE =
            createActionToggle(new UV(0, 0), "gui.mobackup.button.quick_deposit_1", ChatFormatting.GREEN, "gui.mobackup.button.quick_deposit_2");

    public static final ButtonDefinition.Toggle<Boolean> QUICK_RESTOCK_TOGGLE =
            createActionToggle(new UV(16, 0), "gui.mobackup.button.quick_restock_1", ChatFormatting.AQUA, "gui.mobackup.button.quick_restock_2");

    public static final ButtonDefinition.Toggle<Boolean> QUICK_TANK_DEPOSIT_TOGGLE =
            createActionToggle(new UV(0, 0), "gui.mobackup.button.quick_tank_deposit_1", ChatFormatting.GREEN, "gui.mobackup.button.quick_tank_deposit_2");

    public static final ButtonDefinition.Toggle<Boolean> QUICK_TANK_RESTOCK_TOGGLE =
            createActionToggle(new UV(16, 0), "gui.mobackup.button.quick_tank_restock_1", ChatFormatting.AQUA, "gui.mobackup.button.quick_tank_restock_2");

    public static final ButtonDefinition.Toggle<Boolean> QUICK_XP_DEPOSIT_TOGGLE =
            createActionToggle(new UV(0, 0), "gui.mobackup.button.quick_xp_deposit_1", ChatFormatting.GREEN, "gui.mobackup.button.quick_xp_deposit_2");

    public static final ButtonDefinition.Toggle<Boolean> QUICK_XP_RESTOCK_TOGGLE =
            createActionToggle(new UV(16, 0), "gui.mobackup.button.quick_xp_restock_1", ChatFormatting.AQUA, "gui.mobackup.button.quick_xp_restock_2");

    public static ToggleButton<Boolean> createQuickDepositButton(Position position, UpgradeContainerBase<?, ?> container) {
        return createActionButton(position, container, QUICK_DEPOSIT_TOGGLE, "quick_deposit");
    }

    public static ToggleButton<Boolean> createQuickRestockButton(Position position, UpgradeContainerBase<?, ?> container) {
        return createActionButton(position, container, QUICK_RESTOCK_TOGGLE, "quick_restock");
    }

    public static ToggleButton<Boolean> createQuickTankDepositButton(Position position, UpgradeContainerBase<?, ?> container) {
        return createActionButton(position, container, QUICK_TANK_DEPOSIT_TOGGLE, "quick_tank_deposit");
    }

    public static ToggleButton<Boolean> createQuickTankRestockButton(Position position, UpgradeContainerBase<?, ?> container) {
        return createActionButton(position, container, QUICK_TANK_RESTOCK_TOGGLE, "quick_tank_restock");
    }

    public static ToggleButton<Boolean> createQuickXpDepositButton(Position position, UpgradeContainerBase<?, ?> container) {
        return createActionButton(position, container, QUICK_XP_DEPOSIT_TOGGLE, "quick_xp_deposit");
    }

    public static ToggleButton<Boolean> createQuickXpRestockButton(Position position, UpgradeContainerBase<?, ?> container) {
        return createActionButton(position, container, QUICK_XP_RESTOCK_TOGGLE, "quick_xp_restock");
    }

    public static final ButtonDefinition.Toggle<Boolean> AUTO_CHARGE_TOGGLE = ButtonDefinitions.createToggleButtonDefinition(
            ButtonDefinitions.getBooleanStateData(
                    new ToggleButton.StateData(
                            customIcon(new UV(16 * 2, 0)),
                            Component.translatable("gui.mobackup.button.auto_charge_on_1").withStyle(ChatFormatting.GREEN),
                            Component.translatable("gui.mobackup.button.auto_charge_on_2").withStyle(ChatFormatting.GRAY)
                    ),
                    GuiHelper.getButtonStateData(new UV(240, 0), Dimension.SQUARE_16, new Position(1, 1),
                            Component.translatable("gui.mobackup.button.auto_charge_off_1").withStyle(ChatFormatting.RED))
            )
    );

    public static ToggleButton<Boolean> createAutoChargeButton(Position position, UpgradeContainerBase<?, ?> container) {
        return new ToggleButton<>(
                position,
                AUTO_CHARGE_TOGGLE,
                button -> {
                    ItemStack stack = container.getUpgradeStack();
                    boolean next = !DimensionalBatteryUpgradeWrapper.isAutoChargeEnabled(stack);
                    DimensionalBatteryUpgradeWrapper.setAutoChargeEnabled(stack, next);
                    container.sendBooleanToServer("mobackup:auto_charge", next);
                },
                () -> DimensionalBatteryUpgradeWrapper.isAutoChargeEnabled(container.getUpgradeStack())
        );
    }
}
