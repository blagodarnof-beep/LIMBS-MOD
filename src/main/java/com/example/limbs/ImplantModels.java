package com.example.limbs;

import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Модели имплантов. Координаты для ПРАВОЙ руки/ноги (в пикселях, от точки вращения),
// для левой зеркалятся автоматически.
// Рука: x от -3 до 1, y от -2 (плечо) до 10 (кисть), z от -2 до 2.
// Нога: x от -2 до 2, y от 0 до 12, z от -2 до 2.
// Торс: x от -4 до 4, y от 0 до 12, z от -2 до 2. Голова: x от -4 до 4, y от -8 до 0, z от -4 до 4.
public final class ImplantModels {
    public static final Identifier TEXTURE = Identifier.of("limbs", "textures/entity/implants.png");

    // номера цветов в implants.png (блоки 40x24 пикселя)
    static final int STEEL = 0, GUN = 1, BLACK = 2, CYAN = 3, GOLD = 4, RED = 5, ORANGE = 6, WHITE = 7, BLUE = 8;

    record Cube(int color, float x, float y, float z, float w, float h, float d) {
        boolean glow() { return color == CYAN || color == RED || color == BLUE; }
    }
    record Def(String part, List<Cube> cubes) {}
    public record Built(ModelPart base, ModelPart glow, String part) {}

    private static final Map<String, Def> DEFS = new HashMap<>();
    private static final Map<String, Built> CACHE = new HashMap<>();

    private static Cube c(int col, double x, double y, double z, double w, double h, double d) {
        return new Cube(col, (float) x, (float) y, (float) z, (float) w, (float) h, (float) d);
    }
    private static void def(String id, String part, Cube... cubes) { DEFS.put(id, new Def(part, List.of(cubes))); }

