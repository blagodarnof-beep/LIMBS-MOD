package com.example.limbs.mixin;

import com.example.limbs.LimbsMod;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public class CrawlMixin {
    // без обеих ног только ползком
    @Inject(method = "updatePose", at = @At("HEAD"), cancellable = true)
    private void limbs$crawl(CallbackInfo ci) {
        PlayerEntity p = (PlayerEntity) (Object) this;
        if (LimbsMod.noLegs(LimbsMod.mask(p)) && !p.isSleeping() && !p.hasVehicle() && !p.isSpectator()) {
            p.setPose(EntityPose.SWIMMING);
            ci.cancel();
        }
    }
}
