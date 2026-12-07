package com.forgottensheep.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** เกราะจากอนาคต - reward for finishing the Ender Dragon without ever killing the sheep. */
public class FutureArmorItem extends ArmorItem {
    public FutureArmorItem(Type type) {
        super(ModArmorMaterials.FUTURE, type, new Properties().rarity(Rarity.EPIC).fireResistant());
    }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("§b§oของขวัญจากอนาคต... ให้ผู้ที่ไม่เคยทรยศ"));
        tip.add(Component.literal("§7ครบ 4 ชิ้น:"));
        tip.add(Component.literal("§f ✈ บินได้อิสระ (กดกระโดดสองครั้ง)"));
        tip.add(Component.literal("§b ⚡ ย่อค้าง 2 วินาที = ปล่อยคลื่นพลัง"));
        tip.add(Component.literal("§a ❤ เลือด +60  §c✦ ดาเมจ x1.5  §b➤ ความเร็ว IV  §e☀ มองเห็นกลางคืน"));
    }
}
