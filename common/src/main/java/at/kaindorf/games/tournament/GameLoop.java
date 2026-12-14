package at.kaindorf.games.tournament;

import at.kaindorf.games.BedwarsRel;
import at.kaindorf.games.game.Game;
import at.kaindorf.games.game.GameState;
import at.kaindorf.games.game.Team;
import at.kaindorf.games.tournament.models.CurrentState;
import at.kaindorf.games.tournament.models.TourneyGameStatistic;
import at.kaindorf.games.tournament.models.TourneyKoMatch;
import at.kaindorf.games.tournament.models.TourneyMatch;
import at.kaindorf.games.tournament.models.TourneyPlayer;
import at.kaindorf.games.tournament.models.TourneyTeam;
import at.kaindorf.games.tournament.rounds.KoRound;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class GameLoop extends BukkitRunnable {
    private final Tournament tournament;

    public GameLoop() {
        this.tournament = Tournament.getInstance();
    }

    @Override
    public void run() {
        try {
            tournament.identifyOnlinePlayers();

            CurrentState newState = tournament.getCurrentState();
            switch (tournament.getCurrentState()) {
                case NOT_STARTED:
                    newState = CurrentState.KO_STAGE_INIT;
                    break;
                case WAIT_FOR_ADMIN:
                    // wait until all players are ready, before proceeding to the next round
                    if (tournament.isProceedFromUserWait()) {
                        tournament.setProceedFromUserWait(false);
                        newState = CurrentState.KO_STAGE_NEW_ROUND;
                    }
                    break;
                case GROUP_STAGE_INIT:
                case GROUP_STAGE:
                case TRANSITION:
                    throw new UnsupportedOperationException("No implemented yet"); // TODO: implement Group Stage
                case KO_STAGE_INIT:
                    tournament.setRemainingTeams(new ArrayList<>(tournament.getAllTeams()));
                    newState = CurrentState.KO_STAGE_NEW_ROUND;
                    break;
                case KO_STAGE_NEW_ROUND:
                    if (tournament.getRemainingTeams().isEmpty()) {
                        newState = CurrentState.END;
                    } else {
                        tournament.generateNewRoundKoMatches(tournament.getRemainingTeams());
                        newState = CurrentState.KO_STAGE;
                    }
                    break;
                case KO_STAGE:
                    KoRound currentKoRound = tournament.getKoStage().getCurrentKoRound();
                    if (currentKoRound.isFinished()) {
                        List<TourneyTeam> advancingTeams = currentKoRound.findAdvancingTeams(tournament.getAllTeams());
                        tournament.setRemainingTeams(advancingTeams);
                        newState = currentKoRound.isFinal() || advancingTeams.isEmpty()
                                ? CurrentState.END : CurrentState.WAIT_FOR_ADMIN;
                    } else {
                        scheduleKoRound(currentKoRound, getWaitingGames(currentKoRound.getMaps()));
                    }
                    break;
                case END:
                    tournament.announceWinner();
                    return;
            }

            tournament.setCurrentState(newState);

            /*
            // TODO: reactivate Leaderboard
            BedwarsRel plugin = BedwarsRel.getInstance();
            if (plugin.isLeaderboardActive() && plugin.getActiveLeaderboard() instanceof KoLeaderboard) {
                KoLeaderboard leaderboard = (KoLeaderboard) plugin.getActiveLeaderboard();
                leaderboard.setStages(tournament.getGroups(), tournament.getKoStage(), tournament.getCurrentState());
            }*/


        } catch (Exception e) {
            BedwarsRel.getInstance().getLogger().log(Level.SEVERE, "Tournament stopped in state " + tournament.getCurrentState(), e);
            tournament.abort();
        }
    }

    private List<Game> getWaitingGames(List<String> maps) {
        List<Game> waitingGames = BedwarsRel.getInstance().getGameManager()
                .getGames().stream().filter(game -> game.getMatch() == null && game.getState() == GameState.WAITING && maps.contains(game.getName()))
                .collect(Collectors.toList());
        Collections.shuffle(waitingGames);
        return waitingGames;
    }

    static void scheduleKoRound(KoRound round, List<Game> waitingGames) {
        List<TourneyKoMatch> matches = round.getMatchesTodo();
        scheduleMatches(matches, waitingGames, round::matchPlayed,
                match -> match.getRematch() == null || !matches.contains(match.getRematch()));
    }

    static <M extends TourneyMatch> void scheduleMatches(List<M> pendingMatches, List<Game> waitingGames,
                                                        Consumer<M> completeMatch, Predicate<M> canPlay) {
        // A walkover updates the stage's pending list, so iterate over a copy.
        for (M match : new ArrayList<>(pendingMatches)) {
            if (match.isRunning()) {
                joinWaitingPlayers(match);
                continue;
            }
            if (!canPlay.test(match)) {
                continue;
            }

            List<TourneyTeam> teams = match.getTeams();
            if (teams.isEmpty()) {
                pendingMatches.remove(match);
            } else if (teams.size() == 1) {
                teams.get(0).addStatistic(new TourneyGameStatistic(TourneyGameStatistic.currentId++, match, 0, 0, true, 0));
                completeMatch.accept(match);
            } else if (!waitingGames.isEmpty() && teams.stream().allMatch(TourneyTeam::isReady)) {
                tryToStartMatch(match, waitingGames);
            }
        }
    }

    private static void tryToStartMatch(TourneyMatch match, List<Game> waitingGames) {
        List<TourneyTeam> teams = new ArrayList<>(match.getTeams());
        teams.sort(Comparator.comparingInt((TourneyTeam team) -> team.getPlayers().size()).reversed());

        for (Iterator<Game> iterator = waitingGames.iterator(); iterator.hasNext(); ) {
            Game game = iterator.next();
            List<Map.Entry<String, Team>> arenaTeams = new ArrayList<>(game.getTeams().entrySet());
            Collections.shuffle(arenaTeams);
            arenaTeams.sort(Comparator.comparingInt((Map.Entry<String, Team> entry) -> entry.getValue().getMaxPlayers()).reversed());
            if (!hasRoomForTeams(teams, arenaTeams)) {
                continue;
            }

            iterator.remove();
            startMatch(match, game, teams, arenaTeams);
            return;
        }
    }

    private static boolean hasRoomForTeams(List<TourneyTeam> teams, List<Map.Entry<String, Team>> arenaTeams) {
        if (arenaTeams.size() < teams.size()) {
            return false;
        }
        for (int i = 0; i < teams.size(); i++) {
            if (arenaTeams.get(i).getValue().getMaxPlayers() < teams.get(i).getPlayers().size()) {
                return false;
            }
        }
        return true;
    }

    private static void startMatch(TourneyMatch match, Game game, List<TourneyTeam> teams,
                                   List<Map.Entry<String, Team>> arenaTeams) {
        game.kickAllPlayers();
        game.setMatch(match);
        match.setGame(game);
        match.setAborted(false);

        for (int i = 0; i < teams.size(); i++) {
            TourneyTeam team = teams.get(i);
            team.setGame(game);
            team.setTeamColor(arenaTeams.get(i).getKey());
        }

        joinWaitingPlayers(match);

        if (teams.stream().anyMatch(team -> game.getTeam(team.getTeamColor()).getPlayers().isEmpty())) {
            game.stop();
            game.setState(GameState.WAITING);
            return;
        }

        teams.forEach(team -> team.addStatistic(new TourneyGameStatistic(TourneyGameStatistic.currentId++, match, 0, 0, false, 0)));
    }

    private static void joinWaitingPlayers(TourneyMatch match) {
        Game game = match.getGame();
        if (game.getState() != GameState.WAITING || game.getMatch() != match) {
            return;
        }

        for (TourneyTeam team : match.getTeams()) {
            for (TourneyPlayer player : team.getPlayers()) {
                if (player.getPlayer() != null) {
                    game.joinTournamentLobby(player.getPlayer(), team);
                }
            }
        }
    }
}
