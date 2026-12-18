package at.kaindorf.games.tournament.rounds;

import at.kaindorf.games.tournament.models.TourneyGameStatistic;
import at.kaindorf.games.tournament.models.TourneyKoMatch;
import at.kaindorf.games.tournament.models.TourneyTeam;
import at.kaindorf.games.tournament.models.structure.KoStageRoundStructure;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

public class KoRoundTest {
    private final TourneyTeam red = new TourneyTeam(1, "Red", "RED");
    private final TourneyTeam blue = new TourneyTeam(2, "Blue", "BLU");
    private final TourneyTeam green = new TourneyTeam(3, "Green", "GRN");
    private final TourneyTeam yellow = new TourneyTeam(4, "Yellow", "YLW");
    private final List<TourneyTeam> teams = Arrays.asList(red, blue, green, yellow);
    private final TourneyKoMatch match = new TourneyKoMatch(teams);

    @Test
    public void decisiveMatchAdvancesWinnerAndMostRecentlyEliminatedTeams() {
        addPoints(yellow, match, 100);
        match.recordElimination(yellow.getId());
        match.recordElimination(blue.getId());
        match.recordElimination(green.getId());
        match.recordElimination(yellow.getId());
        match.recordResult(Collections.singletonList(red.getId()));

        assertEquals(Arrays.asList(1, 3, 2), advancingIds(3, match));
    }

    @Test
    public void bothSurvivorsAdvanceWhenThereAreTwoSpots() {
        addPoints(yellow, match, 100);
        match.recordElimination(green.getId());
        match.recordElimination(yellow.getId());
        match.recordResult(Arrays.asList(red.getId(), blue.getId()));

        assertEquals(new HashSet<>(Arrays.asList(1, 2)), new HashSet<>(advancingIds(2, match)));
    }

    @Test
    public void lastEliminatedTeamTakesThirdSpotAtTimeout() {
        addPoints(yellow, match, 100);
        match.recordElimination(yellow.getId());
        match.recordElimination(green.getId());
        match.recordResult(Arrays.asList(red.getId(), blue.getId()));

        List<Integer> advancing = advancingIds(3, match);
        assertEquals(new HashSet<>(Arrays.asList(1, 2)), new HashSet<>(advancing.subList(0, 2)));
        assertEquals(Integer.valueOf(3), advancing.get(2));
    }

    @Test
    public void pointsBreakTiesAmongSurvivorsOnly() {
        addPoints(yellow, match, 100);
        addPoints(green, match, 20);
        addPoints(blue, match, 10);
        match.recordElimination(yellow.getId());
        match.recordResult(Arrays.asList(red.getId(), blue.getId(), green.getId()));

        assertEquals(Arrays.asList(3, 2), advancingIds(2, match));
    }

    @Test
    public void advancesTheNextPlacedTeamWhenASurvivorWasRemovedFromTheTournament() {
        match.recordElimination(green.getId());
        match.recordResult(Arrays.asList(red.getId(), blue.getId()));
        KoRound round = round(2, match);

        assertEquals(Arrays.asList(2, 3), teamIds(round.findAdvancingTeams(Arrays.asList(blue, green, yellow))));
    }

    @Test
    public void rematchSuppliesPlacementAndBothGamesSupplyPoints() {
        TourneyKoMatch rematch = new TourneyKoMatch(teams, match);
        match.recordResult(Collections.singletonList(yellow.getId()));
        rematch.recordElimination(yellow.getId());
        rematch.recordResult(Arrays.asList(red.getId(), blue.getId(), green.getId()));
        addPoints(blue, match, 20);
        addPoints(green, rematch, 10);

        assertEquals(Arrays.asList(2, 3), advancingIds(2, match, rematch));
    }

    @Test
    public void abortedMatchDoesNotCarryEliminationsIntoReplay() {
        match.recordElimination(blue.getId());
        match.recordResult(Collections.singletonList(red.getId()));
        match.clearResult();
        match.recordElimination(green.getId());
        match.recordResult(Collections.singletonList(yellow.getId()));

        assertEquals(Arrays.asList(4, 3), advancingIds(2, match));
    }

    @Test
    public void fallsBackToPointsWhenAMatchHasNoResult() {
        addPoints(blue, match, 20);
        addPoints(green, match, 10);

        assertEquals(Arrays.asList(2, 3), advancingIds(2, match));
    }

    private List<Integer> advancingIds(int spots, TourneyKoMatch... matches) {
        return teamIds(round(spots, matches).findAdvancingTeams(teams));
    }

    private static KoRound round(int spots, TourneyKoMatch... matches) {
        KoStageRoundStructure structure = new KoStageRoundStructure();
        structure.setTeamsProceedingPerGame(spots);
        structure.setRematch(matches.length > 1);
        KoRound round = new KoRound(null, structure);
        for (TourneyKoMatch match : matches) {
            round.addDoneMatch(match);
        }
        return round;
    }

    private static List<Integer> teamIds(List<TourneyTeam> teams) {
        return teams.stream().map(TourneyTeam::getId).collect(Collectors.toList());
    }

    private static void addPoints(TourneyTeam team, TourneyKoMatch match, int points) {
        team.addStatistic(new TourneyGameStatistic(TourneyGameStatistic.currentId++, match, 0, 0, false, points) {
            @Override
            public int calculatePoints() {
                // Use a fixed total so the test can run without the Bukkit plugin configuration.
                return getExtraPoints();
            }
        });
    }
}
