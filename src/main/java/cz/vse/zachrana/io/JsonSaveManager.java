package cz.vse.zachrana.io;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.WorldDefinition;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Ukládá a načítá změny herního stavu do formátu JSON pomocí Jackson ObjectMapper. */
public class JsonSaveManager implements GameStorage {

    private final ObjectMapper mapper;
    private WorldDefinition world;

    public JsonSaveManager() {
        this(null, createDefaultMapper());
    }

    public JsonSaveManager(WorldDefinition world) {
        this(world, createDefaultMapper());
    }

    public JsonSaveManager(WorldDefinition world, ObjectMapper mapper) {
        this.world = world;
        this.mapper = Objects.requireNonNull(mapper, "ObjectMapper nesmí být null.");
    }

    private static ObjectMapper createDefaultMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        return mapper;
    }

    @Override
    public void save(GameState state, Path filePath) throws IOException {
        if (state == null) {
            throw new IllegalArgumentException("Stav hry nesmí být null.");
        }
        if (filePath == null) {
            throw new IllegalArgumentException("Cesta k souboru nesmí být null.");
        }

        SaveData data = SaveData.fromGameState(state);
        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (OutputStream out = Files.newOutputStream(filePath)) {
            mapper.writeValue(out, data);
        } catch (JsonProcessingException e) {
            throw new IOException("Nepodařilo se serializovat stav hry do JSON: " + e.getOriginalMessage(), e);
        }
    }

    @Override
    public GameState load(Path filePath) throws IOException {
        if (filePath == null) {
            throw new IllegalArgumentException("Cesta k souboru nesmí být null.");
        }
        if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
            throw new IOException("Soubor s uloženou hrou neexistuje: " + filePath);
        }

        SaveData data;
        try (InputStream in = Files.newInputStream(filePath)) {
            data = mapper.readValue(in, SaveData.class);
        } catch (JsonProcessingException e) {
            throw new IOException("Poškozený JSON v uložené hře: " + e.getOriginalMessage(), e);
        }

        return restoreGameState(data);
    }

    // Převede načtené SaveData na GameState včetně předmětů v inventáři a příznaků překážek
    private GameState restoreGameState(SaveData data) throws IOException {
        if (data == null) {
            throw new IOException("Soubor s uloženou hrou neobsahuje žádná data.");
        }

        WorldDefinition activeWorld = getOrLoadWorld();
        GameState state = new GameState();
        try {
            state.setCurrentLocationId(data.getCurrentLocationId());
            state.setFuel(data.getFuel());
            state.setOxygen(data.getOxygen());
            state.setHasSandwalk(data.isHasSandwalk());
            state.setDriveRepaired(data.isDriveRepaired());
            state.setStatus(data.getStatus());

            for (String flag : data.getFlags()) {
                state.addFlag(flag);
            }
            for (String collectedId : data.getCollectedItemIds()) {
                state.markItemCollected(collectedId);
            }
            for (String consumedId : data.getConsumedItemIds()) {
                state.markItemConsumed(consumedId);
            }
            for (String itemId : data.getInventoryItemIds()) {
                if (itemId == null || itemId.isBlank()) {
                    throw new IOException("Neplatné ID předmětu v uloženém inventáři.");
                }
                Item item = activeWorld.getItem(itemId)
                        .orElseThrow(() -> new IOException("Neznámý předmět v uloženém inventáři: " + itemId));
                state.getInventory().addItem(item);
            }
        } catch (IllegalArgumentException e) {
            throw new IOException("Neplatná data v uložené hře: " + e.getMessage(), e);
        }
        return state;
    }

    private WorldDefinition getOrLoadWorld() throws IOException {
        if (world == null) {
            world = new WorldLoader().load();
        }
        return world;
    }
}
