package com.forgottensheep.client;

import com.forgottensheep.ForgottenSheepMod;
import com.forgottensheep.entity.ForgottenGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GuardianRenderer extends MobRenderer<ForgottenGuardianEntity, GuardianModel> {
    public static final ResourceLocation TEX = new ResourceLocation(ForgottenSheepMod.MODID, "textures/entity/guardian.png");
    public static final ResourceLocation GLOW = new ResourceLocation(ForgottenSheepMod.MODID, "textures/entity/guardian_glow.png");

    public GuardianRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GuardianModel(ctx.bakeLayer(GuardianModel.LAYER)), 1.5f);
        this.addLayer(new GuardianGlowLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(ForgottenGuardianEntity e) { return TEX; }

    @Override
    protected void scale(ForgottenGuardianEntity e, PoseStack ps, float partial) {
        float s = e.visualScale < 0 ? ForgottenGuardianEntity.targetScale(e.getPhase()) : e.visualScale;
        // heartbeat pulse while charging the ultimate / transforming
        int st = e.getState();
        if (st == ForgottenGuardianEntity.S_ULT_CHARGE || st == ForgottenGuardianEntity.S_TRANSFORM || st == ForgottenGuardianEntity.S_INTRO)
            s *= 1f + (float) Math.sin((e.tickCount + partial) * 0.6) * 0.03f;
        ps.scale(s, s, s);
        this.shadowRadius = 0.7f * s;
    }

    @Override
    protected float getFlipDegrees(ForgottenGuardianEntity e) { return 0f; } // no tipping over when dying

    @Override
    public boolean shouldShowName(ForgottenGuardianEntity e) { return false; }
}
