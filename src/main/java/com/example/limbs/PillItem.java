package com.example.limbs;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

// Нейроблокатор: ПКМ во время киберпсихоза отодвигает смерть от Смэшера на минуту.
public class PillItem extends Item {
    public PillItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!(user instanceof ServerPlayerEntity sp)) return TypedActionResult.pass(stack);
        if (Cyber.extend(sp)) {
            if (!user.isCreative()) stack.decrement(1);
            user.getItemCooldownManager().set(this, 20);
            return TypedActionResult.success(stack);
        }
        sp.sendMessage(Text.literal("Нейроблокатор сейчас не нужен: психоза нет."), true);
        return TypedActionResult.fail(stack);
    }
}
