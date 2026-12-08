package com.example.limbs;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class LimbsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(LimbsPayload.ID,
                (p, ctx) -> LimbsMod.CLIENT.put(p.entityId(), p.mask()));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> LimbsMod.CLIENT.clear());
    }
}
