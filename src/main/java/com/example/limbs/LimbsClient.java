package com.example.limbs;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.entity.PlayerEntityRenderer;

public class LimbsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(LimbsPayload.ID, (p, ctx) -> {
            LimbsMod.CLIENT.put(p.entityId(), p.mask());
            LimbsMod.CLIENT_IMPLANTS.put(p.entityId(), p.implants());
        });
        ClientPlayNetworking.registerGlobalReceiver(GhostPayload.ID, (p, ctx) -> GhostClient.receive(p));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> {
            LimbsMod.CLIENT.clear();
            LimbsMod.CLIENT_IMPLANTS.clear();
            GhostClient.reset();
        });
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer pr) helper.register(new ImplantFeature(pr));
        });
        EntityRendererRegistry.register(ModEntities.SMASHER, SmasherRenderer::new);
        ClientTickEvents.END_CLIENT_TICK.register(GhostClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(GhostClient::render);
    }
}
