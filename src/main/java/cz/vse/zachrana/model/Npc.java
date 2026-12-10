package cz.vse.zachrana.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import cz.vse.zachrana.engine.TextNormalizer;

import java.util.List;

/** Nehráčská postava v lokalitě. */
public class Npc extends GameEntity {

    private final String locationId;
    private final List<String> aliases;

    @JsonCreator
    public Npc(
            @JsonProperty("id") String id,
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("locationId") String locationId,
            @JsonProperty("aliases") List<String> aliases
    ) {
        super(id, name, description);
        this.locationId = locationId != null ? locationId : "";
        this.aliases = aliases != null ? List.copyOf(aliases) : List.of();
    }

    public String getLocationId() {
        return locationId;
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
