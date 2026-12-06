package org.moboxmc.MoBoxGame.DeathSwap.Command;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.DeathSwap.MoBoxGameDeathSwap;
import org.moboxmc.MoBoxGame.DeathSwap.Game.GameManager;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * /mobogame-deathswap 与 /mbds 命令。
 */
public final class DeathSwapCommand implements CommandExecutor,TabCompleter {
    private static final String PERMISSION_PLAY = "moboxgame.deathswap.play";
    private static final String PERMISSION_ADMIN = "moboxgame.deathswap.admin";

    private final MoBoxGameDeathSwap plugin;
    private final GameManager manager;
    private final MessageService messages;

    public DeathSwapCommand(MoBoxGameDeathSwap plugin,GameManager manager,MessageService messages) {
        this.plugin = plugin;
        this.manager = manager;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if (!sender.hasPermission(PERMISSION_PLAY) && !sender.hasPermission(PERMISSION_ADMIN)) {
            sender.sendMessage(messages.getWithPrefix("general.no-permission"));
            return true;
        }
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            showHelp(sender);
            return true;
        }
        String sub = args[0].toLowerCase();
        if ("status".equals(sub)) {
            sendLines(sender,manager.statusLines());
            return true;
        }
        if ("leave".equals(sub)) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(messages.getWithPrefix("general.player-only"));
                return true;
            }
            if (!manager.requestLeave((Player)sender)) {
                sender.sendMessage(messages.getWithPrefix("command.leave-unavailable"));
            }
            return true;
        }
        if (!sender.hasPermission(PERMISSION_ADMIN)) {
            sender.sendMessage(messages.getWithPrefix("general.no-permission"));
            return true;
        }
        if ("start".equals(sub)) {
            if (!manager.forceStart()) {
                sender.sendMessage(messages.getWithPrefix("command.start-failed"));
            } else {
                sender.sendMessage(messages.getWithPrefix("command.start-success"));
            }
            return true;
        }
        if ("stop".equals(sub)) {
            if (!manager.stopMatch()) {
                sender.sendMessage(messages.getWithPrefix("command.stop-failed"));
            } else {
                sender.sendMessage(messages.getWithPrefix("command.stop-success"));
            }
            return true;
        }
        if ("swap".equals(sub)) {
            if (!manager.forceSwap()) {
                sender.sendMessage(messages.getWithPrefix("command.swap-failed"));
            } else {
                sender.sendMessage(messages.getWithPrefix("command.swap-success"));
            }
            return true;
        }
        if ("finish".equals(sub)) {
            if (args.length < 2) {
                sender.sendMessage(messages.getWithPrefix("command.usage-finish"));
                return true;
            }
            if (!manager.forceFinish(args[1])) {
                sender.sendMessage(messages.getWithPrefix("command.finish-failed",args[1]));
            } else {
                sender.sendMessage(messages.getWithPrefix("command.finish-success",args[1]));
            }
            return true;
        }
        if ("debug".equals(sub)) {
            sendLines(sender,manager.debugLines());
            return true;
        }
        if ("reload".equals(sub)) {
            if (!plugin.reloadPluginConfig()) {
                sender.sendMessage(messages.getWithPrefix("command.reload-busy"));
            }
            return true;
        }
        sender.sendMessage(messages.getWithPrefix("general.unknown-command"));
        return true;
    }

    private void showHelp(CommandSender sender) {
        List<String> lines = messages.getList("help.lines");
        for (String line : lines) {
            sender.sendMessage(messages.prefix() + line);
        }
        if (sender.hasPermission(PERMISSION_ADMIN)) {
            List<String> admin = messages.getList("help.admin-lines");
            for (String line : admin) {
                sender.sendMessage(messages.prefix() + line);
            }
        }
    }

    private void sendLines(CommandSender sender,List<String> lines) {
        for (String line : lines) {
            sender.sendMessage(messages.getWithPrefix("command.status-line",line));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args) {
        List<String> result = new ArrayList<String>();
        if (args.length == 1) {
            add(result,sender,"status",PERMISSION_PLAY);
            add(result,sender,"leave",PERMISSION_PLAY);
            add(result,sender,"help",PERMISSION_PLAY);
            add(result,sender,"start",PERMISSION_ADMIN);
            add(result,sender,"stop",PERMISSION_ADMIN);
            add(result,sender,"swap",PERMISSION_ADMIN);
            add(result,sender,"finish",PERMISSION_ADMIN);
            add(result,sender,"debug",PERMISSION_ADMIN);
            add(result,sender,"reload",PERMISSION_ADMIN);
            return filter(result,args[0]);
        }
        if (args.length == 2 && "finish".equalsIgnoreCase(args[0]) && sender.hasPermission(PERMISSION_ADMIN)) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                result.add(player.getName());
            }
            return filter(result,args[1]);
        }
        return result;
    }

    private void add(List<String> result,CommandSender sender,String value,String permission) {
        if (sender.hasPermission(permission) || sender.hasPermission(PERMISSION_ADMIN)) {
            result.add(value);
        }
    }

    private List<String> filter(List<String> values,String prefix) {
        List<String> result = new ArrayList<String>();
        String lower = prefix == null ? "" : prefix.toLowerCase();
        for (String value : values) {
            if (value.toLowerCase().startsWith(lower)) {
                result.add(value);
            }
        }
        return result;
    }
}