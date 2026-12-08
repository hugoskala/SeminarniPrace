package cz.vse.zachrana.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Spravuje předměty, které má hráč aktuálně u sebe. */
public class Inventory {

    private final List<Item> items = new ArrayList<>();

    public boolean addItem(Item item) {
        if (item == null) {
            throw new IllegalArgumentException("Předmět nesmí být null.");
        }
        if (hasItem(item.getId())) {
            return false;
        }
        items.add(item);
        return true;
    }

    public boolean removeItem(String itemId) {
        if (itemId == null) {
            return false;
        }
        return items.removeIf(item -> item.getId().equals(itemId));
    }

    public boolean hasItem(String itemId) {
        if (itemId == null) {
            return false;
        }
        return items.stream().anyMatch(item -> item.getId().equals(itemId));
    }

    public Optional<Item> findById(String itemId) {
        if (itemId == null) {
            return Optional.empty();
        }
        return items.stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst();
    }

    public Optional<Item> findByName(String query) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }
        return items.stream()
                .filter(item -> item.matchesName(query))
                .findFirst();
    }

    public List<Item> getByType(ItemType type) {
        if (type == null) {
            return List.of();
        }
        return items.stream()
                .filter(item -> item.getType() == type)
                .toList();
    }

    public long countDriveParts() {
        return items.stream()
                .filter(item -> item.getType() == ItemType.DRIVE_PART)
                .count();
    }

    public boolean hasProtection() {
        return items.stream()
                .anyMatch(item -> item.getType() == ItemType.PROTECTION);
    }

    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int size() {
        return items.size();
    }

    public void clear() {
        items.clear();
    }

    public String formatContents() {
        if (items.isEmpty()) {
            return "Inventář je prázdný.";
        }
        return items.stream()
                .map(Item::getName)
                .collect(Collectors.joining(", "));
    }
}
