package com.forgottensheep.item;

import com.forgottensheep.entity.ForgottenGuardianEntity;
import com.forgottensheep.entity.GreatSheepEntity;
import com.forgottensheep.util.Fx;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * ดาบผู้ถูกเลือก
 *  - 60 attack damage, fast swing, unbreakable
 *  - Every hit adds a 700-damage "judgement" strike on anything that is not the Forgotten One or a player
 *    (a Warden has 500 HP -> one hit)
 *  - Right click: Judgement Wave, a piercing energy slash
 */
public class ChosenSwordItem extends SwordItem {
    private static final Tier TIER = new Tier() {
        @Override public int getUses() { return 0; }
        @Override public float getSpeed() { return 14f; }
        @Override public float getAttackDamageBonus() { return 59f; }
        @Override public int getLevel() { return 5; }
        @Override public int getEnchantmentValue() { return 30; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    };

    public ChosenSwordItem() {
        super(TIER, 0, -1.6f, new Properties().rarity(Rarity.EPIC).fireResistant().stacksTo(1));
    }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel sl) {
            Vec3 c = target.position().add(0, target.getBbHeight() * 0.5, 0);
            Fx.burst(sl, ParticleTypes.END_ROD, c, 50, 0.5);
            Fx.burst(sl, ParticleTypes.SWEEP_ATTACK, c, 3, 0.1);
            Fx.burst(sl, new DustParticleOptions(new Vector3f(1f, 0.8f, 0.2f), 2f), c, 30, 0.4);
            if (!(target instanceof ForgottenGuardianEntity) && !(target instanceof Player)) {
                target.invulnerableTime = 0;
                target.hurt(attacker.damageSources().indirectMagic(attacker, attacker), 700f);
                Fx.burst(sl, ParticleTypes.FLASH, c, 1, 0);
            }
            attacker.heal(2f);
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (p.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(st);
        if (level instanceof ServerLevel sl) {
            p.getCooldowns().addCooldown(this, 80);
            Vec3 look = p.getLookAngle();
            Vec3 start = p.getEyePosition().add(look.scale(1.0));
            for (int i = 0; i < 44; i++) {
                Vec3 pt = start.add(look.scale(i * 0.85));
                Fx.p(sl, ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 3, 0.4, 0.4, 0.4, 0.02);
                if (i % 2 == 0) Fx.p(sl, ParticleTypes.SWEEP_ATTACK, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
                if (i % 3 == 0) Fx.p(sl, new DustParticleOptions(new Vector3f(1f, 0.75f, 0.15f), 2.4f), pt.x, pt.y, pt.z, 6, 0.6, 0.6, 0.6, 0);
            }
            Fx.sound(sl, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 2f, 1.4f);
            Fx.sound(sl, p.position(), SoundEvents.TRIDENT_THUNDER, 2f, 1.5f);
            var box = new net.minecraft.world.phys.AABB(start, start.add(look.scale(38))).inflate(3);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, e ->
                e != p && !(e instanceof Player) && !(e instanceof ForgottenGuardianEntity) && !(e instanceof GreatSheepEntity)
                    && !(e instanceof TamableAnimal t && t.isOwnedBy(p)))) {
                e.invulnerableTime = 0;
                e.hurt(p.damageSources().indirectMagic(p, p), 200f);
            }
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("§6§oดาบที่เลือกผู้ถือ... มิใช่ผู้ถือเลือกดาบ"));
        tip.add(Component.literal("§c ⚔ ดาเมจ 60 ไม่มีวันพัง"));
        tip.add(Component.literal("§e ✦ ทุกการฟันเพิ่ม 700 ดาเมจ (วาร์เดนตายในดาบเดียว)"));
        tip.add(Component.literal("§b ☄ คลิกขวา: คลื่นดาบพิพากษา (คูลดาวน์ 4 วิ)"));
        tip.add(Component.literal("§8 ใช้กับ 'ผู้ยิ่งใหญ่ที่ถูกลืม' ได้ผลดีที่สุดในบรรดาอาวุธทั้งหมด"));
    }
}
