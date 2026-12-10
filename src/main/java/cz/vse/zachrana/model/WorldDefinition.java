package cz.vse.zachrana.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Výchozí definice herního světa načtená z datových souborů. */
public class WorldDefinition {

    private final Map<String, Location> locations;
    private final Map<String, Item> items;
    private final Map<String, Npc> npcs;
    private final List<Riddle> riddles;

    public WorldDefinition(
            List<Location> locations,
            List<Item> items,
            List<Npc> npcs
    ) {
        this(locations, items, npcs, List.of());
    }

    public WorldDefinition(
            List<Location> locations,
            List<Item> items,
            List<Npc> npcs,
            List<Riddle> riddles
    ) {
        this.locations = indexById(locations);
        this.items = indexById(items);
        this.npcs = indexById(npcs);
        this.riddles = riddles != null ? List.copyOf(riddles) : List.of();
    }

    private static <T extends GameEntity> Map<String, T> indexById(List<T> entities) {
        if (entities == null || entities.isEmpty()) {
            return Map.of();
        }
        Map<String, T> indexed = entities.stream()
                .collect(Collectors.toMap(
                        GameEntity::getId,
                        Function.identity(),
                        (first, second) -> second,
                        LinkedHashMap::new
                ));
        return Collections.unmodifiableMap(indexed);
    }

    public Optional<Location> getLocation(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(locations.get(id));
    }

    public Optional<Item> getItem(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(items.get(id));
    }

    public Optional<Npc> getNpc(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(npcs.get(id));
    }

    public Map<String, Location> getLocations() {
        return locations;
    }

    public Map<String, Item> getItems() {
        return items;
    }

    public Map<String, Npc> getNpcs() {
        return npcs;
    }

    public List<Riddle> getRiddles() {
        return riddles;
    }

    public Optional<Location> findLocationByName(String query) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }
        return locations.values().stream()
                .filter(location -> location.matchesName(query))
                .findFirst();
    }

    public List<Location> getPlanets() {
        return locations.values().stream()
                .filter(Location::isPlanet)
                .toList();
    }

    // Vrátí předměty v lokalitě, které ještě nebyly sebrány ani spotřebovány
    public List<Item> getAvailableItemsAt(String locationId, GameState state) {
        Location location = locations.get(locationId);
        if (location == null) {
            return List.of();
        }
        return location.getInitialItemIds().stream()
                .filter(id -> state == null || (!state.isItemCollected(id) && !state.isItemConsumed(id)))
                .map(items::get)
                .filter(Objects::nonNull)
                .toList();
    }

    public List<Npc> getNpcsAt(String locationId) {
        Location location = locations.get(locationId);
        if (location == null) {
            return List.of();
        }
        return location.getNpcIds().stream()
                .map(npcs::get)
                .filter(Objects::nonNull)
                .toList();
    }
}
