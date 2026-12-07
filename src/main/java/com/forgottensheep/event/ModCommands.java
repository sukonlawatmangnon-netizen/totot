package com.forgottensheep.event;

import com.forgottensheep.ForgottenSheepMod;
import com.forgottensheep.data.GreatSheepData;
import com.forgottensheep.entity.ForgottenGuardianEntity;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Test commands (OP only):  /forgottensheep summon | boss | phase <1-3> | kills <0-9> | reset */
@Mod.EventBusSubscriber(modid = ForgottenSheepMod.MODID)
public class ModCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("forgottensheep").requires(s -> s.hasPermission(2))
            .then(Commands.literal("summon").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                GreatSheepData d = GreatSheepData.get(p.getServer());
                d.spawned = true;
                d.bossTriggered = false;
                d.owner = p.getUUID();
                d.setDirty();
                PetEvents.spawnPet(p.serverLevel(), p, d);
                c.getSource().sendSuccess(() -> Component.literal("§eเรียกอยากยิ่งใหญ่แล้ว"), false);
                return 1;
            }))
            .then(Commands.literal("boss").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                GreatSheepData d = GreatSheepData.get(p.getServer());
                d.bossTriggered = true;
                d.setDirty();
                Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize().scale(10);
                ForgottenGuardianEntity.spawn(p.serverLevel(), p.position().add(look));
                return 1;
            }))
            .then(Commands.literal("phase").then(Commands.argument("n", IntegerArgumentType.integer(1, 3)).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                GreatSheepData d = GreatSheepData.get(p.getServer());
                d.bossTriggered = true;
                d.setDirty();
                Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize().scale(14);
                ForgottenGuardianEntity b = ForgottenGuardianEntity.spawn(p.serverLevel(), p.position().add(look));
                if (b != null) b.debugSetPhase(IntegerArgumentType.getInteger(c, "n") - 1);
                return 1;
            })))
            .then(Commands.literal("kills").then(Commands.argument("n", IntegerArgumentType.integer(0, 9)).executes(c -> {
                GreatSheepData d = GreatSheepData.get(c.getSource().getServer());
                d.kills = IntegerArgumentType.getInteger(c, "n");
                d.setDirty();
                return 1;
            })))
            .then(Commands.literal("reset").executes(c -> {
                GreatSheepData d = GreatSheepData.get(c.getSource().getServer());
                d.kills = 0;
                d.hits = 0;
                d.bossTriggered = false;
                d.bossDefeated = false;
                d.futureGiven = false;
                d.setDirty();
                c.getSource().sendSuccess(() -> Component.literal("§aรีเซ็ตสถานะแล้ว (ใช้ /forgottensheep summon เพื่อเรียกแกะ)"), false);
                return 1;
            })));
    }
}
