package com.forgottensheep.util;

import com.forgottensheep.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/** Particle / sound / message helpers. All particles are sent with the long-range flag so a giant boss is visible from afar. */
public final class Fx {
    private Fx() {}

    public static void p(ServerLevel l, ParticleOptions o, double x, double y, double z, int n, double dx, double dy, double dz, double sp) {
        for (ServerPlayer pl : l.players()) {
            if (pl.distanceToSqr(x, y, z) < 160 * 160) l.sendParticles(pl, o, true, x, y, z, n, dx, dy, dz, sp);
        }
    }

    /** n particles flying out in random directions. */
    public static void burst(ServerLevel l, ParticleOptions o, Vec3 c, int n, double speed) {
        p(l, o, c.x, c.y, c.z, n, 0, 0, 0, speed);
    }

    public static void ring(ServerLevel l, ParticleOptions o, double cx, double cy, double cz, double r, int n) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            p(l, o, cx + Math.cos(a) * r, cy, cz + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    public static void ringMoving(ServerLevel l, ParticleOptions o, double cx, double cy, double cz, double r, int n, double outSpeed) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double c = Math.cos(a), s = Math.sin(a);
            // count = 0 -> delta is used as the velocity
            p(l, o, cx + c * r, cy, cz + s * r, 0, c, 0.02, s, outSpeed);
        }
    }

    public static void column(ServerLevel l, ParticleOptions o, Vec3 base, double h, int n) {
        for (int i = 0; i < n; i++) {
            double ox = (l.random.nextDouble() - 0.5) * 1.6;
            double oz = (l.random.nextDouble() - 0.5) * 1.6;
            p(l, o, base.x + ox, base.y + l.random.nextDouble() * h, base.z + oz, 1, 0, 0.05, 0, 0.02);
        }
    }

    public static void line(ServerLevel l, ParticleOptions o, Vec3 a, Vec3 b, double step) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.01) return;
        Vec3 dir = d.scale(1 / len);
        for (double t = 0; t < len; t += step) {
            Vec3 pt = a.add(dir.scale(t));
            p(l, o, pt.x, pt.y, pt.z, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    /** Particles flying INTO a point (energy gathering). */
    public static void converge(ServerLevel l, ParticleOptions o, Vec3 center, double radius, int n) {
        for (int i = 0; i < n; i++) {
            double u = l.random.nextDouble() * 2 - 1;
            double a = l.random.nextDouble() * Math.PI * 2;
            double s = Math.sqrt(1 - u * u);
            Vec3 dir = new Vec3(s * Math.cos(a), u, s * Math.sin(a));
            Vec3 start = center.add(dir.scale(radius));
            p(l, o, start.x, start.y, start.z, 0, -dir.x, -dir.y, -dir.z, radius * 0.045);
        }
    }

    public static void sound(Level l, Vec3 p, SoundEvent s, float vol, float pitch) {
        l.playSound(null, p.x, p.y, p.z, s, SoundSource.HOSTILE, vol, pitch);
    }

    public static void message(ServerLevel l, Vec3 c, double radius, Component msg) {
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(c) < radius * radius) p.sendSystemMessage(msg);
    }

    public static void actionbar(ServerLevel l, Vec3 c, double radius, Component msg) {
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(c) < radius * radius) p.displayClientMessage(msg, true);
    }

    public static void title(ServerLevel l, Vec3 c, double radius, Component title, Component sub) {
        for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(c) < radius * radius) {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
                p.connection.send(new ClientboundSetTitleTextPacket(title));
                p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
            }
        }
    }

    /** Smash every breakable block in the box (respects mobGriefing). */
    public static void destroyBox(ServerLevel l, AABB box, Entity src, int max) {
        if (!Config.BOSS_GRIEFING || !ForgeEventFactory.getMobGriefingEvent(l, src)) return;
        int count = 0;
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos maxPos = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(min, maxPos)) {
            BlockState s = l.getBlockState(pos);
            if (s.isAir()) continue;
            float h = s.getDestroySpeed(l, pos);
            if (h < 0 || h > 60) continue;
            l.destroyBlock(pos, false, src);
            if (++count >= max) break;
        }
    }
}
