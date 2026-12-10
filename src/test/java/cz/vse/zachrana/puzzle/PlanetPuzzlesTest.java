package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.Riddle;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class PlanetPuzzlesTest {

    private GameState at(String planetId) {
        GameState state = new GameState();
        state.setCurrentLocationId(planetId);
        return state;
    }

    // ---------- Atlantis ----------

    @Test
    void atlantisCorrectRouteSolves() {
        AtlantisDivePuzzle puzzle = new AtlantisDivePuzzle();
        GameState state = at("atlantis");
        String schema = puzzle.handleAction("prozkoumat", "pride", state);
        assertTrue(state.hasFlag("atlantis_schema_read"));
        assertTrue(schema.contains("vpravo -> vlevo -> vlevo -> vpravo -> vlevo"));
        puzzle.handleAction("ponor", "", state);
        for (String dir : new String[]{"vlevo", "vpravo", "vpravo", "vlevo", "vpravo"}) {
            puzzle.handleAction(dir, "", state);
        }
        assertTrue(puzzle.isSolved(state));
        assertEquals(GameState.MAX_OXYGEN, state.getOxygen());
    }

    @Test
    void atlantisMistakeCostsOxygenAndRestartsDive() {
        AtlantisDivePuzzle puzzle = new AtlantisDivePuzzle();
        GameState state = at("atlantis");
        puzzle.handleAction("ponor", "", state);
        puzzle.handleAction("vlevo", "", state);
        puzzle.handleAction("vlevo", "", state); // chyba
        assertEquals(GameState.MAX_OXYGEN - 1, state.getOxygen());
        assertFalse(puzzle.isSolved(state));
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }

    @Test
    void atlantisOutOfOxygenKillsPlayer() {
        AtlantisDivePuzzle puzzle = new AtlantisDivePuzzle();
        GameState state = at("atlantis");
        puzzle.handleAction("ponor", "", state);
        String lastResponse = "";
        for (int i = 0; i < GameState.MAX_OXYGEN; i++) {
            lastResponse = puzzle.handleAction("vpravo", "", state); // první krok je vlevo
        }
        assertTrue(lastResponse.contains("Došel ti kyslík"));
        assertEquals(0, state.getOxygen());
        assertEquals(GameStatus.DEFEAT_DEAD, state.getStatus());
        assertFalse(puzzle.isSolved(state));
    }

    @Test
    void atlantisChoiceWithoutDiveDoesNothing() {
        AtlantisDivePuzzle puzzle = new AtlantisDivePuzzle();
        GameState state = at("atlantis");
        puzzle.handleAction("vlevo", "", state);
        assertEquals(GameState.MAX_OXYGEN, state.getOxygen());
    }

    // ---------- Amazon ----------

    @Test
    void amazonLandingCapturesAndCorrectAmpouleCures() {
        AmazonVirusPuzzle puzzle = new AmazonVirusPuzzle();
        GameState state = at("amazon");
        puzzle.handleAction("pristani", "", state);
        assertTrue(state.hasFlag("amazon_captured"));
        puzzle.handleAction("prozkoumat", "lekarnicka", state);
        assertTrue(state.hasFlag("amazon_inspected_kit"));
        puzzle.handleAction("mluv", "Náčelnice", state);
        puzzle.handleAction("mluv", "léčitelka", state);
        assertTrue(state.hasFlag("amazon_talked_nacelnice"));
        assertTrue(state.hasFlag("amazon_talked_lecitelka"));
        puzzle.handleAction("pouzij", "serum", state);
        assertTrue(puzzle.isSolved(state));
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }

    @Test
    void amazonKryogelKillsPlayerAndTribe() {
        AmazonVirusPuzzle puzzle = new AmazonVirusPuzzle();
        GameState state = at("amazon");
        puzzle.handleAction("pristani", "", state);
        puzzle.handleAction("prozkoumat", "lekarnicka", state);
        puzzle.handleAction("pouzij", "kryogel", state);
        assertFalse(puzzle.isSolved(state));
        assertFalse(state.hasFlag("amazon_cured"));
        assertEquals(GameStatus.DEFEAT_DEAD, state.getStatus());
    }

    @Test
    void amazonPyroxinKillsPlayerAndTribe() {
        AmazonVirusPuzzle puzzle = new AmazonVirusPuzzle();
        GameState state = at("amazon");
        puzzle.handleAction("pristani", "", state);
        puzzle.handleAction("prozkoumat", "lekarnicka", state);
        puzzle.handleAction("pouzij", "pyroxin", state);
        assertFalse(puzzle.isSolved(state));
        assertFalse(state.hasFlag("amazon_cured"));
        assertEquals(GameStatus.DEFEAT_DEAD, state.getStatus());
    }

    // ---------- Pyros ----------

    @Test
    void pyrosCorrectCodeOpensSafeDoor() {
        PyrosShelterPuzzle puzzle = new PyrosShelterPuzzle();
        GameState state = at("pyros");
        puzzle.handleAction("mluv", "Jarmila", state);
        puzzle.handleAction("prozkoumat", "čidlo", state);
        puzzle.handleAction("prozkoumat", "dveře", state);
        assertTrue(state.hasFlag("pyros_talked_jarmila"));
        assertTrue(state.hasFlag("pyros_sensor_checked"));
        assertTrue(state.hasFlag("pyros_door_checked"));
        String response = puzzle.handleAction("zadej", "7652", state);
        assertTrue(puzzle.isSolved(state));
        assertTrue(response.contains("Jádro a Opravná sada"));
        assertTrue(response.contains("doplnil nádrž lodi o 1"));
        assertFalse(response.contains("Palivo (Pyros)"));
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }

    @Test
    void pyrosWrongCodeCountsAttemptsAndKillsOnThirdMistake() {
        PyrosShelterPuzzle puzzle = new PyrosShelterPuzzle();
        GameState state = at("pyros");
        puzzle.handleAction("zadej", "abc", state);
        assertEquals(3, puzzle.getRemainingAttempts());
        puzzle.handleAction("zadej", "0000", state);
        assertEquals(2, puzzle.getRemainingAttempts());
        assertEquals(GameStatus.RUNNING, state.getStatus());
        puzzle.handleAction("zadej", "1111", state);
        assertEquals(1, puzzle.getRemainingAttempts());
        assertEquals(GameStatus.RUNNING, state.getStatus());
        puzzle.handleAction("zadej", "2222", state);
        assertEquals(0, puzzle.getRemainingAttempts());
        assertFalse(puzzle.isSolved(state));
        assertEquals(GameStatus.DEFEAT_DEAD, state.getStatus());
    }

    // ---------- Cryonis ----------

    @Test
    void cryonisCorrectOrderOpensDoor() {
        CryonisTemplePuzzle puzzle = new CryonisTemplePuzzle();
        GameState state = at("cryonis");
        puzzle.handleAction("mluv", "Nix", state);
        assertTrue(state.hasFlag("cryonis_hint_given"));
        for (String plate : new String[]{"měsíc", "slunce", "hvězda", "kometa"}) {
            puzzle.handleAction("mackni", plate, state);
        }
        assertTrue(puzzle.isSolved(state));
    }

    @Test
    void cryonisWrongPlateResetsProgress() {
        CryonisTemplePuzzle puzzle = new CryonisTemplePuzzle();
        GameState state = at("cryonis");
        puzzle.handleAction("mackni", "mesic", state);
        puzzle.handleAction("mackni", "kometa", state); // chyba -> reset
        puzzle.handleAction("mackni", "slunce", state); // už není správné
        puzzle.handleAction("mackni", "hvezda", state);
        puzzle.handleAction("mackni", "kometa", state);
        assertFalse(puzzle.isSolved(state));
    }

    // ---------- Brrakis ----------

    @Test
    void brrakisWithoutSandwalkIsDeadly() {
        BrrakisDesertPuzzle puzzle = new BrrakisDesertPuzzle();
        GameState state = at("brrakis");
        puzzle.handleAction("prejdi", "pisek", state);
        assertEquals(GameStatus.DEFEAT_DEAD, state.getStatus());
        assertFalse(puzzle.isSolved(state));
    }

    @Test
    void brrakisWithSandwalkReachesWreck() {
        BrrakisDesertPuzzle puzzle = new BrrakisDesertPuzzle();
        GameState state = at("brrakis");
        puzzle.handleAction("mluv", "Spargar", state);
        assertTrue(state.isHasSandwalk());
        puzzle.handleAction("prejdi", "písek", state);
        assertTrue(puzzle.isSolved(state));
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }

    @Test
    void brrakisSpargarRiddleRequiresCorrectAnswerBeforeSandwalk() {
        List<Riddle> riddles = List.of(
                new Riddle("cerv", "Plavu v moři bez jediné kapky vody. Kdo jsem?", List.of("červ", "pouštní červ")),
                new Riddle("ticho", "Kdo mě jen vysloví, ten mě hned zničí. Co jsem?", List.of("ticho"))
        );
        Random fixedZero = new Random() {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };
        BrrakisDesertPuzzle puzzle = new BrrakisDesertPuzzle(riddles, fixedZero);
        GameState state = at("brrakis");

        // Před rozhovorem se Spargarem volný vstup hádanka nezachycuje
        assertTrue(puzzle.handleFreeInput("červ", state).isEmpty());

        String firstTalk = puzzle.handleAction("mluv", "Spargar", state);
        assertFalse(state.isHasSandwalk());
        assertTrue(firstTalk.contains("Plavu v moři bez jediné kapky vody."));
        assertTrue(firstTalk.contains("Napiš přímo svou odpověď"));

        // Opakovaný rozhovor zopakuje stejnou hádanku
        String secondTalk = puzzle.handleAction("mluv", "Spargar", state);
        assertTrue(secondTalk.contains("Plavu v moři bez jediné kapky vody."));
        assertTrue(puzzle.getHint(state).contains("Napiš přímo svou odpověď"));

        // Špatná odpověď nedá písečnou chůzi
        Optional<String> wrong = puzzle.handleFreeInput("voda", state);
        assertTrue(wrong.isPresent());
        assertFalse(state.isHasSandwalk());

        // Správná alternativní odpověď bez diakritiky a s velkými písmeny projde
        Optional<String> correct = puzzle.handleFreeInput("  POUSTNI CERV! ", state);
        assertTrue(correct.isPresent());
        assertTrue(state.isHasSandwalk());
        assertTrue(correct.get().contains("písečnou chůzi"));

        // Po vyřešení už volný vstup nezachycuje
        assertTrue(puzzle.handleFreeInput("neco", state).isEmpty());

        puzzle.handleAction("jdi", "vrak", state);
        assertTrue(puzzle.isSolved(state));
    }

    // ---------- Obecné ----------

    @Test
    void actionOnWrongPlanetIsIgnored() {
        PyrosShelterPuzzle puzzle = new PyrosShelterPuzzle();
        GameState state = at("lodni_mustek");
        puzzle.handleAction("zadej", "4721", state);
        assertFalse(puzzle.isSolved(state));
    }

    @Test
    void registryContainsAllFivePlanets() {
        PuzzleRegistry registry = PuzzleRegistry.createDefault();
        for (String id : new String[]{"atlantis", "amazon", "pyros", "cryonis", "brrakis"}) {
            assertTrue(registry.find(id).isPresent(), id);
        }
        assertTrue(registry.find("lodni_mustek").isEmpty());
    }

    @Test
    void atlantisVyplavWorksOnlyAtStartOfDive() {
        AtlantisDivePuzzle puzzle = new AtlantisDivePuzzle();
        GameState state = at("atlantis");
        String diveOut = puzzle.handleAction("ponor", "", state);
        assertTrue(diveOut.contains("poslední šanci na to vyplavat"));
        assertTrue(diveOut.contains("('vyplav')"));

        // Na samém začátku ponoru lze vyplavat zpět na hladinu
        String surfaceOut = puzzle.handleAction("vyplav", "", state);
        assertTrue(surfaceOut.contains("hladinu"));
        assertTrue(puzzle.handleAction("vlevo", "", state).contains("ponor"));

        // Po první volbě směru už vyplavat nejde a kyslík se nedoplní
        puzzle.handleAction("ponor", "", state);
        puzzle.handleAction("vpravo", "", state); // chyba -> 1/2 kyslíku
        assertEquals(GameState.MAX_OXYGEN - 1, state.getOxygen());

        String blockedOut = puzzle.handleAction("vyplav", "", state);
        assertTrue(blockedOut.contains("nestihneš"));
        assertEquals(GameState.MAX_OXYGEN - 1, state.getOxygen());
    }

    @Test
    void atlantisDiveWithoutSchemaWarnsPlayer() {
        AtlantisDivePuzzle puzzle = new AtlantisDivePuzzle();
        GameState state = at("atlantis");

        String blindDive = puzzle.handleAction("ponor", "", state);
        assertTrue(blindDive.contains("VAROVÁNÍ"));
        assertTrue(blindDive.contains("extrémně nebezpečné"));

        puzzle.handleAction("vyplav", "", state);
        puzzle.handleAction("prozkoumat", "pride", state);
        String informedDive = puzzle.handleAction("ponor", "", state);
        assertFalse(informedDive.contains("VAROVÁNÍ"));
        assertTrue(informedDive.contains("bludiště"));
    }

    @Test
    void pyrosNonFourDigitCodeDoesNotConsumeAttempt() {
        PyrosShelterPuzzle puzzle = new PyrosShelterPuzzle();
        GameState state = at("pyros");

        String shortOut = puzzle.handleAction("zadej", "123", state);
        assertTrue(shortOut.contains("4 číslice"));
        assertEquals(PyrosShelterPuzzle.MAX_ATTEMPTS, puzzle.getRemainingAttempts());

        String longOut = puzzle.handleAction("zadej", "12345", state);
        assertTrue(longOut.contains("4 číslice"));
        assertEquals(PyrosShelterPuzzle.MAX_ATTEMPTS, puzzle.getRemainingAttempts());
    }

    @Test
    void cryonisAcceptsCzechAccusativeForms() {
        CryonisTemplePuzzle puzzle = new CryonisTemplePuzzle();
        GameState state = at("cryonis");
        puzzle.handleAction("stiskni", "měsíc", state);
        puzzle.handleAction("stiskni", "slunce", state);
        puzzle.handleAction("stiskni", "hvězdu", state);
        puzzle.handleAction("stiskni", "kometu", state);
        assertTrue(puzzle.isSolved(state));
    }

    @Test
    void atlantisFreshDiveRefillsOxygenAfterReload() {
        AtlantisDivePuzzle puzzle = new AtlantisDivePuzzle();
        GameState state = at("atlantis");
        state.setOxygen(1);
        puzzle.resetRuntimeState();

        String out = puzzle.handleAction("ponor", "", state);
        assertEquals(GameState.MAX_OXYGEN, state.getOxygen());
        assertTrue(out.contains(GameState.MAX_OXYGEN + "/" + GameState.MAX_OXYGEN));
    }
}
