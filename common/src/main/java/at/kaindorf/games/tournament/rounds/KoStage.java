package at.kaindorf.games.tournament.rounds;

import at.kaindorf.games.tournament.Tournament;
import at.kaindorf.games.tournament.models.TourneyMatch;
import at.kaindorf.games.tournament.models.TourneyTeam;
import at.kaindorf.games.tournament.models.structure.KoStageRoundStructure;
import at.kaindorf.games.tournament.models.structure.TournamentStructure;
import lombok.Data;
import lombok.Getter;

import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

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

    public void generateNewRoundOfKoStage(List<TourneyTeam> teams) throws Exception {
        // roundNumber indicates the round we generate. We start with 1 and go up to n (which is the final)
        int roundNumber = koRounds.size() + 1;
        Optional<KoStageRoundStructure> currentRound = tournamentStructure.getKoStageRounds().stream().sorted(Comparator.comparingInt(KoStageRoundStructure::getRound)).skip(roundNumber - 1).findFirst();

        if(!currentRound.isPresent()) {
            throw new Exception("We do not have a " + roundNumber + " round!");
        }

        KoRound koRound = new KoRound(null, currentRound.get());

        koRound.generateMatches(teams);

        koRounds.add(koRound);
        currentKoRound = koRound;
    }

}
