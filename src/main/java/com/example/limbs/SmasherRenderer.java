package com.example.limbs;

import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;

// Рисует Смэшера моделью игрока со своим скином: textures/entity/smasher.png
public class SmasherRenderer extends BipedEntityRenderer<SmasherEntity, PlayerEntityModel<SmasherEntity>> {
    // true, если скин в формате Alex (тонкие руки по 3 пикселя), false: Steve (руки по 4)
    static final boolean SLIM = false;

    private static final Identifier TEXTURE = Identifier.of("limbs", "textures/entity/smasher.png");

    public SmasherRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new PlayerEntityModel<>(ctx.getPart(SLIM ? EntityModelLayers.PLAYER_SLIM : EntityModelLayers.PLAYER), SLIM), 0.7f);
    }

    @Override
    public Identifier getTexture(SmasherEntity entity) {
        return TEXTURE;
    }
}
