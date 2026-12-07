package com.forgottensheep.client;

import com.forgottensheep.ForgottenSheepMod;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ForgottenSheepMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(GuardianModel.LAYER, GuardianModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ForgottenSheepMod.GREAT_SHEEP.get(), SheepRenderer::new); // vanilla sheep model, grey wool
        e.registerEntityRenderer(ForgottenSheepMod.GUARDIAN.get(), GuardianRenderer::new);
    }
}
