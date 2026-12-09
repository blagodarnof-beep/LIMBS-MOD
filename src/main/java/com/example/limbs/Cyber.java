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
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.*;
import net.minecraft.item.*;
import net.minecraft.registry.entry.RegistryEntry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import java.util.*;

public class Cyber {
    static final int LIMIT = 5;                       // с этого числа имплантов начинается киберпсихоз
    static final int PSYCHOSIS_TICKS = 20 * 60;       // киберпсихоз длится минуту
    static final int SMASHER_SPAWN_AT = 20 * 5;       // Смэшер появляется через 5 секунд после начала
    static final int PILL_TICKS = 20 * 60;            // одна таблетка отодвигает смерть на минуту
    static final int REST_TICKS = 20 * 60 * 5;        // передышка после победы

    public static final AttachmentType<List<String>> IMPLANTS = AttachmentRegistry.<List<String>>builder()
            .persistent(Codec.STRING.listOf()).copyOnDeath().buildAndRegister(Identifier.of("limbs", "implants"));

    record Bonus(RegistryEntry<EntityAttribute> attr, double value) {}
    // type: arm, leg, body
    record Implant(String type, String name, String desc, List<Bonus> bonuses) {}
    static final Map<String, Implant> ALL = new LinkedHashMap<>();

    static void add(String id, String type, String name, String desc, Bonus... b) {
        ALL.put(id, new Implant(type, name, desc, List.of(b)));
    }
    static Bonus b(RegistryEntry<EntityAttribute> a, double v) { return new Bonus(a, v); }

    static {
        // ---- руки ----
        add("mantis", "arm", "Клинки богомола", "+5 к урону", b(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5));
        add("gorilla", "arm", "Руки гориллы", "+3 к урону, сильнее отбрасывание",
                b(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3), b(EntityAttributes.GENERIC_ATTACK_KNOCKBACK, 2));
        add("drill", "arm", "Рука-бур", "быстрее копаешь", b(EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 1));
        add("long", "arm", "Длинная рука", "+3 блока досягаемости, +2 до врагов",
                b(EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE, 3), b(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE, 2));
        add("monowire", "arm", "Монопровод", "+2 к урону, бьёт на +2.5 блока",
                b(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2), b(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE, 2.5));
        add("launcher", "arm", "Ракетомёт", "+2 к урону, сильное отбрасывание",
                b(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2), b(EntityAttributes.GENERIC_ATTACK_KNOCKBACK, 1));
        // ---- ноги ----
        add("sprint", "leg", "Ноги спринтера", "бежишь быстрее", b(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.04));
        add("jumper", "leg", "Прыжковые поршни", "прыгаешь выше, не страшны падения",
                b(EntityAttributes.GENERIC_JUMP_STRENGTH, 0.25), b(EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, 8));
        add("tank", "leg", "Танковая нога", "броня и устойчивость к отбрасыванию",
                b(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.5), b(EntityAttributes.GENERIC_ARMOR, 3));
        add("lynx", "leg", "Лапы рыси", "быстрее, мягкие приземления, шаг на полблока выше",
                b(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.02), b(EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, 12),
                b(EntityAttributes.GENERIC_STEP_HEIGHT, 0.5));
        add("hydro", "leg", "Гидравлические колени", "шагаешь через блок, прыгаешь выше",
                b(EntityAttributes.GENERIC_STEP_HEIGHT, 1), b(EntityAttributes.GENERIC_JUMP_STRENGTH, 0.15));
        // ---- тело ----
        add("sandy", "body", "Сандевистан", "ускоряет тебя", b(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.05));
        add("skin", "body", "Подкожная броня", "+6 брони", b(EntityAttributes.GENERIC_ARMOR, 6));
        add("heart", "body", "Второе сердце", "+5 сердец", b(EntityAttributes.GENERIC_MAX_HEALTH, 10));
        add("eyes", "body", "Киберглаза", "ночное зрение");
        add("kerenzikov", "body", "Керензиков", "быстрее бьёшь и двигаешься",
                b(EntityAttributes.GENERIC_ATTACK_SPEED, 1.5), b(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.02));
        add("biomon", "body", "Биомонитор", "сам залечивает раны");
        add("camo", "body", "Оптический камуфляж", "невидим, пока крадёшься");
        add("pain", "body", "Редактор боли", "прочнее броня, меньше отбрасывание",
                b(EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 4), b(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.3));
        add("deck", "body", "Кибердека", "тебе больше везёт", b(EntityAttributes.GENERIC_LUCK, 3));
        add("lungs", "body", "Кибер-лёгкие", "дольше под водой, быстрее плывёшь",
                b(EntityAttributes.GENERIC_OXYGEN_BONUS, 5), b(EntityAttributes.GENERIC_WATER_MOVEMENT_EFFICIENCY, 0.6));
    }

