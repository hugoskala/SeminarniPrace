package cz.vse.zachrana.engine;

import cz.vse.zachrana.command.FlyCommand;
import cz.vse.zachrana.command.MapCommand;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FlightAndFuelTest {

    private WorldDefinition world;
    private FlyCommand flyCommand;
    private MapCommand mapCommand;
    private GameState state;
    private Item protectionCloak;

    @BeforeEach
    void setUp() {
        Location bridge = new Location(
                "lodni_mustek", "Lodní můstek", "Můstek lodi.", false, false, "",
                List.of("atlantlis", "amazon", "pyros", "cryonis", "brrakis"),
                List.of(), List.of(), Map.of(), List.of("mustek")
        );
        Location atlantlis = new Location(
                "atlantlis", "Atlantlis", "Vodní planeta.", true, false, "",
                List.of("lodni_mustek"), List.of(), List.of(), Map.of(), List.of("atlantlis")
        );
        Location amazon = new Location(
                "amazon", "Amazon", "Pralesní planeta.", true, false, "",
                List.of("lodni_mustek"), List.of(), List.of(), Map.of(), List.of("amazon")
        );
        Location pyros = new Location(
                "pyros", "Pyros", "Vulkanická planeta.", true, true, "Žár tě zabil.",
                List.of("lodni_mustek"), List.of(), List.of(), Map.of(), List.of("pyros")
        );
        Location cryonis = new Location(
                "cryonis", "Cryonis", "Ledová planeta.", true, true, "Mráz tě zabil.",
                List.of("lodni_mustek"), List.of(), List.of(), Map.of(), List.of("cryonis")
        );
        Location brrakis = new Location(
                "brrakis", "Brrakis", "Pouštní planeta.", true, true, "Vedro tě zabilo.",
                List.of("lodni_mustek"), List.of(), List.of(), Map.of(), List.of("brrakis")
        );

        protectionCloak = new Item(
                "termoizolacni_plast", "Termoizolační plášť", "Ochrana před extrémním klimatem.",
                ItemType.PROTECTION, false, null, 0, List.of("plast")
        );

        world = new WorldDefinition(
                List.of(bridge, atlantlis, amazon, pyros, cryonis, brrakis),
                List.of(protectionCloak),
                List.of(),
                List.of()
        );
        flyCommand = new FlyCommand(world, PuzzleRegistry.createDefault());
        mapCommand = new MapCommand(world);
        state = new GameState();
    }

    @Test
    void flightToPlanetConsumesFuelAndReturnIsFree() {
        flyCommand.execute(new String[]{"atlantlis"}, state);
        assertEquals("atlantlis", state.getCurrentLocationId());
        assertEquals(2, state.getFuel());

        flyCommand.execute(new String[]{"mustek"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());
        assertEquals(2, state.getFuel());
    }

    @Test
    void directFlightBetweenPlanetsIsBlocked() {
        flyCommand.execute(new String[]{"atlantlis"}, state);
        int fuelAfterArrival = state.getFuel();

        String response = flyCommand.execute(new String[]{"amazon"}, state);
        assertEquals("atlantlis", state.getCurrentLocationId());
        assertEquals(fuelAfterArrival, state.getFuel());
        assertTrue(response.toLowerCase().contains("můstek"));
    }

    @Test
    void hazardousPlanetsRequireProtectionCloak() {
        String blocked = flyCommand.execute(new String[]{"pyros"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());
        assertEquals(GameState.INITIAL_FUEL, state.getFuel());
        assertTrue(blocked.toLowerCase().contains("pláš"));

        flyCommand.execute(new String[]{"cryonis"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());

        flyCommand.execute(new String[]{"brrakis"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());

        state.getInventory().addItem(protectionCloak);
        flyCommand.execute(new String[]{"pyros"}, state);
        assertEquals("pyros", state.getCurrentLocationId());
        assertEquals(GameState.INITIAL_FUEL - 1, state.getFuel());
    }

    @Test
    void flightFailsWhenOutOfFuel() {
        state.setFuel(0);

        String response = flyCommand.execute(new String[]{"atlantlis"}, state);
        assertEquals("lodni_mustek", state.getCurrentLocationId());
        assertEquals(0, state.getFuel());
        assertTrue(response.toLowerCase().contains("paliv"));
    }

    @Test
    void mapFiltersAvailablePlanetsBasedOnProtection() {
        String withoutCloak = mapCommand.execute(new String[0], state);
        assertTrue(withoutCloak.contains("Atlantlis"));
        assertTrue(withoutCloak.contains("Amazon"));
        assertTrue(withoutCloak.contains("Vyžadují Termoizolační plášť"));

        state.getInventory().addItem(protectionCloak);
        String withCloak = mapCommand.execute(new String[0], state);
        assertFalse(withCloak.contains("Vyžadují Termoizolační plášť"));
        assertTrue(withCloak.contains("Pyros"));
        assertTrue(withCloak.contains("Cryonis"));
        assertTrue(withCloak.contains("Brrakis"));
    }

    @Test
    void engineSetsStrandedWhenOutOfFuelWithoutRefuelOptions() {
        GameEngine engine = new GameEngine(world, PuzzleRegistry.createDefault(), state);
        state.setFuel(1);

        engine.processLine("let atlantlis");
        assertEquals(0, state.getFuel());
        assertEquals(GameStatus.DEFEAT_STRANDED, state.getStatus());
    }
}
