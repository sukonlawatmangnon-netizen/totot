package com.forgottensheep;

import com.forgottensheep.entity.ForgottenGuardianEntity;
import com.forgottensheep.entity.GreatSheepEntity;
import com.forgottensheep.item.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ForgottenSheepMod.MODID)
public class ForgottenSheepMod {
    public static final String MODID = "forgottensheep";

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<EntityType<GreatSheepEntity>> GREAT_SHEEP = ENTITIES.register("great_sheep",
        () -> EntityType.Builder.of(GreatSheepEntity::new, MobCategory.CREATURE)
            .sized(0.9f, 1.3f).clientTrackingRange(10).build("great_sheep"));

    public static final RegistryObject<EntityType<ForgottenGuardianEntity>> GUARDIAN = ENTITIES.register("forgotten_guardian",
        () -> EntityType.Builder.of(ForgottenGuardianEntity::new, MobCategory.MONSTER)
            .sized(1.6f, 3.0f).fireImmune().clientTrackingRange(64).updateInterval(1).build("forgotten_guardian"));

    public static final RegistryObject<Item> CHOSEN_SWORD = ITEMS.register("chosen_sword", ChosenSwordItem::new);
    public static final RegistryObject<Item> CHOSEN_BOW = ITEMS.register("chosen_bow", ChosenBowItem::new);
    public static final RegistryObject<Item> TWELVE_HANDS_CORE = ITEMS.register("twelve_hands_core", TwelveHandsCoreItem::new);

    public static final RegistryObject<Item> HERO_HELMET = ITEMS.register("hero_helmet", () -> new HeroArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> HERO_CHESTPLATE = ITEMS.register("hero_chestplate", () -> new HeroArmorItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> HERO_LEGGINGS = ITEMS.register("hero_leggings", () -> new HeroArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> HERO_BOOTS = ITEMS.register("hero_boots", () -> new HeroArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<Item> FUTURE_HELMET = ITEMS.register("future_helmet", () -> new FutureArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> FUTURE_CHESTPLATE = ITEMS.register("future_chestplate", () -> new FutureArmorItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> FUTURE_LEGGINGS = ITEMS.register("future_leggings", () -> new FutureArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> FUTURE_BOOTS = ITEMS.register("future_boots", () -> new FutureArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.forgottensheep"))
        .icon(() -> new ItemStack(CHOSEN_SWORD.get()))
        .displayItems((params, out) -> ITEMS.getEntries().forEach(e -> out.accept(e.get())))
        .build());

    public ForgottenSheepMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
