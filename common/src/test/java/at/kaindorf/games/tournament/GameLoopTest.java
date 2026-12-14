package at.kaindorf.games.tournament;

import at.kaindorf.games.tournament.models.TourneyGroupMatch;
import at.kaindorf.games.tournament.models.TourneyKoMatch;
import at.kaindorf.games.tournament.models.TourneyTeam;
import at.kaindorf.games.tournament.rounds.GroupStage;
import at.kaindorf.games.tournament.rounds.KoRound;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class GameLoopTest {
    /*@Test
    public void removesEmptyMatchesAndRecordsWalkoversWithoutAnArena() {
        TourneyTeam team = new TourneyTeam(1, "Team", "TEM");
        GroupStage stage = new GroupStage();
        stage.addToDoMatch(new TourneyGroupMatch(Collections.emptyList(), 0));
        TourneyGroupMatch walkover = new TourneyGroupMatch(Collections.singletonList(team), 0);
        stage.addToDoMatch(walkover);

        GameLoop.scheduleMatches(stage.getMatchesToDo(), Collections.emptyList(), stage::matchPlayed, match -> true);
        GameLoop.scheduleMatches(stage.getMatchesToDo(), Collections.emptyList(), stage::matchPlayed, match -> true);

        assertTrue(stage.isFinished());
        assertEquals(Collections.singletonList(walkover), stage.getMatchesDone());
        assertEquals(1, team.getStatistics().size());
        assertTrue(team.getStatistics().get(0).isWin());
    }

    @Test
    public void doesNotProcessALaterMatchUntilItsPrerequisiteFinishes() {
        TourneyTeam team = new TourneyTeam(1, "Team", "TEM");
        KoRound round = new KoRound(null, true);
        TourneyKoMatch original = new TourneyKoMatch(Collections.singletonList(team));
        TourneyKoMatch rematch = new TourneyKoMatch(Collections.singletonList(team), original);
        round.getMatchesTodo().add(rematch);
        round.getMatchesTodo().add(original);

        GameLoop.scheduleKoRound(round, Collections.emptyList());

        assertSame(original, round.getMatchesDone().get(0));
        assertEquals(Collections.singletonList(rematch), round.getMatchesTodo());
    }

    @Test
    public void matchRosterDoesNotChangeWhenTheGroupRosterChanges() {
        TourneyTeam team = new TourneyTeam(1, "Team", "TEM");
        ArrayList<TourneyTeam> groupRoster = new ArrayList<>(Collections.singletonList(team));
        TourneyGroupMatch match = new TourneyGroupMatch(groupRoster, 0);

        groupRoster.clear();

        assertEquals(Collections.singletonList(team), match.getTeams());
    }*/
}
