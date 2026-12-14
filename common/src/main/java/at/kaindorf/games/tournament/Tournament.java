package at.kaindorf.games.tournament;

import at.kaindorf.games.BedwarsRel;
import at.kaindorf.games.exceptions.exist.TournamentEntityExistsException;
import at.kaindorf.games.exceptions.exist.TourneyPlayerExistsException;
import at.kaindorf.games.exceptions.exist.TourneyTeamExistsException;
import at.kaindorf.games.exceptions.missing.TournamentEntityMissingException;
import at.kaindorf.games.game.Game;
import at.kaindorf.games.game.GameState;
import at.kaindorf.games.statistics.PlayerStatistic;
import at.kaindorf.games.tournament.models.*;
import at.kaindorf.games.tournament.models.structure.TournamentStructure;
import at.kaindorf.games.tournament.rounds.GroupStage;
import at.kaindorf.games.tournament.rounds.KoStage;
import at.kaindorf.games.utils.NameTagHandler;
import at.kaindorf.games.utils.Pair;
import com.google.common.collect.ImmutableMap;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Method;
import java.util.*;
import java.util.logging.Level;
import java.util.stream.Collectors;

@Data
public class Tournament {
  private static Tournament instance;

  private KoStage koStage;
  private GroupStage groupStage;

  @Getter
  @Setter
  private boolean proceedFromUserWait = false;

  @Setter
  private TournamentStructure tournamentStructure;

  @Getter
  @Setter
  private CurrentState currentState;

  private int lanTeamSizes = 2;

  public static Tournament getInstance() {
    if (instance == null) {
      instance = new Tournament();
    }
    return instance;
  }

  private List<TourneyGroup> groups;
  private List<TourneyTeam> allTeams;
  private List<TourneyPlayer> players;

  private List<TourneyTeam> remainingTeams;

  private Tournament() {
    this.groups = new LinkedList<>();
    this.allTeams = new ArrayList<>();
    this.players = new ArrayList<>();
    this.remainingTeams = new ArrayList<>();
    this.currentState = CurrentState.NOT_STARTED; // skip group stage => TODO: Implement Group Stage
  }

  public void addGroup(String name) throws TournamentEntityExistsException {
    addGroup(TourneyGroup.currentId + 1, name);
  }

  public void addGroup(int id, String name) throws TournamentEntityExistsException {
    Optional<TourneyGroup> optional = groups.stream().filter(g -> g.getName().equals(name)).findFirst();
    if (optional.isPresent()) {
      throw new TournamentEntityExistsException(BedwarsRel._l("tourney.errors.groupexists", ImmutableMap.of("name", name)));
    }
    TourneyGroup group = new TourneyGroup(id, name);
    groups.add(group);
  }

  public TourneyTeam addTeam(String name) throws  TournamentEntityExistsException {
    return this.addTeam(name, null);
  }

  public TourneyTeam addTeam(String name, String shortname) throws TournamentEntityExistsException {
    return this.addTeam(TourneyTeam.currentId+1, name, shortname, "");
  }

  public TourneyTeam addTeam(int id, String name, String shortname, String groupName) throws TournamentEntityExistsException {
    Optional<TourneyTeam> optional = allTeams.stream().filter(t -> t.getName().equals(name)).findFirst();
    if (optional.isPresent()) {
      throw new TourneyTeamExistsException(name);
    }
    TourneyTeam team = new TourneyTeam(id, name, shortname);

    BedwarsRel.getInstance().getScoreboardManager();
    allTeams.add(team);
    if (!groupName.isEmpty()) {
      this.getGroup(groupName).addTeam(team);
    }
    return team;
  }

  public void addPlayer(String uuid, String teamName) throws TournamentEntityExistsException, TournamentEntityMissingException {
    addPlayer(uuid, teamName, 0, 0);
  }

  public void addPlayer(String uuid, String teamName, int kills, int destroyedBeds) throws TournamentEntityExistsException, TournamentEntityMissingException {
    addPlayer(TourneyPlayer.currentId + 1, uuid, teamName, kills, destroyedBeds);
  }

  public void addPlayer(int id, String uuid, String teamName, int kills, int destroyedBeds) throws TournamentEntityExistsException, TournamentEntityMissingException {
    Optional<TourneyPlayer> optional = players.stream().filter(p -> p.getUuid().equals(uuid)).findFirst();
    if (optional.isPresent()) {
      throw new TourneyPlayerExistsException(uuid);
    }
    TourneyPlayer player = new TourneyPlayer(id, uuid, null, kills, destroyedBeds);
    Optional<TourneyTeam> team = this.getTeam(teamName);
    if(team.isPresent()) {
      team.get().addPlayer(player);
      players.add(player);
    } else {
      throw new TournamentEntityMissingException(BedwarsRel._l("tourney.errors.teamnotexistslong", ImmutableMap.of("name", teamName)));
    }
  }


