package com.example.limbs;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Огнестрел: мгновенный выстрел по лучу. Тратит прочность, патроны не нужны.
public class GunItem extends Item {
    private final float damage;   // урон одной пули
    private final int cooldown;   // пауза между выстрелами, тики
    private final int pellets;    // пуль за выстрел (дробовик > 1)
    private final double spread;  // разброс
    private final double range;   // дальность в блоках
    private final float pitch;    // тон выстрела
    private final SoundEvent sound;

    public GunItem(Settings settings, float damage, int cooldown, int pellets, double spread, double range,
                   float pitch, SoundEvent sound) {
        super(settings);
        this.damage = damage;
        this.cooldown = cooldown;
        this.pellets = pellets;
        this.spread = spread;
        this.range = range;
        this.pitch = pitch;
        this.sound = sound;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (player.getItemCooldownManager().isCoolingDown(this)) return TypedActionResult.fail(stack);
        if (world instanceof ServerWorld sw) {
            fire(sw, player);
            stack.damage(1, player, hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        player.getItemCooldownManager().set(this, cooldown);
        return TypedActionResult.success(stack, world.isClient);
    }

    private void fire(ServerWorld w, PlayerEntity p) {
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0f);
        Random rnd = p.getRandom();
        // попадания копим и бьём один раз: иначе пули дробовика гасятся неуязвимостью после удара
        Map<LivingEntity, Float> hits = new LinkedHashMap<>();
        for (int i = 0; i < pellets; i++) {
            Vec3d dir = look.add(rnd.nextGaussian() * spread, rnd.nextGaussian() * spread,
                    rnd.nextGaussian() * spread).normalize();
            trace(w, p, eye, dir, hits);
        }
        DamageSource src = w.getDamageSources().playerAttack(p);
        hits.forEach((target, dmg) -> target.damage(src, dmg));
        w.playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundCategory.PLAYERS, 1.2f, pitch);
    }

    private void trace(ServerWorld w, PlayerEntity p, Vec3d eye, Vec3d dir, Map<LivingEntity, Float> hits) {
        for (double d = 0.8; d <= range; d += 0.5) {
            Vec3d pos = eye.add(dir.multiply(d));
            BlockPos bp = BlockPos.ofFloored(pos);
            BlockState bs = w.getBlockState(bp);
            if (!bs.getCollisionShape(w, bp).isEmpty()) {
                w.spawnParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 3, 0.05, 0.05, 0.05, 0.1);
                return;
            }
            List<Entity> found = w.getOtherEntities(p, new Box(pos, pos).expand(0.3),
                    e -> e instanceof LivingEntity le && le.isAlive() && !le.isSpectator());
            if (!found.isEmpty()) {
                hits.merge((LivingEntity) found.get(0), damage, Float::sum);
                w.spawnParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 6, 0.2, 0.2, 0.2, 0.2);
                return;
            }
            if (((int) (d * 2)) % 3 == 0) w.spawnParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        }
    }
}
