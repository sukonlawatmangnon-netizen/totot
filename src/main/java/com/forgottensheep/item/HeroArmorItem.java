package com.forgottensheep.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.world.item.TooltipFlag;

/** เกราะของวีรบุรุษ - set bonuses are applied in ArmorEvents. */
public class HeroArmorItem extends ArmorItem {
    public HeroArmorItem(Type type) {
        super(ModArmorMaterials.HERO, type, new Properties().rarity(Rarity.EPIC).fireResistant());
    }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("§6§oเกราะแห่งวีรบุรุษผู้เอาชนะผู้ถูกลืม"));
        tip.add(Component.literal("§7ครบ 4 ชิ้น:"));
        tip.add(Component.literal("§a ❤ เลือด +40  §c✦ พลังโจมตี V  §b➤ ความเร็ว III"));
        tip.add(Component.literal("§e ☀ มองเห็นกลางคืน  §6🔥 ภูมิคุ้มกันไฟ/ตก  §9≈ ดำน้ำไว หายใจใต้น้ำ"));
        tip.add(Component.literal("§d ♥ รีเจนเลือด  §8⛨ ลดดาเมจ 50%"));
    }
}
