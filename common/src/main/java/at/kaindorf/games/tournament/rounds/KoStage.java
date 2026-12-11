package at.kaindorf.games.tournament.rounds;

import at.kaindorf.games.tournament.Tournament;
import at.kaindorf.games.tournament.models.TourneyMatch;
import at.kaindorf.games.tournament.models.TourneyTeam;
import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Data
public class KoStage implements Serializable {
    private static final long serialVersionUID = 1L;

    private Map<Integer, KoRound> koRounds;
    private int currentKoRound, qualifiedForNextRound, createdKoRounds;
    private boolean rematch, rematchFinal, finished = false;

    public KoStage(int qualifiedForNextKoRound, boolean rematch, boolean rematchFinal) {
        currentKoRound = 0;
        createdKoRounds = 0;
        koRounds = new HashMap<>();
        this.qualifiedForNextRound = qualifiedForNextKoRound;
        this.rematch = rematch;
        this.rematchFinal = rematchFinal;
    }

    public KoRound currentKoRound() {
        return koRounds.get(currentKoRound);
    }

    public void addKoRound(KoRound koRound) {
        createdKoRounds++;
        koRounds.put(createdKoRounds, koRound);
    }

    public void nextKoRound(List<TourneyTeam> activeTeams) {
        KoRound round = currentKoRound();
        Set<Integer> activeTeamIds = activeTeams.stream().map(TourneyTeam::getId).collect(Collectors.toSet());
        if (currentKoRound == createdKoRounds) {
            List<TourneyMatch> played = round.getMatchesDone().stream()
                    .filter(match -> !match.getTeams().isEmpty()).collect(Collectors.toList());
            List<TourneyTeam> finalists = played.isEmpty() ? Collections.emptyList() : played.get(0).getTeams().stream()
                    .filter(team -> activeTeamIds.contains(team.getId())).collect(Collectors.toList());
            this.finished = true;
            Tournament tournament = Tournament.getInstance();
            if (finalists.isEmpty()) {
                tournament.finish();
            } else {
                tournament.announceWinner(tournament.findWinner(finalists, played));
            }
            return;
        }

        List<TourneyTeam> teams = round.getWinnersOfCurrentKoRound(qualifiedForNextRound);
        teams.removeIf(team -> !activeTeamIds.contains(team.getId()));
        if (teams.size() <= 4) {
            koRounds.keySet().removeIf(number -> number > currentKoRound + 1);
            createdKoRounds = currentKoRound + 1;
            koRounds.put(createdKoRounds, new KoRound(round, rematchFinal));
        }
        startKoRound();
        currentKoRound().generateMatches(teams);
    }

    public void startKoRound() {
        currentKoRound++;
    }

    public void generateKoStage(List<TourneyTeam> teams) {
        KoRound firstRound = new KoRound(null, teams.size() <= 4 ? rematchFinal : rematch);
        firstRound.generateMatches(teams);
        addKoRound(firstRound);
        startKoRound();
        addRemainingRounds(remainingRoundsForTeamCount(teams.size()));
    }

    public int remainingRoundsForTeamCount(int teamCount) {
        int remaining = 0;
        while (teamCount > 4) {
            int nextTeamCount = KoRound.matchCount(teamCount) * qualifiedForNextRound;
            if (nextTeamCount >= teamCount) {
                break;
            }
            teamCount = nextTeamCount;
            remaining++;
        }
        return remaining;
    }

    public void addRemainingRounds(int remaining) {
        KoRound previous = koRounds.get(createdKoRounds);
        for (int i = 1; i <= remaining; i++) {
            previous = new KoRound(previous, i == remaining ? rematchFinal : rematch);
            addKoRound(previous);
        }
    }
}
