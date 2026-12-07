package com.forgottensheep.event;

import com.forgottensheep.ForgottenSheepMod;
import com.forgottensheep.entity.GreatSheepEntity;
import com.forgottensheep.item.FutureArmorItem;
import com.forgottensheep.item.HeroArmorItem;
import com.forgottensheep.util.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Set bonuses for เกราะของวีรบุรุษ and เกราะจากอนาคต (flight, energy burst, damage). */
@Mod.EventBusSubscriber(modid = ForgottenSheepMod.MODID)
public class ArmorEvents {

    public static boolean full(Player p, Class<? extends ArmorItem> c) {
        for (ItemStack s : p.getInventory().armor) if (!c.isInstance(s.getItem())) return false;
        return true;
    }

    private static void eff(Player p, MobEffect e, int amp, int dur) {
        p.addEffect(new MobEffectInstance(e, dur, amp, true, false, true));
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) return;
        Player p = e.player;
        boolean hero = full(p, HeroArmorItem.class);
        boolean future = full(p, FutureArmorItem.class);

        if (p.tickCount % 20 == 0) {
            if (hero) {
                eff(p, MobEffects.HEALTH_BOOST, 9, 400);
                eff(p, MobEffects.REGENERATION, 2, 400);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 2, 400);
                eff(p, MobEffects.DAMAGE_BOOST, 4, 400);
                eff(p, MobEffects.MOVEMENT_SPEED, 2, 400);
                eff(p, MobEffects.JUMP, 2, 400);
                eff(p, MobEffects.DIG_SPEED, 3, 400);
                eff(p, MobEffects.NIGHT_VISION, 0, 600);
                eff(p, MobEffects.FIRE_RESISTANCE, 0, 400);
                eff(p, MobEffects.WATER_BREATHING, 0, 400);
                eff(p, MobEffects.DOLPHINS_GRACE, 2, 400);
                eff(p, MobEffects.ABSORPTION, 4, 400);
            }
            if (future) {
                eff(p, MobEffects.HEALTH_BOOST, 14, 400);
                eff(p, MobEffects.REGENERATION, 3, 400);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 3, 400);
                eff(p, MobEffects.DAMAGE_BOOST, 5, 400);
                eff(p, MobEffects.MOVEMENT_SPEED, 3, 400);
                eff(p, MobEffects.JUMP, 3, 400);
                eff(p, MobEffects.DIG_SPEED, 4, 400);
                eff(p, MobEffects.NIGHT_VISION, 0, 600);
                eff(p, MobEffects.FIRE_RESISTANCE, 0, 400);
                eff(p, MobEffects.WATER_BREATHING, 0, 400);
                eff(p, MobEffects.DOLPHINS_GRACE, 3, 400);
                eff(p, MobEffects.ABSORPTION, 9, 400);
            }
        }

        // flight
        CompoundTag t = p.getPersistentData();
        if (future) {
            if (!p.getAbilities().mayfly) {
                p.getAbilities().mayfly = true;
                p.getAbilities().setFlyingSpeed(0.1f);
                p.onUpdateAbilities();
            }
            t.putBoolean("FSFly", true);
            if (p.getAbilities().flying && p.tickCount % 3 == 0 && p.level() instanceof ServerLevel sl)
                Fx.p(sl, ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(), 3, 0.2, 0.05, 0.2, 0.02);
        } else if (t.getBoolean("FSFly")) {
            t.putBoolean("FSFly", false);
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
                p.getAbilities().setFlyingSpeed(0.05f);
                p.onUpdateAbilities();
            }
        }

        // energy burst: hold sneak
        if (future) {
            if (p.isShiftKeyDown()) {
                int c = t.getInt("FSCharge") + 1;
                t.putInt("FSCharge", c);
                if (p.level() instanceof ServerLevel sl) {
                    if (c % 4 == 0 && c <= 40) Fx.converge(sl, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 5, 10);
                    if (c == 40 && p.level().getGameTime() > t.getLong("FSBurstCd")) {
                        t.putLong("FSBurstCd", p.level().getGameTime() + 100);
                        burst(sl, p);
                    }
                }
            } else {
                t.putInt("FSCharge", 0);
            }
        }
    }

    private static void burst(ServerLevel sl, Player p) {
        Vec3 c = p.position();
        for (int r = 2; r <= 14; r += 3) {
            Fx.ringMoving(sl, ParticleTypes.END_ROD, c.x, c.y + 0.5, c.z, r * 0.3, r * 6, 0.7);
            Fx.ring(sl, ParticleTypes.GLOW, c.x, c.y + 1, c.z, r, r * 4);
        }
        Fx.burst(sl, ParticleTypes.FLASH, c.add(0, 1, 0), 1, 0);
        Fx.sound(sl, c, SoundEvents.BEACON_POWER_SELECT, 3f, 1.6f);
        Fx.sound(sl, c, SoundEvents.WARDEN_SONIC_BOOM, 2f, 1.5f);
        p.displayClientMessage(Component.literal("§b⚡ คลื่นพลังแห่งอนาคต!"), true);
        for (LivingEntity en : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(14),
            en -> en != p && en.isAlive() && en instanceof Enemy && !(en instanceof GreatSheepEntity))) {
            Vec3 d = en.position().subtract(c).multiply(1, 0, 1).normalize();
            en.invulnerableTime = 0;
            en.hurt(p.damageSources().indirectMagic(p, p), 40f);
            en.setDeltaMovement(d.x * 2.0, 0.8, d.z * 2.0);
            en.hurtMarked = true;
        }
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof Player a && full(a, FutureArmorItem.class)) {
            e.setAmount(e.getAmount() * 1.5f + 6f);
        }
        if (e.getEntity() instanceof Player v && (full(v, HeroArmorItem.class) || full(v, FutureArmorItem.class))) {
            if (e.getSource().is(DamageTypes.FALL)) e.setCanceled(true);
            else e.setAmount(e.getAmount() * 0.5f);
        }
    }

    @SubscribeEvent
    public static void arrowBoost(LivingHurtEvent e) {
        if (e.getSource().getDirectEntity() != null && e.getSource().getDirectEntity().getTags().contains("fs_chosen")
            && !(e.getEntity() instanceof Player)
            && !(e.getEntity() instanceof com.forgottensheep.entity.ForgottenGuardianEntity)) {
            e.setAmount(e.getAmount() * 10f); // Chosen Bow: x10 vs everything but the Forgotten One
        }
    }
}
