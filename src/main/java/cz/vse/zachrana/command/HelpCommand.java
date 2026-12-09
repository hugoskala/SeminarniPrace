package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantlisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.CryonisTemplePuzzle;
import cz.vse.zachrana.puzzle.PlanetPuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import cz.vse.zachrana.puzzle.PyrosDronePuzzle;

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

        StringBuilder sb = new StringBuilder();
        sb.append("Dostupné příkazy (").append(locationName).append("):\n").append(list);

        String planetActions = buildPlanetActions(locationId, state);
        if (!planetActions.isEmpty()) {
            sb.append("\n\nSpeciální akce na planetě:\n").append(planetActions);
        }

        sb.append("\n\nPro tip k aktuální překážce napište 'napoveda tip', pro všechny příkazy 'napoveda vse'.");
        return sb.toString();
    }

    private String buildAllCommandsHelp() {
        String list = commands.values().stream()
                .distinct()
                .map(cmd -> String.format("  %-12s - %s", cmd.getName(), cmd.getDescription()))
                .collect(Collectors.joining("\n"));
        return "Dostupné příkazy:\n" + list
                + "\n\nAkce pro překážky na planetách:\n"
                + String.format("  %-15s - %s\n", "vlevo/vpravo", "Směr pohybu při ponoru na planetě Atlantlis.")
                + String.format("  %-15s - %s\n", "zadej <kod>", "Zadá servisní kód na planetě Pyros.")
                + String.format("  %-15s - %s", "stiskni <deska>", "Stiskne kamennou desku v chrámu na planetě Cryonis (alias: mackni).");
    }

    private String buildHint(GameState state) {
        String locationId = state.getCurrentLocationId();
        String locationName = getLocationName(locationId);
        Optional<PlanetPuzzle> puzzle = puzzles.find(locationId);
        if (puzzle.isPresent()) {
            return "Tip (" + locationName + "): " + puzzle.get().getHint(state);
        }
        if (state.isDriveRepaired()) {
            return "Tip (Lodní můstek): Superpohon je opravený. Můžete odletět ze soustavy příkazem 'odlet'.";
        }
        if (state.getInventory().countDriveParts() >= GameState.REQUIRED_DRIVE_PARTS) {
            return "Tip (Lodní můstek): Máte všechny 4 součástky superpohonu. Opravte ho příkazem 'oprav'.";
        }
        return "Tip (Lodní můstek): Prozkoumejte planety (příkaz 'mapa' a 'let <planeta>') a získejte všechny 4 součástky superpohonu.";
    }

    private boolean isCommandAvailable(Command cmd, GameState state) {
        String locationId = state.getCurrentLocationId();
        return switch (cmd.getName()) {
            case "let" -> !(AmazonVirusPuzzle.PLANET_ID.equals(locationId)
                    && state.hasFlag(AmazonVirusPuzzle.FLAG_CAPTURED)
                    && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED));
            case "jdi" -> (AtlantlisDivePuzzle.PLANET_ID.equals(locationId)
                    || BrrakisDesertPuzzle.PLANET_ID.equals(locationId))
                    && !isPuzzleSolved(locationId, state);
            case "ponor", "vyplav" -> AtlantlisDivePuzzle.PLANET_ID.equals(locationId)
                    && !isPuzzleSolved(locationId, state);
            case "vezmi" -> !world.getAvailableItemsAt(locationId, state).isEmpty();
            case "poloz", "pouzij" -> !state.getInventory().isEmpty();
            case "mluv" -> !world.getNpcsAt(locationId).isEmpty();
            case "oprav" -> GameState.START_LOCATION_ID.equals(locationId) && !state.isDriveRepaired();
            case "odlet" -> GameState.START_LOCATION_ID.equals(locationId) && state.isDriveRepaired();
            default -> true;
        };
    }

    private String buildPlanetActions(String locationId, GameState state) {
        if (isPuzzleSolved(locationId, state)) {
            return "";
        }
        return switch (locationId) {
            case AtlantlisDivePuzzle.PLANET_ID ->
                    String.format("  %-15s - %s", "vlevo/vpravo", "Směr pohybu při ponoru.");
            case PyrosDronePuzzle.PLANET_ID ->
                    String.format("  %-15s - %s", "zadej <kod>", "Zadá servisní kód konzole pro odklonění drona.");
            case CryonisTemplePuzzle.PLANET_ID ->
                    String.format("  %-15s - %s", "stiskni <deska>", "Stiskne kamennou desku v chrámu (alias: mackni).");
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
