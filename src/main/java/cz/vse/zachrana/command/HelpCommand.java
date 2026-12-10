package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.CryonisTemplePuzzle;
import cz.vse.zachrana.puzzle.PlanetPuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import cz.vse.zachrana.puzzle.PyrosShelterPuzzle;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class HelpCommand implements Command {

    private final Map<String, Command> commands;
    private final WorldDefinition world;
    private final PuzzleRegistry puzzles;

    public HelpCommand(Map<String, Command> commands, WorldDefinition world, PuzzleRegistry puzzles) {
        this.commands = commands;
        this.world = world;
        this.puzzles = puzzles;
    }

    @Override
    public String getName() {
        return "napoveda";
    }

    @Override
    public List<String> getAliases() {
        return List.of("help", "?");
    }

    @Override
    public String getDescription() {
        return "Zobrazí dostupné příkazy pro aktuální lokalitu (nebo 'napoveda tip' / 'napoveda vse').";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (commands.isEmpty()) {
            return "Nejsou registrovány žádné příkazy.";
        }

        if (args != null && args.length > 0) {
            String mode = TextNormalizer.normalize(args[0]);
            if ("vse".equals(mode) || "all".equals(mode)) {
                return buildAllCommandsHelp();
            }
            if ("tip".equals(mode) || "ukol".equals(mode) || "rada".equals(mode)) {
                return buildHint(state);
            }
        }

        String locationId = state.getCurrentLocationId();
        String locationName = getLocationName(locationId);
        String list = commands.values().stream()
                .distinct()
                .filter(cmd -> isCommandAvailable(cmd, state))
                .map(cmd -> String.format("  %-12s - %s", cmd.getName(), cmd.getDescription()))
                .collect(Collectors.joining("\n"));

        boolean solvedHere = isPuzzleSolved(locationId, state);
        StringBuilder sb = new StringBuilder();
        sb.append("Dostupné příkazy (").append(locationName)
                .append(solvedHere ? " — dokončeno" : "").append("):\n").append(list);

        if (solvedHere) {
            sb.append("\n\nNa planetě ").append(locationName)
                    .append(" už jsi dokončil vše potřebné — můžeš se vrátit na Lodní můstek příkazem 'let mustek'.");
        } else {
            String planetActions = buildPlanetActions(locationId, state);
            if (!planetActions.isEmpty()) {
                sb.append("\n\nSpeciální akce na planetě:\n").append(planetActions);
            }
        }

        sb.append("\n\nPro tip k aktuální situaci napiš 'napoveda tip', pro všechny příkazy 'napoveda vse'.");
        return sb.toString();
    }

    private String buildAllCommandsHelp() {
        String list = commands.values().stream()
                .distinct()
                .map(cmd -> String.format("  %-12s - %s", cmd.getName(), cmd.getDescription()))
                .collect(Collectors.joining("\n"));
        return "Všechny příkazy ve hře:\n" + list
                + "\n\nAkce pro překážky na planetách:\n"
                + String.format("  %-15s - %s\n", "ponor / vyplav", "Ponoří se do vraku na planetě Atlantis (na začátku lze ještě vyplavat).")
                + String.format("  %-15s - %s\n", "vlevo/vpravo", "Směr pohybu při ponoru na planetě Atlantis.")
                + String.format("  %-15s - %s\n", "pouzij <ampule>", "Spustí vybranou ampuli z lékárničky na planetě Amazon.")
                + String.format("  %-15s - %s\n", "zadej <kod>", "Zadá 4místný kód nouzového resetu dveří krytu na planetě Pyros.")
                + String.format("  %-15s - %s\n", "stiskni <deska>", "Stiskne kamennou desku v chrámu na planetě Cryonis (alias: mackni).")
                + String.format("  %-15s - %s\n", "jdi <cil>", "Vyrazí přes pouštní duny k vraku tankeru na planetě Brrakis.")
                + String.format("  %-15s - %s", "krok / stuj", "Písečná chůze do rytmu (1,0 - 3,5 s) a zastavení při otřesu na Brrakisu.");
    }

    private String buildHint(GameState state) {
        String locationId = state.getCurrentLocationId();
        Optional<PlanetPuzzle> puzzle = puzzles.find(locationId);
        if (puzzle.isPresent()) {
            return puzzle.get().getHint(state);
        }
        if (state.isDriveRepaired()) {
            return "Superpohon běží. Odleť ze soustavy příkazem 'odlet'.";
        }
        if (state.getInventory().countDriveParts() >= GameState.REQUIRED_DRIVE_PARTS) {
            return "Máš všechny 4 součástky superpohonu - namontuj je příkazem 'oprav'.";
        }
        if (!state.getInventory().hasProtection()) {
            return "Prohlédni mapu ('mapa'). Bez Termoizolačního pláště z Amazonu můžeš zatím bezpečně přistát jen na Atlantis a Amazonu.";
        }
        return "Podívej se na 'mapa' - hlídej si zásobu paliva (palivo doplníš na Pyrosu a Brrakisu) a posbírej zbývající součástky.";
    }

    private boolean isCommandAvailable(Command cmd, GameState state) {
        String locationId = state.getCurrentLocationId();
        boolean diving = getActiveAtlantisDive(locationId).isPresent();
        boolean crossing = getActiveBrrakisCrossing(locationId).isPresent();
        boolean inHazard = diving || crossing;

        return switch (cmd.getName()) {
            case "let" -> !inHazard
                    && !(AmazonVirusPuzzle.PLANET_ID.equals(locationId)
                    && state.hasFlag(AmazonVirusPuzzle.FLAG_CAPTURED)
                    && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED));
            case "prozkoumat" -> !inHazard && !isPuzzleSolved(locationId, state);
            case "mluv" -> !crossing && !world.getNpcsAt(locationId).isEmpty();
            case "oprav" -> GameState.START_LOCATION_ID.equals(locationId) && !state.isDriveRepaired();
            case "odlet" -> GameState.START_LOCATION_ID.equals(locationId) && state.isDriveRepaired();
            default -> true;
        };
    }

    private Optional<AtlantisDivePuzzle> getActiveAtlantisDive(String locationId) {
        if (!AtlantisDivePuzzle.PLANET_ID.equals(locationId)) {
            return Optional.empty();
        }
        return puzzles.find(AtlantisDivePuzzle.PLANET_ID)
                .filter(AtlantisDivePuzzle.class::isInstance)
                .map(AtlantisDivePuzzle.class::cast)
                .filter(AtlantisDivePuzzle::isDiving);
    }

    private Optional<BrrakisDesertPuzzle> getActiveBrrakisCrossing(String locationId) {
        if (!BrrakisDesertPuzzle.PLANET_ID.equals(locationId)) {
            return Optional.empty();
        }
        return puzzles.find(BrrakisDesertPuzzle.PLANET_ID)
                .filter(BrrakisDesertPuzzle.class::isInstance)
                .map(BrrakisDesertPuzzle.class::cast)
                .filter(BrrakisDesertPuzzle::isCrossing);
    }

    private String buildPlanetActions(String locationId, GameState state) {
        if (isPuzzleSolved(locationId, state)) {
            return "";
        }
        return switch (locationId) {
            case AtlantisDivePuzzle.PLANET_ID -> {
                Optional<AtlantisDivePuzzle> dive = getActiveAtlantisDive(locationId);
                if (dive.isPresent()) {
                    yield dive.get().canSurface()
                            ? String.format("  %-15s - %s\n", "vlevo/vpravo", "Volba odbočky při ponoru ve vraku.")
                            + String.format("  %-15s - %s", "vyplav", "Vyplave zpět na hladinu (pouze na začátku ponoru).")
                            : String.format("  %-15s - %s", "vlevo/vpravo", "Volba odbočky při ponoru ve vraku.");
                }
                yield String.format("  %-15s - %s\n", "ponor", "Ponoří se do zatopeného vraku.")
                        + String.format("  %-15s - %s", "vlevo/vpravo", "Volba odbočky při ponoru ve vraku.");
            }
            case AmazonVirusPuzzle.PLANET_ID ->
                    String.format("  %-15s - %s", "pouzij <ampule>", "Spustí vybranou ampuli z lékárničky (kryogel / serum / pyroxin).");
            case PyrosShelterPuzzle.PLANET_ID ->
                    String.format("  %-15s - %s", "zadej <kod>", "Zadá 4místný kód do klávesnice dveří krytu (max. 3 pokusy).");
            case CryonisTemplePuzzle.PLANET_ID ->
                    String.format("  %-15s - %s", "stiskni <deska>", "Zatlačí nebeskou desku v chrámu (alias: mackni).");
            case BrrakisDesertPuzzle.PLANET_ID -> {
                if (getActiveBrrakisCrossing(locationId).isPresent()) {
                    yield String.format("  %-15s - %s\n", "krok", "Udělá krok písečné chůze v rytmu (1,0 - 3,5 s).")
                            + String.format("  %-15s - %s", "stuj", "Okamžitě znehybní při otřesu písku (do 2,5 s).");
                }
                yield String.format("  %-15s - %s", "jdi vrak", "Vyrazí přes pouštní duny k vraku tankeru.");
            }
            default -> "";
        };
    }

    private boolean isPuzzleSolved(String locationId, GameState state) {
        return puzzles.find(locationId)
                .map(puzzle -> puzzle.isSolved(state))
                .orElse(false);
    }

    private String getLocationName(String locationId) {
        return world.getLocation(locationId)
                .map(Location::getName)
                .orElse(locationId);
    }
}
