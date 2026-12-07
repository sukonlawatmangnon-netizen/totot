package com.forgottensheep.item;

import com.forgottensheep.util.HandPowers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** แก่นสิบสองกร - Shift+Right-click cycles the power, Right-click casts it. */
public class TwelveHandsCoreItem extends Item {
    public TwelveHandsCoreItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override public boolean isFoil(ItemStack s) { return true; }

    public static int power(ItemStack s) {
        return s.hasTag() ? Math.floorMod(s.getTag().getInt("Power"), 12) : 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            if (p.isShiftKeyDown()) {
                int n = (power(st) + 1) % 12;
                st.getOrCreateTag().putInt("Power", n);
                p.displayClientMessage(HandPowers.name(n), true);
                level.playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 1f, 1.5f);
            } else if (!p.getCooldowns().isOnCooldown(this)) {
                int idx = power(st);
                List<LivingEntity> targets = HandPowers.playerTargets(p, 26);
                HandPowers.cast(idx, p, targets, 22f);
                p.displayClientMessage(HandPowers.name(idx), true);
                p.getCooldowns().addCooldown(this, 30);
            }
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
        int p = power(s);
        tip.add(Component.literal("§5§oแก่นพลังที่หลงเหลือจากสิบสองกรของผู้ถูกลืม"));
        tip.add(Component.literal("§bพลังที่เลือก: §f§l" + HandPowers.NAMES[p] + " §7(" + (p + 1) + "/12)"));
        tip.add(Component.literal("§7คลิกขวา = ใช้พลัง   Shift+คลิกขวา = สลับพลัง"));
    }
}