    // состояние киберпсихоза одного игрока
    private static class Psy {
        int age;                         // сколько тиков идёт психоз
        int deadline = PSYCHOSIS_TICKS;  // на каком тике Смэшер убьёт игрока (таблетки сдвигают)
        SmasherEntity smasher;
        ServerBossBar bar;
    }

    private static final Map<UUID, Psy> psy = new HashMap<>();
    private static final Map<UUID, Integer> rest = new HashMap<>();   // передышка после победы
    private static final Map<UUID, Ghost> ghosts = new HashMap<>();
    private static final Map<UUID, Integer> farewell = new HashMap<>();

    // призрак-галлюцинация (виден только самому игроку)
    private static class Ghost { double x, y, z; float yaw; int wave; }

    private static final String[] GHOST_EARLY = {
            "Слышишь? Это не ветер. Это чип у тебя в голове.",
            "Ты уже не помнишь, где ты, а где железо.",
            "Посмотри на свои руки. Они ещё твои?",
            "Давай, поставь ещё один. Тебе ведь всегда мало.",
            "Холод в позвоночнике. Это он. Он уже идёт."};
    private static final String[] GHOST_LATE = {
            "Не оглядывайся. Я рядом. Я всегда рядом.",
            "Выживает не тот, кто прав. Выживает тот, кто бьёт первым.",
            "Каждый удар отнимает у тебя кусок. А ты думал, это бесплатно?",
            "Быстрее. Время уходит. Оно всегда уходит.",
            "Если упадёшь, никто не вспомнит, каким ты был."};

    static List<String> get(ServerPlayerEntity p) { return p.getAttachedOrElse(IMPLANTS, List.of()); }

    // записи вида "0:mantis" (конечность) или "body:sandy"
    static void removeSlot(ServerPlayerEntity p, String slot) {
        p.setAttached(IMPLANTS, get(p).stream().filter(s -> !s.startsWith(slot + ":")).toList());
    }

