package com.forgottensheep.item;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** ธนูผู้ถูกเลือก - no ammo, fires 3 burning piercing arrows. Arrows are tagged "fs_chosen". */
public class ChosenBowItem extends BowItem {
    public static final String ARROW_TAG = "fs_chosen";

    public ChosenBowItem() {
        super(new Properties().rarity(Rarity.EPIC).fireResistant().stacksTo(1));
    }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
        if (!(living instanceof Player player)) return;
        int charge = getUseDuration(stack) - timeLeft;
        float power = BowItem.getPowerForTime(charge);
        if (power < 0.1f) return;
        if (!level.isClientSide) {
            for (int i = -1; i <= 1; i++) {
                Arrow a = new Arrow(level, player);
                a.shootFromRotation(player, player.getXRot(), player.getYRot() + i * 3.5f, 0f, 4.5f * Math.max(power, 0.6f), 0.15f);
                a.setBaseDamage(12.0);
                a.setCritArrow(true);
                a.setPierceLevel((byte) 4);
                a.setSecondsOnFire(100);
                a.setGlowingTag(true);
                a.pickup = AbstractArrow.Pickup.DISALLOWED;
                a.addTag(ARROW_TAG);
                level.addFreshEntity(a);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.5f, 1.4f);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.PLAYERS, 0.8f, 1.8f);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("§6§oลูกธนูที่ไม่เคยพลาดเป้า"));
        tip.add(Component.literal("§c ➶ ยิง 3 ดอกพร้อมกัน ทะลุ 4 เป้า ติดไฟ ไม่ใช้ลูกธนู"));
        tip.add(Component.literal("§e ✦ ดาเมจ x10 กับมอนสเตอร์ทั่วไป (วาร์เดนตายในนัดเดียว)"));
    }
}
