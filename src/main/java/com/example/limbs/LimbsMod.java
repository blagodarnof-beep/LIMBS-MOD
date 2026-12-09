package com.example.limbs;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class LimbsMod implements ModInitializer {
    // биты: 1 левая рука, 2 правая рука, 4 левая нога, 8 правая нога
    public static final AttachmentType<Integer> LOST = AttachmentRegistry.<Integer>builder()
            .persistent(Codec.INT).copyOnDeath().buildAndRegister(Identifier.of("limbs", "lost"));
    public static final Map<Integer, Integer> CLIENT = new ConcurrentHashMap<>();
    public static final Map<Integer, String> CLIENT_IMPLANTS = new ConcurrentHashMap<>();
    private static final String[] NAMES = {"Левая рука", "Правая рука", "Левая нога", "Правая нога"};
    private static final String[] JOKES = {
            "%s потерял часть себя. Буквально.",
            "%s разобрали на запчасти!",
            "У %s что-то отвалилось. Гарантия кончилась.",
            "%s теперь продаётся по частям."};

    public static int mask(PlayerEntity p) {
        if (p.getWorld().isClient) return CLIENT.getOrDefault(p.getId(), 0);
        return p.getAttachedOrElse(LOST, 0);
    }
    public static boolean noLegs(int m) { return (m & 12) == 12; }
    private static boolean noArms(int m) { return (m & 3) == 3; }

    @Override
    public void onInitialize() {
        ModEntities.register();
        ModItems.register();
        Cyber.register();
        PayloadTypeRegistry.playS2C().register(LimbsPayload.ID, LimbsPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(GhostPayload.ID, GhostPayload.CODEC);

        ServerPlayerEvents.AFTER_RESPAWN.register((old, p, alive) -> {
            if (!alive) loseLimb(old, p);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            List<ServerPlayerEntity> all = server.getPlayerManager().getPlayerList();
            for (ServerPlayerEntity p : all) {
                tick(p);
                if (server.getTicks() % 10 == 0)
                    for (ServerPlayerEntity viewer : all)
                        ServerPlayNetworking.send(viewer, new LimbsPayload(p.getId(), mask(p),
                                String.join(",", Cyber.get(p))));
            }
        });

        AttackEntityCallback.EVENT.register((p, w, h, e, hit) ->
                noArms(mask(p)) ? ActionResult.FAIL : ActionResult.PASS);
        AttackBlockCallback.EVENT.register((p, w, h, pos, dir) ->
                noArms(mask(p)) ? ActionResult.FAIL : ActionResult.PASS);

        // пришить себе: Shift + ПКМ конечностью
        UseItemCallback.EVENT.register((p, w, hand) -> {
            ItemStack stack = p.getStackInHand(hand);
            if (p instanceof ServerPlayerEntity sp && p.isSneaking() && attach(sp, stack))
                return TypedActionResult.success(stack);
            return TypedActionResult.pass(stack);
        });
        // пришить другу: ПКМ по нему его конечностью
        UseEntityCallback.EVENT.register((p, w, hand, e, hit) ->
                e instanceof ServerPlayerEntity target && attach(target, p.getStackInHand(hand))
                        ? ActionResult.SUCCESS : ActionResult.PASS);

        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(
                CommandManager.literal("limbsreset").requires(s -> s.hasPermissionLevel(2)).executes(ctx -> {
                    for (ServerPlayerEntity p : ctx.getSource().getServer().getPlayerManager().getPlayerList())
                    {
                        p.setAttached(LOST, 0);
                        p.setAttached(Cyber.IMPLANTS, List.of());
                        Cyber.reset(p);
                    }
                    return 1;
                })));
    }

    private static void loseLimb(ServerPlayerEntity old, ServerPlayerEntity p) {
        int m = mask(p);
        List<Integer> left = new ArrayList<>();
        for (int i = 0; i < 4; i++) if ((m & (1 << i)) == 0) left.add(i);
        if (left.isEmpty()) return;
        int limb = left.get(p.getRandom().nextInt(left.size()));
        p.setAttached(LOST, m | (1 << limb));
        Cyber.removeSlot(p, String.valueOf(limb));

        ItemStack stack = new ItemStack(Items.BONE);
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("limb", limb);
        nbt.putUuid("owner", p.getUuid());
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        stack.set(DataComponentTypes.CUSTOM_NAME,
                Text.literal(NAMES[limb] + " игрока " + p.getName().getString()));

        // конечность лежит на месте смерти (если это не бездна)
        ServerPlayerEntity at = old.getY() < old.getWorld().getBottomY() ? p : old;
        ItemEntity item = new ItemEntity(at.getServerWorld(), at.getX(), at.getY() + 0.5, at.getZ(), stack);
        item.setInvulnerable(true);
        item.setNeverDespawn();
        at.getServerWorld().spawnEntity(item);

        String joke = JOKES[p.getRandom().nextInt(JOKES.length)].formatted(p.getName().getString());
        p.server.getPlayerManager().broadcast(Text.literal(joke + " (" + NAMES[limb] + ")"), false);
        sound(p, SoundEvents.ENTITY_GOAT_SCREAMING_HURT);
        Cyber.menu(p);
    }

    private static boolean attach(ServerPlayerEntity target, ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return false;
        NbtCompound nbt = data.copyNbt();
        if (!nbt.contains("limb") || !nbt.containsUuid("owner")
                || !nbt.getUuid("owner").equals(target.getUuid())) return false;
        int bit = 1 << nbt.getInt("limb");
        if ((mask(target) & bit) == 0) return false;
        target.setAttached(LOST, mask(target) & ~bit);
        stack.decrement(1);
        sound(target, SoundEvents.ENTITY_SLIME_SQUISH);
        target.sendMessage(Text.literal("Чпок! Пришито. Почти ровно."), true);
        return true;
    }

    private static void tick(ServerPlayerEntity p) {
        int m = mask(p);
        int legs = Integer.bitCount(m & 12);
        modify(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, "speed", legs == 2 ? -0.5 : legs == 1 ? -0.4 : 0);
        modify(p, EntityAttributes.GENERIC_JUMP_STRENGTH, "jump", legs == 2 ? -1 : legs == 1 ? -0.1 : 0);
        modify(p, EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, "mine", (m & 3) != 0 ? -0.5 : 0);
        if (!p.isAlive() || p.isSpectator() || p.isCreative()) return;
        Random r = new Random();

        // одна нога: спотыкаемся в случайную сторону с воплем козы
        if (legs == 1 && p.isOnGround() && r.nextInt(80) == 0) {
            p.addVelocity((r.nextDouble() - 0.5) * 0.9, 0.35, (r.nextDouble() - 0.5) * 0.9);
            p.velocityModified = true;
            p.sendMessage(Text.literal("ОЙ-ОЙ-ОЙ!"), true);
            sound(p, SoundEvents.ENTITY_GOAT_SCREAMING_HURT);
        }
        boolean rightMain = p.getMainArm() == Arm.RIGHT;
        if ((m & (rightMain ? 2 : 1)) != 0) fumble(p, Hand.MAIN_HAND, noArms(m) || r.nextInt(200) == 0);
        if ((m & (rightMain ? 1 : 2)) != 0) fumble(p, Hand.OFF_HAND, true);
    }

    private static void fumble(ServerPlayerEntity p, Hand hand, boolean drop) {
        ItemStack s = p.getStackInHand(hand);
        if (!drop || s.isEmpty()) return;
        p.setStackInHand(hand, ItemStack.EMPTY);
        p.dropItem(s, false, true);
        p.sendMessage(Text.literal("Упс, нечем держать!"), true);
    }

    private static void modify(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attr, String name, double value) {
        modify(p, attr, name, value, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    static void modify(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attr, String name, double value,
                       EntityAttributeModifier.Operation op) {
        EntityAttributeInstance a = p.getAttributeInstance(attr);
        if (a == null) return;
        Identifier id = Identifier.of("limbs", name);
        EntityAttributeModifier cur = a.getModifier(id);
        if ((cur == null ? 0 : cur.value()) == value) return;
        a.removeModifier(id);
        if (value != 0) a.addTemporaryModifier(new EntityAttributeModifier(
                id, value, op));
    }

    static void sound(ServerPlayerEntity p, SoundEvent s) {
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundCategory.PLAYERS, 1f, 1f);
    }
}
