package at.kaindorf.games.tournament.models.structure;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

import java.util.List;

@Data
public class KoStageRoundStructure {
    private Integer round;

    @SerializedName("number_of_individual_games")
    private Integer numberOfIndividualGames;

    @SerializedName("teams_per_game")
    private Integer teamsPerGame;

    @SerializedName("teams_proceeding_per_game")
    private Integer teamsProceedingPerGame;

    @SerializedName("is_final")
    private boolean isFinal;

    @SerializedName("shuffle_teams")
    private boolean shuffleTeams;

    private boolean rematch;

    private List<String> maps;

    public long teamCapacity() {
        return (long) numberOfIndividualGames * teamsPerGame;
    }
}
