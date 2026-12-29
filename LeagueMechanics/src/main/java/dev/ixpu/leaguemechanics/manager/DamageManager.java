package dev.ixpu.leaguemechanics.manager;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.mob.MobStats;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.item.passives.ItemPassivesRegistry;
import dev.ixpu.leaguemechanics.rune.shards.ShardStats;
import dev.ixpu.leaguemechanics.util.CooldownHandler;
import dev.ixpu.leaguemechanics.util.ItemModifier;

import org.bukkit.entity.Player;
import org.bukkit.entity.Entity;


public class DamageManager {
    private final ItemStatsManager itemStatsManager;
    private ItemPassivesRegistry passiveRegistry;

    private static final double DAMAGE_BALANCER_DIVISOR = 3.0;

    private double lastBonusMagicDamage = 0;

    protected boolean isAdaptiveDamage = false;
    protected boolean isTrueDamage = false;
    protected boolean isPerStack = false;
    protected boolean isOnlyAP = false;
    protected boolean isItemProc = false;
    private boolean prefersMagic = false;
    private boolean isProjectileDamage = false;

    private static final double CRIT_DAMAGE_MULTIPLIER = 1.75;

    private static final double BASE_MULTIPLIER = 1.07;
    private static final double LEVEL_3_BASE_BONUS_MULTIPLIER = 1.15;
    private static final double LEVEL_8_BASE_BONUS_MULTIPLIER = 1.37;
    private static final double LEVEL_13_BASE_BONUS_MULTIPLIER = 1.75;
    private static final double LEVEL_18_BASE_BONUS_MULTIPLIER = 1.90;

    private static final double ADAPTIVE_THRESHOLD = 0.7;

    public DamageManager(ItemStatsManager itemStatsManager) {
        this.itemStatsManager = itemStatsManager;
        this.passiveRegistry = ItemPassivesRegistry.getInstance();
    }

    public void enableAdaptiveDamage() {
        this.isAdaptiveDamage = true;
    }
    public void enableTrueDamage() {
        this.isTrueDamage = true;
    }
    public void enablePerStackScaling() {
        this.isPerStack = true;
    }
    public void enableOnlyAP() {
        this.isOnlyAP = true;
    }
    public void enableItemProc() {
        this.isItemProc = true;
    }
    public void enableProjectileDamage() {
        this.isProjectileDamage = true;
    }
    public double getLastBonusMagicDamage() {
        return lastBonusMagicDamage;
    }

    public boolean isMagicDamage() {
        return isOnlyAP || (isAdaptiveDamage && prefersMagic);
    }

    public double DamageCalculation(Entity source, Entity target, int currentStacks, double runesAdaptive, double procTrueDamage, double procDamage) {
        ItemStatsManager statsManager = LeagueMechanics.getInstance().getStatsManager();
        boolean isPlayerSource = source instanceof Player;

        double itemAP = 0, itemAD = 0, doransBonus = 0, shardsAdOrAp = 0;
        double af, rawAD, rawAP, sourceAD, sourceAP, playerTD, itemAPen, itemAPenPercent, itemMPen, itemMPenPercent, leagueLevel;
        PlayerStats stats;

        if (isPlayerSource) {
            Player player = (Player) source;
            stats = PlayerStats.getOrCreate(player);

            doransBonus = getDoransOnHitAD(player);
            ShardStats shards = stats.getRuneShards(player);
            shardsAdOrAp = shards.getAdOrAp(player);

            af = stats.getPlayerAF(player);

            playerTD = stats.getPlayerTD(player);

            itemAP = statsManager.getItemAP(player);
            itemAD = statsManager.getItemAD(player);

            rawAD = stats.getPlayerAD(player);
            rawAP = stats.getPlayerAP(player);

            itemAPen = statsManager.getItemAPen(player);
            itemAPenPercent = statsManager.getItemAPenPercent(player);
            itemMPen = statsManager.getItemMPen(player);
            itemMPenPercent = statsManager.getItemMPenPercent(player);
            leagueLevel = stats.getLeagueLevel();
        } else {

            rawAD = MobStats.getMobAD(source);
            rawAP = MobStats.getMobAP(source);

            af = 0.0;
            playerTD = 0.0;
            itemAPen = 0.0;
            itemAPenPercent = 0.0;
            itemMPen = 0.0;
            itemMPenPercent = 0.0;

            leagueLevel = 1.0;
        }

        sourceAD = rawAD + doransBonus;
        sourceAP = rawAP;

        if (af <= ADAPTIVE_THRESHOLD) {
            sourceAD += shardsAdOrAp;
        } else {
            sourceAP += shardsAdOrAp;
        }

        double targetAR = getTargetAR(target);
        double targetMR = getTargetMR(target);

        double apenFlat = itemAPen;
        double apenPercent = itemAPenPercent;
        double mpenFlat = itemMPen;
        double mpenPercent = itemMPenPercent;

        double baseDamage;

        if (isOnlyAP) {
            double magicDamage;
            if (isItemProc) {
                magicDamage = procDamage;
            } else {
                magicDamage = procDamage * levelBasedBonusForLevel(leagueLevel);
            }
            baseDamage = applyResistance(magicDamage, true, targetAR, targetMR, apenFlat, apenPercent, mpenFlat, mpenPercent);

        } else if (isTrueDamage) {
            baseDamage = procTrueDamage;

        } else if (isAdaptiveDamage) {
            double adaptiveRunePercent = isPlayerSource
                    ? PlayerStats.getOrCreate((Player) source).getRuneAdaptiveDamagePercent((Player) source)
                    : 0.0;
            double adaptive = runesAdaptive * levelBasedBonusForLevel(leagueLevel) * (1.0 + adaptiveRunePercent / 100.0);
            boolean preferMagic = itemAP > itemAD;
            this.prefersMagic = preferMagic;
            baseDamage = applyResistance(adaptive, preferMagic, targetAR, targetMR, apenFlat, apenPercent, mpenFlat, mpenPercent);

        } else {
            double physical = applyResistance(sourceAD, false, targetAR, targetMR, apenFlat, apenPercent, mpenFlat, mpenPercent);
            baseDamage = physical;
        }

        int stacks = isPerStack ? currentStacks : 1;

        if (isProjectileDamage && isPlayerSource) {
            double bonusMagic = applyResistance(sourceAP * 0.8, true, targetAR, targetMR, itemAPen, itemAPenPercent, itemMPen, itemMPenPercent);
            lastBonusMagicDamage = bonusMagic;
            baseDamage += lastBonusMagicDamage;
        }

        double finalDamage = (baseDamage + procDamage) * stacks;

        return (playerTD + finalDamage) / DAMAGE_BALANCER_DIVISOR;
    }

