package at.kaindorf.games.tournament.rounds;

import at.kaindorf.games.tournament.models.TourneyKoMatch;
import at.kaindorf.games.tournament.models.TourneyMatch;
import at.kaindorf.games.tournament.models.TourneyTeam;
import at.kaindorf.games.tournament.models.TourneyTeamSorter;
import at.kaindorf.games.tournament.models.structure.KoStageRoundStructure;
import lombok.Data;

import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

@Data
public class KoRound implements Serializable {
    private static final long serialVersionUID = 1L;

    private List<TourneyKoMatch> matchesTodo;
    private List<TourneyKoMatch> matchesDone;
    private transient KoRound dependsOn;
    private KoStageRoundStructure roundStructure;

    public KoRound(KoRound dependsOn, KoStageRoundStructure roundStructure) {
        this.matchesTodo = new LinkedList<>();
        this.matchesDone = new LinkedList<>();
        this.dependsOn = dependsOn;
        this.roundStructure = roundStructure;
    }

    public void generateMatches(List<TourneyTeam> teams) {
        int matchCount = roundStructure.getNumberOfIndividualGames();

        if(roundStructure.isShuffleTeams()) {
            Collections.shuffle(teams);
        }

        int start = 0;
        for (int i = 0; i < matchCount; i++) {
            int size = roundStructure.getTeamsPerGame();
            addMatches(teams.subList(start, start + size));
            start += size;
        }

        Collections.shuffle(this.matchesTodo);
    }

    private void addMatches(List<TourneyTeam> teams) {
        TourneyKoMatch match = new TourneyKoMatch(teams);
        matchesTodo.add(match);
        if (roundStructure.isRematch()) {
            matchesTodo.add(new TourneyKoMatch(teams, match));
        }
    }

    public void matchPlayed(TourneyKoMatch match) {
        matchesTodo.remove(match);
        matchesDone.add(match);
    }

    public boolean isFinished() {
        return matchesTodo.isEmpty();
    }

    public boolean isFinal() {
        return roundStructure.isFinal();
    }

    private List<TourneyTeam> getWinnersOfCurrentKoRound() throws Exception {
        int qualifiedForNextKoRound = roundStructure.isFinal() ? 1 : roundStructure.getTeamsProceedingPerGame();

        List<TourneyTeam> qualifiedTeams = new LinkedList<>();
        List<TourneyKoMatch> matches = matchesDone.stream().filter(m -> !m.getTeams().isEmpty()).collect(Collectors.toList());
        for (TourneyKoMatch match : matches) {
            if (roundStructure.isRematch() && match.getRematch() == null) {
                continue;
            }
            List<Integer> matchIds = new LinkedList<>();
            matchIds.add(match.getId());
            if (match.getRematch() != null) {
                matchIds.add(match.getRematch().getId());
            }
            List<TourneyTeamSorter> ranking = new LinkedList<>();
            for (TourneyTeam team : match.getTeams()) {
                ranking.add(new TourneyTeamSorter(team.getId(), team.getStatistics(), matchIds));
            }

            ranking = ranking.stream().sorted().collect(Collectors.toList());
            for (int i = 0; i < ranking.size(); i++) {
                if (i >= qualifiedForNextKoRound) {
                    break;
                }
                int teamId = ranking.get(i).getId();
                qualifiedTeams.add(match.getTeams().stream().filter(t -> t.getId() == teamId).findFirst().orElse(null));
            }

        }
        return qualifiedTeams;
    }

    public void addToDoMatch(TourneyKoMatch match) {
        matchesTodo = addAndSortMatches(match, matchesTodo);

    }

    public void addDoneMatch(TourneyKoMatch match) {
        matchesDone = addAndSortMatches(match, matchesDone);
    }

    private List<TourneyKoMatch> addAndSortMatches(TourneyKoMatch newMatch, List<TourneyKoMatch> matches) {
        matches.add(newMatch);
        return matches.stream().sorted(Comparator.comparingInt(TourneyMatch::getId)).collect(Collectors.toList());
    }

    public TourneyKoMatch getMatchPerId(int id) {
        Optional<TourneyKoMatch> match = matchesTodo.stream().filter(m -> m.getId() == id).findFirst();
        if (match.isPresent()) {
            return match.get();
        }

        match = matchesDone.stream().filter(m -> m.getId() == id).findFirst();
        return match.orElse(null);

    }

    public List<TourneyTeam> findAdvancingTeams() throws Exception {
        if(!isFinished()) {
            throw new Exception("Ko Round is not finished!");
        }
        return getWinnersOfCurrentKoRound();
    }


    public List<String> getMaps() {
        return roundStructure.getMaps();
    }
}
