package com.kzjy.mobackup.mixin.compat.tacz;

import com.kzjy.mobackup.compat.tacz.TaczAmmoAdapter;
import com.kzjy.mobackup.network.ClientTaczAmmoCache;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.util.AttachmentDataUtils;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractGunItem.class, remap = false)
public abstract class AbstractGunItemMixin {

    @Inject(method = "canReload", at = @At("RETURN"), cancellable = true)
    private void mobackup$onCanReload(LivingEntity shooter, ItemStack gunItem, CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) return;
        if (!(shooter instanceof Player player)) return;

        AbstractGunItem self = (AbstractGunItem) (Object) this;
        if (self.useInventoryAmmo(gunItem) || self.useDummyAmmo(gunItem)) return;

        CommonGunIndex gunIndex = TimelessAPI.getCommonGunIndex(self.getGunId(gunItem)).orElse(null);
        if (gunIndex == null) return;

        int maxAmmo = AttachmentDataUtils.getAmmoCountWithAttachment(gunItem, gunIndex.getGunData());
        if (self.getCurrentAmmoCount(gunItem) >= maxAmmo) return;

        if (mobackup$hasBackupAmmo(player, gunItem, gunIndex.getGunData().getAmmoId())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hasInventoryAmmo", at = @At("RETURN"), cancellable = true)
    private void mobackup$onHasInventoryAmmo(LivingEntity shooter, ItemStack gun, boolean needCheckAmmo, CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) return;
        if (!needCheckAmmo || !(shooter instanceof Player player)) return;

        AbstractGunItem self = (AbstractGunItem) (Object) this;
        if (!self.useInventoryAmmo(gun) || self.useDummyAmmo(gun)) return;

        CommonGunIndex gunIndex = TimelessAPI.getCommonGunIndex(self.getGunId(gun)).orElse(null);
        if (gunIndex == null) return;

        if (mobackup$hasBackupAmmo(player, gun, gunIndex.getGunData().getAmmoId())) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private static boolean mobackup$hasBackupAmmo(Player player, ItemStack gunItem, ResourceLocation ammoId) {
        if (player.level().isClientSide()) {
            return ClientTaczAmmoCache.isCreative(ammoId) || ClientTaczAmmoCache.getCount(ammoId) > 0;
        }
        return TaczAmmoAdapter.hasAmmoInBackpacksOrRs(player, gunItem);
    }
}