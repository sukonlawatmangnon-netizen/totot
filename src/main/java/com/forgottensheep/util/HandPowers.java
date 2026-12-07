package com.forgottensheep.util;

import com.forgottensheep.entity.ForgottenGuardianEntity;
import com.forgottensheep.entity.GreatSheepEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * The Twelve Hands of the Forgotten Guardian.
 * Same code is used by the boss (targets = players) and by the player's Core item (targets = hostile mobs).
 */
public final class HandPowers {
    private HandPowers() {}

    public static final String[] NAMES = {
        "ฝ่ามืออัคคีนิรันดร์", "ฝ่ามือเหมันต์", "ฝ่ามืออัสนีบาต", "ฝ่ามือแรงโน้มถ่วง",
        "ฝ่ามือเน่าเปื่อย", "ฝ่ามือคลื่นศิลา", "ฝ่ามือพายุหมุน", "ฝ่ามืออเวจี",
        "ฝ่ามือโลหิต", "ฝ่ามือเรียกวิญญาณ", "ฝ่ามือรัศมีสวรรค์", "ฝ่ามือหยุดกาล"
    };
    public static final String[] LINES = {
        "ไฟแห่งป่าโบราณ... จงลุกไหม้!", "ความหนาวเหน็บของกาลเวลา จงกลืนกินเจ้า", "ฟ้าเองยังต้องก้มหัวให้ข้า!", "ทุกสิ่งต้องตกลงสู่ศูนย์กลางของข้า",
        "จงเน่าเปื่อยไปพร้อมความโลภ", "ผืนดินจำเจ้าได้... และมันไม่ให้อภัย", "พายุแห่งผู้ถูกลืม จงพัดพาเจ้าไป", "ความมืดไม่เคยลืมชื่อเจ้า",
        "เลือดของเจ้าคือบทเรียน", "ตื่นเถิด วิญญาณแห่งป่า!", "แสงสุดท้ายที่เจ้าจะได้เห็น", "ทุกสิ่ง... หยุดนิ่ง"
    };

