package com.forgottensheep;

/** All the tunable numbers of the mod in one place. Edit and rebuild. */
public final class Config {
    private Config() {}

    /** HP of each boss phase: golem sheep / ancient guardian / true form. (Tracked by the mod, so it can exceed vanilla's 1024 cap.) */
    public static final float[] BOSS_HP = {600f, 1200f, 8000f};
    /** HP regenerated per second after ~10 s without being hit. */
    public static final float[] REGEN_PER_SEC = {2f, 8f, 40f};
    /** Damage multiplier applied to normal weapons (guns, vanilla, other mods). Phase 3 = 0.1 -> only 10% goes through. */
    public static final float[] NORMAL_MULT = {1.0f, 0.5f, 0.1f};
    /** Damage multiplier for the mod's own Chosen weapons (sword / bow). */
    public static final float[] CHOSEN_MULT = {1.5f, 1.2f, 0.8f};
    /** One single hit can never remove more than this (after multiplier). */
    public static final float MAX_HIT = 400f;

    public static final int KILLS_TO_TRANSFORM = 10;
    /** Damage of every Hand power cast by the boss. */
    public static final float BOSS_HAND_DAMAGE = 16f;
    public static final float ULTIMATE_DAMAGE = 55f;
    /** Allow the boss to break blocks (still respects the mobGriefing gamerule). */
    public static final boolean BOSS_GRIEFING = true;
    /** If true, hitting the sheep even once (without killing it) cancels the Future-armor reward. */
    public static final boolean REQUIRE_NO_HITS_FOR_REWARD = false;
}
