package com.forgottensheep.entity;

import com.forgottensheep.util.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IForgeShearable;

import java.util.EnumSet;
import java.util.UUID;

/**
 * "อยากยิ่งใหญ่" - the grey sheep friend.
 * Follows its owner, defends them, can be petted. Immortal: when it "dies" it is reborn next to its owner.
 * (See PetEvents for the kill counter and the transformation at the 10th kill.)
 */
public class GreatSheepEntity extends Sheep {
    public static final Component NAME = Component.literal("§6§l✦ §e§lอยากยิ่งใหญ่ §6§l✦");

    private UUID ownerUUID;
    private int petCooldown;

    public GreatSheepEntity(EntityType<? extends GreatSheepEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        super.setColor(DyeColor.GRAY);
        this.setCustomName(NAME);
        this.setCustomNameVisible(false); // vanilla shows custom names when you look straight at the mob
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Sheep.createAttributes()
            .add(Attributes.MAX_HEALTH, 40.0)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.MOVEMENT_SPEED, 0.27)
            .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override public void setColor(DyeColor c) { super.setColor(DyeColor.GRAY); }
    @Override public boolean readyForShearing() { return false; }
    @Override public boolean isShearable(ItemStack item, Level level, BlockPos pos) { return false; }

    public void setOwnerUUID(UUID id) { this.ownerUUID = id; }
    public UUID getOwnerUUID() { return ownerUUID; }

    public Player getOwner() {
        return ownerUUID == null ? null : level().getPlayerByUUID(ownerUUID);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.getAvailableGoals().removeIf(w -> w.getGoal() instanceof PanicGoal
            || w.getGoal() instanceof BreedGoal || w.getGoal() instanceof TemptGoal || w.getGoal() instanceof FollowParentGoal);
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3D, true));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this));
        this.targetSelector.addGoal(1, new DefendOwnerGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (petCooldown > 0) petCooldown--;
        if (level().isClientSide && random.nextInt(10) == 0) {
            level().addParticle(ParticleTypes.ENCHANT, getRandomX(0.6), getRandomY() + 0.3, getRandomZ(0.6), 0, 0.05, 0);
        }
    }

    /** Only players (and bypass-type damage like /kill or the void) can hurt it. Everything else is ignored. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.SHEARS)) return InteractionResult.PASS;
        if (level().isClientSide) {
            return (held.isEmpty() || held.is(Items.WHEAT)) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        ServerLevel sl = (ServerLevel) level();
        if (held.is(Items.WHEAT)) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            heal(10f);
            Fx.p(sl, ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1, getZ(), 12, 0.5, 0.5, 0.5, 0);
            playSound(SoundEvents.SHEEP_AMBIENT, 1f, 1.2f);
            return InteractionResult.CONSUME;
        }
        if (held.isEmpty() && petCooldown <= 0) {
            petCooldown = 20;
            if (player.isShiftKeyDown()) { // play with it
                setDeltaMovement(getDeltaMovement().add(0, 0.55, 0));
                Fx.p(sl, ParticleTypes.NOTE, getX(), getY() + 1.6, getZ(), 6, 0.4, 0.3, 0.4, 1);
                playSound(SoundEvents.SHEEP_AMBIENT, 1.2f, 1.6f);
                player.displayClientMessage(Component.literal("§e✦ อยากยิ่งใหญ่ กระโดดเล่นกับคุณอย่างมีความสุข"), true);
            } else { // pet its head
                Fx.p(sl, ParticleTypes.HEART, getX(), getY() + 1.4, getZ(), 6, 0.4, 0.3, 0.4, 0);
                playSound(SoundEvents.SHEEP_AMBIENT, 1f, 1.3f);
                getLookControl().setLookAt(player, 30, 30);
                player.displayClientMessage(Component.literal("§d♥ คุณลูบหัวอยากยิ่งใหญ่... มันดูมีความสุขมาก"), true);
            }
        }
        return InteractionResult.CONSUME;
    }

    /** Teleport next to a player (used when too far away, and on rebirth). */
    public void teleportNear(Player o) {
        for (int i = 0; i < 12; i++) {
            double x = o.getX() + random.nextInt(5) - 2;
            double z = o.getZ() + random.nextInt(5) - 2;
            double y = o.getY();
            if (level().noCollision(this, getBoundingBox().move(x - getX(), y - getY(), z - getZ()))) {
                moveTo(x, y, z, getYRot(), getXRot());
                getNavigation().stop();
                return;
            }
        }
        moveTo(o.getX(), o.getY(), o.getZ(), getYRot(), getXRot());
        getNavigation().stop();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerUUID != null) tag.putUUID("FSOwner", ownerUUID);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("FSOwner")) ownerUUID = tag.getUUID("FSOwner");
        super.setColor(DyeColor.GRAY);
    }

    // ------------------------------------------------------------------ goals

    static class FollowOwnerGoal extends Goal {
        private final GreatSheepEntity sheep;
        private int timer;

        FollowOwnerGoal(GreatSheepEntity s) {
            this.sheep = s;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override public boolean canUse() {
            Player o = sheep.getOwner();
            return o != null && !o.isSpectator() && sheep.getTarget() == null && sheep.distanceToSqr(o) > 25;
        }

        @Override public boolean canContinueToUse() {
            Player o = sheep.getOwner();
            return o != null && sheep.getTarget() == null && sheep.distanceToSqr(o) > 9;
        }

        @Override public void start() { timer = 0; }

        @Override public void tick() {
            Player o = sheep.getOwner();
            if (o == null) return;
            sheep.getLookControl().setLookAt(o, 10f, sheep.getMaxHeadXRot());
            if (--timer <= 0) {
                timer = 8;
                if (sheep.distanceToSqr(o) > 22 * 22) sheep.teleportNear(o);
                else sheep.getNavigation().moveTo(o, 1.25);
            }
        }
    }

    /** Attacks whatever hurt the owner, or whatever the owner hurt (never a player, never itself). */
    static class DefendOwnerGoal extends TargetGoal {
        private final GreatSheepEntity sheep;
        private LivingEntity wanted;
        private int lastHurtBy, lastHurt;

        DefendOwnerGoal(GreatSheepEntity s) {
            super(s, false);
            this.sheep = s;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        private boolean valid(LivingEntity e) {
            return e != null && e.isAlive() && !(e instanceof Player) && !(e instanceof GreatSheepEntity);
        }

        @Override public boolean canUse() {
            Player o = sheep.getOwner();
            if (o == null) return false;
            LivingEntity a = o.getLastHurtByMob();
            int t = o.getLastHurtByMobTimestamp();
            if (valid(a) && t != lastHurtBy && canAttack(a, TargetingConditions.DEFAULT)) {
                wanted = a;
                lastHurtBy = t;
                return true;
            }
            LivingEntity b = o.getLastHurtMob();
            int t2 = o.getLastHurtMobTimestamp();
            if (valid(b) && t2 != lastHurt && canAttack(b, TargetingConditions.DEFAULT)) {
                wanted = b;
                lastHurt = t2;
                return true;
            }
            return false;
        }

        @Override public void start() {
            sheep.setTarget(wanted);
            super.start();
        }
    }
}
