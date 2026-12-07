package com.forgottensheep.event;

import com.forgottensheep.Config;
import com.forgottensheep.ForgottenSheepMod;
import com.forgottensheep.data.GreatSheepData;
import com.forgottensheep.entity.ForgottenGuardianEntity;
import com.forgottensheep.entity.GreatSheepEntity;
import com.forgottensheep.util.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.List;

/** Handles the whole life-cycle of the great sheep: spawn, follow, warnings, kill counter, rebirth, boss transformation. */
@Mod.EventBusSubscriber(modid = ForgottenSheepMod.MODID)
public class PetEvents {
    private static int missing = 0;
    private static long graceUntil = 0;

    private static final String[] WARNINGS = {
        "§e⚠ แกะตัวนี้เชื่อใจคุณ... อย่าทำร้ายมันเลย",
        "§e⚠ มันมองคุณด้วยแววตาสับสน...",
        "§6⚠ ความไว้ใจของมันลดลงแล้ว",
        "§6⚠ อย่าทำอีก... มันจดจำทุกครั้งที่คุณลงมือ",
        "§c⚠ ดวงตาของมันเริ่มเปลี่ยนไป",
        "§c⚠ ความไว้ใจเหลือเพียงครึ่งเดียว",
        "§c§l⚠ ป่ารอบข้างเริ่มเงียบลง... มีบางอย่างกำลังตื่น",
        "§4§l⚠ หยุดเดี๋ยวนี้! มันกำลังจะไม่ทนอีกต่อไป",
        "§4§l⚠ ครั้งสุดท้ายแล้ว... ผู้ถูกลืมกำลังจ้องมองคุณอยู่",
        "§4§l☠ อย่าแตะต้องมันอีก!"
    };

    private static final String[] SHEEP_LINES = {
        "เบะ...? ทำไมล่ะ...", "ข้าทำอะไรผิดหรือ...", "ข้ายังเชื่อใจเจ้าอยู่นะ...", "เจ็บ... แต่ข้ายังอยู่ตรงนี้",
        "ครั้งที่ห้าแล้ว... ข้าจำได้ทุกครั้ง", "ทำไมเจ้าถึงทำแบบนี้...", "ข้าเริ่มจำไม่ได้แล้วว่าเจ้าเคยเป็นเพื่อนข้า...",
        "ความอดทนของข้ามีขีดจำกัด...", "นี่คือคำเตือนสุดท้าย..."
    };