    static void menu(ServerPlayerEntity p) {
        p.sendMessage(Text.literal("=== РИПЕРДОК: нажми на имплант, наведи для описания ===").formatted(Formatting.YELLOW));
        String[] types = {"arm", "leg", "body"};
        String[] titles = {"Руки: ", "Ноги: ", "Тело: "};
        for (int k = 0; k < types.length; k++) {
            String type = types[k];
            if (!type.equals("body") && freeLimb(p, type) < 0) continue;
            MutableText line = Text.literal(titles[k]).formatted(Formatting.GRAY);
            ALL.forEach((id, i) -> {
                if (!i.type.equals(type)) return;
                line.append(Text.literal("[" + i.name + "] ").styled(s -> s.withColor(Formatting.AQUA)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/implant " + id))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal(i.desc)))));
            });
            p.sendMessage(line);
        }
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
        if (list.size() == LIMIT)
            p.sendMessage(Text.literal("Предел! Дальше начнётся киберпсихоз: у тебя будет минута, чтобы убить Адама Смэшера. "
                    + "Держи под рукой оружие и нейроблокаторы.").formatted(Formatting.RED));
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("implant")
                .executes(c -> { menu(c.getSource().getPlayerOrThrow()); return 1; })
                .then(CommandManager.literal("remove").executes(c -> {
                    ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                    if (psy.containsKey(p.getUuid())) {
                        p.sendMessage(Text.literal("Поздно. Смэшер уже идёт."));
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
            if (!alive && psy.containsKey(p.getUuid())) { calm(p.getUuid()); strip(p); }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) tick(p);
            for (UUID id : List.copyOf(psy.keySet()))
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

    // прекратить психоз: убрать Смэшера и полоску
    static void calm(UUID id) {
        Psy s = psy.remove(id);
        if (s == null) return;
        if (s.bar != null) s.bar.clearPlayers();
        if (s.smasher != null) s.smasher.discard();
    }

    // полный сброс (команда /limbsreset)
    static void reset(ServerPlayerEntity p) {
        calm(p.getUuid());
        rest.remove(p.getUuid());
    }

    // этот Смэшер сейчас кого-то преследует? (иначе он остался от прошлого запуска и исчезнет)
    static boolean isActive(SmasherEntity m) {
        for (Psy s : psy.values()) if (s.smasher == m) return true;
        return false;
    }

    // таблетка: отодвинуть смерть от киберпсихоза на минуту. false, если психоза нет
    static boolean extend(ServerPlayerEntity p) {
        Psy s = psy.get(p.getUuid());
        if (s == null) return false;
        s.deadline += PILL_TICKS;
        p.removeStatusEffect(StatusEffects.NAUSEA);
        p.sendMessage(Text.literal("Нейроблокатор подействовал: психоз отступил на минуту.").formatted(Formatting.GREEN), true);
        LimbsMod.sound(p, SoundEvents.ENTITY_GENERIC_DRINK);
        return true;
    }

    private static void tick(ServerPlayerEntity p) {
        ghostTick(p);
        UUID id = p.getUuid();
        List<String> imp = get(p);
        Map<RegistryEntry<EntityAttribute>, Double> sum = new HashMap<>();
        ALL.values().forEach(i -> i.bonuses.forEach(x -> sum.put(x.attr, 0.0)));
        for (String s : imp) {
            Implant i = ALL.get(s.substring(s.indexOf(':') + 1));
            if (i != null) i.bonuses.forEach(x -> sum.merge(x.attr, x.value, Double::sum));
        }
        int n = 0;
        for (var e : sum.entrySet())
            LimbsMod.modify(p, e.getKey(), "implant" + e.getKey().getKey().map(k -> "_" + k.getValue().getPath().replace('.', '_')).orElse("" + n++),
                    e.getValue(), net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADD_VALUE);

        if (p.isAlive()) {
            if (imp.contains("body:eyes"))
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 300, 0, false, false));
            if (imp.contains("body:biomon") && p.age % 40 == 0 && p.getHealth() < p.getMaxHealth())
                p.heal(1f);
            if (imp.contains("body:camo") && p.isSneaking())
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 40, 0, false, false));
        }

        Integer r = rest.get(id);
        if (r != null) { if (r <= 1) rest.remove(id); else rest.put(id, r - 1); }

        if (!p.isAlive() || p.isCreative() || p.isSpectator()) return;
        Psy s = psy.get(id);
        if (s == null) {
            if (imp.size() < LIMIT || rest.containsKey(id)) return;
            s = new Psy();
            psy.put(id, s);
            begin(p, s);
        }
        s.age++;

        if (s.age % 60 == 1) {
            String[] voices = {"Они все боты...", "Тостер смотрит на меня.", "Я БОЛЬШЕ НЕ МЯСО!", "Кто трогал мои шестерёнки?"};
            p.sendMessage(Text.literal(voices[p.getRandom().nextInt(voices.length)]).formatted(Formatting.DARK_RED), true);
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 0));
            LimbsMod.sound(p, SoundEvents.ENTITY_GOAT_SCREAMING_AMBIENT);
        }
        if (s.age == SMASHER_SPAWN_AT) spawnSmasher(p, s);

        if (s.smasher != null && s.age % 20 == 0) {
            SmasherEntity m = s.smasher;
            if (m.isDead()) { victory(p, s); return; }          // Смэшер разобран
            if (m.isRemoved()) spawnSmasher(p, s);              // выгрузился или пропал: новый
            else follow(p, s, m);
        }
        if (s.age % 10 == 0) updateBar(s);
        if (s.age >= s.deadline) execute(p, s);
    }

    private static void begin(ServerPlayerEntity p, Psy s) {
        p.server.getPlayerManager().broadcast(Text.literal("КИБЕРПСИХОЗ! " + p.getName().getString()
                + " поехал кукухой! Минута, и за ним придёт Смэшер.").formatted(Formatting.RED), false);
        s.bar = new ServerBossBar(Text.literal("Киберпсихоз"), BossBar.Color.RED, BossBar.Style.PROGRESS);
        s.bar.addPlayer(p);
    }

    private static void updateBar(Psy s) {
        if (s.bar == null) return;
        int left = Math.max(0, s.deadline - s.age);
        String time = String.format("%d:%02d", left / 1200, (left / 20) % 60);
        String boss = "";
        if (s.smasher != null && !s.smasher.isRemoved())
            boss = "  |  Смэшер: " + Math.max(0, (int) Math.ceil(s.smasher.getHealth())) + "/" + (int) s.smasher.getMaxHealth();
        s.bar.setName(Text.literal("Киберпсихоз: " + time + boss));
        s.bar.setPercent(Math.min(1f, left / (float) PSYCHOSIS_TICKS));
    }

