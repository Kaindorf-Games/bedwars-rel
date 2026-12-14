package at.kaindorf.games.commands.Tournament;

import at.kaindorf.games.BedwarsRel;
import at.kaindorf.games.commands.BaseCommand;
import at.kaindorf.games.commands.arguments.CommandArgument;
import at.kaindorf.games.commands.ICommand;
import at.kaindorf.games.events.TournamentStartEvent;
import at.kaindorf.games.game.GameState;
import at.kaindorf.games.tournament.Tournament;
import at.kaindorf.games.tournament.TourneyProperties;
import at.kaindorf.games.tournament.models.CurrentState;
import at.kaindorf.games.tournament.models.TourneyMatch;
import at.kaindorf.games.tournament.models.structure.TournamentStructure;
import at.kaindorf.games.utils.ChatWriter;
import com.google.gson.Gson;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class StartTournamentCommand extends BaseCommand implements ICommand {
  public StartTournamentCommand(BedwarsRel plugin) {
    super(plugin);
  }

  @Override
  public boolean execute(CommandSender sender, ArrayList<String> args) {
    if (!sender.hasPermission("tourney." + this.getPermission())) {
      ChatWriter.wrongPermissionMessage(sender);
      return false;
    }

    if(!this.checkIfTournamentCanBeStarted(sender)) return true;

    TournamentStructure structure = null;
    try {
      structure = validateInput(args.get(0));
    } catch (Exception e) {
      sender.sendMessage(ChatColor.RED + e.getMessage());
      return true;
    }

    resetTournament();

    Tournament.getInstance().setTournamentStructure(structure);
    TournamentStartEvent event = new TournamentStartEvent();
    BedwarsRel.getInstance().getServer().getPluginManager().callEvent(event);
    return true;
  }

  private boolean checkIfTournamentCanBeStarted(CommandSender sender) {
    if(Tournament.getInstance().getAllTeams().isEmpty()) {
      sender.sendMessage(ChatColor.YELLOW + BedwarsRel._l("tourney.errors.addteamsfirst"));
      return false;
    }

    if(Tournament.getInstance().isTournamentRunning()) {
      sender.sendMessage(ChatColor.YELLOW + BedwarsRel._l("tourney.errors.tournamentalreadystarted"));
      return false;
    }

    return true;
  }

  private TournamentStructure parseTournamentStructure(File file) throws Exception {
    if(!file.exists())
      throw new Exception(BedwarsRel._l("tourney.errors.filenotfound"));

    Gson gson = new Gson();

    try (FileReader reader = new FileReader(file)) {
      return gson.fromJson(reader, TournamentStructure.class);
    } catch (Exception e) {
      throw new Exception(BedwarsRel._l("tourney.errors.invalidfile"));
    }
  }

  private TournamentStructure validateInput(String fileName) throws Exception {
    if(StringUtils.isBlank(fileName))
      throw new Exception(BedwarsRel._l("tourney.errors.invalidinput"));

    File tournamentFile = new File(getPlugin().getDataFolder()+"/tournament/", fileName);

    TournamentStructure tournamentStructure = parseTournamentStructure(tournamentFile);

    Integer maxGameSize = tournamentStructure.maxGameSize();

    if(BedwarsRel.getInstance().getGameManager().getGames().stream().filter(g -> g.getState() != GameState.STOPPED).map(g -> g.getTeams().size()).noneMatch(s -> s >= maxGameSize))
      throw new Exception(BedwarsRel._l("tourney.errors.nomapwithsize"));

    return tournamentStructure;
  }

  private void resetTournament() {
    // delete existing log File
    if(TourneyProperties.logFile.exists()) {
      TourneyProperties.logFile.delete();
    }

    Tournament.getInstance().getGroups().clear();
    Tournament.getInstance().getAllTeams().forEach(t -> t.setGroup(null));

    // reset groupstage and kostage
    Tournament.getInstance().setKoStage(null);
    Tournament.getInstance().setGroupStage(null);
    TourneyMatch.resetId();

    // reset tournament structure
    Tournament.getInstance().setTournamentStructure(null);
    Tournament.getInstance().setCurrentState(CurrentState.KO_STAGE_INIT);

    // reset remove All statistics
    Tournament.getInstance().getAllTeams().forEach(t -> t.getStatistics().clear());
  }

  @Override
  public String[] getArguments() {
    return new String[]{"fileName<str>"};
  }

  @Override
  public CommandArgument[] getNewArguments() {
    return new CommandArgument[]{new CommandArgument("fileName", String.class)};
  }

  @Override
  public String getCommand() {
    return "start";
  }

  @Override
  public String getDescription() {
    return BedwarsRel._l("commands.tourney.starttournament.description");
  }

  @Override
  public String getName() {
    return BedwarsRel._l("commands.tourney.starttournament.name");
  }

  @Override
  public String getPermission() {
    return "manage";
  }

  @Override
  public List<BedwarsRel.Mode> blockDuringMode() {
    return Arrays.asList(BedwarsRel.Mode.NORMAL);
  }
}