    // ------------------------------------------------------------------ spawn & upkeep

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        MinecraftServer s = p.getServer();
        GreatSheepData d = GreatSheepData.get(s);
        if (!d.spawned) {
            d.spawned = true;
            d.owner = p.getUUID();
            d.setDirty();
            spawnPet(p.serverLevel(), p, d);
            p.sendSystemMessage(Component.literal("§6§l✦ §eแกะขนเทา §6§l“อยากยิ่งใหญ่” §eเป็นเพื่อนของคุณแล้ว §7(ลูบหัวด้วยมือเปล่า / Shift+คลิกขวาเพื่อเล่นด้วย)"));
        }
        graceUntil = s.getTickCount() + 100;
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        if (s != null) graceUntil = s.getTickCount() + 60;
    }

    public static void spawnPet(ServerLevel level, ServerPlayer owner, GreatSheepData d) {
        GreatSheepEntity sheep = ForgottenSheepMod.GREAT_SHEEP.get().create(level);
        if (sheep == null) return;
        Vec3 look = owner.getLookAngle().multiply(1, 0, 1);
        look = look.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : look.normalize();
        sheep.moveTo(owner.getX() + look.x * 2, owner.getY(), owner.getZ() + look.z * 2, owner.getYRot() + 180f, 0f);
        sheep.setOwnerUUID(owner.getUUID());
        level.addFreshEntity(sheep);
        d.pet = sheep.getUUID();
        d.setDirty();
        Fx.p(level, ParticleTypes.END_ROD, sheep.getX(), sheep.getY() + 1, sheep.getZ(), 30, 0.6, 0.8, 0.6, 0.1);
        Fx.p(level, ParticleTypes.HEART, sheep.getX(), sheep.getY() + 1.6, sheep.getZ(), 5, 0.4, 0.3, 0.4, 0);
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        if (s == null || s.getTickCount() % 40 != 0 || s.getTickCount() < graceUntil) return;
        GreatSheepData d = GreatSheepData.get(s);
        if (!d.spawned || d.bossTriggered) return;

        ServerPlayer owner = d.owner == null ? null : s.getPlayerList().getPlayer(d.owner);
        if (owner == null) {
            List<ServerPlayer> ps = s.getPlayerList().getPlayers();
            if (ps.isEmpty()) return;
            owner = ps.get(0);
            d.owner = owner.getUUID();
            d.setDirty();
        }
        ServerLevel ol = owner.serverLevel();
        Entity pet = d.pet == null ? null : ol.getEntity(d.pet);
        if (pet instanceof GreatSheepEntity gs && pet.isAlive()) {
            missing = 0;
            if (!owner.getUUID().equals(gs.getOwnerUUID())) gs.setOwnerUUID(owner.getUUID());
            return;
        }
        // pet might be in another dimension -> remove that one and bring a new one
        if (d.pet != null) {
            for (ServerLevel l : s.getAllLevels()) {
                Entity other = l.getEntity(d.pet);
                if (other != null && l != ol) { other.discard(); missing = 3; }
            }
        }
        if (++missing >= 3) {
            missing = 0;
            spawnPet(ol, owner, d);
        }
    }

    // ------------------------------------------------------------------ attack warnings

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof GreatSheepEntity sheep) || sheep.level().isClientSide) return;
        Entity attacker = e.getSource().getEntity();
        if (attacker instanceof Player p) {
            GreatSheepData d = GreatSheepData.get(((ServerLevel) sheep.level()).getServer());
            if (d.bossTriggered) return;
            d.hits++;
            d.setDirty();
            int k = Math.min(d.kills, 9);
            int trust = Math.max(0, 100 - d.kills * 10);
            p.displayClientMessage(Component.literal(WARNINGS[k] + " §8[ความไว้ใจ " + trust + "%]"), true);
            Fx.sound(sheep.level(), sheep.position(), SoundEvents.SHEEP_HURT, 1f, 0.6f);
        } else if (!e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            e.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ death handling

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity v = e.getEntity();
        if (v.level().isClientSide || !(v.level() instanceof ServerLevel sl)) return;
        if (v instanceof GreatSheepEntity sheep) {
            sheepDied(e, sheep, sl);
        } else if (v instanceof EnderDragon) {
            dragonDied(sl, v);
        }
    }

    private static void sheepDied(LivingDeathEvent e, GreatSheepEntity sheep, ServerLevel sl) {
        e.setCanceled(true);
        GreatSheepData d = GreatSheepData.get(sl.getServer());
        sheep.setHealth(sheep.getMaxHealth());
        sheep.clearFire();
        sheep.removeAllEffects();
        sheep.setTarget(null);
        sheep.invulnerableTime = 40;
        Entity killer = e.getSource().getEntity();
        Vec3 here = sheep.position();

        if (d.bossTriggered) return;
        if (!(killer instanceof Player p)) { // void, /kill... just come back to the owner
            Player o = sheep.getOwner();
            if (o != null) sheep.teleportNear(o);
            return;
        }

        d.kills++;
        d.setDirty();
        int k = d.kills;

        if (k >= Config.KILLS_TO_TRANSFORM) {
            d.bossTriggered = true;
            sheep.discard();
            Fx.burst(sl, ParticleTypes.END_ROD, here.add(0, 1, 0), 100, 0.5);
            ForgottenGuardianEntity.spawn(sl, here);
            return;
        }

        // reborn next to the killer
        Fx.burst(sl, ParticleTypes.SOUL, here.add(0, 1, 0), 40, 0.2);
        sheep.teleportNear(p);
        sheep.setOwnerUUID(sheep.getOwnerUUID() != null ? sheep.getOwnerUUID() : p.getUUID());
        Fx.burst(sl, ParticleTypes.END_ROD, sheep.position().add(0, 1, 0), 60, 0.3);
        Fx.sound(sl, sheep.position(), SoundEvents.TOTEM_USE, 0.8f, 0.7f);

        p.sendSystemMessage(Component.literal("§6<§e§lอยากยิ่งใหญ่§6> §f" + SHEEP_LINES[Math.min(k - 1, SHEEP_LINES.length - 1)]));
        p.sendSystemMessage(Component.literal("§c☠ คุณฆ่ามันไปแล้ว §4§l" + k + "§c/" + Config.KILLS_TO_TRANSFORM + " ครั้ง §7(มันเกิดใหม่เสมอ... แต่ความไว้ใจไม่กลับมา)"));

        if (k >= 6) {
            Fx.sound(sl, p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 4f, 0.6f);
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
        }
        if (k == 9) {
            Fx.title(sl, p.position(), 30, Component.literal("§4§l⚠ ครั้งสุดท้าย ⚠"), Component.literal("§cครั้งต่อไป... มันจะไม่ทนอีกแล้ว"));
        }
    }

    private static void dragonDied(ServerLevel sl, LivingEntity dragon) {
        GreatSheepData d = GreatSheepData.get(sl.getServer());
        if (!d.spawned || d.bossTriggered || d.futureGiven || d.kills > 0) return;
        if (Config.REQUIRE_NO_HITS_FOR_REWARD && d.hits > 0) return;
        d.futureGiven = true;
        d.setDirty();
        Item[] set = {ForgottenSheepMod.FUTURE_HELMET.get(), ForgottenSheepMod.FUTURE_CHESTPLATE.get(),
            ForgottenSheepMod.FUTURE_LEGGINGS.get(), ForgottenSheepMod.FUTURE_BOOTS.get()};
        for (ServerPlayer p : sl.players()) {
            for (Item it : set) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(it));
            Fx.title(sl, p.position(), 5, Component.literal("§b§l✦ ผู้อยู่เคียงข้างจนวาระสุดท้าย ✦"), Component.literal("§fอยากยิ่งใหญ่มอบ “เกราะจากอนาคต” ให้คุณ"));
            p.sendSystemMessage(Component.literal("§6<§e§lอยากยิ่งใหญ่§6> §fเจ้าไม่เคยทำร้ายข้าเลยสักครั้ง... นี่คือของขวัญจากอนาคต ขอบคุณที่เป็นเพื่อนกับข้า"));
            Fx.burst(sl, ParticleTypes.TOTEM_OF_UNDYING, p.position().add(0, 1, 0), 120, 0.8);
        }
        Fx.sound(sl, dragon.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 5f, 1f);
    }

    // ------------------------------------------------------------------ temporary wolves

    @SubscribeEvent
    public static void livingTick(LivingEvent.LivingTickEvent e) {
        LivingEntity en = e.getEntity();
        if (en.level().isClientSide || !(en instanceof Wolf) || en.tickCount % 20 != 0) return;
        CompoundTag t = en.getPersistentData();
        if (t.contains("FSExpire") && en.level().getGameTime() > t.getLong("FSExpire")) {
            if (en.level() instanceof ServerLevel sl) Fx.burst(sl, ParticleTypes.SOUL, en.position().add(0, 0.5, 0), 20, 0.1);
            en.discard();
        }
    }
}