  private TourneyGroup getGroup(String name) {
    return groups.stream().filter(g -> g.getName().equals(name)).findFirst().get();
  }

  private Optional<TourneyTeam> getTeam(String name) {
    return allTeams.stream().filter(t -> t.getName().equals(name)).findFirst();
  }

  public void clear() {
    this.players.clear();
    this.allTeams.clear();
    this.groups.clear();
    NameTagHandler.getInstance().clearAllTags();
    TourneyTeam.usedShortNames.clear();
  }

  public void show() {
    String ts = allTeams.stream().map(TourneyTeam::getName).reduce((g1, g2) -> g1 + ", " + g2).orElse("-");
    String ps = players.stream().map(TourneyPlayer::getUuid).reduce((g1, g2) -> g1 + ", " + g2).orElse("-");

    Bukkit.getLogger().info("Teams: " + ts);
    Bukkit.getLogger().info("Players: " + ps);
  }

  public void generateNewRoundKoMatches(List<TourneyTeam> teams) {
    KoStage stage = koStage == null ? new KoStage(tournamentStructure) : koStage;
    stage.generateNewRoundOfKoStage(teams);
    koStage = stage;
  }

  private void finish() {
    BukkitTask task = BedwarsRel.getInstance().getGameLoopTask();
    if (task != null) {
      task.cancel();
      BedwarsRel.getInstance().setGameLoopTask(null);
    }
  }

  public void announceWinner() {
    finish();
    if (remainingTeams.size() != 1) {
      Bukkit.getLogger().info("Tournament ended without a winner. Remaining teams: " + remainingTeams.size());
      return;
    }

    TourneyTeam winnerTeam = remainingTeams.get(0);

    // add to tournament Win to playerstatistics
    if (BedwarsRel.getInstance().statisticsEnabled()) {
      winnerTeam.getPlayers().forEach(player -> {
        OfflinePlayer offlinePlayer = BedwarsRel.getInstance().getServer().getOfflinePlayer(UUID.fromString(player.getUuid()));
        PlayerStatistic winner = BedwarsRel.getInstance().getPlayerStatisticManager().getStatistic(offlinePlayer);

        winner.setCurrentTournamentWins(winner.getCurrentTournamentWins() + 1);
        winner.setCurrentScore(winner.getCurrentScore() + BedwarsRel
            .getInstance().getIntConfig("statistics.scores.tournamentWin", 150));

        BedwarsRel.getInstance().getPlayerStatisticManager().storeStatistic(winner);
      });

    }

    try {
      for (Player p : Bukkit.getServer().getOnlinePlayers()) {

        Class<?> clazz = Class.forName("at.kaindorf.games.com."
            + BedwarsRel.getInstance().getCurrentVersion().toLowerCase() + ".Title");
        Method showTitle = clazz
            .getDeclaredMethod("showTitle", Player.class, String.class,
                double.class, double.class, double.class);

        double titleFadeIn =
            BedwarsRel.getInstance().getConfig()
                .getDouble("titles.win.title-fade-in", 1.5);
        double titleStay =
            BedwarsRel.getInstance().getConfig().getDouble("titles.win.title-stay", 5.0);
        double titleFadeOut =
            BedwarsRel
                .getInstance().getConfig().getDouble("titles.win.title-fade-out", 2.0);

        showTitle.invoke(null, p, ChatColor.GOLD + winnerTeam.getName() + " has won", titleFadeIn, titleStay, titleFadeOut);
      }
    } catch (Exception e) {
      Bukkit.getLogger().log(Level.SEVERE, e.getMessage());
    }
    Bukkit.getLogger().info("We have a Winner!!! - " + winnerTeam.getName());
  }

  public boolean isTournamentRunning() {
    return BedwarsRel.getInstance().getGameLoopTask() != null;
  }

  public void identifyOnlinePlayers() {
    players.forEach(TourneyPlayer::initPlayer);
  }

  public Optional<TourneyTeam> getTourneyTeamOfPlayer(Player player) {
    return allTeams.stream().filter(t -> t.getPlayers().stream().map(p -> UUID.fromString(p.getUuid())).anyMatch(p -> p.compareTo(player.getUniqueId()) == 0)).findFirst();
  }

