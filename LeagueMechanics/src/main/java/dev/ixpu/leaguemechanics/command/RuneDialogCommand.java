package dev.ixpu.leaguemechanics.command;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class RuneDialogCommand implements CommandExecutor {
    private final LeagueMechanics plugin;

    public RuneDialogCommand(LeagueMechanics plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("§cOnly players can use this command."));
            return true;
        }
        if (!player.hasPermission("leaguemechanics.user")) {
            player.sendMessage(Component.text("§cYou don't have permission to use this command."));
            return true;
        }
        if (plugin.getRuneDialogs() == null) {
            player.sendMessage(Component.text("§cThe rune menu needs a Paper 1.21.7 or newer server. Use /lm runes select instead."));
            return true;
        }
        plugin.getRuneDialogs().open(player);
        return true;
    }
}
