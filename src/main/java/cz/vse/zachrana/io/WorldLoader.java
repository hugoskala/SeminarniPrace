package cz.vse.zachrana.io;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.Npc;
import cz.vse.zachrana.model.Riddle;
import cz.vse.zachrana.model.WorldDefinition;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;

/** Načítá výchozí definici herního světa z JSON souborů v resources. */
public class WorldLoader {

    public static final String LOCATIONS_RESOURCE = "data/locations.json";
    public static final String ITEMS_RESOURCE = "data/items.json";
    public static final String NPCS_RESOURCE = "data/npcs.json";
    public static final String RIDDLES_RESOURCE = "data/riddles.json";

    private final ObjectMapper mapper;
    private final ClassLoader classLoader;

    public WorldLoader() {
        this(new ObjectMapper(), WorldLoader.class.getClassLoader());
    }

    public WorldLoader(ObjectMapper mapper) {
        this(mapper, WorldLoader.class.getClassLoader());
    }

    public WorldLoader(ObjectMapper mapper, ClassLoader classLoader) {
        this.mapper = Objects.requireNonNull(mapper, "ObjectMapper nesmí být null.");
        this.classLoader = Objects.requireNonNull(classLoader, "ClassLoader nesmí být null.");
    }

    // Načte kompletní výchozí svět ze standardních JSON souborů
    public WorldDefinition load() throws IOException {
        return load(LOCATIONS_RESOURCE, ITEMS_RESOURCE, NPCS_RESOURCE, RIDDLES_RESOURCE);
    }

    // Načte výchozí svět ze zadaných cest v resources
    public WorldDefinition load(
            String locationsResource,
            String itemsResource,
            String npcsResource
    ) throws IOException {
        List<Location> locations = readJsonList(locationsResource, new TypeReference<>() {});
        List<Item> items = readJsonList(itemsResource, new TypeReference<>() {});
        List<Npc> npcs = readJsonList(npcsResource, new TypeReference<>() {});
        return new WorldDefinition(locations, items, npcs);
    }

    // Načte výchozí svět včetně hádanek ze zadaných cest v resources
    public WorldDefinition load(
            String locationsResource,
            String itemsResource,
            String npcsResource,
            String riddlesResource
    ) throws IOException {
        List<Location> locations = readJsonList(locationsResource, new TypeReference<>() {});
        List<Item> items = readJsonList(itemsResource, new TypeReference<>() {});
        List<Npc> npcs = readJsonList(npcsResource, new TypeReference<>() {});
        List<Riddle> riddles = readJsonList(riddlesResource, new TypeReference<>() {});
        return new WorldDefinition(locations, items, npcs, riddles);
    }

    private <T> List<T> readJsonList(String resourcePath, TypeReference<List<T>> typeRef) throws IOException {
        if (resourcePath == null || resourcePath.isBlank()) {
            throw new IOException("Cesta k datovému souboru nesmí být prázdná.");
        }
        String normalizedPath = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        try (InputStream is = classLoader.getResourceAsStream(normalizedPath)) {
            if (is == null) {
                throw new IOException("Datový soubor nebyl nalezen v resources: " + normalizedPath);
            }
            return mapper.readValue(is, typeRef);
        } catch (JsonProcessingException e) {
            throw new IOException("Chyba při parsování JSON souboru '" + normalizedPath + "': " + e.getOriginalMessage(), e);
        }
    }
}
