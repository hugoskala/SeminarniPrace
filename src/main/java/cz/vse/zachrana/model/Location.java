package cz.vse.zachrana.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import cz.vse.zachrana.engine.TextNormalizer;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Lokalita ve světě hry (lodní můstek nebo planeta). */
public class Location extends GameEntity {

    private final boolean planet;
    private final boolean requiresProtection;
    private final String hazardDeathMessage;
    private final List<String> exits;
    private final List<String> initialItemIds;
    private final List<String> npcIds;
    private final Map<String, String> inspectables;
    private final List<String> aliases;

    @JsonCreator
    public Location(
            @JsonProperty("id") String id,
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("planet") boolean planet,
            @JsonProperty("requiresProtection") boolean requiresProtection,
            @JsonProperty("hazardDeathMessage") String hazardDeathMessage,
            @JsonProperty("exits") List<String> exits,
            @JsonProperty("initialItemIds") List<String> initialItemIds,
            @JsonProperty("npcIds") List<String> npcIds,
            @JsonProperty("inspectables") Map<String, String> inspectables,
            @JsonProperty("aliases") List<String> aliases
    ) {
        super(id, name, description);
        this.planet = planet;
        this.requiresProtection = requiresProtection;
        this.hazardDeathMessage = hazardDeathMessage != null ? hazardDeathMessage : "";
        this.exits = exits != null ? List.copyOf(exits) : List.of();
        this.initialItemIds = initialItemIds != null ? List.copyOf(initialItemIds) : List.of();
        this.npcIds = npcIds != null ? List.copyOf(npcIds) : List.of();
        this.inspectables = inspectables != null
                ? Collections.unmodifiableMap(new LinkedHashMap<>(inspectables))
                : Map.of();
        this.aliases = aliases != null ? List.copyOf(aliases) : List.of();
    }

    public boolean isPlanet() {
        return planet;
    }

    public boolean isRequiresProtection() {
        return requiresProtection;
    }

    public String getHazardDeathMessage() {
        return hazardDeathMessage;
    }

    public List<String> getExits() {
        return exits;
    }

    public List<String> getInitialItemIds() {
        return initialItemIds;
    }

    public List<String> getNpcIds() {
        return npcIds;
    }

    public Map<String, String> getInspectables() {
        return inspectables;
    }

    public List<String> getAliases() {
        return aliases;
    }

    public boolean canReach(String locationId) {
        return locationId != null && exits.contains(locationId);
    }

    // Vrátí popis prozkoumatelného objektu v lokalitě (zvládne i běžné skloňování jako mapu/stanici/chýši)
    public Optional<String> inspectObject(String query) {
        String norm = TextNormalizer.stripPreposition(query);
        if (norm.isEmpty()) {
            return Optional.empty();
        }
        for (Map.Entry<String, String> entry : inspectables.entrySet()) {
            if (TextNormalizer.normalize(entry.getKey()).equals(norm)) {
                return Optional.of(entry.getValue());
            }
        }
        String queryStem = TextNormalizer.stemWord(norm);
        return inspectables.entrySet().stream()
                .filter(entry -> TextNormalizer.stemWord(entry.getKey()).equals(queryStem))
                .map(Map.Entry::getValue)
                .findFirst();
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
        return aliases.stream().anyMatch(a -> TextNormalizer.normalize(a).equals(norm));
    }
}
