package com.example.limbs;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModEntities {
    public static EntityType<SmasherEntity> SMASHER;

    private ModEntities() {}

    public static void register() {
        SMASHER = Registry.register(Registries.ENTITY_TYPE, Identifier.of("limbs", "smasher"),
                EntityType.Builder.create(SmasherEntity::new, SpawnGroup.MONSTER)
                        .dimensions(0.6f, 1.95f)
                        .maxTrackingRange(10)
                        .makeFireImmune()
                        .build("smasher"));
        FabricDefaultAttributeRegistry.register(SMASHER, SmasherEntity.createAttributes());
    }
}
