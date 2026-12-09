package cz.vse.zachrana;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.vse.zachrana.engine.GameEngine;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.Npc;
import cz.vse.zachrana.model.Quest;
import cz.vse.zachrana.model.WorldDefinition;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        try {
            WorldDefinition world = loadWorldFromResources();
            GameEngine engine = new GameEngine(world);
            engine.run();
        } catch (IOException e) {
            System.err.println("Nepodařilo se načíst herní data: " + e.getMessage());
        }
    }

    private static WorldDefinition loadWorldFromResources() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        List<Location> locations = readJsonList(mapper, "data/locations.json", new TypeReference<>() {});
        List<Item> items = readJsonList(mapper, "data/items.json", new TypeReference<>() {});
        List<Npc> npcs = readJsonList(mapper, "data/npcs.json", new TypeReference<>() {});
        List<Quest> quests = readJsonList(mapper, "data/quests.json", new TypeReference<>() {});
        return new WorldDefinition(locations, items, npcs, quests);
    }

    private static <T> List<T> readJsonList(
            ObjectMapper mapper,
            String path,
            TypeReference<List<T>> typeRef
    ) throws IOException {
        try (InputStream is = Main.class.getClassLoader().getResourceAsStream(path)) {
            if (is == null) {
                throw new IOException("Soubor nebyl nalezen: " + path);
            }
            return mapper.readValue(is, typeRef);
        }
    }
}
