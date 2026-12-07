package com.forgottensheep.event;

import com.forgottensheep.ForgottenSheepMod;
import com.forgottensheep.entity.ForgottenGuardianEntity;
import com.forgottensheep.entity.GreatSheepEntity;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ForgottenSheepMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModBusEvents {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(ForgottenSheepMod.GREAT_SHEEP.get(), GreatSheepEntity.createAttributes().build());
        e.put(ForgottenSheepMod.GUARDIAN.get(), ForgottenGuardianEntity.createAttributes().build());
    }
}