    // Смэшер всегда идёт за своим игроком: держим цель и подтягиваем, если отстал
    private static void follow(ServerPlayerEntity p, Psy s, SmasherEntity m) {
        if (m.getWorld() != p.getWorld()) {
            float hp = m.getHealth();
            m.discard();
            spawnSmasher(p, s);
            if (s.smasher != null) s.smasher.setHealth(Math.min(hp, s.smasher.getMaxHealth()));
            return;
        }
        if (m.squaredDistanceTo(p) > 40 * 40) m.refreshPositionAndAngles(p.getX() + 4, p.getY(), p.getZ(), 0, 0);
        m.setTarget(p);
    }

    private static void spawnSmasher(ServerPlayerEntity p, Psy s) {
        ServerWorld w = p.getServerWorld();
        SmasherEntity m = ModEntities.SMASHER.create(w);
        if (m == null) return;
        double a = p.getRandom().nextDouble() * Math.PI * 2;
        m.refreshPositionAndAngles(p.getX() + Math.cos(a) * 5, p.getY(), p.getZ() + Math.sin(a) * 5, 0, 0);
        if (!w.isSpaceEmpty(m)) m.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), 0, 0);
        m.giveAllImplants();
        m.setCustomName(Text.literal("Адам Смэшер"));
        m.setCustomNameVisible(true);
        m.setPersistent();
        m.setTarget(p);
        w.spawnEntity(m);
        s.smasher = m;

        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
        if (bolt != null) {
            bolt.refreshPositionAndAngles(m.getX(), m.getY(), m.getZ(), 0, 0);
            bolt.setCosmetic(true);
            w.spawnEntity(bolt);
        }
        Ghost gh = ghosts.get(p.getUuid());
        if (gh != null) ghostSay(p, gh, "Смэшер. Говорят, он тоже был человеком. Как и ты.");
        p.server.getPlayerManager().broadcast(Text.literal("Адам Смэшер: «Ну что, кусок мяса?»")
                .formatted(Formatting.DARK_RED), false);
    }

    // время вышло, а Смэшер жив: он убивает игрока
    private static void execute(ServerPlayerEntity p, Psy s) {
        p.server.getPlayerManager().broadcast(Text.literal("Адам Смэшер: «Время вышло.» "
                + p.getName().getString() + " не успел его остановить.").formatted(Formatting.DARK_RED), false);
        if (s.smasher != null && !s.smasher.isRemoved()) {
            s.smasher.refreshPositionAndAngles(p.getX() + 1, p.getY(), p.getZ(), 0, 0);
            s.smasher.swingHand(Hand.MAIN_HAND);
        }
        p.kill(); // импланты изымет обработчик возрождения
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
        Psy ps = psy.get(id);
        Integer n = ps == null ? null : ps.age;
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
            String[] pool = n < 600 ? GHOST_EARLY : GHOST_LATE;
            ghostSay(p, g, pool[p.getRandom().nextInt(pool.length)]);
        }
        ServerPlayNetworking.send(p, new GhostPayload(g.wave > 0 ? 2 : 1, g.x, g.y, g.z, g.yaw));
    }

    // Смэшера убили: психоз подавлен
    private static void victory(ServerPlayerEntity p, Psy s) {
        UUID id = p.getUuid();
        psy.remove(id);
        if (s.bar != null) s.bar.clearPlayers();
        rest.put(id, REST_TICKS);

        p.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 70, 20));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("Смэшер разобран на запчасти").formatted(Formatting.GRAY)));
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
        p.giveItemStack(new ItemStack(Items.NETHERITE_INGOT, 2));
        p.giveItemStack(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
        p.giveItemStack(new ItemStack(ModItems.PILL, 2));
        Item[] loot = {ModItems.KATANA, ModItems.PISTOL, ModItems.REVOLVER, ModItems.SHOTGUN, ModItems.SNIPER};
        p.giveItemStack(new ItemStack(loot[p.getRandom().nextInt(loot.length)]));
        p.addExperience(600);

        p.server.getPlayerManager().broadcast(Text.literal(p.getName().getString()
                + " выжил в киберпсихозе и разобрал Адама Смэшера. Легенда Найт-Сити!").formatted(Formatting.GOLD), false);
        p.sendMessage(Text.literal("Награда получена. Передышка 5 минут: потом психоз вернётся. "
                + "Хочешь покоя: /implant remove.").formatted(Formatting.GRAY));

        Ghost g = ghosts.get(id);
        if (g != null) {
            ghostSay(p, g, "...Ты справился. Но я никуда не ухожу. Увидимся, когда поставишь следующий.");
            farewell.put(id, 100);
        }
    }
}