    public static Component name(int i) {
        return Component.literal("§b✋ [" + (i + 1) + "/12] §f§l" + NAMES[i]);
    }

    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.95f, 0.1f, 0.25f), 2.2f);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.6f, 0.2f, 1f), 2.0f);

    /** Enemies of a player-caster: hostile mobs, or anything that is currently targeting the player. */
    public static List<LivingEntity> playerTargets(Player p, double r) {
        AABB box = p.getBoundingBox().inflate(r);
        return p.level().getEntitiesOfClass(LivingEntity.class, box, e ->
            e != p && e.isAlive() && !(e instanceof Player) && !(e instanceof GreatSheepEntity)
                && !(e instanceof TamableAnimal t && t.isOwnedBy(p))
                && (e instanceof Enemy || (e instanceof Mob m && m.getTarget() == p)));
    }

    private static void hit(LivingEntity caster, LivingEntity t, float dmg) {
        t.invulnerableTime = 0;
        t.hurt(caster.damageSources().indirectMagic(caster, caster), dmg);
    }

    public static void cast(int idx, LivingEntity caster, List<LivingEntity> targets, float dmg) {
        if (!(caster.level() instanceof ServerLevel sl)) return;
        Vec3 o = caster.position().add(0, caster.getBbHeight() * 0.6, 0);
        double sc = caster instanceof ForgottenGuardianEntity ? 3.0 : 1.0; // boss effects are bigger

        switch (idx) {
            case 0 -> { // Inferno
                Fx.burst(sl, ParticleTypes.FLAME, o, (int) (80 * sc), 0.5 * sc);
                Fx.sound(sl, o, SoundEvents.BLAZE_SHOOT, 3f, 0.6f);
                for (LivingEntity t : targets) {
                    Fx.column(sl, ParticleTypes.FLAME, t.position(), 7, 50);
                    Fx.column(sl, ParticleTypes.LAVA, t.position(), 4, 12);
                    Fx.ring(sl, ParticleTypes.SMALL_FLAME, t.getX(), t.getY() + 0.2, t.getZ(), 3, 40);
                    t.setSecondsOnFire(10);
                    hit(caster, t, dmg);
                }
            }
            case 1 -> { // Frost
                Fx.ringMoving(sl, ParticleTypes.SNOWFLAKE, o.x, o.y - 2, o.z, 1, (int) (60 * sc), 0.6);
                Fx.sound(sl, o, SoundEvents.PLAYER_HURT_FREEZE, 3f, 0.5f);
                for (LivingEntity t : targets) {
                    Fx.column(sl, ParticleTypes.SNOWFLAKE, t.position(), 5, 60);
                    t.setTicksFrozen(t.getTicksRequiredToFreeze() + 120);
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 2));
                    hit(caster, t, dmg);
                }
            }
            case 2 -> { // Thunder
                Fx.sound(sl, o, SoundEvents.LIGHTNING_BOLT_THUNDER, 6f, 0.8f);
                for (LivingEntity t : targets) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                    if (bolt != null) {
                        bolt.moveTo(Vec3.atBottomCenterOf(t.blockPosition()));
                        bolt.setVisualOnly(true);
                        sl.addFreshEntity(bolt);
                    }
                    Fx.burst(sl, ParticleTypes.ELECTRIC_SPARK, t.position().add(0, 1, 0), 60, 0.8);
                    hit(caster, t, dmg * 1.5f);
                }
            }
            case 3 -> { // Gravity
                Fx.converge(sl, ParticleTypes.REVERSE_PORTAL, o, 14 * sc, (int) (60 * sc));
                Fx.sound(sl, o, SoundEvents.ENDERMAN_TELEPORT, 3f, 0.4f);
                for (LivingEntity t : targets) {
                    Vec3 d = o.subtract(t.position()).normalize().scale(1.7);
                    t.setDeltaMovement(d.x, 0.45, d.z);
                    t.hurtMarked = true;
                    hit(caster, t, dmg * 0.7f);
                }
            }
            case 4 -> { // Decay
                Fx.burst(sl, ParticleTypes.SQUID_INK, o, (int) (60 * sc), 0.4 * sc);
                Fx.sound(sl, o, SoundEvents.WITHER_AMBIENT, 3f, 0.5f);
                for (LivingEntity t : targets) {
                    Fx.column(sl, ParticleTypes.SCULK_SOUL, t.position(), 4, 30);
                    Fx.ring(sl, ParticleTypes.SOUL, t.getX(), t.getY() + 0.3, t.getZ(), 2.5, 30);
                    t.addEffect(new MobEffectInstance(MobEffects.WITHER, 160, 2));
                    t.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 1));
                    hit(caster, t, dmg * 0.5f);
                }
            }
            case 5 -> { // Stone wave
                Fx.sound(sl, o, SoundEvents.GENERIC_EXPLODE, 3f, 0.5f);
                for (LivingEntity t : targets) {
                    Fx.burst(sl, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()), t.position().add(0, 0.5, 0), 120, 0.4);
                    Fx.ring(sl, ParticleTypes.CAMPFIRE_COSY_SMOKE, t.getX(), t.getY() + 0.2, t.getZ(), 2.5, 24);
                    t.setDeltaMovement(t.getDeltaMovement().add(0, 1.4, 0));
                    t.hurtMarked = true;
                    hit(caster, t, dmg);
                    if (caster instanceof ForgottenGuardianEntity)
                        Fx.destroyBox(sl, t.getBoundingBox().inflate(2, 1, 2).move(0, -1, 0), caster, 60);
                }
            }
            case 6 -> { // Tempest
                Fx.ringMoving(sl, ParticleTypes.CLOUD, o.x, o.y - 3, o.z, 2, (int) (90 * sc), 1.2);
                Fx.ringMoving(sl, ParticleTypes.POOF, o.x, o.y - 1, o.z, 2, (int) (60 * sc), 1.0);
                Fx.sound(sl, o, SoundEvents.ENDER_DRAGON_FLAP, 5f, 0.5f);
                for (LivingEntity t : targets) {
                    Vec3 d = t.position().subtract(o).multiply(1, 0, 1).normalize().scale(2.2);
                    t.setDeltaMovement(d.x, 0.7, d.z);
                    t.hurtMarked = true;
                    hit(caster, t, dmg * 0.8f);
                }
            }
            case 7 -> { // Void step
                Fx.sound(sl, o, SoundEvents.ENDERMAN_TELEPORT, 3f, 0.3f);
                Fx.burst(sl, ParticleTypes.REVERSE_PORTAL, o, (int) (80 * sc), 0.6);
                if (!targets.isEmpty()) {
                    LivingEntity t = targets.get(0);
                    Vec3 back = t.getLookAngle().multiply(1, 0, 1).normalize().scale(-4 * Math.max(1, sc * 0.7));
                    caster.teleportTo(t.getX() + back.x, t.getY() + (caster instanceof ForgottenGuardianEntity ? 2 : 0), t.getZ() + back.z);
                    Fx.burst(sl, ParticleTypes.PORTAL, caster.position().add(0, 1, 0), (int) (80 * sc), 0.6);
                }
                for (LivingEntity t : targets) {
                    Fx.burst(sl, VIOLET, t.position().add(0, 1, 0), 40, 0.3);
                    hit(caster, t, dmg * 1.2f);
                }
            }
            case 8 -> { // Blood drain
                float healed = 0;
                Fx.sound(sl, o, SoundEvents.WARDEN_HEARTBEAT, 4f, 0.6f);
                for (LivingEntity t : targets) {
                    Fx.line(sl, RED, t.position().add(0, 1, 0), o, 0.5);
                    Fx.burst(sl, ParticleTypes.CRIMSON_SPORE, t.position().add(0, 1, 0), 40, 0.3);
                    hit(caster, t, dmg);
                    healed += dmg * 0.6f;
                }
                if (healed > 0) caster.heal(caster instanceof ForgottenGuardianEntity ? healed * 8 : healed);
            }
            case 9 -> { // Summon spirits
                Fx.burst(sl, ParticleTypes.SOUL_FIRE_FLAME, o, (int) (60 * sc), 0.5);
                Fx.sound(sl, o, SoundEvents.EVOKER_PREPARE_SUMMON, 4f, 0.5f);
                if (caster instanceof Mob boss) {
                    long existing = sl.getEntitiesOfClass(Vex.class, caster.getBoundingBox().inflate(60)).size();
                    for (int i = 0; i < 4 && existing + i < 14; i++) {
                        Vex vex = EntityType.VEX.create(sl);
                        if (vex == null) continue;
                        vex.moveTo(o.x + sl.random.nextGaussian() * 4, o.y - 4, o.z + sl.random.nextGaussian() * 4, 0, 0);
                        vex.setOwner(boss);
                        vex.setBoundOrigin(caster.blockPosition());
                        vex.setLimitedLife(20 * 40);
                        if (boss.getTarget() != null) vex.setTarget(boss.getTarget());
                        sl.addFreshEntity(vex);
                    }
                } else if (caster instanceof Player pl) {
                    for (int i = 0; i < 3; i++) {
                        Wolf w = EntityType.WOLF.create(sl);
                        if (w == null) continue;
                        w.moveTo(pl.getX() + sl.random.nextGaussian() * 2, pl.getY(), pl.getZ() + sl.random.nextGaussian() * 2, 0, 0);
                        w.tame(pl);
                        w.setCustomName(Component.literal("§b✦ วิญญาณหมาป่า"));
                        w.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 6));
                        w.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3));
                        w.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2));
                        w.getPersistentData().putLong("FSExpire", sl.getGameTime() + 600);
                        sl.addFreshEntity(w);
                        if (!targets.isEmpty()) w.setTarget(targets.get(0));
                    }
                }
            }
            case 10 -> { // Radiant beam
                Fx.sound(sl, o, SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.8f);
                for (LivingEntity t : targets) {
                    Vec3 to = t.getEyePosition();
                    Fx.line(sl, ParticleTypes.END_ROD, o, to, 0.4);
                    Fx.line(sl, new DustParticleOptions(new Vector3f(1f, 0.95f, 0.6f), 2.5f), o, to, 0.9);
                    Fx.burst(sl, ParticleTypes.FLASH, to, 1, 0);
                    Fx.burst(sl, ParticleTypes.END_ROD, to, 60, 0.5);
                    hit(caster, t, dmg * 1.6f);
                }
            }
            default -> { // 11: Chrono lock
                Fx.ringMoving(sl, ParticleTypes.GLOW, o.x, o.y - 2, o.z, 1, (int) (80 * sc), 0.7);
                Fx.sound(sl, o, SoundEvents.BEACON_DEACTIVATE, 4f, 0.5f);
                for (LivingEntity t : targets) {
                    Fx.column(sl, ParticleTypes.ENCHANT, t.position(), 4, 60);
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 4));
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 2));
                    t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 2));
                    hit(caster, t, dmg * 0.4f);
                }
            }
        }
    }
}
