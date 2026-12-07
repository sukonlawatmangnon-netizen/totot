package com.forgottensheep.client;

import com.forgottensheep.ForgottenSheepMod;
import com.forgottensheep.entity.ForgottenGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Random;

/**
 * One model, three bodies (only the one matching the entity phase is visible):
 *   p0 - golem-shaped grey sheep
 *   p1 - gigantic ancient guardian sheep with ram horns and fierce eyes
 *   p2 - slender black figure, flowing robe, 12 clawed arms, pale moon and a wall of carved clouds
 * Texture atlas 256x256: BLACK(0,0) CLOUD(128,0) WOOL(0,128) RED(128,128) EYE(192,128)
 */
public class GuardianModel extends EntityModel<ForgottenGuardianEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(ForgottenSheepMod.MODID, "forgotten_guardian"), "main");

    private static final int[] BLACK = {0, 0}, CLOUD = {128, 0}, WOOL = {0, 128}, RED = {128, 128}, EYE = {192, 128};

    private static CubeListBuilder b(int[] uv) { return CubeListBuilder.create().texOffs(uv[0], uv[1]); }

    private final ModelPart root, p0, p1, p2;
    // p0
    private final ModelPart p0head, p0armL, p0armR, p0legL, p0legR;
    // p1
    private final ModelPart p1head, p1jaw;
    private final ModelPart[] p1legs = new ModelPart[4];
    // p2
    private final ModelPart p2head, clouds, cloudsLow, moon2, legL2, legR2, shinR;
    private final ModelPart[] arms = new ModelPart[12], fores = new ModelPart[12], hands = new ModelPart[12], skirt = new ModelPart[6];

    public GuardianModel(ModelPart root) {
        this.root = root;
        p0 = root.getChild("p0");
        p1 = root.getChild("p1");
        p2 = root.getChild("p2");
        p0head = p0.getChild("head");
        p0armL = p0.getChild("armL");
        p0armR = p0.getChild("armR");
        p0legL = p0.getChild("legL");
        p0legR = p0.getChild("legR");
        p1head = p1.getChild("head");
        p1jaw = p1head.getChild("jaw");
        for (int i = 0; i < 4; i++) p1legs[i] = p1.getChild("leg" + i);
        p2head = p2.getChild("head");
        clouds = p2.getChild("clouds");
        cloudsLow = p2.getChild("cloudsLow");
        moon2 = p2.getChild("moon2");
        legL2 = p2.getChild("legL");
        legR2 = p2.getChild("legR");
        shinR = legR2.getChild("shin");
        for (int i = 0; i < 12; i++) {
            arms[i] = p2.getChild("arm" + i);
            fores[i] = arms[i].getChild("fore");
            hands[i] = fores[i].getChild("hand");
        }
        for (int i = 0; i < 6; i++) skirt[i] = p2.getChild("skirt" + i);
    }

    private static float baseZ(int i) {
        float s = (i % 2 == 0) ? -1f : 1f;
        return -s * (0.45f + (i / 2) * 0.46f);
    }
    private static float baseX(int i) { return -0.25f + ((i / 2) % 3) * 0.18f; }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // ===================================================== PHASE 0 : golem sheep
        PartDefinition p0 = root.addOrReplaceChild("p0", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        p0.addOrReplaceChild("torso", b(WOOL).addBox(-9, -14, -5, 18, 14, 10), PartPose.offset(0, -12, 0));
        p0.addOrReplaceChild("hip", b(BLACK).addBox(-6, -3, -3, 12, 5, 6), PartPose.offset(0, -11, 0));
        PartDefinition h0 = p0.addOrReplaceChild("head", b(BLACK).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, -26, -3));
        h0.addOrReplaceChild("crown", b(WOOL).addBox(-5, -11, -5, 10, 4, 10), PartPose.ZERO);
        h0.addOrReplaceChild("snout", b(BLACK).addBox(-2.5f, -3, -6, 5, 3, 2), PartPose.ZERO);
        h0.addOrReplaceChild("eyeL", b(EYE).addBox(-1.25f, -0.5f, -0.5f, 2.5f, 1f, 1f), PartPose.offsetAndRotation(-2.2f, -5f, -4.4f, 0, 0, 0.4f));
        h0.addOrReplaceChild("eyeR", b(EYE).addBox(-1.25f, -0.5f, -0.5f, 2.5f, 1f, 1f), PartPose.offsetAndRotation(2.2f, -5f, -4.4f, 0, 0, -0.4f));
        h0.addOrReplaceChild("hornL", b(BLACK).addBox(-1, -5, -1, 2, 6, 2), PartPose.offsetAndRotation(-5f, -8f, 0, 0, 0, 0.7f));
        h0.addOrReplaceChild("hornR", b(BLACK).addBox(-1, -5, -1, 2, 6, 2), PartPose.offsetAndRotation(5f, -8f, 0, 0, 0, -0.7f));
        for (int s = -1; s <= 1; s += 2) {
            PartDefinition arm = p0.addOrReplaceChild(s < 0 ? "armL" : "armR", b(BLACK).addBox(-2.5f, 0, -2.5f, 5, 18, 5), PartPose.offset(s * 12f, -25, 0));
            arm.addOrReplaceChild("fist", b(WOOL).addBox(-3.5f, 16, -3.5f, 7, 7, 7), PartPose.ZERO);
            p0.addOrReplaceChild(s < 0 ? "legL" : "legR", b(BLACK).addBox(-3, 0, -3, 6, 12, 6), PartPose.offset(s * 5f, -12, 0));
        }

        // ===================================================== PHASE 1 : ancient guardian sheep
        PartDefinition p1 = root.addOrReplaceChild("p1", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        p1.addOrReplaceChild("body", b(WOOL).addBox(-9, -14, -14, 18, 14, 28), PartPose.offset(0, -16, 0));
        p1.addOrReplaceChild("rump", b(BLACK).addBox(-5, -10, 0, 10, 10, 8), PartPose.offset(0, -18, 13));
        p1.addOrReplaceChild("stripeL", b(RED).addBox(-9.6f, -12f, -10f, 0.6f, 8f, 20f), PartPose.offset(0, -16, 0));
        p1.addOrReplaceChild("stripeR", b(RED).addBox(9f, -12f, -10f, 0.6f, 8f, 20f), PartPose.offset(0, -16, 0));
        int li = 0;
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                PartDefinition leg = p1.addOrReplaceChild("leg" + li++, b(BLACK).addBox(-3, 0, -3, 6, 16, 6), PartPose.offset(sx * 6f, -16, sz * 9f));
                leg.addOrReplaceChild("hoof", b(RED).addBox(-3.5f, 13f, -3.5f, 7, 3, 7), PartPose.ZERO);
            }
        p1.addOrReplaceChild("neck", b(BLACK).addBox(-3, -12, -3, 6, 14, 6), PartPose.offsetAndRotation(0, -27, -12, 0.6f, 0, 0));
        p1.addOrReplaceChild("mane", b(WOOL).addBox(-7, -8, -7, 14, 14, 12), PartPose.offset(0, -30, -15));
        PartDefinition h1 = p1.addOrReplaceChild("head", b(BLACK).addBox(-5, -5, -12, 10, 9, 13), PartPose.offset(0, -37, -19));
        h1.addOrReplaceChild("jaw", b(BLACK).addBox(-4, 4, -11, 8, 3, 11), PartPose.ZERO);
        h1.addOrReplaceChild("eyeL", b(EYE).addBox(-1.75f, -0.6f, -0.5f, 3.5f, 1.2f, 1f), PartPose.offsetAndRotation(-3f, -2.5f, -12.4f, 0, 0, 0.45f));
        h1.addOrReplaceChild("eyeR", b(EYE).addBox(-1.75f, -0.6f, -0.5f, 3.5f, 1.2f, 1f), PartPose.offsetAndRotation(3f, -2.5f, -12.4f, 0, 0, -0.45f));
        for (int s = -1; s <= 1; s += 2) {
            String n = s < 0 ? "L" : "R";
            PartDefinition h = h1.addOrReplaceChild("horn" + n + "1", b(BLACK).addBox(-2, -2, -1.5f, 4, 4, 8), PartPose.offsetAndRotation(s * 5f, -3f, -2f, 0.1f, s * 0.9f, 0));
            PartDefinition h2 = h.addOrReplaceChild("seg2", b(BLACK).addBox(-1.5f, -1.5f, -1, 3, 3, 7), PartPose.offsetAndRotation(0, 0, 7, -0.9f, 0, 0));
            h2.addOrReplaceChild("seg3", b(BLACK).addBox(-1, -1, -1, 2, 2, 6), PartPose.offsetAndRotation(0, 0, 6, -0.9f, 0, 0));
        }
        for (int i = 0; i < 5; i++)
            p1.addOrReplaceChild("spike" + i, b(BLACK).addBox(-1.5f, -9f, -1.5f, 3, 9, 3), PartPose.offsetAndRotation(0, -30, -10 + i * 5, -0.3f, 0, 0));
        p1.addOrReplaceChild("tail", b(WOOL).addBox(-3, -3, 0, 6, 6, 8), PartPose.offsetAndRotation(0, -24, 15, -0.5f, 0, 0));

        // ===================================================== PHASE 2 : true form (the 12-handed guardian)
        PartDefinition p2 = root.addOrReplaceChild("p2", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        for (int s = -1; s <= 1; s += 2) {
            boolean left = s < 0;
            PartDefinition leg = p2.addOrReplaceChild(left ? "legL" : "legR", b(BLACK).addBox(-2, 0, -2, 4, 11, 4),
                PartPose.offsetAndRotation(s * 3f, -23, 0, left ? 0f : -0.55f, 0, s * 0.05f));
            PartDefinition shin = leg.addOrReplaceChild("shin", b(BLACK).addBox(-1.5f, 0, -1.5f, 3, 10, 3), PartPose.offsetAndRotation(0, 11, 0, left ? 0.05f : 1.05f, 0, 0));
            PartDefinition foot = shin.addOrReplaceChild("foot", b(BLACK).addBox(-1.5f, 0, -4, 3, 2, 6), PartPose.offset(0, 10, 0));
            shin.addOrReplaceChild("anklet", b(RED).addBox(-2, 7.5f, -2, 4, 1.5f, 4), PartPose.ZERO);
        }
        p2.addOrReplaceChild("pelvis", b(BLACK).addBox(-4, -2, -2.5f, 8, 4, 5), PartPose.offset(0, -23, 0));
        p2.addOrReplaceChild("sash", b(CLOUD).addBox(-5.5f, -3, -3.5f, 11, 5, 7), PartPose.offset(0, -23, 0));
        p2.addOrReplaceChild("torso", b(BLACK).addBox(-4.5f, -14, -2.5f, 9, 14, 5), PartPose.offset(0, -23, 0));
        p2.addOrReplaceChild("shoulders", b(BLACK).addBox(-7, -3, -2.5f, 14, 4, 5), PartPose.offset(0, -35, 0));
        p2.addOrReplaceChild("chestband", b(RED).addBox(-4.8f, -1, -2.8f, 9.6f, 1.5f, 5.6f), PartPose.offset(0, -30, 0));
        p2.addOrReplaceChild("neck", b(BLACK).addBox(-1.5f, -4, -1.5f, 3, 4, 3), PartPose.offset(0, -37, 0));
        p2.addOrReplaceChild("head", b(BLACK).addBox(-3, -9, -3.5f, 6, 9, 7), PartPose.offset(0, -37, 0));
        p2.addOrReplaceChild("moon", b(CLOUD).addBox(-8, -8, 0, 16, 16, 1.5f), PartPose.offset(0, -45, 6));
        p2.addOrReplaceChild("moon2", b(CLOUD).addBox(-8, -8, 0, 16, 16, 1), PartPose.offsetAndRotation(0, -45, 6.6f, 0, 0, 0.785f));
        p2.addOrReplaceChild("moonCore", b(BLACK).addBox(-4, -4, 0, 8, 8, 1), PartPose.offset(0, -45, 5.4f));

        // wall of carved clouds behind the body
        PartDefinition clouds = p2.addOrReplaceChild("clouds", b(CLOUD).addBox(-14, -18, 0, 28, 28, 2), PartPose.offset(0, -30, 7));
        Random rnd = new Random(11);
        for (int i = 0; i < 18; i++) {
            float w = 7 + rnd.nextFloat() * 7, h = 6 + rnd.nextFloat() * 5, d = 3 + rnd.nextFloat() * 2;
            float x = rnd.nextFloat() * 56 - 28, y = rnd.nextFloat() * 52 - 26, z = rnd.nextFloat() * 3 - 1;
            clouds.addOrReplaceChild("puff" + i, b(CLOUD).addBox(-w / 2, -h / 2, 0, w, h, d), PartPose.offsetAndRotation(x, y, z, 0, 0, rnd.nextFloat() * 3));
        }
        PartDefinition low = p2.addOrReplaceChild("cloudsLow", CubeListBuilder.create(), PartPose.offset(0, -6, 3));
        for (int i = 0; i < 8; i++) {
            float w = 5 + rnd.nextFloat() * 6, h = 4 + rnd.nextFloat() * 3, d = 3;
            low.addOrReplaceChild("puff" + i, b(CLOUD).addBox(-w / 2, -h / 2, 0, w, h, d),
                PartPose.offsetAndRotation(rnd.nextFloat() * 26 - 13, rnd.nextFloat() * 20 - 10, rnd.nextFloat() * 4 - 4, 0, 0, rnd.nextFloat() * 3));
        }

        // flowing robe
        for (int i = 0; i < 6; i++) {
            float x = -6 + (i % 3) * 6;
            float z = i < 3 ? -3 : 3;
            p2.addOrReplaceChild("skirt" + i, b(i % 2 == 0 ? BLACK : CLOUD).addBox(-2.2f, 0, -0.5f, 4.4f, 17 + (i % 3) * 3, 1),
                PartPose.offsetAndRotation(x, -22, z, z < 0 ? -0.18f : 0.18f, 0, (i % 3 - 1) * 0.12f));
        }

        // twelve arms radiating like a fan
        for (int i = 0; i < 12; i++) {
            float s = (i % 2 == 0) ? -1f : 1f;
            int k = i / 2;
            PartDefinition arm = p2.addOrReplaceChild("arm" + i, b(BLACK).addBox(-1.5f, 0, -1.5f, 3, 12, 3),
                PartPose.offsetAndRotation(s * 3.5f, -36f + k * 0.4f, 2f + (k % 2) * 1.4f, baseX(i), s * 0.05f * k, baseZ(i)));
            PartDefinition fore = arm.addOrReplaceChild("fore", b(BLACK).addBox(-2, 0, -2, 4, 10, 4), PartPose.offsetAndRotation(0, 12, 0, 0.15f, 0, 0));
            fore.addOrReplaceChild("band", b(RED).addBox(-2.6f, 7.5f, -2.6f, 5.2f, 1.8f, 5.2f), PartPose.ZERO);
            PartDefinition hand = fore.addOrReplaceChild("hand", b(BLACK).addBox(-2.5f, 0, -1.5f, 5, 5, 3), PartPose.offset(0, 10, 0));
            for (int f = 0; f < 3; f++)
                hand.addOrReplaceChild("f" + f, b(BLACK).addBox(-0.6f, 0, -0.6f, 1.2f, 8, 1.2f), PartPose.offsetAndRotation(-2 + f * 2f, 5, 0, 0.2f, 0, (f - 1) * 0.35f));
            hand.addOrReplaceChild("thumb", b(BLACK).addBox(-0.6f, 0, -0.6f, 1.2f, 6, 1.2f), PartPose.offsetAndRotation(s * 2.5f, 1, 0, 0.6f, 0, s * -0.9f));
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(ForgottenGuardianEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        int phase = e.getPhase();
        int state = e.getState();
        p0.visible = phase == 0;
        p1.visible = phase == 1;
        p2.visible = phase == 2;
        float yawR = yaw * Mth.DEG_TO_RAD, pitchR = pitch * Mth.DEG_TO_RAD;

        if (phase == 0) {
            float sw = Mth.cos(limbSwing * 0.5f) * 1.1f * limbSwingAmount;
            p0legL.xRot = sw;
            p0legR.xRot = -sw;
            p0armL.xRot = -sw * 0.8f;
            p0armR.xRot = sw * 0.8f;
            float headDown = 0;
            if (state == ForgottenGuardianEntity.S_TELE) {
                p0armL.xRot = p0armR.xRot = -2.5f + Mth.sin(age * 1.5f) * 0.08f;
                headDown = 0.35f;
            } else if (state == ForgottenGuardianEntity.S_DASH) {
                p0armL.xRot = p0armR.xRot = -1.3f;
                headDown = 0.5f;
            } else if (state == ForgottenGuardianEntity.S_STUN) {
                headDown = 0.6f;
                p0armL.xRot = p0armR.xRot = 0.2f;
            }
            p0head.yRot = yawR;
            p0head.xRot = pitchR + headDown;
        } else if (phase == 1) {
            float sw = Mth.cos(limbSwing * 0.4f) * 1.0f * limbSwingAmount;
            for (int i = 0; i < 4; i++) p1legs[i].xRot = (i % 2 == 0 ? sw : -sw);
            p1head.yRot = yawR;
            p1head.xRot = pitchR;
            p1jaw.xRot = 0.1f + Mth.sin(age * 0.1f) * 0.05f;
            if (state == ForgottenGuardianEntity.S_BREATH) p1jaw.xRot = 0.8f;
            if (state == ForgottenGuardianEntity.S_TELE || state == ForgottenGuardianEntity.S_DASH) p1head.xRot = 0.5f;
            p1.y = 24 + Mth.sin(age * 0.06f) * 0.8f;
        } else {
            float t = age * 0.07f;
            p2.y = 24 + Mth.sin(age * 0.05f) * 1.5f;
            p2head.yRot = yawR * 0.5f;
            clouds.zRot = Mth.sin(age * 0.02f) * 0.03f;
            cloudsLow.yRot = Mth.sin(age * 0.03f) * 0.15f;
            moon2.zRot = 0.785f + age * 0.01f;
            int cast = e.getCast();
            boolean charge = state == ForgottenGuardianEntity.S_ULT_CHARGE;
            boolean release = state == ForgottenGuardianEntity.S_ULT_RELEASE;
            boolean dying = state == ForgottenGuardianEntity.S_DYING;
            for (int i = 0; i < 12; i++) {
                float s = (i % 2 == 0) ? -1f : 1f;
                arms[i].zRot = baseZ(i) + Mth.sin(t + i * 0.7f) * 0.1f;
                arms[i].xRot = baseX(i) + Mth.cos(t * 0.9f + i) * 0.08f;
                fores[i].xRot = 0.15f + Mth.sin(t * 1.3f + i) * 0.15f;
                hands[i].xRot = Mth.sin(t * 1.6f + i * 0.5f) * 0.2f;
                if (charge) {
                    arms[i].zRot = -s * (2.7f + Mth.sin(age * 1.3f + i) * 0.05f);
                    arms[i].xRot = -0.35f;
                    fores[i].xRot = -0.2f;
                } else if (release) {
                    arms[i].zRot = baseZ(i) * 1.25f;
                    fores[i].xRot = 0.5f;
                } else if (dying) {
                    arms[i].zRot = baseZ(i) * 0.6f + Mth.sin(age * 0.3f + i) * 0.1f;
                    fores[i].xRot = 0.6f;
                }
                if (cast == i) {
                    arms[i].xRot = -1.55f;
                    arms[i].zRot = baseZ(i) * 0.25f;
                    fores[i].xRot = -0.3f;
                    hands[i].xRot = -0.2f;
                }
            }
            legL2.xRot = Mth.sin(age * 0.05f) * 0.06f;
            legR2.xRot = -0.55f + Mth.sin(age * 0.05f + 1) * 0.08f;
            shinR.xRot = 1.05f + Mth.sin(age * 0.05f) * 0.06f;
            for (int i = 0; i < 6; i++) {
                float base = i < 3 ? -0.18f : 0.18f;
                skirt[i].xRot = base + Mth.sin(age * 0.09f + i) * 0.1f;
                skirt[i].zRot = (i % 3 - 1) * 0.12f + Mth.cos(age * 0.07f + i) * 0.05f;
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float bl, float a) {
        root.render(ps, vc, light, overlay, r, g, bl, a);
    }
}
