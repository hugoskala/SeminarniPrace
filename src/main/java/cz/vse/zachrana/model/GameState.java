package cz.vse.zachrana.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Drží aktuální stav rozehrané hry (lokace, palivo, příznaky, předměty). */
public class GameState {

    public static final String START_LOCATION_ID = "lodni_mustek";
    public static final int INITIAL_FUEL = 3;
    public static final int MAX_OXYGEN = 2;
    public static final int REQUIRED_DRIVE_PARTS = 4;

    private String currentLocationId;
    private int fuel;
    private int oxygen;
    private boolean hasSandwalk;
    private boolean driveRepaired;
    private GameStatus status;
    private final Set<String> flags = new HashSet<>();
    private final Set<String> collectedItemIds = new HashSet<>();
    private final Set<String> consumedItemIds = new HashSet<>();
    private final Inventory inventory = new Inventory();

    public GameState() {
        this.currentLocationId = START_LOCATION_ID;
        this.fuel = INITIAL_FUEL;
        this.oxygen = MAX_OXYGEN;
        this.hasSandwalk = false;
        this.driveRepaired = false;
        this.status = GameStatus.RUNNING;
    }

    public String getCurrentLocationId() {
        return currentLocationId;
    }

    public void setCurrentLocationId(String currentLocationId) {
        if (currentLocationId == null || currentLocationId.isBlank()) {
            throw new IllegalArgumentException("Identifikátor lokality nesmí být prázdný.");
        }
        this.currentLocationId = currentLocationId;
    }

    public int getFuel() {
        return fuel;
    }

    public void setFuel(int fuel) {
        if (fuel < 0) {
            throw new IllegalArgumentException("Zásoba paliva nesmí být záporná.");
        }
        this.fuel = fuel;
    }

    public void addFuel(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Nelze přidat záporné množství paliva.");
        }
        this.fuel += amount;
    }

    // Odebere palivo nebo vyhodí výjimku při jeho nedostatku
    public void consumeFuel(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Nelze spotřebovat záporné množství paliva.");
        }
        if (this.fuel < amount) {
            throw new IllegalStateException("Nedostatek paliva: požadováno " + amount + ", dostupné " + this.fuel + ".");
        }
        this.fuel -= amount;
    }

    public int getOxygen() {
        return oxygen;
    }

    public void setOxygen(int oxygen) {
        if (oxygen < 0) {
            throw new IllegalArgumentException("Hodnota kyslíku nesmí být záporná.");
        }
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
        if (status == null) {
            throw new IllegalArgumentException("Stav hry (status) nesmí být null.");
        }
        this.status = status;
    }

    // Příznaky vyřešených překážek a dialogů
    public boolean hasFlag(String flag) {
        return flag != null && flags.contains(flag);
    }

    public void addFlag(String flag) {
        if (flag == null || flag.isBlank()) {
            throw new IllegalArgumentException("Název příznaku nesmí být prázdný.");
        }
        flags.add(flag);
    }

    public void removeFlag(String flag) {
        if (flag != null) {
            flags.remove(flag);
        }
    }

    public Set<String> getFlags() {
        return Collections.unmodifiableSet(flags);
    }

    public void markItemCollected(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("Identifikátor předmětu nesmí být prázdný.");
        }
        collectedItemIds.add(itemId);
    }

    public boolean isItemCollected(String itemId) {
        return itemId != null && collectedItemIds.contains(itemId);
    }

    public Set<String> getCollectedItemIds() {
        return Collections.unmodifiableSet(collectedItemIds);
    }

    public void markItemConsumed(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("Identifikátor předmětu nesmí být prázdný.");
        }
        consumedItemIds.add(itemId);
    }

    public boolean isItemConsumed(String itemId) {
        return itemId != null && consumedItemIds.contains(itemId);
    }

    public Set<String> getConsumedItemIds() {
        return Collections.unmodifiableSet(consumedItemIds);
    }

    public Inventory getInventory() {
        return inventory;
    }

    // Přepíše aktuální stav hodnotami z jiného GameState (např. při načtení uložené hry)
    public void copyFrom(GameState other) {
        if (other == null) {
            throw new IllegalArgumentException("Zdrojový stav hry nesmí být null.");
        }
        this.currentLocationId = other.currentLocationId;
        this.fuel = other.fuel;
        this.oxygen = other.oxygen;
        this.hasSandwalk = other.hasSandwalk;
        this.driveRepaired = other.driveRepaired;
        this.status = other.status;

        this.flags.clear();
        this.flags.addAll(other.flags);

        this.collectedItemIds.clear();
        this.collectedItemIds.addAll(other.collectedItemIds);

        this.consumedItemIds.clear();
        this.consumedItemIds.addAll(other.consumedItemIds);

        this.inventory.clear();
        for (Item item : other.inventory.getItems()) {
            this.inventory.addItem(item);
        }
    }
}
