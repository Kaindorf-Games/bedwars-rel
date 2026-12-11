package at.kaindorf.games.tournament;

import at.kaindorf.games.BedwarsRel;
import at.kaindorf.games.game.Game;
import at.kaindorf.games.game.GameState;
import at.kaindorf.games.game.Team;
import at.kaindorf.games.leaderboard.leaderboards.KoLeaderboard;
import at.kaindorf.games.tournament.models.CurrentState;
import at.kaindorf.games.tournament.models.TourneyGameStatistic;
import at.kaindorf.games.tournament.models.TourneyGroupMatch;
import at.kaindorf.games.tournament.models.TourneyKoMatch;
import at.kaindorf.games.tournament.models.TourneyMatch;
import at.kaindorf.games.tournament.models.TourneyPlayer;
import at.kaindorf.games.tournament.models.TourneyTeam;
import at.kaindorf.games.tournament.rounds.GroupStage;
import at.kaindorf.games.tournament.rounds.KoRound;
import at.kaindorf.games.tournament.rounds.KoStage;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class GameLoop extends BukkitRunnable {
    private static final int SOFT_STOP_GRACE_RUNS = 5;

    private final int qualifiedTeams;
    private final boolean rematchKo, rematchFinal;
    private final Tournament tournament;
    private int stopCountdown = SOFT_STOP_GRACE_RUNS;

    public GameLoop(int qualifiedTeams, boolean rematchKo, boolean rematchFinal) {
        this.qualifiedTeams = qualifiedTeams;
        this.rematchKo = rematchKo;
        this.rematchFinal = rematchFinal;
        this.tournament = Tournament.getInstance();
    }

    private boolean checkIfTournamentIsStopped() {
        if (tournament.isHardStop()) {
            tournament.cancel();
            return true;
        }
        if (!tournament.isSoftStop()) {
            stopCountdown = SOFT_STOP_GRACE_RUNS;
            return false;
        }
        if (BedwarsRel.getInstance().getGameManager().getGames().stream()
                .anyMatch(game -> game.getMatch() != null && game.getState() == GameState.RUNNING)) {
            stopCountdown = SOFT_STOP_GRACE_RUNS;
        } else if (stopCountdown == 0) {
            tournament.cancel();
        } else {
            stopCountdown--;
        }
        return true;
    }

    @Override
    public void run() {
        if (checkIfTournamentIsStopped()) {
            return;
        }

        tournament.identifyOnlinePlayers();
        GroupStage groupStage = tournament.getGroupStage();
        KoStage koStage = tournament.getKoStage();
        CurrentState state;

        if (groupStage != null && !groupStage.isFinished()) {
            List<TourneyGroupMatch> matches = groupStage.getMatchesToDo();
            int firstRound = matches.stream().mapToInt(TourneyGroupMatch::getRound).min().getAsInt();
            scheduleMatches(matches, getWaitingGames(), groupStage::matchPlayed,
                    match -> !TourneyProperties.playInRounds || match.getRound() == firstRound);
            state = CurrentState.GROUP_STAGE;
        } else if (koStage != null) {
            if (!koStage.isFinished()) {
                KoRound round = koStage.currentKoRound();
                if (round.isFinished()) {
                    koStage.nextKoRound(tournament.getTeams());
                } else {
                    scheduleKoRound(round, getWaitingGames());
                }
            }
            state = CurrentState.KO_STAGE;
        } else if (groupStage != null) {
            tournament.generateKoMatches(groupStage.getQualifiedTeamsForKoRound(qualifiedTeams), 2, rematchKo, rematchFinal);
            state = CurrentState.TRANSITION;
        } else {
            tournament.finish();
            return;
        }

        BedwarsRel plugin = BedwarsRel.getInstance();
        if (plugin.isLeaderboardActive() && plugin.getActiveLeaderboard() instanceof KoLeaderboard) {
            KoLeaderboard leaderboard = (KoLeaderboard) plugin.getActiveLeaderboard();
            leaderboard.setStages(tournament.getGroups(), tournament.getKoStage(), state);
        }
    }

    private List<Game> getWaitingGames() {
        List<Game> waitingGames = BedwarsRel.getInstance().getGameManager().getGames().stream()
                .filter(game -> game.getMatch() == null && game.getState() == GameState.WAITING)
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
