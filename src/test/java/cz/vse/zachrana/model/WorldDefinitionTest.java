package cz.vse.zachrana.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WorldDefinitionTest {

    @Test
    void filtersPlanetsAvailableItemsAndNpcs() {
        Location bridge = new Location(
                "lodni_mustek", "Lodní můstek", "Můstek lodi",
                false, false, "", List.of("pyros"), List.of(), List.of(), Map.of(), List.of("mustek")
        );
        Location pyros = new Location(
                "pyros", "Pyros", "Vulkanická planeta",
                true, true, "Vedro", List.of("lodni_mustek"),
                List.of("jadro", "palivo_pyros"), List.of("jarmila"), Map.of(), List.of("vulkanicka planeta")
        );
        Item core = new Item("jadro", "Jádro", "", ItemType.DRIVE_PART, true, "lodni_mustek", 0, List.of());
        Item fuel = new Item("palivo_pyros", "Palivo (Pyros)", "", ItemType.FUEL, true, "lodni_mustek", 1, List.of());
        Npc jarmila = new Npc(
                "jarmila", "Inženýrka Jarmila", "", "pyros", "Inženýrka",
                "Ahoj", "Kód je 482", "Hotovo", "pyros_drone_diverted", null, false, List.of("jarmila")
        );

        WorldDefinition world = new WorldDefinition(
                List.of(bridge, pyros),
                List.of(core, fuel),
                List.of(jarmila),
                List.of()
        );

        assertEquals(1, world.getPlanets().size());
        assertEquals("pyros", world.getPlanets().get(0).getId());
        assertTrue(world.findLocationByName("Můstek").isPresent());
        assertEquals(1, world.getNpcsAt("pyros").size());

        GameState state = new GameState();
        assertEquals(2, world.getAvailableItemsAt("pyros", state).size());

        state.markItemCollected("jadro");
        state.markItemConsumed("palivo_pyros");
        assertTrue(world.getAvailableItemsAt("pyros", state).isEmpty());
    }
}
