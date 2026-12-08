package com.example.limbs;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.*;
import net.minecraft.registry.entry.RegistryEntry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import java.util.*;

public class Cyber {
    static final int LIMIT = 5; // с этого числа имплантов начинается киберпсихоз

    public static final AttachmentType<List<String>> IMPLANTS = AttachmentRegistry.<List<String>>builder()
            .persistent(Codec.STRING.listOf()).copyOnDeath().buildAndRegister(Identifier.of("limbs", "implants"));

    record Bonus(RegistryEntry<EntityAttribute> attr, double value) {}
    // type: arm, leg, body
    record Implant(String type, String name, List<Bonus> bonuses) {}
    static final Map<String, Implant> ALL = new LinkedHashMap<>();

    static void add(String id, String type, String name, Bonus... b) { ALL.put(id, new Implant(type, name, List.of(b))); }
    static Bonus b(RegistryEntry<EntityAttribute> a, double v) { return new Bonus(a, v); }

    static {
        add("mantis", "arm", "Клинки богомола", b(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5));
        add("gorilla", "arm", "Руки гориллы", b(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3), b(EntityAttributes.GENERIC_ATTACK_KNOCKBACK, 2));
        add("drill", "arm", "Рука-бур", b(EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 1));
        add("long", "arm", "Длинная рука", b(EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE, 3), b(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE, 2));
        add("sprint", "leg", "Ноги спринтера", b(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.04));
        add("jumper", "leg", "Прыжковые поршни", b(EntityAttributes.GENERIC_JUMP_STRENGTH, 0.25), b(EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, 8));
        add("tank", "leg", "Танковая нога", b(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.5), b(EntityAttributes.GENERIC_ARMOR, 3));
        add("sandy", "body", "Сандевистан", b(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.05));
        add("skin", "body", "Подкожная броня", b(EntityAttributes.GENERIC_ARMOR, 6));
        add("heart", "body", "Второе сердце", b(EntityAttributes.GENERIC_MAX_HEALTH, 10));
        add("eyes", "body", "Киберглаза");
    }

    private static final Map<UUID, Integer> timer = new HashMap<>();
    private static final Map<UUID, List<MobEntity>> hunters = new HashMap<>();
    private static final Map<UUID, Boolean> smasherFight = new HashMap<>();
    private static final Map<UUID, Ghost> ghosts = new HashMap<>();
    private static final Map<UUID, Integer> farewell = new HashMap<>();

    // призрак-галлюцинация (виден только самому игроку)
    private static class Ghost { double x, y, z; float yaw; int wave; }

    private static final String[] GHOST_EARLY = {
            "Слышишь? Это не ветер. Это чип у тебя в голове.",
            "Ты уже не помнишь, где ты, а где железо.",
            "Посмотри на свои руки. Они ещё твои?",
            "Давай, поставь ещё один. Тебе ведь всегда мало.",
            "Холод в позвоночнике. Это они. Они уже идут."};
    private static final String[] GHOST_LATE = {
            "Не оглядывайся. Я рядом. Я всегда рядом.",
            "Выживает не тот, кто прав. Выживает тот, кто бьёт первым.",
            "Каждый удар отнимает у тебя кусок. А ты думал, это бесплатно?",
            "Быстрее. Ты всегда был быстрее их. Всегда.",
            "Если упадёшь, никто не вспомнит, каким ты был."};

    static List<String> get(ServerPlayerEntity p) { return p.getAttachedOrElse(IMPLANTS, List.of()); }

    // записи вида "0:mantis" (конечность) или "body:sandy"
    static void removeSlot(ServerPlayerEntity p, String slot) {
        p.setAttached(IMPLANTS, get(p).stream().filter(s -> !s.startsWith(slot + ":")).toList());
    }

