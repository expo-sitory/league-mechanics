package dev.ixpu.leaguemechanics.rune.slots.domination;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import dev.ixpu.leaguemechanics.util.ShopCurrency;
import org.bukkit.entity.Player;
import org.bukkit.configuration.ConfigurationSection;

public class TreasureHunter extends HunterRune {

    private final double moneyPerStack;

    public TreasureHunter(ConfigurationSection config, CooldownGate gate) {
        super("treasure-hunter", config, gate);
        this.moneyPerStack = config("money-per-stack", 50.0);
    }

    @Override
    public void onTakedown(Player attacker, Player victim, boolean isKill) {
        if (!isKill) {
            return;
        }
        int stacks = getStacks(attacker);
        int amount = (int) Math.round(moneyPerStack * stacks);
        if (amount <= 0) {
            return;
        }
        ShopCurrency.deposit(attacker, amount);

        DebugLogger.debug(attacker, "§f[§dSource§f] [§6Treasure Hunter§f] +§d" + amount + " §fmoney (" + stacks + " stacks)");
    }
}
