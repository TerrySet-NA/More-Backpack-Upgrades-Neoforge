package com.kzjy.mobackup.mixin.compat.tacz;

import com.kzjy.mobackup.compat.tacz.TaczAmmoAdapter;
import com.kzjy.mobackup.compat.tacz.TaczServerEvents;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.item.ModernKineticGunScriptAPI;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
public abstract class ModernKineticGunScriptAPIMixin {

    @Shadow
    private LivingEntity shooter;

    @Shadow
    private ItemStack itemStack;

    @Shadow
    private AbstractGunItem abstractGunItem;

    @Shadow
    public abstract boolean useInventoryAmmo();

    @Shadow
    public abstract boolean isReloadingNeedConsumeAmmo();

    @Inject(method = "consumeAmmoFromPlayer", at = @At("HEAD"), cancellable = true)
    private void mobackup$onConsumeAmmoFromPlayer(int neededAmount, CallbackInfoReturnable<Integer> cir) {
        if (neededAmount <= 0) return;
        if (this.abstractGunItem == null || this.itemStack == null) return;
        if (this.useInventoryAmmo() && !this.isReloadingNeedConsumeAmmo()) return;
        if (this.abstractGunItem.useDummyAmmo(this.itemStack)) return;
        if (!(this.shooter instanceof Player player) || player.level().isClientSide()) return;
        if (!TaczAmmoAdapter.hasAnyActiveAmmoUpgrade(player)) return;

        int consumed = TaczAmmoAdapter.consumeAmmoWithPriority(player, this.abstractGunItem, this.itemStack, neededAmount);
        if (player instanceof ServerPlayer serverPlayer) {
            TaczServerEvents.forceSync(serverPlayer);
        }
        cir.setReturnValue(consumed);
    }

    @Inject(method = "hasAmmoToConsume", at = @At("RETURN"), cancellable = true)
    private void mobackup$onHasAmmoToConsume(CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) return;
        if (!(this.shooter instanceof Player player) || player.level().isClientSide()) return;
        if (this.abstractGunItem == null || this.itemStack == null || this.abstractGunItem.useDummyAmmo(this.itemStack)) return;

        if (TaczAmmoAdapter.hasAmmoInBackpacksOrRs(player, this.itemStack)) {
            cir.setReturnValue(true);
        }
    }
}