package at.kaindorf.games.tournament.rounds;

import at.kaindorf.games.tournament.models.TourneyKoMatch;
import at.kaindorf.games.tournament.models.TourneyTeam;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class KoStageTest {
    /*@Test
    public void keepsAllQualifiersAndGivesEachRematchTheOriginalTeams() {
        List<TourneyTeam> teams = teams(9);
        KoStage stage = new KoStage(2, true, false);
        stage.generateNewRoundOfKoStage(teams);

        Set<Integer> scheduledTeams = new HashSet<>();
        int rematches = 0;
        for (TourneyKoMatch match : stage.currentKoRound().getMatchesTodo()) {
            assertTrue(match.getTeams().size() <= 4);
            if (match.getRematch() == null) {
                for (Integer id : ids(match)) {
                    assertTrue(scheduledTeams.add(id));
                }
            } else {
                rematches++;
                assertEquals(ids(match.getRematch()), ids(match));
            }
        }
        assertEquals(3, rematches);
        assertEquals(teams.size(), scheduledTeams.size());
    }

    @Test
    public void advancesAnUnevenBracketToOneFinalWithTheFinalRematchSetting() {
        KoStage stage = new KoStage(2, false, true);
        List<TourneyTeam> teams = teams(12);
        stage.generateNewRoundOfKoStage(teams);

        finishCurrentRound(stage);
        stage.nextKoRound(teams);
        assertEquals(2, stage.currentKoRound().getMatchesTodo().size());

        finishCurrentRound(stage);
        stage.nextKoRound(teams);
        List<TourneyKoMatch> finalMatches = stage.currentKoRound().getMatchesTodo();
        assertEquals(stage.getCreatedKoRounds(), stage.getCurrentKoRound());
        assertEquals(2, finalMatches.size());
        assertEquals(4, finalMatches.get(0).getTeams().size());
        assertEquals(ids(finalMatches.get(0)), ids(finalMatches.get(1)));
    }

    @Test
    public void doesNotScheduleAQualifierRemovedAfterPlaying() {
        List<TourneyTeam> teams = teams(8);
        KoStage stage = new KoStage(2, false, false);
        stage.generateNewRoundOfKoStage(teams);
        finishCurrentRound(stage);

        TourneyTeam removed = stage.currentKoRound().getWinnersOfCurrentKoRound(2).get(0);
        teams.removeIf(team -> team.getId() == removed.getId());
        stage.nextKoRound(teams);

        assertEquals(3, stage.currentKoRound().getMatchesTodo().get(0).getTeams().size());
    }

    private static void finishCurrentRound(KoStage stage) {
        KoRound round = stage.currentKoRound();
        new ArrayList<>(round.getMatchesTodo()).forEach(round::matchPlayed);
    }

    private static Set<Integer> ids(TourneyKoMatch match) {
        return match.getTeams().stream().map(TourneyTeam::getId).collect(Collectors.toSet());
    }

    private static List<TourneyTeam> teams(int count) {
        List<TourneyTeam> teams = new ArrayList<>();
        for (int id = 1; id <= count; id++) {
            teams.add(new TourneyTeam(id, "Team " + id, "T" + id));
        }
        return teams;
    }*/
}
