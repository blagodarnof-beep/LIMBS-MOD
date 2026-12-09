package com.example.limbs;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Map;

// Оружие из Cyberpunk 2077, нейроблокатор и куртка Дэвида Мартинеса.
// Названия: lang/*.json. Рецепты: data/limbs/recipe/*.json.
public final class ModItems {
    public static Item KATANA, PISTOL, REVOLVER, SHOTGUN, SNIPER, PILL, JACKET;
    public static RegistryEntry<ArmorMaterial> JACKET_MATERIAL;

    private ModItems() {}

    private static Item reg(String id, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of("limbs", id), item);
    }

    public static void register() {
        // куртка: текстура textures/models/armor/david_jacket_layer_1.png
        JACKET_MATERIAL = Registry.registerReference(Registries.ARMOR_MATERIAL, Identifier.of("limbs", "david_jacket"),
                new ArmorMaterial(Map.of(ArmorItem.Type.CHESTPLATE, 7), 15, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER,
                        () -> Ingredient.ofItems(Items.LEATHER),
                        List.of(new ArmorMaterial.Layer(Identifier.of("limbs", "david_jacket"))), 2.0f, 0.1f));
        JACKET = reg("david_jacket", new ArmorItem(JACKET_MATERIAL, ArmorItem.Type.CHESTPLATE,
                new Item.Settings().maxDamage(ArmorItem.Type.CHESTPLATE.getMaxDamage(33))));

        KATANA = reg("katana", new SwordItem(ToolMaterials.NETHERITE, new Item.Settings()
                .attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.NETHERITE, 4, -1.8f))));

        //                                          урон  пауза пули разброс дальн. тон
        PISTOL = reg("pistol", new GunItem(new Item.Settings().maxDamage(400),
                6f, 6, 1, 0.01, 48, 1.7f, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST));
        REVOLVER = reg("revolver", new GunItem(new Item.Settings().maxDamage(200),
                16f, 22, 1, 0.0, 64, 1.2f, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST));
        SHOTGUN = reg("shotgun", new GunItem(new Item.Settings().maxDamage(250),
                3f, 28, 8, 0.08, 20, 1.0f, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST));
        SNIPER = reg("sniper", new GunItem(new Item.Settings().maxDamage(150),
                24f, 50, 1, 0.0, 128, 0.8f, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST));

        PILL = reg("pill", new PillItem(new Item.Settings().maxCount(16)));

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(KATANA);
            entries.add(PISTOL);
            entries.add(REVOLVER);
            entries.add(SHOTGUN);
            entries.add(SNIPER);
            entries.add(JACKET);
            entries.add(PILL);
        });
    }
}
