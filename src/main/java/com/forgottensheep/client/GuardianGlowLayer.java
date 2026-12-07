package com.forgottensheep.client;

import com.forgottensheep.entity.ForgottenGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Self-lit eyes and glowing red runes (always full-bright, also in the dark). */
public class GuardianGlowLayer extends RenderLayer<ForgottenGuardianEntity, GuardianModel> {
    public GuardianGlowLayer(RenderLayerParent<ForgottenGuardianEntity, GuardianModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, ForgottenGuardianEntity e, float limbSwing,
                       float limbSwingAmount, float partial, float age, float yaw, float pitch) {
        VertexConsumer vc = buf.getBuffer(RenderType.eyes(GuardianRenderer.GLOW));
        getParentModel().renderToBuffer(ps, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
    }
}
