package com.kzjy.mobackup.item;

import java.util.List;

import com.kzjy.mobackup.wrapper.AdvancedAmmoUpgradeWrapper;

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
public class AdvancedAmmoUpgradeItem extends UpgradeItemBase<AdvancedAmmoUpgradeWrapper> implements IMoBackupUpgrade {

    public static final UpgradeType<AdvancedAmmoUpgradeWrapper> TYPE =
            new UpgradeType<>(AdvancedAmmoUpgradeWrapper::new);

    public AdvancedAmmoUpgradeItem() {
        super(Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<AdvancedAmmoUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of(new UpgradeConflictDefinition(
                item -> item instanceof AdvancedAmmoUpgradeItem,
                0,
                Component.translatable("gui.mobackup.status.ammo_only_one_allowed")
        ));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, context, tooltip, flagIn);
        if (!ModList.get().isLoaded("tacz")) {
            tooltip.add(Component.translatable("misc.mobackup.tacz_required").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public int getUpgradesPerStorage(String storageType) {
        return Integer.MAX_VALUE;
    }

    @Override
    public int getUpgradesInGroupPerStorage(String storageType) {
        return Integer.MAX_VALUE;
    }
}