package com.forgottensheep.entity;

import com.forgottensheep.Config;
import com.forgottensheep.ForgottenSheepMod;
import com.forgottensheep.data.GreatSheepData;
import com.forgottensheep.item.ChosenBowItem;
import com.forgottensheep.item.ChosenSwordItem;
import com.forgottensheep.item.FutureArmorItem;
import com.forgottensheep.util.Fx;
import com.forgottensheep.util.HandPowers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import org.joml.Vector3f;

import java.util.*;

/**
 * ผู้ยิ่งใหญ่ที่ถูกลืม - The Forgotten One.
 *   Phase 0: Golem-shaped grey sheep (600 HP). Slow, one move: telegraphed charge that can be dodged.
 *   Phase 1: ผู้พิทักษ์โบราณ - legendary sheep bigger than the Ender Dragon (1200 HP). Charge / stomp / fire breath.
 *   Phase 2: True form - the 12-handed Guardian (8000 HP, regen, reduced damage from normal weapons). Hand powers + ultimate.
 * HP is tracked by the mod itself ("bossHp") so it is not limited by vanilla's 1024 max-health cap.
 */
public class ForgottenGuardianEntity extends Monster {
    public static final int S_IDLE = 0, S_TELE = 1, S_DASH = 2, S_STUN = 3, S_TRANSFORM = 4, S_ULT_CHARGE = 5,
        S_ULT_RELEASE = 6, S_CAST = 7, S_DYING = 8, S_INTRO = 9, S_STOMP = 10, S_BREATH = 11;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(ForgottenGuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(ForgottenGuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(ForgottenGuardianEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.literal("..."), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_12);

    private float bossHp = Config.BOSS_HP[0];
    private int stateTicks, cooldown = 60, regenDelay, ultCooldown = 1100, ultMask, castPower, nextPhase, lastBarName;
    private Vec3 dashDir = Vec3.ZERO;
    private final Set<UUID> aggressors = new HashSet<>();
    private final Set<UUID> hitSet = new HashSet<>();
    private double groundY;

    /** client only */
    public float visualScale = -1f;

    public ForgottenGuardianEntity(EntityType<? extends ForgottenGuardianEntity> type, Level level) {
        super(type, level);
        this.xpReward = 1000;
        this.setPersistenceRequired();
        this.bossEvent.setVisible(true);
        updateBar();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 1000.0)
            .add(Attributes.MOVEMENT_SPEED, 0.22)
            .add(Attributes.ATTACK_DAMAGE, 30.0)
            .add(Attributes.FOLLOW_RANGE, 96.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.ARMOR, 20.0);
    }

    // ------------------------------------------------------------ synced data

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, 0);
        entityData.define(STATE, S_IDLE);
        entityData.define(CAST, -1);
    }

    public int getPhase() { return entityData.get(PHASE); }
    public int getState() { return entityData.get(STATE); }
    public int getCast() { return entityData.get(CAST); }

    private void enter(int s) {
        entityData.set(STATE, s);
        stateTicks = 0;
    }

    public static float targetScale(int phase) {
        return switch (phase) { case 1 -> 8f; case 2 -> 8f; default -> 1.3f; };
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (getPhase()) {
            case 1 -> EntityDimensions.fixed(12f, 18f);
            case 2 -> EntityDimensions.fixed(8f, 24f);
            default -> EntityDimensions.fixed(1.6f, 3.0f);
        };
    }

    @Override protected float getStandingEyeHeight(Pose pose, EntityDimensions d) { return d.height * 0.85f; }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key)) {
            refreshDimensions();
            if (level().isClientSide) visualScale = targetScale(getPhase()) * 0.4f; // grows into the new form
        }
    }

    private void applyPhaseFlags(int p) {
        setNoGravity(p >= 1);
        this.noPhysics = p >= 1;
    }

    private void setPhase(int p) {
        entityData.set(PHASE, p);
        bossHp = Config.BOSS_HP[p];
        applyPhaseFlags(p);
        refreshDimensions();
        updateBar();
    }

    /** /forgottensheep phase <n> */
    public void debugSetPhase(int p) {
        setPhase(p);
        enter(S_IDLE);
        cooldown = 40;
    }

    public void startIntro() { enter(S_INTRO); }

    public static ForgottenGuardianEntity spawn(ServerLevel sl, Vec3 pos) {
        ForgottenGuardianEntity b = ForgottenSheepMod.GUARDIAN.get().create(sl);
        if (b == null) return null;
        b.moveTo(pos.x, pos.y, pos.z, 0f, 0f);
        b.startIntro();
        sl.addFreshEntity(b);
        return b;
    }

    // ------------------------------------------------------------ boss bar

    private float maxHp() { return Config.BOSS_HP[Mth.clamp(getPhase(), 0, 2)]; }

    private void updateBar() {
        int p = Mth.clamp(getPhase(), 0, 2);
        bossEvent.setProgress(Mth.clamp(bossHp / Config.BOSS_HP[p], 0f, 1f));
        String hp = " §7(" + (int) Math.max(0, bossHp) + "/" + (int) Config.BOSS_HP[p] + ")";
        switch (p) {
            case 0 -> {
                bossEvent.setColor(BossEvent.BossBarColor.RED);
                bossEvent.setName(Component.literal("§8§m  §r §4§l⚔ §c§lผู้ยิ่งใหญ่ที่ถูกลืม §4§l⚔ §8§m  §r §7ร่างที่ ๑ · โกเล็มขนเทา" + hp));
                bossEvent.setDarkenScreen(false);
                bossEvent.setCreateWorldFog(false);
            }
            case 1 -> {
                bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
                bossEvent.setName(Component.literal("§8§m  §r §5§l❖ §d§lผู้พิทักษ์โบราณ §5§l❖ §8§m  §r §7ร่างที่ ๒ · แกะในตำนาน" + hp));
                bossEvent.setDarkenScreen(true);
                bossEvent.setCreateWorldFog(false);
            }
            default -> {
                bossEvent.setColor(BossEvent.BossBarColor.WHITE);
                bossEvent.setName(Component.literal("§8§m   §r §f§l☾ §b§lผู้ยิ่งใหญ่ที่ถูกลืม §f§l· §c§lผู้พิทักษ์สิบสองกร §f§l☽ §8§m   §r" + hp));
                bossEvent.setDarkenScreen(true);
                bossEvent.setCreateWorldFog(true);
            }
        }
    }

    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bossEvent.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bossEvent.removePlayer(p); }

    // ------------------------------------------------------------ damage

    private boolean isChosenAttack(DamageSource src) {
        if (src.getDirectEntity() instanceof AbstractArrow a && a.getTags().contains(ChosenBowItem.ARROW_TAG)) return true;
        return src.getEntity() instanceof LivingEntity le && src.getDirectEntity() == le && le.getMainHandItem().getItem() instanceof ChosenSwordItem;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide) return false;
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount); // /kill, void
        int st = getState();
        Entity attacker = src.getEntity();
        if (attacker == null || attacker == this || attacker instanceof Vex || attacker instanceof GreatSheepEntity) return false;
        if (attacker instanceof LivingEntity le) aggressors.add(le.getUUID());
        ServerLevel sl = (ServerLevel) level();
        Vec3 c = position().add(0, getBbHeight() * 0.5, 0);
        if (st == S_TRANSFORM || st == S_INTRO || st == S_DYING) {
            Fx.burst(sl, ParticleTypes.ENCHANTED_HIT, c, 6, 0.4);
            return false;
        }
        int p = Mth.clamp(getPhase(), 0, 2);
        float mult = isChosenAttack(src) ? Config.CHOSEN_MULT[p] : Config.NORMAL_MULT[p];
        if (attacker instanceof Player pl) {
            boolean future = true;
            for (ItemStack s : pl.getInventory().armor) if (!(s.getItem() instanceof FutureArmorItem)) future = false;
            if (future) mult *= 1.3f;
        }
        float dmg = Math.min(amount * mult, Config.MAX_HIT);
        bossHp -= dmg;
        regenDelay = 200;
        Fx.p(sl, ParticleTypes.DAMAGE_INDICATOR, c.x, c.y, c.z, 4, 1.5, 1.5, 1.5, 0.1);
        Fx.p(sl, ParticleTypes.CRIT, c.x, c.y, c.z, 6, 1.5, 1.5, 1.5, 0.2);
        Fx.sound(sl, c, SoundEvents.ANVIL_LAND, 0.4f, 0.5f);
        if (bossHp <= 0) onDepleted();
        updateBar();
        return true;
    }

    @Override
    public void heal(float amount) {
        if (level().isClientSide) { super.heal(amount); return; }
        bossHp = Math.min(maxHp(), bossHp + amount);
    }

    private void onDepleted() {
        int p = getPhase();
        bossHp = 1f;
        hitSet.clear();
        if (p < 2) {
            nextPhase = p + 1;
            enter(S_TRANSFORM);
        } else {
            enter(S_DYING);
        }
    }

    // ------------------------------------------------------------ dialogue helpers

    private void say(String line) {
        Fx.message((ServerLevel) level(), position(), 160,
            Component.literal("§8⟦§4§lผู้ยิ่งใหญ่ที่ถูกลืม§8⟧ §f§o" + line));
    }

    private void title(String t, String sub) {
        Fx.title((ServerLevel) level(), position(), 160, Component.literal(t), Component.literal(sub));
    }

    private void lightning(Vec3 pos) {
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(level());
        if (b != null) {
            b.moveTo(pos);
            b.setVisualOnly(true);
            level().addFreshEntity(b);
        }
    }

    // ------------------------------------------------------------ main AI

    private boolean validPlayer(Player p) { return p.isAlive() && !p.isSpectator(); }

    private LivingEntity pickTarget() {
        ServerLevel sl = (ServerLevel) level();
        LivingEntity best = null;
        double bd = 96 * 96;
        for (ServerPlayer p : sl.players()) {
            if (!validPlayer(p)) continue;
            double d = p.distanceToSqr(this);
            if (d < bd) { bd = d; best = p; }
        }
        for (UUID id : aggressors) {
            if (sl.getEntity(id) instanceof LivingEntity le && le.isAlive() && !(le instanceof Player)) {
                double d = le.distanceToSqr(this);
                if (d < bd) { bd = d; best = le; }
            }
        }
        setTarget(best);
        return best;
    }

    private List<LivingEntity> enemies(double r) {
        ServerLevel sl = (ServerLevel) level();
        List<LivingEntity> out = new ArrayList<>();
        for (ServerPlayer p : sl.players()) if (validPlayer(p) && p.distanceToSqr(this) < r * r) out.add(p);
        for (UUID id : aggressors) {
            if (sl.getEntity(id) instanceof LivingEntity le && le.isAlive() && !(le instanceof Player) && le.distanceToSqr(this) < r * r) out.add(le);
        }
        return out;
    }

    private void face(Vec3 dir) {
        if (dir.horizontalDistanceSqr() < 1e-4) return;
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * 57.2957795) - 90f;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    private void hover(LivingEntity t, double speed, double dist, double height) {
        Vec3 away = position().subtract(t.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1e-4) away = new Vec3(1, 0, 0);
        away = away.normalize();
        Vec3 goal = t.position().add(away.scale(dist)).add(0, height, 0);
        Vec3 d = goal.subtract(position());
        double len = d.length();
        setDeltaMovement(len < 0.5 ? Vec3.ZERO : d.scale(Math.min(speed, len * 0.2) / len));
        face(t.position().subtract(position()));
    }

    private double groundAt(ServerLevel sl, Vec3 p) {
        return sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(p.x), Mth.floor(p.z));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            float target = targetScale(getPhase());
            if (visualScale < 0) visualScale = target;
            else visualScale += (target - visualScale) * 0.06f;
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        int phase = getPhase();
        int state = getState();
        stateTicks++;
        if (tickCount % 5 == 0) updateBar();

        boolean locked = state == S_DYING || state == S_TRANSFORM || state == S_INTRO;
        if (!locked) {
            if (regenDelay > 0) regenDelay--;
            else if (bossHp < maxHp()) bossHp = Math.min(maxHp(), bossHp + Config.REGEN_PER_SEC[phase] / 20f);
        }

        if (tickCount % 4 == 0) ambientFx(sl, phase);
        if (phase >= 1 && tickCount % 200 == 0) Fx.sound(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 6f, 0.55f);
        if (phase >= 1 && state != S_INTRO && tickCount % 5 == 0) hostileAnimals(sl);
        if (phase == 2 && state != S_INTRO && state != S_DYING && tickCount % 3 == 0) terraform(sl);

        switch (state) {
            case S_INTRO -> introTick(sl);
            case S_IDLE -> idleTick(sl, phase);
            case S_TELE -> teleTick(sl, phase);
            case S_DASH -> dashTick(sl, phase);
            case S_STUN -> stunTick(sl, phase);
            case S_STOMP -> stompTick(sl);
            case S_BREATH -> breathTick(sl);
            case S_CAST -> castTick(sl);
            case S_ULT_CHARGE -> ultChargeTick(sl);
            case S_ULT_RELEASE -> ultReleaseTick(sl);
            case S_TRANSFORM -> transformTick(sl);
            case S_DYING -> dyingTick(sl);
            default -> { }
        }
    }

    private void ambientFx(ServerLevel sl, int phase) {
        Vec3 c = position().add(0, getBbHeight() * 0.5, 0);
        double s = getBbWidth() * 0.5;
        if (phase == 0) {
            Fx.p(sl, ParticleTypes.ENCHANT, c.x, c.y, c.z, 3, s, 1, s, 0.1);
        } else if (phase == 1) {
            Fx.p(sl, ParticleTypes.DRAGON_BREATH, c.x, c.y - 3, c.z, 8, s, 4, s, 0.02);
            Fx.p(sl, ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 4, s, 5, s, 0.02);
        } else {
            Fx.p(sl, ParticleTypes.CLOUD, c.x, c.y, c.z + 0, 10, s * 2.2, 8, s * 2.2, 0.01);
            Fx.p(sl, ParticleTypes.END_ROD, c.x, c.y, c.z, 6, s * 2, 9, s * 2, 0.03);
            Fx.p(sl, ParticleTypes.SOUL_FIRE_FLAME, c.x, getY(), c.z, 6, s, 1, s, 0.04);
            Fx.p(sl, new DustParticleOptions(new Vector3f(0.9f, 0.1f, 0.3f), 2.5f), c.x, c.y, c.z, 4, s * 2, 7, s * 2, 0);
        }
    }

    // ---------------------------------------------------------------- intro

    private void introTick(ServerLevel sl) {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        Vec3 c = position().add(0, 1.5, 0);
        Fx.p(sl, ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 6, 1.5, 1.5, 1.5, 0.3);
        Fx.p(sl, ParticleTypes.CLOUD, c.x, c.y - 1, c.z, 4, 1.5, 0.3, 1.5, 0.05);
        switch (stateTicks) {
            case 1 -> {
                lightning(position());
                Fx.sound(sl, position(), SoundEvents.ELDER_GUARDIAN_CURSE, 8f, 0.5f);
                title("§7ความไว้ใจ...", "§8แตกสลายลงแล้ว");
                say("ข้าอยู่เคียงข้างเจ้ามาตลอด... ตลอดเวลาที่เจ้าหลงลืมข้า");
            }
            case 50 -> { lightning(position().add(4, 0, 3)); say("แต่เจ้ากลับยกดาบขึ้นมา... ครั้งแล้วครั้งเล่า"); }
            case 100 -> {
                lightning(position().add(-4, 0, -3));
                Fx.sound(sl, position(), SoundEvents.WITHER_SPAWN, 8f, 0.6f);
                say("ข้าจะไม่ทนอีกต่อไป!");
            }
            case 140 -> {
                Fx.burst(sl, ParticleTypes.EXPLOSION_EMITTER, c, 3, 0);
                Fx.burst(sl, ParticleTypes.FLASH, c, 1, 0);
                Fx.sound(sl, position(), SoundEvents.GENERIC_EXPLODE, 6f, 0.6f);
                title("§4§lผู้ยิ่งใหญ่ที่ถูกลืม", "§7ผู้พิทักษ์ป่าโบราณตื่นขึ้นแล้ว");
                say("จงจดจำชื่อของข้า... ผู้ยิ่งใหญ่ที่ถูกลืม!");
            }
            case 170 -> { enter(S_IDLE); cooldown = 50; }
            default -> { }
        }
    }

    // ---------------------------------------------------------------- idle & attack selection

    private void idleTick(ServerLevel sl, int phase) {
        LivingEntity t = pickTarget();
        if (t == null) {
            if (phase == 0) getNavigation().stop(); else setDeltaMovement(getDeltaMovement().scale(0.8));
            return;
        }
        double dist = distanceTo(t);
        if (phase == 0) {
            getNavigation().moveTo(t, 0.8);
            getLookControl().setLookAt(t, 30, 30);
        } else if (phase == 1) {
            hover(t, 0.55, 14, 3);
        } else {
            hover(t, 1.1, 10, 2);
        }
        if (phase == 2) {
            ultCooldown--;
            float frac = bossHp / maxHp();
            int bit = frac < 0.12f ? 4 : frac < 0.33f ? 2 : frac < 0.66f ? 1 : 0;
            boolean thresholdUlt = bit != 0 && (ultMask & bit) == 0;
            if (thresholdUlt || ultCooldown <= 0) {
                ultMask |= bit;
                startUltimate();
                return;
            }
        }
        if (--cooldown > 0) return;
        if (phase == 0) {
            if (dist < 40) startDash(t);
        } else if (phase == 1) {
            switch (random.nextInt(3)) {
                case 0 -> startDash(t);
                case 1 -> enter(S_STOMP);
                default -> { enter(S_BREATH); }
            }
        } else {
            castPower = random.nextInt(12);
            entityData.set(CAST, castPower);
            enter(S_CAST);
            Fx.sound(sl, position(), SoundEvents.BEACON_POWER_SELECT, 5f, 0.6f);
        }
    }

    // ---------------------------------------------------------------- dash (phase 0 & 1)

    private void startDash(LivingEntity t) {
        Vec3 d = t.position().subtract(position());
        dashDir = (getPhase() == 0 ? d.multiply(1, 0, 1) : d).normalize();
        hitSet.clear();
        enter(S_TELE);
    }

    private void teleTick(ServerLevel sl, int phase) {
        int dur = phase == 0 ? 36 : 28;
        setDeltaMovement(phase == 0 ? new Vec3(0, getDeltaMovement().y, 0) : Vec3.ZERO);
        getNavigation().stop();
        LivingEntity t = getTarget();
        // aim follows the target for the first 60% of the wind-up, then locks -> the player can sidestep it
        if (t != null && stateTicks < dur * 0.6) {
            Vec3 d = t.position().subtract(position());
            dashDir = (phase == 0 ? d.multiply(1, 0, 1) : d).normalize();
        }
        face(dashDir);
        Vec3 from = position().add(0, getBbHeight() * 0.3, 0);
        DustParticleOptions warn = new DustParticleOptions(new Vector3f(1f, 0.1f, 0.1f), 2f);
        for (double i = 2; i < (phase == 0 ? 22 : 50); i += 1.5) {
            Vec3 pt = from.add(dashDir.scale(i));
            Fx.p(sl, warn, pt.x, pt.y, pt.z, 1, 0.1, 0.1, 0.1, 0);
        }
        if (stateTicks % 6 == 0) Fx.sound(sl, position(), SoundEvents.IRON_GOLEM_ATTACK, 2.5f, 0.5f);
        Fx.p(sl, ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.2, getZ(), 6, getBbWidth() * 0.5, 0.1, getBbWidth() * 0.5, 0.02);
        if (stateTicks >= dur) {
            enter(S_DASH);
            Fx.sound(sl, position(), SoundEvents.RAVAGER_ROAR, 4f, 0.5f);
        }
    }

    private void dashTick(ServerLevel sl, int phase) {
        double speed = phase == 0 ? 1.15 : 2.2;
        int dur = phase == 0 ? 20 : 24;
        Vec3 v = dashDir.scale(speed);
        setDeltaMovement(phase == 0 ? new Vec3(v.x, getDeltaMovement().y, v.z) : v);
        face(dashDir);
        AABB hit = getBoundingBox().inflate(phase == 0 ? 0.6 : 2.0);
        float dmg = phase == 0 ? 28f : 40f;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, hit, e -> e != this && !(e instanceof Vex) && !(e instanceof GreatSheepEntity))) {
            if (hitSet.add(e.getUUID())) {
                e.hurt(damageSources().mobAttack(this), dmg);
                e.setDeltaMovement(dashDir.x * 2.6, 0.7, dashDir.z * 2.6);
                e.hurtMarked = true;
                Fx.burst(sl, ParticleTypes.EXPLOSION, e.position().add(0, 1, 0), 2, 0);
                Fx.sound(sl, e.position(), SoundEvents.IRON_GOLEM_ATTACK, 3f, 0.6f);
            }
        }
        Fx.destroyBox(sl, getBoundingBox().inflate(0.3).move(dashDir.scale(1.2)), this, phase == 0 ? 120 : 900);
        Fx.p(sl, ParticleTypes.CLOUD, getX(), getY() + 0.3, getZ(), 12, getBbWidth() * 0.5, 0.2, getBbWidth() * 0.5, 0.05);
        if (stateTicks >= dur) enter(S_STUN);
    }

    private void stunTick(ServerLevel sl, int phase) {
        setDeltaMovement(phase == 0 ? new Vec3(0, getDeltaMovement().y, 0) : getDeltaMovement().scale(0.6));
        getNavigation().stop();
        Fx.p(sl, ParticleTypes.SMOKE, getX(), getY() + getBbHeight(), getZ(), 4, getBbWidth() * 0.4, 0.3, getBbWidth() * 0.4, 0.02);
        int dur = phase == 0 ? 50 : phase == 1 ? 30 : 70;
        if (stateTicks >= dur) {
            enter(S_IDLE);
            cooldown = phase == 0 ? 70 : phase == 1 ? 45 : 40;
        }
    }

    // ---------------------------------------------------------------- phase 1 attacks

    private void stompTick(ServerLevel sl) {
        LivingEntity t = getTarget();
        if (t != null) face(t.position().subtract(position()));
        if (stateTicks < 25) {
            setDeltaMovement(0, 0.55, 0);
            Fx.p(sl, ParticleTypes.DRAGON_BREATH, getX(), getY(), getZ(), 10, 5, 0.5, 5, 0.02);
        } else if (stateTicks < 32) {
            setDeltaMovement(0, -2.4, 0);
        } else if (stateTicks == 32) {
            double gy = groundAt(sl, position());
            setPos(getX(), gy, getZ());
            setDeltaMovement(Vec3.ZERO);
            Fx.sound(sl, position(), SoundEvents.GENERIC_EXPLODE, 8f, 0.4f);
            Fx.burst(sl, ParticleTypes.EXPLOSION_EMITTER, new Vec3(getX(), gy + 1, getZ()), 2, 0);
            for (int r = 3; r <= 18; r += 3) Fx.ringMoving(sl, ParticleTypes.CLOUD, getX(), gy + 0.5, getZ(), r, r * 5, 0.6);
            Fx.ringMoving(sl, ParticleTypes.SOUL_FIRE_FLAME, getX(), gy + 0.5, getZ(), 6, 70, 0.8);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(18, 6, 18), e -> e != this && !(e instanceof Vex) && !(e instanceof GreatSheepEntity))) {
                if (e.getY() > gy + 5) continue; // jump/fly to dodge
                Vec3 d = e.position().subtract(position()).multiply(1, 0, 1).normalize();
                e.hurt(damageSources().mobAttack(this), 38f);
                e.setDeltaMovement(d.x * 2.4, 1.0, d.z * 2.4);
                e.hurtMarked = true;
            }
            Fx.destroyBox(sl, new AABB(getX() - 9, gy - 1, getZ() - 9, getX() + 9, gy + 4, getZ() + 9), this, 1200);
        } else if (stateTicks > 45) {
            enter(S_STUN);
        }
    }

    private void breathTick(ServerLevel sl) {
        LivingEntity t = getTarget();
        if (t == null) { enter(S_IDLE); return; }
        setDeltaMovement(getDeltaMovement().scale(0.7));
        Vec3 mouth = position().add(0, getBbHeight() * 0.75, 0);
        Vec3 dir = t.getEyePosition().subtract(mouth).normalize();
        face(dir);
        if (stateTicks < 15) {
            Fx.converge(sl, ParticleTypes.SOUL_FIRE_FLAME, mouth, 8, 10);
            return;
        }
        if (stateTicks == 15) Fx.sound(sl, mouth, SoundEvents.ENDER_DRAGON_SHOOT, 8f, 0.5f);
        if (stateTicks % 2 == 0) {
            for (int i = 0; i < 30; i++) {
                double len = i;
                Vec3 spread = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(0.04 * (len + 2));
                Vec3 pt = mouth.add(dir.scale(len)).add(spread);
                Fx.p(sl, i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            }
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(34), e -> e != this && !(e instanceof Vex) && !(e instanceof GreatSheepEntity))) {
                Vec3 to = e.getEyePosition().subtract(mouth);
                if (to.length() < 32 && to.normalize().dot(dir) > 0.93) {
                    e.hurt(damageSources().onFire(), 7f);
                    e.setSecondsOnFire(6);
                }
            }
        }
        if (stateTicks >= 60) { enter(S_IDLE); cooldown = 60; }
    }

    // ---------------------------------------------------------------- phase 2: hands

    private void castTick(ServerLevel sl) {
        LivingEntity t = pickTarget();
        if (t != null) hover(t, 1.0, 12, 2);
        Vec3 c = position().add(0, getBbHeight() * 0.55, 0);
        if (stateTicks < 24) {
            Fx.converge(sl, ParticleTypes.END_ROD, c, 10, 6);
            Fx.p(sl, new DustParticleOptions(new Vector3f(0.9f, 0.1f, 0.3f), 2f), c.x, c.y, c.z, 3, 4, 4, 4, 0);
        } else if (stateTicks == 24) {
            List<LivingEntity> en = enemies(70);
            Fx.actionbar(sl, position(), 100, Component.literal("§c✋ " + HandPowers.NAMES[castPower]));
            if (random.nextInt(3) == 0) say(HandPowers.LINES[castPower]);
            HandPowers.cast(castPower, this, en, Config.BOSS_HAND_DAMAGE);
            if (bossHp < maxHp() * 0.5f) { // second hand joins the cast
                int second = (castPower + 1 + random.nextInt(11)) % 12;
                HandPowers.cast(second, this, en, Config.BOSS_HAND_DAMAGE);
            }
        } else if (stateTicks >= 40) {
            entityData.set(CAST, -1);
            enter(S_IDLE);
            cooldown = 25 + random.nextInt(25);
        }
    }

    // ---------------------------------------------------------------- ultimate

    private void startUltimate() {
        entityData.set(CAST, -1);
        ultCooldown = 1400;
        enter(S_ULT_CHARGE);
    }

    private void ultChargeTick(ServerLevel sl) {
        Vec3 c = position().add(0, getBbHeight() * 0.55, 0);
        double gy = groundAt(sl, position());
        if (stateTicks == 1) {
            title("§c§l⚠ ท่าไม้ตาย ⚠", "§fกระโดดขึ้นที่สูง หรือบินหนี — คลื่นพลังจะกวาดพื้นราบ!");
            say("ข้ารวบรวมความเงียบงันของป่าทั้งผืน... จงสิ้นสุดเสียที!");
            Fx.sound(sl, position(), SoundEvents.BEACON_ACTIVATE, 10f, 0.5f);
        }
        if (stateTicks == 60) say("พลังทั้งหมดของข้า... รวมเป็นหนึ่ง!");
        setDeltaMovement(0, stateTicks < 70 ? 0.12 : 0, 0);
        Fx.converge(sl, ParticleTypes.END_ROD, c, 34, 22);
        Fx.converge(sl, ParticleTypes.SOUL_FIRE_FLAME, c, 28, 10);
        Fx.converge(sl, new DustParticleOptions(new Vector3f(0.95f, 0.15f, 0.3f), 3f), c, 30, 10);
        double r = 4 + stateTicks * 0.25;
        Fx.ring(sl, ParticleTypes.DRAGON_BREATH, getX(), gy + 0.3, getZ(), r, 50);
        if (stateTicks % 20 == 0) Fx.sound(sl, position(), SoundEvents.BEACON_AMBIENT, 8f, 0.5f + stateTicks / 200f);
        if (stateTicks % 30 == 0) lightning(new Vec3(getX() + random.nextGaussian() * 25, gy, getZ() + random.nextGaussian() * 25));
        if (stateTicks >= 110) {
            enter(S_ULT_RELEASE);
            hitSet.clear();
            groundY = gy;
            Fx.burst(sl, ParticleTypes.FLASH, c, 2, 0);
            Fx.burst(sl, ParticleTypes.EXPLOSION_EMITTER, c, 6, 4);
            Fx.sound(sl, position(), SoundEvents.WARDEN_SONIC_BOOM, 12f, 0.5f);
            Fx.sound(sl, position(), SoundEvents.GENERIC_EXPLODE, 12f, 0.4f);
            title("§f§l✦ คลื่นพลังแห่งผู้ถูกลืม ✦", "§c" + "ผู้ใดยังยืนอยู่... ผู้นั้นคือผู้ถูกเลือก");
        }
    }

    private void ultReleaseTick(ServerLevel sl) {
        setDeltaMovement(Vec3.ZERO);
        double r = stateTicks * 1.6;
        double gy = groundY;
        int n = (int) Math.min(300, 40 + r * 5);
        Fx.ringMoving(sl, ParticleTypes.END_ROD, getX(), gy + 0.6, getZ(), r, n, 0.1);
        Fx.ring(sl, ParticleTypes.SOUL_FIRE_FLAME, getX(), gy + 1.5, getZ(), r, n / 2);
        Fx.ring(sl, new DustParticleOptions(new Vector3f(1f, 0.2f, 0.4f), 3f), getX(), gy + 2.5, getZ(), r, n / 2);
        Fx.ring(sl, ParticleTypes.CLOUD, getX(), gy + 0.8, getZ(), r - 1, n / 2);
        // expanding dome
        for (int i = 0; i < 40; i++) {
            double u = random.nextDouble(), a = random.nextDouble() * Math.PI * 2;
            double h = Math.sqrt(1 - u * u);
            Fx.p(sl, ParticleTypes.GLOW, getX() + Math.cos(a) * h * r, gy + u * r * 0.6, getZ() + Math.sin(a) * h * r, 1, 0, 0, 0, 0);
        }
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(getX() - 80, gy - 20, getZ() - 80, getX() + 80, gy + 60, getZ() + 80),
            e -> e != this && !(e instanceof Vex) && !(e instanceof GreatSheepEntity))) {
            double dh = Math.hypot(e.getX() - getX(), e.getZ() - getZ());
            if (Math.abs(dh - r) > 2.8 || !hitSet.add(e.getUUID())) continue;
            if (e.getY() > gy + 6) {
                if (e instanceof Player p) p.displayClientMessage(Component.literal("§a✔ คุณหลบคลื่นพลังได้!"), true);
                continue;
            }
            Vec3 d = e.position().subtract(position()).multiply(1, 0, 1).normalize();
            e.hurt(damageSources().magic(), Config.ULTIMATE_DAMAGE);
            e.setDeltaMovement(d.x * 2.5, 1.1, d.z * 2.5);
            e.hurtMarked = true;
        }
        for (int k = 0; k < 14; k++) {
            double a = random.nextDouble() * Math.PI * 2;
            BlockPos top = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(getX() + Math.cos(a) * r, 0, getZ() + Math.sin(a) * r));
            if (sl.hasChunkAt(top)) Fx.destroyBox(sl, new AABB(top).inflate(3, 2, 3).move(0, -1, 0), this, 40);
        }
        if (stateTicks % 8 == 0) lightning(new Vec3(getX() + (random.nextDouble() - 0.5) * 2 * r, gy, getZ() + (random.nextDouble() - 0.5) * 2 * r));
        if (stateTicks % 6 == 0) Fx.sound(sl, position(), SoundEvents.GENERIC_EXPLODE, 8f, 0.5f);
        if (stateTicks >= 48) {
            enter(S_STUN);
            Fx.sound(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 8f, 0.5f);
            say("...ข้ายังไม่จบ");
        }
    }

    // ---------------------------------------------------------------- transformations

    private void transformTick(ServerLevel sl) {
        setDeltaMovement(getDeltaMovement().scale(0.5));
        getNavigation().stop();
        Vec3 c = position().add(0, getBbHeight() * 0.5, 0);
        Fx.converge(sl, ParticleTypes.END_ROD, c, 12, 14);
        Fx.p(sl, ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 8, getBbWidth(), getBbHeight() * 0.5, getBbWidth(), 0.3);
        if (stateTicks == 1) {
            Fx.sound(sl, position(), SoundEvents.WITHER_SPAWN, 10f, 0.5f);
            lightning(position());
            if (nextPhase == 1) {
                say("นี่ยังไม่ใช่ร่างจริงของข้า...");
                title("§5§lผู้พิทักษ์โบราณ", "§7แกะในตำนานแห่งป่าลืมเลือน");
            } else {
                say("เจ้าทำให้ข้าต้องปลดปล่อยมัน... ร่างที่แท้จริง");
                title("§f§lผู้พิทักษ์สิบสองกร", "§cความเงียบงันกำลังตื่นขึ้น");
            }
        }
        if (stateTicks == 70) {
            setPhase(nextPhase);
            Vec3 nc = position().add(0, getBbHeight() * 0.5, 0);
            Fx.burst(sl, ParticleTypes.FLASH, nc, 2, 0);
            Fx.burst(sl, ParticleTypes.EXPLOSION_EMITTER, nc, 8, 6);
            Fx.burst(sl, ParticleTypes.END_ROD, nc, 300, 2);
            Fx.sound(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 12f, 0.5f);
            Fx.sound(sl, position(), SoundEvents.GENERIC_EXPLODE, 12f, 0.5f);
            if (nextPhase == 1) {
                say("จงดูให้ดี... ผู้พิทักษ์โบราณตื่นแล้ว!");
            } else {
                say("สิบสองกรของข้า จงลืมตา! ป่าแห่งนี้เป็นของข้าอีกครั้ง!");
                sl.setWeatherParameters(6000, 0, false, false); // clear sky
                setPos(getX(), getY() + 6, getZ());
            }
        }
        if (stateTicks >= 120) {
            enter(S_IDLE);
            cooldown = 60;
        }
    }

    private void dyingTick(ServerLevel sl) {
        setDeltaMovement(0, getPhase() == 2 ? 0.01 : 0, 0);
        Vec3 c = position().add(0, getBbHeight() * 0.5, 0);
        double w = getBbWidth();
        Fx.p(sl, ParticleTypes.END_ROD, c.x, c.y, c.z, 14, w, getBbHeight() * 0.5, w, 0.15);
        Fx.p(sl, ParticleTypes.SOUL, c.x, c.y, c.z, 8, w, getBbHeight() * 0.5, w, 0.1);
        Fx.p(sl, ParticleTypes.CLOUD, c.x, c.y, c.z, 8, w * 2, getBbHeight() * 0.5, w * 2, 0.05);
        if (stateTicks % 10 == 0)
            Fx.burst(sl, ParticleTypes.EXPLOSION, c.add(random.nextGaussian() * w, random.nextGaussian() * 4, random.nextGaussian() * w), 1, 0);
        if (stateTicks % 25 == 0) Fx.sound(sl, position(), SoundEvents.GENERIC_EXPLODE, 6f, 0.5f);
        switch (stateTicks) {
            case 1 -> {
                title("§f§l...", "§7ผู้ถูกลืม กำลังจะจากไป");
                say("...เจ้าแข็งแกร่งกว่าที่ข้าคิด");
            }
            case 50 -> say("ข้าเพียงอยากเป็นเพื่อนกับเจ้า... อยากให้มีใครจำข้าได้เท่านั้นเอง");
            case 100 -> {
                lightning(position());
                say("รับสิ่งนี้ไป... ในฐานะ 'ผู้ถูกเลือก' ของผืนป่า");
            }
            case 140 -> {
                Fx.burst(sl, ParticleTypes.FLASH, c, 3, 0);
                Fx.burst(sl, ParticleTypes.EXPLOSION_EMITTER, c, 10, 6);
                Fx.burst(sl, ParticleTypes.TOTEM_OF_UNDYING, c, 400, 1.2);
                Fx.sound(sl, position(), SoundEvents.WITHER_DEATH, 12f, 0.5f);
                Fx.sound(sl, position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 12f, 1f);
            }
            case 150 -> finishDeath(sl);
            default -> { }
        }
    }

    private void finishDeath(ServerLevel sl) {
        GreatSheepData d = GreatSheepData.get(sl.getServer());
        d.bossDefeated = true;
        d.setDirty();
        Item[] loot = {
            ForgottenSheepMod.CHOSEN_SWORD.get(), ForgottenSheepMod.CHOSEN_BOW.get(), ForgottenSheepMod.TWELVE_HANDS_CORE.get(),
            ForgottenSheepMod.HERO_HELMET.get(), ForgottenSheepMod.HERO_CHESTPLATE.get(),
            ForgottenSheepMod.HERO_LEGGINGS.get(), ForgottenSheepMod.HERO_BOOTS.get()
        };
        for (Item it : loot) {
            ItemEntity ie = spawnAtLocation(new ItemStack(it));
            if (ie != null) {
                ie.setInvulnerable(true);
                ie.setGlowingTag(true);
                ie.setUnlimitedLifetime();
                ie.setDeltaMovement(random.nextGaussian() * 0.25, 0.6, random.nextGaussian() * 0.25);
            }
        }
        title("§6§l✦ ผู้ถูกเลือก ✦", "§eคุณได้รับมรดกของผู้พิทักษ์โบราณ");
        Fx.message(sl, position(), 200, Component.literal("§6§l✦ ดาบผู้ถูกเลือก · ธนูผู้ถูกเลือก · แก่นสิบสองกร · เกราะของวีรบุรุษ ถูกทิ้งไว้ ณ ที่แห่งนี้ ✦"));
        this.kill();
    }

    // ---------------------------------------------------------------- world effects

    /** Every animal in range turns hostile towards players (light, fast hits). */
    private void hostileAnimals(ServerLevel sl) {
        List<Mob> list = sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(60), m ->
            (m instanceof Animal || m instanceof AmbientCreature) && !(m instanceof GreatSheepEntity) && m.isAlive());
        int n = 0;
        for (Mob m : list) {
            if (n++ > 40) break;
            Player p = sl.getNearestPlayer(m, 40);
            if (p == null || p.isSpectator()) continue;
            m.getNavigation().moveTo(p, 1.5);
            m.getLookControl().setLookAt(p, 30, 30);
            if (m.distanceToSqr(p) < 6) p.hurt(m.damageSources().mobAttack(m), 1.5f);
            if (random.nextInt(4) == 0) Fx.p(sl, ParticleTypes.ANGRY_VILLAGER, m.getX(), m.getEyeY() + 0.6, m.getZ(), 1, 0.2, 0.2, 0.2, 0);
        }
    }

    private static final Block[] FLOWERS = {Blocks.DANDELION, Blocks.POPPY, Blocks.AZURE_BLUET, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY, Blocks.ALLIUM, Blocks.OXEYE_DAISY};

    /** Turns snow / sand / desert / bare ground within 48 blocks into lush ancient forest, a bit at a time. */
    private void terraform(ServerLevel sl) {
        BlockPos c = blockPosition();
        for (int i = 0; i < 14; i++) {
            int x = c.getX() + random.nextInt(97) - 48;
            int z = c.getZ() + random.nextInt(97) - 48;
            if ((x - c.getX()) * (x - c.getX()) + (z - c.getZ()) * (z - c.getZ()) > 48 * 48) continue;
            if (!sl.hasChunkAt(new BlockPos(x, 64, z))) continue;
            BlockPos top = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockPos ground = top.below();
            BlockState gs = sl.getBlockState(ground);
            BlockState above = sl.getBlockState(top);
            boolean convert = gs.is(net.minecraft.tags.BlockTags.SAND) || gs.is(Blocks.SNOW_BLOCK) || gs.is(Blocks.POWDER_SNOW)
                || gs.is(Blocks.GRAVEL) || gs.is(Blocks.DIRT) || gs.is(Blocks.COARSE_DIRT) || gs.is(Blocks.PODZOL)
                || gs.is(Blocks.MYCELIUM) || gs.is(Blocks.GRASS_BLOCK) || gs.is(net.minecraft.tags.BlockTags.TERRACOTTA)
                || gs.is(Blocks.SANDSTONE) || gs.is(Blocks.RED_SANDSTONE);
            if (!convert) continue;
            sl.setBlock(ground, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            if (above.is(Blocks.SNOW) || above.isAir()) {
                float r = random.nextFloat();
                BlockState plant = null;
                if (r < 0.50f) plant = Blocks.GRASS.defaultBlockState();
                else if (r < 0.60f) plant = Blocks.FERN.defaultBlockState();
                else if (r < 0.67f) plant = FLOWERS[random.nextInt(FLOWERS.length)].defaultBlockState();
                else if (r < 0.70f) { plantTree(sl, top); continue; }
                sl.setBlock(top, plant == null ? Blocks.AIR.defaultBlockState() : plant, 2);
            }
        }
    }

    private void plantTree(ServerLevel sl, BlockPos base) {
        int h = 5 + random.nextInt(4);
        for (int i = 0; i < h; i++) {
            BlockPos p = base.above(i);
            if (sl.getBlockState(p).isAir() || sl.getBlockState(p).is(Blocks.SNOW)) sl.setBlock(p, Blocks.OAK_LOG.defaultBlockState(), 2);
            else return;
        }
        BlockPos center = base.above(h - 2);
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = -1; dy <= 2; dy++)
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 6) continue;
                    BlockPos p = center.offset(dx, dy, dz);
                    if (sl.getBlockState(p).isAir())
                        sl.setBlock(p, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 2);
                }
    }

    // ---------------------------------------------------------------- misc overrides

    @Override public void checkDespawn() { }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(double x, double y, double z) { }
    @Override public void push(Entity e) { }
    @Override public void knockback(double s, double x, double z) { }
    @Override public boolean canBeLeashed(Player p) { return false; }
    @Override public boolean canBeAffected(MobEffectInstance e) { return false; }
    @Override public boolean causeFallDamage(float f, float m, DamageSource s) { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(16); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return true; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SHEEP_AMBIENT; }
    @Override public float getVoicePitch() { return 0.35f; }
    @Override protected float getSoundVolume() { return 4f; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FSPhase", getPhase());
        tag.putFloat("FSHp", bossHp);
        tag.putInt("FSUltMask", ultMask);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int p = Mth.clamp(tag.getInt("FSPhase"), 0, 2);
        entityData.set(PHASE, p);
        bossHp = tag.contains("FSHp") ? tag.getFloat("FSHp") : Config.BOSS_HP[p];
        ultMask = tag.getInt("FSUltMask");
        applyPhaseFlags(p);
        refreshDimensions();
        updateBar();
    }
}
