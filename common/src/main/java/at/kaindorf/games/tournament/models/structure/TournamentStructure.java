package at.kaindorf.games.tournament.models.structure;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class TournamentStructure {
    private GroupStageStructure groupStage = null;
    @SerializedName("koStage")
    private List<KoStageRoundStructure> koStageRounds = new LinkedList<>();

    public List<KoStageRoundStructure> validateKnockout(int teamCount) {
        if (koStageRounds == null || koStageRounds.isEmpty()) {
            throw new IllegalArgumentException("The tournament must define at least one knockout round.");
        }
        for (KoStageRoundStructure round : koStageRounds) {
            if (round == null || round.getRound() == null) {
                throw new IllegalArgumentException("Every knockout round must have a round number.");
            }
        }

        List<KoStageRoundStructure> rounds = getOrderedKoStageRounds();
        long advancingTeams = teamCount;
        for (int i = 0; i < rounds.size(); i++) {
            KoStageRoundStructure round = rounds.get(i);
            int roundNumber = i + 1;
            if (round.getRound() != roundNumber) {
                throw new IllegalArgumentException("Knockout rounds must be numbered consecutively from 1.");
            }
            if (round.getNumberOfIndividualGames() == null || round.getNumberOfIndividualGames() < 1
                    || round.getTeamsPerGame() == null || round.getTeamsPerGame() < 1) {
                throw new IllegalArgumentException("Round " + roundNumber + " must have positive game and team counts.");
            }
            if (round.isFinal() != (roundNumber == rounds.size())
                    || (round.isFinal() && round.getNumberOfIndividualGames() != 1)) {
                throw new IllegalArgumentException("The last round must be the only final and must define one matchup.");
            }
            if (round.getMaps() == null || round.getMaps().isEmpty()
                    || round.getMaps().stream().anyMatch(map -> map == null || map.trim().isEmpty())) {
                throw new IllegalArgumentException("Round " + roundNumber + " must list at least one map and use valid map names.");
            }
            if (advancingTeams > round.teamCapacity()) {
                throw new IllegalArgumentException("Round " + roundNumber + " has room for " + round.teamCapacity()
                        + " teams, but up to " + advancingTeams + " teams can enter it.");
            }
            if (!round.isFinal()) {
                Integer qualifiers = round.getTeamsProceedingPerGame();
                if (qualifiers == null || qualifiers < 1 || qualifiers > round.getTeamsPerGame()) {
                    throw new IllegalArgumentException("Round " + roundNumber + " has an invalid number of qualifying teams per game.");
                }
                advancingTeams = Math.min(advancingTeams, (long) round.getNumberOfIndividualGames() * qualifiers);
            }
        }
        return rounds;
    }

    public List<KoStageRoundStructure> getOrderedKoStageRounds() {
        return koStageRounds.stream().sorted(Comparator.comparingInt(KoStageRoundStructure::getRound))
                .collect(Collectors.toList());
    }
}
