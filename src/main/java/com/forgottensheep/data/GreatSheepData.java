package com.forgottensheep.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/** World-wide state: there is exactly ONE great sheep per world. */
public class GreatSheepData extends SavedData {
    public boolean spawned, bossTriggered, bossDefeated, futureGiven;
    public int hits, kills;
    public UUID owner, pet;

    public static GreatSheepData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(GreatSheepData::load, GreatSheepData::new, "forgottensheep_data");
    }

    public static GreatSheepData load(CompoundTag t) {
        GreatSheepData d = new GreatSheepData();
        d.spawned = t.getBoolean("Spawned");
        d.bossTriggered = t.getBoolean("BossTriggered");
        d.bossDefeated = t.getBoolean("BossDefeated");
        d.futureGiven = t.getBoolean("FutureGiven");
        d.hits = t.getInt("Hits");
        d.kills = t.getInt("Kills");
        if (t.hasUUID("Owner")) d.owner = t.getUUID("Owner");
        if (t.hasUUID("Pet")) d.pet = t.getUUID("Pet");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("Spawned", spawned);
        t.putBoolean("BossTriggered", bossTriggered);
        t.putBoolean("BossDefeated", bossDefeated);
        t.putBoolean("FutureGiven", futureGiven);
        t.putInt("Hits", hits);
        t.putInt("Kills", kills);
        if (owner != null) t.putUUID("Owner", owner);
        if (pet != null) t.putUUID("Pet", pet);
        return t;
    }
}
