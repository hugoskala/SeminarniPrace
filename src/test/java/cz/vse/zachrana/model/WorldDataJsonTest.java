package cz.vse.zachrana.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorldDataJsonTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private <T> List<T> loadList(String resourcePath, TypeReference<List<T>> typeRef) throws Exception {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Chybí datový soubor: " + resourcePath);
            return mapper.readValue(is, typeRef);
        }
    }

    @Test
    void jsonDataFilesLoadAndHaveValidReferences() throws Exception {
        List<Location> locations = loadList("data/locations.json", new TypeReference<>() {});
        List<Item> items = loadList("data/items.json", new TypeReference<>() {});
        List<Npc> npcs = loadList("data/npcs.json", new TypeReference<>() {});
        List<Quest> quests = loadList("data/quests.json", new TypeReference<>() {});

        WorldDefinition world = new WorldDefinition(locations, items, npcs, quests);

        assertEquals(6, world.getLocations().size());
        assertEquals(5, world.getPlanets().size());
        assertEquals(12, world.getItems().size());
        assertEquals(8, world.getNpcs().size());
        assertEquals(6, world.getQuests().size());

        long drivePartsCount = items.stream().filter(i -> i.getType() == ItemType.DRIVE_PART).count();
        int totalFuel = items.stream().filter(i -> i.getType() == ItemType.FUEL).mapToInt(Item::getFuelAmount).sum();
        assertEquals(4, drivePartsCount);
        assertEquals(3, totalFuel);

        for (Location location : locations) {
            for (String exitId : location.getExits()) {
                assertTrue(world.getLocation(exitId).isPresent(), "Neplatný východ: " + exitId);
            }
            for (String itemId : location.getInitialItemIds()) {
                assertTrue(world.getItem(itemId).isPresent(), "Neplatný předmět v lokalitě: " + itemId);
            }
            for (String npcId : location.getNpcIds()) {
                assertTrue(world.getNpc(npcId).isPresent(), "Neplatné NPC v lokalitě: " + npcId);
            }
        }

        for (Npc npc : npcs) {
            assertTrue(world.getLocation(npc.getLocationId()).isPresent(), "Neplatná lokalita NPC: " + npc.getId());
        }

        for (Quest quest : quests) {
            assertTrue(world.getLocation(quest.getLocationId()).isPresent(), "Neplatná lokalita úkolu: " + quest.getId());
            if (quest.getRewardItemId() != null) {
                assertTrue(world.getItem(quest.getRewardItemId()).isPresent(), "Neplatná odměna úkolu: " + quest.getId());
            }
        }
    }
}
