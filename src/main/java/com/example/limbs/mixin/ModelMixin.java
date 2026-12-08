package com.example.limbs.mixin;

import com.example.limbs.LimbsMod;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public class ModelMixin {
    @Inject(method = "setModelPose", at = @At("TAIL"))
    private void limbs$hide(AbstractClientPlayerEntity p, CallbackInfo ci) {
        PlayerEntityModel<AbstractClientPlayerEntity> m = ((PlayerEntityRenderer) (Object) this).getModel();
        int mask = LimbsMod.mask(p);
        if ((mask & 1) != 0) { m.leftArm.visible = false; m.leftSleeve.visible = false; }
        if ((mask & 2) != 0) { m.rightArm.visible = false; m.rightSleeve.visible = false; }
        if ((mask & 4) != 0) { m.leftLeg.visible = false; m.leftPants.visible = false; }
        if ((mask & 8) != 0) { m.rightLeg.visible = false; m.rightPants.visible = false; }
    }
}
