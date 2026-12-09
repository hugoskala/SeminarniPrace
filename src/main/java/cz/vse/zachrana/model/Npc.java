package cz.vse.zachrana.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import cz.vse.zachrana.engine.TextNormalizer;

import java.util.List;

/** Nehráčská postava nebo nepřítel v lokalitě. */
public class Npc extends GameEntity {

    private final String locationId;
    private final String role;
    private final String greeting;
    private final String hint;
    private final String solvedDialogue;
    private final String solvedFlag;
    private final String grantsFlag;
    private final boolean hostile;
    private final List<String> aliases;

    @JsonCreator
    public Npc(
            @JsonProperty("id") String id,
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("locationId") String locationId,
            @JsonProperty("role") String role,
            @JsonProperty("greeting") String greeting,
            @JsonProperty("hint") String hint,
            @JsonProperty("solvedDialogue") String solvedDialogue,
            @JsonProperty("solvedFlag") String solvedFlag,
            @JsonProperty("grantsFlag") String grantsFlag,
            @JsonProperty("hostile") boolean hostile,
            @JsonProperty("aliases") List<String> aliases
    ) {
        super(id, name, description);
        this.locationId = locationId != null ? locationId : "";
        this.role = role != null ? role : "";
        this.greeting = greeting != null ? greeting : "";
        this.hint = hint != null ? hint : "";
        this.solvedDialogue = solvedDialogue != null ? solvedDialogue : "";
        this.solvedFlag = solvedFlag;
        this.grantsFlag = grantsFlag;
        this.hostile = hostile;
        this.aliases = aliases != null ? List.copyOf(aliases) : List.of();
    }

    public String getLocationId() {
        return locationId;
    }

    public String getRole() {
        return role;
    }

    public String getGreeting() {
        return greeting;
    }

    public String getHint() {
        return hint;
    }

    public String getSolvedDialogue() {
        return solvedDialogue;
    }

    public String getSolvedFlag() {
        return solvedFlag;
    }

    public String getGrantsFlag() {
        return grantsFlag;
    }

    public boolean isHostile() {
        return hostile;
    }

    public List<String> getAliases() {
        return aliases;
    }

    // Podle stavu hry vybere běžnou repliku nebo text po vyřešení úkolu
    public String getDialogueFor(GameState state) {
        if (state != null && solvedFlag != null && state.hasFlag(solvedFlag) && !solvedDialogue.isBlank()) {
            return solvedDialogue;
        }
        return greeting;
    }

    public boolean matchesName(String query) {
        String norm = TextNormalizer.stripPreposition(query);
        if (norm.isEmpty()) {
            return false;
        }
        if (TextNormalizer.normalize(getId()).equals(norm)
                || TextNormalizer.normalize(getName()).equals(norm)) {
            return true;
        }
        String queryStem = TextNormalizer.stemWord(norm);
        if (!norm.contains(" ") && TextNormalizer.stemWord(getName()).equals(queryStem)) {
            return true;
        }
        return aliases.stream().anyMatch(a -> TextNormalizer.normalize(a).equals(norm));
    }
}
