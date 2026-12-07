package com.forgottensheep.item;

import com.forgottensheep.ForgottenSheepMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

public enum ModArmorMaterials implements ArmorMaterial {
    HERO("hero", 5, 12, 9, 5, 10f, 0.5f),
    FUTURE("future", 6, 14, 10, 6, 12f, 1.0f);

    private final String name;
    private final int helmet, chest, legs, boots;
    private final float toughness, knockback;

    ModArmorMaterials(String name, int helmet, int chest, int legs, int boots, float toughness, float knockback) {
        this.name = name;
        this.helmet = helmet;
        this.chest = chest;
        this.legs = legs;
        this.boots = boots;
        this.toughness = toughness;
        this.knockback = knockback;
    }

    /** 0 = unbreakable. */
    @Override public int getDurabilityForType(ArmorItem.Type type) { return 0; }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmet;
            case CHESTPLATE -> chest;
            case LEGGINGS -> legs;
            case BOOTS -> boots;
        };
    }

    @Override public int getEnchantmentValue() { return 30; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    @Override public String getName() { return ForgottenSheepMod.MODID + ":" + name; }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return knockback; }
}
