package at.kaindorf.games.tournament.models.structure;

import lombok.Data;

import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

@Data
public class TournamentStructure {
    private GroupStageStructure groupStage = null;
    private List<KoStageRoundStructure> koStageRounds = new LinkedList<>();

    public Integer maxGameSize() {
        return koStageRounds.stream().filter(Objects::nonNull).map(KoStageRoundStructure::getTeamsPerGame).filter(Objects::nonNull).max(Integer::compareTo).orElse(0);
    }
}