    static {
        // Клинки богомола
        def("mantis", "arm",
                c(STEEL, -3.4, 3.5, -2.4, 4.8, 6.6, 4.8),
                c(GUN, -3.5, 2.8, -2.5, 5, 0.7, 5),
                c(CYAN, -2, 5, -2.5, 2, 3, 0.2),
                c(WHITE, -2.5, 10, -1.5, 0.6, 18, 3),
                c(WHITE, -0.1, 10, -1.5, 0.6, 18, 3),
                c(WHITE, -2.3, 28, -0.8, 0.2, 2, 1.6),
                c(WHITE, 0.1, 28, -0.8, 0.2, 2, 1.6));
        // Руки гориллы
        def("gorilla", "arm",
                c(GUN, -3.6, -2.6, -2.6, 5.2, 7, 5.2),
                c(STEEL, -4, 4.4, -3, 6, 5.6, 6),
                c(ORANGE, -4.1, 5, -3.1, 6.2, 1, 6.2),
                c(BLACK, -4, 10, -3.2, 6, 4, 6.4),
                c(ORANGE, -4.1, 11.5, -3.3, 6.2, 0.8, 6.6));
        // Рука-бур
        def("drill", "arm",
                c(STEEL, -3.4, 3.5, -2.4, 4.8, 6.6, 4.8),
                c(ORANGE, -3.5, 2.8, -2.5, 5, 0.7, 5),
                c(GUN, -2.5, 10, -1.5, 3, 3, 3),
                c(ORANGE, -2.6, 11, -1.6, 3.2, 0.7, 3.2),
                c(STEEL, -2, 13, -1, 2, 3, 2),
                c(STEEL, -1.5, 16, -0.5, 1, 3, 1),
                c(WHITE, -1.25, 19, -0.25, 0.5, 2, 0.5));
        // Длинная рука
        def("long", "arm",
                c(STEEL, -3.4, 3.5, -2.4, 4.8, 6.6, 4.8),
                c(CYAN, -2, 5, -2.5, 2, 3, 0.2),
                c(GUN, -2, 10, -1, 2, 10, 2),
                c(CYAN, -2.1, 14, -1.1, 2.2, 0.8, 2.2),
                c(STEEL, -1.5, 20, -0.5, 1, 10, 1),
                c(BLACK, -2.5, 30, -1.5, 3, 3, 3));
        // Ноги спринтера
        def("sprint", "leg",
                c(STEEL, -2.4, 4, -2.4, 4.8, 8.1, 4.8),
                c(GUN, -2.2, 3, -2.2, 4.4, 1, 4.4),
                c(STEEL, -0.8, 5, 2.4, 1.6, 8, 0.8),
                c(CYAN, -0.5, 5, -2.5, 1, 6, 0.2));
        // Прыжковые поршни
        def("jumper", "leg",
                c(GUN, -2.4, 4, -2.4, 4.8, 8.1, 4.8),
                c(STEEL, -3.4, 3, -1, 1, 7, 2),
                c(STEEL, 2.4, 3, -1, 1, 7, 2),
                c(GOLD, -3.5, 2.5, -1.1, 1.2, 0.8, 2.2),
                c(GOLD, 2.3, 2.5, -1.1, 1.2, 0.8, 2.2),
                c(WHITE, -3.2, 10, -0.5, 0.6, 2, 1),
                c(WHITE, 2.6, 10, -0.5, 0.6, 2, 1),
                c(CYAN, -0.5, 5, -2.5, 1, 4, 0.2));
        // Танковая нога
        def("tank", "leg",
                c(GUN, -3.5, 3, -3.5, 7, 9.2, 7),
                c(GOLD, -3.7, 2.5, -3.7, 7.4, 1.2, 7.4),
                c(BLACK, -4, 9.8, -4.5, 8, 2.2, 9),
                c(RED, -1, 5, -3.7, 2, 0.8, 0.3));
        // Сандевистан
        def("sandy", "body",
                c(GUN, -1.5, 0.5, 2, 3, 10, 1.4),
                c(STEEL, -2.5, 0, 2, 5, 1.5, 1.8),
                c(BLUE, -0.9, 2, 3.3, 0.5, 7, 0.2),
                c(BLUE, 0.4, 2, 3.3, 0.5, 7, 0.2),
                c(CYAN, -0.4, 0.8, 3.3, 0.8, 0.8, 0.3));
        // Подкожная броня
        def("skin", "body",
                c(GUN, -3.5, 0.3, -2.15, 7, 0.8, 0.3),
                c(GUN, -3.5, 3, -2.15, 7, 0.8, 0.3),
                c(GUN, -3.5, 5.7, -2.15, 7, 0.8, 0.3),
                c(GUN, -0.4, 0.3, -2.15, 0.8, 6.2, 0.3),
                c(CYAN, -0.4, 3, -2.2, 0.8, 0.8, 0.35));
        // Второе сердце
        def("heart", "body",
                c(STEEL, 0.6, 1.8, -2.2, 2.8, 2.8, 0.25),
                c(RED, 1, 2.2, -2.35, 2, 2, 0.45));
        // Киберглаза
        def("eyes", "head",
                c(BLACK, -3.4, -4.9, -4.2, 6.8, 2, 0.2),
                c(RED, 1, -4.6, -4.3, 2, 1.4, 0.3),
                c(RED, -3, -4.6, -4.3, 2, 1.4, 0.3));
    }

    public static Built get(String id, boolean mirror) {
        String key = id + (mirror ? "L" : "R");
        Built cached = CACHE.get(key);
        if (cached != null) return cached;
        Def def = DEFS.get(id);
        if (def == null) return null;

        ModelData md = new ModelData();
        ModelPartData root = md.getRoot();
        ModelPartBuilder base = ModelPartBuilder.create();
        ModelPartBuilder glow = ModelPartBuilder.create();
        for (Cube c : def.cubes()) {
            float x = mirror ? -(c.x() + c.w()) : c.x();
            ModelPartBuilder target = c.glow() ? glow : base;
            target.uv((c.color() % 3) * 40, (c.color() / 3) * 24)
                    .cuboid(x, c.y(), c.z(), c.w(), c.h(), c.d());
        }
        root.addChild("base", base, ModelTransform.NONE);
        root.addChild("glow", glow, ModelTransform.NONE);
        ModelPart part = TexturedModelData.of(md, 128, 128).createModel();
        Built built = new Built(part.getChild("base"), part.getChild("glow"), def.part());
        CACHE.put(key, built);
        return built;
    }
}
