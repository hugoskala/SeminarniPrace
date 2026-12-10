package cz.vse.zachrana.command;

import cz.vse.zachrana.io.WorldLoader;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.CryonisTemplePuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import cz.vse.zachrana.puzzle.PyrosShelterPuzzle;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class InspectCommandTest {

    @Test
    void inspectOnSolvedPlanetsShowsCompletedSummaryInsteadOfOldDescription() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        InspectCommand inspect = new InspectCommand(world, PuzzleRegistry.createDefault());

        Map<String, String> solvedFlags = Map.of(
                AtlantisDivePuzzle.PLANET_ID, AtlantisDivePuzzle.FLAG_SOLVED,
                AmazonVirusPuzzle.PLANET_ID, AmazonVirusPuzzle.FLAG_CURED,
                PyrosShelterPuzzle.PLANET_ID, PyrosShelterPuzzle.FLAG_SHELTER_OPEN,
                CryonisTemplePuzzle.PLANET_ID, CryonisTemplePuzzle.FLAG_DOOR_OPEN,
                BrrakisDesertPuzzle.PLANET_ID, BrrakisDesertPuzzle.FLAG_WRECK_REACHED
        );

        for (Map.Entry<String, String> entry : solvedFlags.entrySet()) {
            GameState state = new GameState();
            state.setCurrentLocationId(entry.getKey());
            state.addFlag(entry.getValue());

            String overview = inspect.execute(new String[0], state);
            assertTrue(overview.contains("let mustek"), "Chybí výzva k návratu pro " + entry.getKey());
            assertFalse(overview.contains("Lze prozkoumat:"), "Nemá nabízet staré objekty pro " + entry.getKey());
        }
    }

    @Test
    void inspectObjectOnSolvedAmazonDoesNotShowStaleTextButStillInspectsInventory() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        InspectCommand inspect = new InspectCommand(world, PuzzleRegistry.createDefault());

        GameState state = new GameState();
        state.setCurrentLocationId(AmazonVirusPuzzle.PLANET_ID);
        state.addFlag(AmazonVirusPuzzle.FLAG_CURED);
        state.getInventory().addItem(world.getItem("termoizolacni_plast").orElseThrow());

        String village = inspect.execute(new String[]{"osada"}, state);
        assertTrue(village.contains("let mustek"));
        assertFalse(village.contains("nepustí tě zpět"));

        String cloak = inspect.execute(new String[]{"plast"}, state);
        assertTrue(cloak.contains("Termoizolační plášť"));
    }

    @Test
    void underwaterAtlantisBlocksInspectAndFlyBackToBridge() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        PuzzleRegistry puzzles = PuzzleRegistry.createDefault();
        InspectCommand inspect = new InspectCommand(world, puzzles);
        FlyCommand fly = new FlyCommand(world, puzzles);

        GameState state = new GameState();
        state.setCurrentLocationId(AtlantisDivePuzzle.PLANET_ID);
        puzzles.find(AtlantisDivePuzzle.PLANET_ID).orElseThrow().handleAction("ponor", "", state);

        String underwaterOverview = inspect.execute(new String[0], state);
        assertTrue(underwaterOverview.contains("pod vodou"));
        assertFalse(underwaterOverview.contains("olověnou oblohou"));

        String underwaterBow = inspect.execute(new String[]{"prid"}, state);
        assertTrue(underwaterBow.contains("nemůžeš nic zkoumat"));
        assertFalse(state.hasFlag(AtlantisDivePuzzle.FLAG_SCHEMA_READ));

        String flyAtStart = fly.execute(new String[]{"mustek"}, state);
        assertTrue(flyAtStart.contains("vyplav"));
        assertEquals(AtlantisDivePuzzle.PLANET_ID, state.getCurrentLocationId());

        puzzles.find(AtlantisDivePuzzle.PLANET_ID).orElseThrow().handleAction("vlevo", "", state);
        String flyDeep = fly.execute(new String[]{"mustek"}, state);
        assertTrue(flyDeep.contains("hluboko"));
        assertEquals(AtlantisDivePuzzle.PLANET_ID, state.getCurrentLocationId());
    }

    @Test
    void repairedBridgeShowsRepairedOverviewAndDriveDescription() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        InspectCommand inspect = new InspectCommand(world, PuzzleRegistry.createDefault());

        GameState state = new GameState();
        state.setDriveRepaired(true);

        String overview = inspect.execute(new String[0], state);
        assertTrue(overview.contains("opravené"));
        assertTrue(overview.contains("odlet"));
        assertFalse(overview.contains("rozbitého"));

        String drive = inspect.execute(new String[]{"pohon"}, state);
        assertTrue(drive.contains("odlet"));
        assertFalse(drive.contains("spálil"));
    }

    @Test
    void statusAndHelpShowCompletedStateAndReturnCueOnSolvedPlanets() throws IOException {
        WorldDefinition world = new WorldLoader().load();
        PuzzleRegistry puzzles = PuzzleRegistry.createDefault(world);
        StatusCommand status = new StatusCommand(world, puzzles);
        HelpCommand help = new HelpCommand(Map.of("stav", status), world, puzzles);

        Map<String, String> solvedFlags = Map.of(
                AtlantisDivePuzzle.PLANET_ID, AtlantisDivePuzzle.FLAG_SOLVED,
                AmazonVirusPuzzle.PLANET_ID, AmazonVirusPuzzle.FLAG_CURED,
                PyrosShelterPuzzle.PLANET_ID, PyrosShelterPuzzle.FLAG_SHELTER_OPEN,
                CryonisTemplePuzzle.PLANET_ID, CryonisTemplePuzzle.FLAG_DOOR_OPEN,
                BrrakisDesertPuzzle.PLANET_ID, BrrakisDesertPuzzle.FLAG_WRECK_REACHED
        );

        for (Map.Entry<String, String> entry : solvedFlags.entrySet()) {
            GameState state = new GameState();
            state.setCurrentLocationId(entry.getKey());
            state.addFlag(entry.getValue());

            String statusOut = status.execute(new String[0], state);
            assertTrue(statusOut.contains("dokončeno"), "Stav neoznačuje dokončení pro " + entry.getKey());
            assertTrue(statusOut.contains("let mustek"), "Stav neuvádí návrat na můstek pro " + entry.getKey());

            String helpOut = help.execute(new String[0], state);
            assertTrue(helpOut.contains("dokončeno"), "Nápověda neoznačuje dokončení pro " + entry.getKey());
            assertTrue(helpOut.contains("let mustek"), "Nápověda neuvádí návrat na můstek pro " + entry.getKey());
        }
    }
}
