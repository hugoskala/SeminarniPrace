package cz.vse.zachrana.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import cz.vse.zachrana.engine.TextNormalizer;

import java.util.List;

/** Herní předmět, který lze sebrat, mít v inventáři nebo použít. */
public class Item extends GameEntity {

    private final ItemType type;
    private final boolean consumable;
    private final String targetId;
    private final int fuelAmount;
    private final List<String> aliases;

    @JsonCreator
    public Item(
            @JsonProperty("id") String id,
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("type") ItemType type,
            @JsonProperty("consumable") boolean consumable,
            @JsonProperty("targetId") String targetId,
            @JsonProperty("fuelAmount") int fuelAmount,
            @JsonProperty("aliases") List<String> aliases
    ) {
        super(id, name, description);
        if (fuelAmount < 0) {
            throw new IllegalArgumentException("Množství paliva u předmětu nesmí být záporné.");
        }
        this.type = type != null ? type : ItemType.MISC;
        this.consumable = consumable;
        this.targetId = targetId;
        this.fuelAmount = fuelAmount;
        this.aliases = aliases != null ? List.copyOf(aliases) : List.of();
    }

    public ItemType getType() {
        return type;
    }

    public boolean isConsumable() {
        return consumable;
    }

    public String getTargetId() {
        return targetId;
    }

    public int getFuelAmount() {
        return fuelAmount;
    }

    public List<String> getAliases() {
        return aliases;
    }

    // Porovná zadaný název s ID, názvem nebo aliasy bez ohledu na diakritiku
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