    private double applyResistance(double damage, boolean isMagic, double targetAR, double targetMR,
                                   double apenFlat, double apenPercent, double mpenFlat, double mpenPercent) {

        double resist = isMagic ? targetMR : targetAR;
        double flatPen = isMagic ? mpenFlat : apenFlat;
        double percentPen = isMagic ? mpenPercent : apenPercent;

        double effectiveResist = Math.max(0, resist - flatPen);
        effectiveResist = effectiveResist * (1.0 - percentPen / 100.0);

        return damage / (1.0 + (effectiveResist / 100.0));
    }

    public double getPlayerCritChance(Player player) {
        if (itemStatsManager != null) {
            return itemStatsManager.getItemCC(player);
        }
        return 0;
    }

    public static boolean criticalChance(Player player, double playerCritChance) {
        return CritManager.getInstance().rollCrit(player, playerCritChance);
    }

    public static double getCritDamageMultiplier(Player player) {
        PlayerStats stats = PlayerStats.getOrCreate(player);
        double scaled = CRIT_DAMAGE_MULTIPLIER * (1.0 + stats.getPlayerCSD(player) / 100.0);
        return scaled + stats.getCritDamageBonus(player);
    }

    public static double levelBasedBonusForLevel(double leagueLevel) {
        if (leagueLevel >= 18) {
            return LEVEL_18_BASE_BONUS_MULTIPLIER;
        } else if (leagueLevel >= 13) {
            return LEVEL_13_BASE_BONUS_MULTIPLIER;
        } else if (leagueLevel >= 8) {
            return LEVEL_8_BASE_BONUS_MULTIPLIER;
        } else if (leagueLevel >= 3) {
            return LEVEL_3_BASE_BONUS_MULTIPLIER;
        } else {
            return BASE_MULTIPLIER;
        }
    }

    /**
     * Lets the attacker's runes react to (and increase) damage they are about to deal, for example
     * Coup de Grace. Used for basic attacks, projectiles and ability damage, right before the damage is applied.
     *
     * @return the damage that should be dealt
     */
    public static double applyOutgoingPlayerDamageRunes(Player attacker, org.bukkit.entity.LivingEntity target, double damage) {
        var runeManager = LeagueMechanics.getInstance().getRuneManager();
        if (runeManager == null) {
            return damage;
        }
        dev.ixpu.leaguemechanics.entity.player.PlayerRuneData runeData = runeManager.getPlayerRuneData(attacker);
        if (runeData == null) {
            return damage;
        }
        double result = damage;
        for (CooldownHandler rune : runeData.getAllRunes()) {
            if (rune != null) {
                result = rune.modifyOutgoingDamage(attacker, target, result);
            }
        }
        return result;
    }

    /**
     * Lets the victim's runes react to (and reduce) damage a player is about to deal to them, for example
     * Bone Plating. Used for basic attacks, projectiles and ability damage, right before the damage is applied.
     *
     * @return the damage the victim should take
     */
    public static double applyIncomingPlayerDamageRunes(Player victim, Player attacker, double damage) {
        var runeManager = LeagueMechanics.getInstance().getRuneManager();
        if (runeManager == null) {
            return damage;
        }
        dev.ixpu.leaguemechanics.entity.player.PlayerRuneData runeData = runeManager.getPlayerRuneData(victim);
        if (runeData == null) {
            return damage;
        }
        double result = damage;
        for (CooldownHandler rune : runeData.getAllRunes()) {
            if (rune != null) {
                result = rune.modifyIncomingPlayerDamage(victim, attacker, result);
            }
        }
        return result;
    }

    public double getTargetAR(Entity target) {
        if (target instanceof Player targetPlayer) {
            return PlayerStats.getOrCreate(targetPlayer).getPlayerAR(targetPlayer);
        } else if (MobStats.isSupportedMob(target)) {
            return MobStats.getMobAR(target);
        }
        return 0;
    }

    public double getTargetMR(Entity target) {
        if (target instanceof Player targetPlayer) {
            return PlayerStats.getOrCreate(targetPlayer).getPlayerMR(targetPlayer);
        } else if (MobStats.isSupportedMob(target)) {
            return MobStats.getMobMR(target);
        }
        return 0;
    }

    public double getDoransOnHitAD(Entity entity) {
        if (!(entity instanceof Player player)) {
            return 0;
        }

        double bonus = 0;
        for (org.bukkit.inventory.ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType().isAir()) {
                continue;
            }

            String itemId = ItemModifier.getItemId(item);
            if (itemId != null && (itemId.equals("dorans-ring") || itemId.equals("dorans-shield"))) {
                bonus += 10;
            }
        }
        return bonus;
    }
}