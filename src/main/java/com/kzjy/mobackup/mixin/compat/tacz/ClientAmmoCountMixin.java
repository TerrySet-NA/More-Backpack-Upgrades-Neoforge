package com.kzjy.mobackup.mixin.compat.tacz;

import com.kzjy.mobackup.network.ClientTaczAmmoCache;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.gameplay.ClientAmmoCount;
import com.tacz.guns.client.resource.index.ClientGunIndex;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ClientAmmoCount.class, remap = false)
public abstract class ClientAmmoCountMixin {

    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private static void mobackup$onGet(LocalPlayer player, ItemStack gun, IGun iGun, CallbackInfoReturnable<Integer> cir) {
        int current = cir.getReturnValue();
        if (current >= ClientAmmoCount.MAX_DISPLAY_COUNT) {
            return;
        }
        if (iGun.useDummyAmmo(gun)) {
            return;
        }

        ResourceLocation ammoId = TimelessAPI.getClientGunIndex(iGun.getGunId(gun))
                .map(ClientGunIndex::getGunData)
                .map(data -> data.getAmmoId())
                .orElse(null);
        if (ammoId == null) {
            return;
        }

        if (ClientTaczAmmoCache.isCreative(ammoId)) {
            cir.setReturnValue(ClientAmmoCount.MAX_DISPLAY_COUNT);
            return;
        }

        int extra = ClientTaczAmmoCache.getCount(ammoId);
        if (extra > 0) {
            long total = (long) current + (long) extra;
            cir.setReturnValue((int) Math.min(total, ClientAmmoCount.MAX_DISPLAY_COUNT));
        }
    }
}