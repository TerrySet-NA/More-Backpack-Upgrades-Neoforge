/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.item;

import java.util.List;

import com.kzjy.mobackup.wrapper.AmmoUpgradeWrapper;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.ModList;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

@SuppressWarnings("null")
public class AmmoUpgradeItem extends UpgradeItemBase<AmmoUpgradeWrapper> implements IMoBackupUpgrade {

    public static final UpgradeType<AmmoUpgradeWrapper> TYPE =
            new UpgradeType<>(AmmoUpgradeWrapper::new);

    public AmmoUpgradeItem() {
        super(Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<AmmoUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return IMoBackupUpgrade.singleConflict(AmmoUpgradeItem.class, "ammo_only_one_allowed");
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, context, tooltip, flagIn);
        if (!ModList.get().isLoaded("tacz")) {
            tooltip.add(Component.translatable("misc.mobackup.tacz_required").withStyle(ChatFormatting.RED));
        }
    }
}