    static void menu(ServerPlayerEntity p) {
        p.sendMessage(Text.literal("=== РИПЕРДОК: нажми на имплант ===").formatted(Formatting.YELLOW));
        ALL.forEach((id, i) -> {
            if (i.type.equals("body") || freeLimb(p, i.type) >= 0)
                p.sendMessage(Text.literal("[" + i.name + "]").styled(s -> s.withColor(Formatting.AQUA)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/implant " + id))));
        });
    }

    static int freeLimb(ServerPlayerEntity p, String type) {
        int from = type.equals("arm") ? 0 : 2;
        for (int i = from; i < from + 2; i++) if ((LimbsMod.mask(p) & (1 << i)) != 0) return i;
        return -1;
    }

    static void install(ServerPlayerEntity p, String id) {
        Implant imp = ALL.get(id);
        if (imp == null) { menu(p); return; }
        String slot = "body";
        if (!imp.type.equals("body")) {
            int limb = freeLimb(p, imp.type);
            if (limb < 0) { p.sendMessage(Text.literal("Сначала надо что-нибудь потерять.")); return; }
            p.setAttached(LimbsMod.LOST, LimbsMod.mask(p) & ~(1 << limb));
            slot = String.valueOf(limb);
        } else if (get(p).contains("body:" + id)) return;
        List<String> list = new ArrayList<>(get(p));
        list.add(slot + ":" + id);
        p.setAttached(IMPLANTS, List.copyOf(list));
        p.sendMessage(Text.literal("Установлено: " + imp.name + " (" + list.size() + "/" + LIMIT + ")"));
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("implant")
                .executes(c -> { menu(c.getSource().getPlayerOrThrow()); return 1; })
                .then(CommandManager.literal("remove").executes(c -> {
                    ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                    if (timer.containsKey(p.getUuid())) {
                        p.sendMessage(Text.literal("Поздно. Они уже едут."));
                        return 0;
                    }
                    strip(p);
                    return 1;
                }))
                .then(CommandManager.argument("id", StringArgumentType.word()).executes(c -> {
                    install(c.getSource().getPlayerOrThrow(), StringArgumentType.getString(c, "id"));
                    return 1;
                }))));

        // умер во время психоза: импланты изымают
        ServerPlayerEvents.AFTER_RESPAWN.register((old, p, alive) -> {
            if (!alive && timer.containsKey(p.getUuid())) { calm(p.getUuid()); strip(p); }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) tick(p);
            for (UUID id : List.copyOf(hunters.keySet()))
                if (server.getPlayerManager().getPlayer(id) == null) calm(id);
        });
    }

    // снять всё: на месте имплантов рук и ног снова пусто
    static void strip(ServerPlayerEntity p) {
        int m = LimbsMod.mask(p);
        for (String s : get(p)) if (!s.startsWith("body")) m |= 1 << (s.charAt(0) - '0');
        p.setAttached(LimbsMod.LOST, m);
        p.setAttached(IMPLANTS, List.of());
    }

    static void calm(UUID id) {
        timer.remove(id);
        List<MobEntity> list = hunters.remove(id);
        if (list != null) list.forEach(Entity::discard);
    }

    private static void tick(ServerPlayerEntity p) {
        ghostTick(p);
        Map<RegistryEntry<EntityAttribute>, Double> sum = new HashMap<>();
        ALL.values().forEach(i -> i.bonuses.forEach(x -> sum.put(x.attr, 0.0)));
        for (String s : get(p)) {
            Implant i = ALL.get(s.substring(s.indexOf(':') + 1));
            if (i != null) i.bonuses.forEach(x -> sum.merge(x.attr, x.value, Double::sum));
        }
        int n = 0;
        for (var e : sum.entrySet())
            LimbsMod.modify(p, e.getKey(), "implant" + e.getKey().getKey().map(k -> "_" + k.getValue().getPath().replace('.', '_')).orElse("" + n++),
                    e.getValue(), net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADD_VALUE);
        if (get(p).contains("body:eyes"))
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 300, 0, false, false));

        if (!p.isAlive() || p.isCreative() || p.isSpectator() || get(p).size() < LIMIT) return;
        int t = timer.merge(p.getUuid(), 1, Integer::sum);
        if (t == 1) {
            p.server.getPlayerManager().broadcast(Text.literal("КИБЕРПСИХОЗ! " + p.getName().getString()
                    + " поехал кукухой!").formatted(Formatting.RED), false);
        }
        if (t % 60 == 1) {
            String[] voices = {"Они все боты...", "Тостер смотрит на меня.", "Я БОЛЬШЕ НЕ МЯСО!", "Кто трогал мои шестерёнки?"};
            p.sendMessage(Text.literal(voices[p.getRandom().nextInt(voices.length)]).formatted(Formatting.DARK_RED), true);
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 0));
            LimbsMod.sound(p, SoundEvents.ENTITY_GOAT_SCREAMING_AMBIENT);
        }
        if (t == 200) spawnHunters(p);
        if (t > 200 && t % 20 == 0) {
            List<MobEntity> list = hunters.getOrDefault(p.getUuid(), List.of());
            list.forEach(m -> m.setTarget(p));
            // всех победил: передышка 5 минут
            if (list.stream().noneMatch(Entity::isAlive)) {
                hunters.remove(p.getUuid());
                timer.put(p.getUuid(), -6000);
                if (list.stream().anyMatch(m -> m.isDead()))
                    victory(p, smasherFight.getOrDefault(p.getUuid(), false));
            }
        }
    }

    private static void spawnHunters(ServerPlayerEntity p) {
        boolean smasher = p.getRandom().nextBoolean();
        List<MobEntity> list = new ArrayList<>();
        for (int i = 0; i < (smasher ? 1 : 4); i++) {
            MobEntity m = smasher ? EntityType.WITHER_SKELETON.create(p.getServerWorld())
                    : EntityType.VINDICATOR.create(p.getServerWorld());
            if (m == null) continue;
            m.refreshPositionAndAngles(p.getX() + (i < 2 ? 4 : -4), p.getY(), p.getZ() + (i % 2 == 0 ? 4 : -4), 0, 0);
            if (smasher) {
                m.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                m.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                m.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_AXE));
                m.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(150);
                m.getAttributeInstance(EntityAttributes.GENERIC_SCALE).setBaseValue(1.4);
                m.setHealth(150);
            } else {
                m.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                m.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            }
            if (!p.getServerWorld().isSpaceEmpty(m)) m.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), 0, 0);
            m.setCustomName(Text.literal(smasher ? "Адам Смэшер" : "МаксТак"));
            m.setCustomNameVisible(true);
            m.setPersistent();
            m.setTarget(p);
            p.getServerWorld().spawnEntity(m);
            list.add(m);
        }
        hunters.put(p.getUuid(), list);
        smasherFight.put(p.getUuid(), smasher);
        Ghost gh = ghosts.get(p.getUuid());
        if (gh != null) ghostSay(p, gh, smasher ? "Смэшер. Говорят, он тоже был человеком. Как и ты." : "МаксТак. Копы, которых никто не звал. Не смотри им в глаза.");
        p.server.getPlayerManager().broadcast(Text.literal(smasher
                ? "Адам Смэшер: «Ну что, кусок мяса?»" : "МакСтак прибыл. Руки вверх! Ну, те, что остались."), false);
    }

    private static void ghostSay(ServerPlayerEntity p, Ghost g, String line) {
        g.wave = 50;
        p.sendMessage(Text.literal("<Призрак> " + line).formatted(Formatting.DARK_AQUA, Formatting.ITALIC));
        LimbsMod.sound(p, SoundEvents.ENTITY_VEX_AMBIENT);
    }

    private static void placeGhost(ServerPlayerEntity p, Ghost g) {
        double r = Math.toRadians(p.getYaw());
        g.x = p.getX() - Math.sin(r) * 7;
        g.z = p.getZ() + Math.cos(r) * 7;
        g.y = p.getY();
    }

    // призрак появляется через секунду после начала психоза и ходит за игроком
    private static void ghostTick(ServerPlayerEntity p) {
        UUID id = p.getUuid();
        Integer n = timer.get(id);
        Integer bye = farewell.get(id);
        boolean want = p.isAlive() && ((n != null && n >= 20) || bye != null);
        Ghost g = ghosts.get(id);
        if (!want) {
            if (g != null) {
                ghosts.remove(id);
                ServerPlayNetworking.send(p, new GhostPayload(-1, 0, 0, 0, 0));
            }
            return;
        }
        if (bye != null) {
            if (bye <= 1) farewell.remove(id); else farewell.put(id, bye - 1);
        }
        if (g == null) {
            g = new Ghost();
            placeGhost(p, g);
            ghosts.put(id, g);
            ghostSay(p, g, "Эй. Я здесь. Не оборачивайся, просто слушай.");
        }
        double dx = p.getX() - g.x, dz = p.getZ() - g.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > 16) placeGhost(p, g);
        else if (dist > 4.5) { g.x += dx / dist * 0.07; g.z += dz / dist * 0.07; }
        g.y += (p.getY() - g.y) * 0.2;
        g.yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        if (g.wave > 0) g.wave--;

        if (n != null && n > 25 && n % 100 == 60) {
            String[] pool = n < 200 ? GHOST_EARLY : GHOST_LATE;
            ghostSay(p, g, pool[p.getRandom().nextInt(pool.length)]);
        }
        ServerPlayNetworking.send(p, new GhostPayload(g.wave > 0 ? 2 : 1, g.x, g.y, g.z, g.yaw));
    }

    // охотников убили: психоз подавлен
    private static void victory(ServerPlayerEntity p, boolean smasher) {
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 70, 20));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal(smasher
                ? "Смэшер разобран на запчасти" : "МаксТак больше не выходит на связь").formatted(Formatting.GRAY)));
        p.networkHandler.sendPacket(new TitleS2CPacket(
                Text.literal("ПСИХОЗ ПОДАВЛЕН").formatted(Formatting.AQUA, Formatting.BOLD)));

        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(p.getServerWorld());
        if (bolt != null) {
            bolt.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), 0, 0);
            bolt.setCosmetic(true);
            p.getServerWorld().spawnEntity(bolt);
        }
        LimbsMod.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);

        p.removeStatusEffect(StatusEffects.NAUSEA);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 400, 0));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 1200, 0));
        if (smasher) {
            p.giveItemStack(new ItemStack(Items.NETHERITE_INGOT, 2));
            p.giveItemStack(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
            p.addExperience(600);
        } else {
            p.giveItemStack(new ItemStack(Items.DIAMOND, 5));
            p.giveItemStack(new ItemStack(Items.GOLDEN_APPLE, 2));
            p.addExperience(300);
        }

        p.server.getPlayerManager().broadcast(Text.literal(p.getName().getString()
                + (smasher ? " выжил в киберпсихозе и разобрал Адама Смэшера. Легенда Найт-Сити!"
                : " выжил в киберпсихозе и уложил МаксТак. Легенда Найт-Сити!")).formatted(Formatting.GOLD), false);
        p.sendMessage(Text.literal("Награда получена. Передышка 5 минут: потом психоз вернётся. "
                + "Хочешь покоя: /implant remove.").formatted(Formatting.GRAY));

        Ghost g = ghosts.get(p.getUuid());
        if (g != null) {
            ghostSay(p, g, "...Ты справился. Но я никуда не ухожу. Увидимся, когда поставишь следующий.");
            farewell.put(p.getUuid(), 100);
        }
    }
}
