package dev.ixpu.leaguemechanics.entity.player.spells;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.manager.DamageManager;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.List;

public abstract class SummonerSpell {
    protected final LeagueMechanics plugin;
    private final String id;
    private final String displayName;
    private final String iconKey;
    private final String model;
    private final String fallbackModel;

    protected SummonerSpell(LeagueMechanics plugin, String id, String displayName, String model, String fallbackModel) {
        this.plugin = plugin;
        this.id = id;
        this.displayName = displayName;
        this.iconKey = "spells." + id;
        this.model = model;
        this.fallbackModel = fallbackModel;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getIconKey() {
        return iconKey;
    }

    public String getModel() {
        return model;
    }

    public String getFallbackModel() {
        return fallbackModel;
    }

    protected double cfg(String key, double fallback) {
        return plugin.getConfig().getDouble("summoner-spells." + id + "." + key, fallback);
    }

    /** Color of this spell's active timer on the action bar. */
    public String getTimerColor() {
        return "§b";
    }

    public abstract double getDefaultCooldownSeconds();

    public double getBaseCooldownSeconds() {
        return Math.max(0.0, cfg("cooldown-seconds", getDefaultCooldownSeconds()));
    }

    /** Base cooldown reduced by the level bonus percent (1.07% to 1.90%). */
    public double getCooldownSeconds(Player player) {
        return Math.max(0.0, getBaseCooldownSeconds() * (1.0 - levelBonus(player) / 100.0));
    }

    protected double levelBonus(Player player) {
        return DamageManager.levelBasedBonusForLevel(PlayerStats.getOrCreate(player).getLeagueLevel());
    }

    public abstract List<String> getDescription();

    /** Hit spells have no cast, they trigger when the player hits a target while holding the spell item. */
    public boolean isHitTriggered() {
        return false;
    }

    public boolean canCastWhileCrowdControlled() {
        return false;
    }

    /** Right click cast. Returns true when the spell was cast, which starts the cooldown. */
    public boolean cast(Player caster) {
        return false;
    }

    /** Called on a melee hit while the spell item is held. Returns true when the spell triggered. */
    public boolean onHit(Player attacker, LivingEntity target) {
        return false;
    }
}
