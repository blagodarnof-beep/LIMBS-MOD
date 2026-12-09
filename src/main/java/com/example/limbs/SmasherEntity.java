package com.example.limbs;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

// Адам Смэшер. Появляется во время киберпсихоза и идёт за игроком.
// У него стоят ВСЕ импланты из Cyber.ALL (их не видно, только цифры).
public class SmasherEntity extends PathAwareEntity implements Monster {
    // базовые цифры без имплантов, их можно крутить, чтобы сделать бой легче или тяжелее
    static final double BASE_HEALTH = 120;
    static final double BASE_DAMAGE = 2;
    static final double BASE_SPEED = 0.15;
    static final double BASE_ARMOR = 4;
    static final double BASE_KNOCKBACK_RESISTANCE = 0.8;
    static final double SCALE = 1.4;

    public SmasherEntity(EntityType<? extends SmasherEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, BASE_HEALTH)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, BASE_DAMAGE)
                .add(EntityAttributes.GENERIC_ATTACK_KNOCKBACK, 0.5)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, BASE_SPEED)
                .add(EntityAttributes.GENERIC_ARMOR, BASE_ARMOR)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, BASE_KNOCKBACK_RESISTANCE)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 64)
                .add(EntityAttributes.GENERIC_SCALE, SCALE);
    }

    // навесить на Смэшера бонусы всех имплантов (те атрибуты, которых у моба нет, пропускаются)
    void giveAllImplants() {
        int n = 0;
        for (Cyber.Implant imp : Cyber.ALL.values()) {
            for (Cyber.Bonus bonus : imp.bonuses()) {
                EntityAttributeInstance a = getAttributeInstance(bonus.attr());
                if (a == null) continue;
                a.addPersistentModifier(new EntityAttributeModifier(
                        Identifier.of("limbs", "smasher_implant_" + n++), bonus.value(),
                        EntityAttributeModifier.Operation.ADD_VALUE));
            }
        }
        setHealth(getMaxHealth());
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.add(3, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 12.0f));
        goalSelector.add(5, new LookAroundGoal(this));
        // цель ему назначает Cyber (его игрок); отвечает он только тем, кто его бьёт
        targetSelector.add(1, new RevengeGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        // остался от прошлого запуска мира (психоза уже нет): исчезает
        if (age > 40 && !Cyber.isActive(this)) { discard(); return; }
        // Биомонитор: сам залечивает раны
        if (age % 40 == 0 && isAlive() && getHealth() < getMaxHealth()) heal(1f);
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) { return false; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_IRON_GOLEM_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_IRON_GOLEM_DEATH; }
}
