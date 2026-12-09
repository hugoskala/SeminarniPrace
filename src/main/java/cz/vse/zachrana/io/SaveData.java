package cz.vse.zachrana.io;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.Item;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** DTO pro JSON serializaci změn stavu hry oproti výchozímu světu. */
public class SaveData {

    private String currentLocationId;
    private int fuel;
    private int oxygen;
    private boolean hasSandwalk;
    private boolean driveRepaired;
    private GameStatus status;
    private Set<String> flags = new LinkedHashSet<>();
    private Set<String> collectedItemIds = new LinkedHashSet<>();
    private Set<String> consumedItemIds = new LinkedHashSet<>();
    private List<String> inventoryItemIds = new ArrayList<>();

    public SaveData() {
    }

    // Vytvoří DTO ze zadaného běhového stavu hry
    public static SaveData fromGameState(GameState state) {
        if (state == null) {
            throw new IllegalArgumentException("Stav hry nesmí být null.");
        }
        SaveData data = new SaveData();
        data.setCurrentLocationId(state.getCurrentLocationId());
        data.setFuel(state.getFuel());
        data.setOxygen(state.getOxygen());
        data.setHasSandwalk(state.isHasSandwalk());
        data.setDriveRepaired(state.isDriveRepaired());
        data.setStatus(state.getStatus());
        data.setFlags(state.getFlags());
        data.setCollectedItemIds(state.getCollectedItemIds());
        data.setConsumedItemIds(state.getConsumedItemIds());
        data.setInventoryItemIds(
                state.getInventory().getItems().stream()
                        .map(Item::getId)
                        .toList()
        );
        return data;
    }

    public String getCurrentLocationId() {
        return currentLocationId;
    }

    public void setCurrentLocationId(String currentLocationId) {
        this.currentLocationId = currentLocationId;
    }

    public int getFuel() {
        return fuel;
    }

    public void setFuel(int fuel) {
        this.fuel = fuel;
    }

    public int getOxygen() {
        return oxygen;
    }

    public void setOxygen(int oxygen) {
        this.oxygen = oxygen;
    }

    public boolean isHasSandwalk() {
        return hasSandwalk;
    }

    public void setHasSandwalk(boolean hasSandwalk) {
        this.hasSandwalk = hasSandwalk;
    }

    public boolean isDriveRepaired() {
        return driveRepaired;
    }

    public void setDriveRepaired(boolean driveRepaired) {
        this.driveRepaired = driveRepaired;
    }

    public GameStatus getStatus() {
        return status;
    }

    public void setStatus(GameStatus status) {
        this.status = status;
    }

    public Set<String> getFlags() {
        return flags;
    }

    public void setFlags(Set<String> flags) {
        this.flags = flags != null ? new LinkedHashSet<>(flags) : new LinkedHashSet<>();
    }

    public Set<String> getCollectedItemIds() {
        return collectedItemIds;
    }

    public void setCollectedItemIds(Set<String> collectedItemIds) {
        this.collectedItemIds = collectedItemIds != null ? new LinkedHashSet<>(collectedItemIds) : new LinkedHashSet<>();
    }

    public Set<String> getConsumedItemIds() {
        return consumedItemIds;
    }

    public void setConsumedItemIds(Set<String> consumedItemIds) {
        this.consumedItemIds = consumedItemIds != null ? new LinkedHashSet<>(consumedItemIds) : new LinkedHashSet<>();
    }

    public List<String> getInventoryItemIds() {
        return inventoryItemIds;
    }

    public void setInventoryItemIds(List<String> inventoryItemIds) {
        this.inventoryItemIds = inventoryItemIds != null ? new ArrayList<>(inventoryItemIds) : new ArrayList<>();
    }
}
