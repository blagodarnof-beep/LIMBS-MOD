package com.example.limbs;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;

// рисует импланты поверх модели игрока
public class ImplantFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    public ImplantFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> ctx) {
        super(ctx);
    }

    @Override
    public void render(MatrixStack m, VertexConsumerProvider vcp, int light, AbstractClientPlayerEntity p,
                       float limbAngle, float limbDistance, float tickDelta, float anim,
                       float headYaw, float headPitch) {
        if (p.isInvisible()) return;
        String data = LimbsMod.CLIENT_IMPLANTS.get(p.getId());
        if (data == null || data.isEmpty()) return;

        PlayerEntityModel<AbstractClientPlayerEntity> model = getContextModel();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(ImplantModels.TEXTURE));
        int overlay = LivingEntityRenderer.getOverlay(p, 0.0f);

        for (String entry : data.split(",")) {
            int i = entry.indexOf(':');
            if (i <= 0) continue;
            String slot = entry.substring(0, i);
            String id = entry.substring(i + 1);

            ModelPart anchor;
            boolean left = false;
            switch (slot) {
                case "0" -> { anchor = model.leftArm; left = true; }
                case "1" -> anchor = model.rightArm;
                case "2" -> { anchor = model.leftLeg; left = true; }
                case "3" -> anchor = model.rightLeg;
                case "body" -> anchor = null; // выберем по модели ниже
                default -> { continue; }
            }
            ImplantModels.Built b = ImplantModels.get(id, left);
            if (b == null) continue;
            if (anchor == null) anchor = b.part().equals("head") ? model.head : model.body;

            m.push();
            anchor.rotate(m);
            b.base().render(m, vc, light, overlay);
            b.glow().render(m, vc, LightmapTextureManager.MAX_LIGHT_COORDINATE, overlay);
            m.pop();
        }
    }
}