  void abort() {
    finish();
    currentState = CurrentState.NOT_STARTED;
    proceedFromUserWait = false;
    stopTournamentGames();
  }

  private void stopTournamentGames() {
    for (Game game : new ArrayList<>(BedwarsRel.getInstance().getGameManager().getGames())) {
      if (game.getMatch() != null && game.stop()) {
        game.setState(GameState.WAITING);
      }
    }
  }

  public Optional<TourneyTeam> getTeamPerName(String name) {
    return this.allTeams.stream().filter(t -> t.getName().equals(name)).findFirst();
  }

  public boolean deleteTourneyTeamByName(String name) {
    Optional<TourneyTeam> optional = allTeams.stream().filter(t -> t.getName().equals(name)).findFirst();

    if (!optional.isPresent()) {
      return false;
    }

    TourneyTeam team = optional.get();
    this.allTeams.remove(team);
    this.remainingTeams.removeIf(remainingTeam -> remainingTeam.getId() == team.getId());
    TourneyTeam.usedShortNames.remove(team.getShortname());

    // remove from the group
    if (groupStage != null) {
      groups.forEach(g -> g.getTeams().removeIf(t -> t.getId() == team.getId()));
      groups.removeIf(g -> g.getTeams().size() == 0);
    }

    // remove from the To do groupStage matches and from the to do matches of the current ko round
    List<TourneyMatch> matches = new LinkedList<>();
    if (groupStage != null) {
      matches.addAll(groupStage.getMatchesToDo());
    }
    if (koStage != null && koStage.getCurrentKoRound() != null) {
      matches.addAll(koStage.getCurrentKoRound().getMatchesTodo());
    }

    for(TourneyMatch match: matches) {
      if(match.getTeams().stream().anyMatch(t -> t.getId() == team.getId())) {
        if (match.isRunning()) {
          Game game = match.getGame();
          game.stop();
          game.setState(GameState.WAITING);
        }
        match.setTeams(match.getTeams().stream().filter(t -> t.getId() != team.getId()).collect(Collectors.toList()));
      }
    }


    return true;
  }

  public boolean addPointsToTeam(String team, int points) {
    Optional<TourneyTeam> optional = allTeams.stream().filter(t -> t.getName().equals(team)).findFirst();

    if (!optional.isPresent()) {
      return false;
    }

    TourneyTeam tourneyTeam = optional.get();
    if (tourneyTeam.getStatistics().size() == 0) {
      return false;
    }
    tourneyTeam.getStatistics().get(tourneyTeam.getStatistics().size() - 1).addPoints(points);

    return true;

  }

  public TourneyTeam findWinner(List<TourneyTeam> teams, List<TourneyMatch> matches) {
    List<TourneyTeam> winner = new LinkedList<>();
    winner.add(teams.get(0));
    long maxWins = teams.get(0).getStatistics().stream().filter(st -> matches.contains(st.getMatch()) && st.isWin()).count();

    for (int i = 1; i < teams.size(); i++) {
      long wins = teams.get(i).getStatistics().stream().filter(st -> matches.contains(st.getMatch()) && st.isWin()).count();

      if (wins > maxWins) {
        winner = new LinkedList<>();
        winner.add(teams.get(i));
        maxWins = wins;
      } else if (wins == maxWins) {
        winner.add(teams.get(i));
      }
    }

    if (winner.size() == 1) {
      return winner.get(0);
    }

    List<Pair<TourneyTeam, Integer>> winners = new LinkedList<>();

    for (TourneyTeam team : winner) {
      List<TourneyGameStatistic> stats = team.getStatistics().stream().filter(st -> matches.contains(st.getMatch()) && st.isWin()).collect(Collectors.toList());
      int points = stats.stream().map(TourneyGameStatistic::calculatePoints).reduce(Integer::sum).orElse(0);
      winners.add(new Pair<>(team, points * -1));
    }

    winners.sort(Comparator.comparingInt(Pair::getSecond));
    return winners.get(0).getFirst();
  }

  public void removeMissingTeams() throws Exception {
    if(groupStage != null || koStage != null) {
      throw new Exception(BedwarsRel._l("tourney.errors.tournamentalreadyrunning"));
    }
    this.identifyOnlinePlayers();
    allTeams.removeIf(t -> t.numberOfPlayersOnline() == 0);
  }

  public void removeTeam(String name) {
    this.allTeams.removeIf(t -> t.getName().equals(name));
  }
}
