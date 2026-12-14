package at.kaindorf.games.commands.Tournament;

import at.kaindorf.games.BedwarsRel;
import at.kaindorf.games.commands.BaseCommand;
import at.kaindorf.games.commands.ICommand;
import at.kaindorf.games.tournament.Tournament;
import at.kaindorf.games.utils.ChatWriter;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;

public class ProceedFromUserWaitCommand extends BaseCommand implements ICommand {
    public ProceedFromUserWaitCommand(BedwarsRel plugin) {
        super(plugin);
    }

    @Override
    public boolean execute(CommandSender sender, ArrayList<String> args) {
        if (!sender.hasPermission("tourney." + this.getPermission())) {
            ChatWriter.wrongPermissionMessage(sender);
            return false;
        }

        Tournament.getInstance().setProceedFromUserWait(true);
        sender.sendMessage(ChatColor.GREEN + BedwarsRel._l("tourney.info.proceedwait"));
        return true;
    }

    @Override
    public String getCommand() {
        return "proceedwait";
    }

    @Override
    public String getDescription() {
        return "Proceed in game loop if in WAIT_FOR_ADMIN state";
    }

    @Override
    public String getName() {
        return "proceedwait";
    }

    @Override
    public String getPermission() {
        return "manage";
    }
}
