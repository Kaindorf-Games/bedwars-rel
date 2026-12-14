package at.kaindorf.games.commands.Tournament;

import at.kaindorf.games.BedwarsRel;
import at.kaindorf.games.commands.BaseCommand;
import at.kaindorf.games.commands.ICommand;
import at.kaindorf.games.tournament.Tournament;
import at.kaindorf.games.utils.ChatWriter;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;

public class ShowCurrentTournamentStateCommand extends BaseCommand implements ICommand {
    public ShowCurrentTournamentStateCommand(BedwarsRel plugin) {
        super(plugin);
    }

    @Override
    public boolean execute(CommandSender sender, ArrayList<String> args) {
        if (!sender.hasPermission("tourney." + this.getPermission())) {
            ChatWriter.wrongPermissionMessage(sender);
            return false;
        }

        sender.sendMessage(ChatColor.GREEN + BedwarsRel._l("tourney.info.currentstate") + ": " + Tournament.getInstance().getCurrentState());
        return true;
    }

    @Override
    public String getCommand() {
        return "currentstate";
    }

    @Override
    public String getDescription() {
        return "See current tournament state";
    }

    @Override
    public String getName() {
        return "currentstate";
    }

    @Override
    public String getPermission() {
        return "manage";
    }
}
