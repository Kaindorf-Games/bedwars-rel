package at.kaindorf.games.tournament.rounds;

import at.kaindorf.games.tournament.models.TourneyTeam;
import at.kaindorf.games.tournament.models.structure.KoStageRoundStructure;
import at.kaindorf.games.tournament.models.structure.TournamentStructure;
import lombok.Data;
import lombok.Getter;

import java.io.Serializable;
import java.util.LinkedList;
import java.util.List;

@Data
public class KoStage implements Serializable {
    private static final long serialVersionUID = 1L;

    private List<KoRound> koRounds;
    @Getter
    private KoRound currentKoRound;
    private TournamentStructure tournamentStructure;

    public KoStage(TournamentStructure tournamentStructure) {
        koRounds = new LinkedList<>();
        currentKoRound = null;

        this.tournamentStructure = tournamentStructure;
    }

    public void generateNewRoundOfKoStage(List<TourneyTeam> teams) {
        List<KoStageRoundStructure> rounds = tournamentStructure.getOrderedKoStageRounds();
        int nextRoundIndex = koRounds.size();
        if (nextRoundIndex >= rounds.size()) {
            throw new IllegalStateException("No knockout round is configured for round " + (nextRoundIndex + 1) + ".");
        }

        KoRound koRound = new KoRound(currentKoRound, rounds.get(nextRoundIndex));
        koRound.generateMatches(teams);

        koRounds.add(koRound);
        currentKoRound = koRound;
    }

}
