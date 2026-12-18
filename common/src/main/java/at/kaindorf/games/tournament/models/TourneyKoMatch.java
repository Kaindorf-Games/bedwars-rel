package at.kaindorf.games.tournament.models;

import at.kaindorf.games.tournament.rounds.KoRound;

import java.util.ArrayList;
import java.util.List;

public class TourneyKoMatch extends TourneyMatch {
    private TourneyKoMatch rematch;
    private int rematchId;
    private final List<Integer> eliminationOrder = new ArrayList<>();
    private List<Integer> survivingTeamIds;

    public TourneyKoMatch(List<TourneyTeam> teams) {
        super(teams, currentId++);
        this.rematch = null;
    }

    public TourneyKoMatch(List<TourneyTeam> teams, TourneyKoMatch rematch) {
        super(teams, currentId++);
        this.rematch = rematch;
    }

    public TourneyKoMatch(int id, List<TourneyTeam> teams, int rematchId) {
        super(teams, id);
        this.rematchId = rematchId;
    }

    public TourneyKoMatch getRematch() {
        return rematch;
    }

    public void setRematch(TourneyKoMatch rematch) {
        this.rematch = rematch;
    }

    public void findRematch(KoRound koRound) {
        if (rematchId != -1) {
            rematch = koRound.getMatchPerId(rematchId);
        }
    }

    public void recordElimination(int teamId) {
        if (!eliminationOrder.contains(teamId)) {
            eliminationOrder.add(teamId);
        }
    }

    public void recordResult(List<Integer> survivingTeamIds) {
        this.survivingTeamIds = new ArrayList<>(survivingTeamIds);
    }

    public boolean hasResult() {
        return survivingTeamIds != null;
    }

    public int getPlacement(int teamId) {
        if (!hasResult()) {
            return Integer.MAX_VALUE;
        }
        if (survivingTeamIds.contains(teamId)) {
            return 1;
        }
        int eliminationIndex = eliminationOrder.indexOf(teamId);
        return eliminationIndex < 0 ? Integer.MAX_VALUE
                : survivingTeamIds.size() + eliminationOrder.size() - eliminationIndex;
    }

    public void clearResult() {
        eliminationOrder.clear();
        survivingTeamIds = null;
    }

    @Override
    public String toString() {
        if (rematch != null) {
            return "KoStage Rematch: " + rematch;
        }
        return "KoStage: " + teams.stream().map(TourneyTeam::getName).reduce((t1, t2) -> t1 + " " + t2).orElse("");
    }
}
