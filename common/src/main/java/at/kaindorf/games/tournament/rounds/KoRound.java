package at.kaindorf.games.tournament.rounds;

import at.kaindorf.games.tournament.Tournament;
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
        if (teams.size() > roundStructure.teamCapacity()) {
            throw new IllegalArgumentException("Round " + roundStructure.getRound() + " has room for "
                    + roundStructure.teamCapacity() + " teams, but received " + teams.size() + ".");
        }

        List<TourneyTeam> entrants = new ArrayList<>(teams);
        if (roundStructure.isShuffleTeams()) {
            Collections.shuffle(entrants);
        }

        int matchCount = Math.min(roundStructure.getNumberOfIndividualGames(), entrants.size());
        int start = 0;
        for (int i = 0; i < matchCount; i++) {
            int size = entrants.size() / matchCount + (i < entrants.size() % matchCount ? 1 : 0);
            addMatches(entrants.subList(start, start + size));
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

    private List<TourneyTeam> getWinnersOfCurrentKoRound(Set<Integer> activeTeamIds) {
        int qualifiedForNextKoRound = roundStructure.getTeamsProceedingPerGame();

        List<TourneyTeam> qualifiedTeams = new LinkedList<>();
        List<TourneyKoMatch> matches = matchesDone.stream().filter(m -> !m.getTeams().isEmpty()).collect(Collectors.toList());
        for (TourneyKoMatch match : matches) {
            if (roundStructure.isRematch() && match.getRematch() == null) {
                continue;
            }
            TourneyKoMatch original = match.getRematch();
            List<Integer> matchIds = original == null ? Collections.singletonList(match.getId())
                    : Arrays.asList(match.getId(), original.getId());
            TourneyKoMatch result = match.hasResult() || original == null ? match : original;
            Comparator<TourneyTeamSorter> standings = Comparator
                    .comparingInt((TourneyTeamSorter team) -> result.getPlacement(team.getId()))
                    .thenComparing(Comparator.naturalOrder());
            Map<Integer, TourneyTeam> eligible = new LinkedHashMap<>();
            for (TourneyTeam team : match.getTeams()) {
                if (activeTeamIds.contains(team.getId())) {
                    eligible.put(team.getId(), team);
                }
            }
            eligible.values().stream()
                    .map(team -> new TourneyTeamSorter(team.getId(), team.getStatistics(), matchIds))
                    .sorted(standings)
                    .limit(qualifiedForNextKoRound)
                    .map(team -> eligible.get(team.getId()))
                    .forEach(qualifiedTeams::add);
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

    public List<TourneyTeam> findAdvancingTeams(List<TourneyTeam> activeTeams) {
        if (!isFinished()) {
            throw new IllegalStateException("The knockout round is still in progress.");
        }

        Set<Integer> activeTeamIds = activeTeams.stream().map(TourneyTeam::getId).collect(Collectors.toSet());
        if (!isFinal()) {
            return getWinnersOfCurrentKoRound(activeTeamIds);
        }

        Map<Integer, TourneyTeam> finalists = new LinkedHashMap<>();
        matchesDone.stream().flatMap(match -> match.getTeams().stream())
                .filter(team -> activeTeamIds.contains(team.getId()))
                .forEach(team -> finalists.putIfAbsent(team.getId(), team));
        List<TourneyTeam> winners = new ArrayList<>();
        if (!finalists.isEmpty()) {
            winners.add(Tournament.getInstance().findWinner(new ArrayList<>(finalists.values()), new ArrayList<>(matchesDone)));
        }
        return winners;
    }

    public List<String> getMaps() {
        return roundStructure.getMaps();
    }
}
