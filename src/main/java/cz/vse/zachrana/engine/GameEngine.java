package cz.vse.zachrana.engine;

import cz.vse.zachrana.command.Command;
import cz.vse.zachrana.command.DiveCommand;
import cz.vse.zachrana.command.DropCommand;
import cz.vse.zachrana.command.EscapeCommand;
import cz.vse.zachrana.command.ExitCommand;
import cz.vse.zachrana.command.FlyCommand;
import cz.vse.zachrana.command.HelpCommand;
import cz.vse.zachrana.command.InspectCommand;
import cz.vse.zachrana.command.InventoryCommand;
import cz.vse.zachrana.command.LoadCommand;
import cz.vse.zachrana.command.MapCommand;
import cz.vse.zachrana.command.MoveCommand;
import cz.vse.zachrana.command.QuestsCommand;
import cz.vse.zachrana.command.RepairCommand;
import cz.vse.zachrana.command.SaveCommand;
import cz.vse.zachrana.command.StatusCommand;
import cz.vse.zachrana.command.TakeCommand;
import cz.vse.zachrana.command.TalkCommand;
import cz.vse.zachrana.command.UseCommand;
import cz.vse.zachrana.io.GameStorage;
import cz.vse.zachrana.io.JsonSaveManager;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.ItemType;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.PlanetPuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;

import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.Set;

public class GameEngine {

    private static final Set<String> PUZZLE_DIRECT_ACTIONS = Set.of(
            "zadej", "mackni", "stiskni", "vlevo", "vpravo", "doleva", "doprava"
    );

    private final WorldDefinition world;
    private final PuzzleRegistry puzzles;
    private final GameState state;
    private final GameStorage storage;
    private final CommandParser parser = new CommandParser();
    private final Map<String, Command> commands = new LinkedHashMap<>();

    public GameEngine(WorldDefinition world) {
        this(world, PuzzleRegistry.createDefault(), new GameState());
    }

    public GameEngine(WorldDefinition world, PuzzleRegistry puzzles, GameState state) {
        this(world, puzzles, state, new JsonSaveManager(world));
    }

    public GameEngine(WorldDefinition world, PuzzleRegistry puzzles, GameState state, GameStorage storage) {
        this.world = world;
        this.puzzles = puzzles;
        this.state = state;
        this.storage = storage;
        registerDefaultCommands();
    }

    private void registerDefaultCommands() {
        registerCommand(new HelpCommand(commands, world, puzzles));
        registerCommand(new StatusCommand(world));
        registerCommand(new InspectCommand(world, puzzles));
        registerCommand(new MapCommand(world));
        registerCommand(new FlyCommand(world, puzzles));
        registerCommand(new MoveCommand(puzzles));
        registerCommand(new DiveCommand("ponor", puzzles));
        registerCommand(new DiveCommand("vyplav", puzzles));
        registerCommand(new TakeCommand(world));
        registerCommand(new DropCommand());
        registerCommand(new UseCommand(world, puzzles));
        registerCommand(new InventoryCommand());
        registerCommand(new TalkCommand(world, puzzles));
        registerCommand(new QuestsCommand(world));
        registerCommand(new RepairCommand());
        registerCommand(new EscapeCommand());
        registerCommand(new SaveCommand(storage));
        registerCommand(new LoadCommand(storage));
        registerCommand(new ExitCommand());
    }

    public void registerCommand(Command command) {
        if (command == null) {
            return;
        }
        commands.put(TextNormalizer.normalize(command.getName()), command);
        for (String alias : command.getAliases()) {
            commands.put(TextNormalizer.normalize(alias), command);
        }
    }

    public GameState getState() {
        return state;
    }

    public WorldDefinition getWorld() {
        return world;
    }

    public void run() {
        try (Scanner scanner = new Scanner(System.in)) {
            run(scanner, System.out);
        }
    }

    public void run(Scanner scanner, PrintStream out) {
        printIntro(out);

        while (state.getStatus() == GameStatus.RUNNING) {
            out.print("\n" + buildPrompt());
            if (!scanner.hasNextLine()) {
                state.setStatus(GameStatus.EXITED);
                break;
            }
            String line = scanner.nextLine();
            String output = processLine(line);
            if (!output.isEmpty()) {
                out.println(output);
            }
        }

        printEnding(out);
    }

    public String processLine(String line) {
        CommandParser.ParsedCommand parsed = parser.parse(line);
        if (parsed.isEmpty()) {
            return "Zadej příkaz (např. 'prohledni', 'mapa' nebo 'napoveda').";
        }

        Command command = commands.get(parsed.name());
        String response;
        if (command != null) {
            response = command.execute(parsed.args(), state);
            if (command instanceof LoadCommand && response.startsWith("Hra byla načtena")) {
                Optional<Location> loc = world.getLocation(state.getCurrentLocationId());
                if (loc.isPresent()) {
                    response = response + "\n\n" + InspectCommand.formatLocationOverview(world, loc.get(), state);
                }
            }
        } else {
            String puzzleResponse = tryPuzzleAction(parsed);
            if (puzzleResponse != null) {
                response = puzzleResponse;
            } else {
                response = "Příkaz '" + parsed.name() + "' neznám. Zkus 'prohledni' pro přehled místa nebo 'napoveda'.";
            }
        }

        checkStranded();
        return response;
    }

    private String tryPuzzleAction(CommandParser.ParsedCommand parsed) {
        if (!PUZZLE_DIRECT_ACTIONS.contains(parsed.name())) {
            return null;
        }
        Optional<PlanetPuzzle> puzzle = puzzles.find(state.getCurrentLocationId());
        if (puzzle.isEmpty()) {
            return null;
        }
        return puzzle.get().handleAction(parsed.name(), CommandParser.joinArgs(parsed.args()), state);
    }

    private void checkStranded() {
        if (state.getStatus() != GameStatus.RUNNING || state.getFuel() > 0) {
            return;
        }
        boolean hasFuelInInventory = !state.getInventory().getByType(ItemType.FUEL).isEmpty();
        if (hasFuelInInventory) {
            return;
        }
        boolean fuelAvailableHere = world.getAvailableItemsAt(state.getCurrentLocationId(), state)
                .stream()
                .anyMatch(item -> item.getType() == ItemType.FUEL);
        if (!fuelAvailableHere) {
            state.setStatus(GameStatus.DEFEAT_STRANDED);
        }
    }

    private String buildPrompt() {
        String locName = world.getLocation(state.getCurrentLocationId())
                .map(Location::getName)
                .orElse(state.getCurrentLocationId());
        int invFuel = state.getInventory().getByType(ItemType.FUEL).stream()
                .mapToInt(i -> Math.max(1, i.getFuelAmount()))
                .sum();
        String fuelText = invFuel > 0 ? state.getFuel() + "+" + invFuel : String.valueOf(state.getFuel());
        String driveText = state.isDriveRepaired()
                ? "opraven"
                : state.getInventory().countDriveParts() + "/" + GameState.REQUIRED_DRIVE_PARTS;

        boolean divingOnAtlantis = AtlantisDivePuzzle.PLANET_ID.equals(state.getCurrentLocationId())
                && puzzles.find(AtlantisDivePuzzle.PLANET_ID)
                .filter(AtlantisDivePuzzle.class::isInstance)
                .map(AtlantisDivePuzzle.class::cast)
                .map(AtlantisDivePuzzle::isDiving)
                .orElse(false);

        if (divingOnAtlantis) {
            return "[" + locName + " (pod vodou) | Kyslík: " + state.getOxygen() + "/" + GameState.MAX_OXYGEN + "] > ";
        }
        return "[" + locName + " | Palivo: " + fuelText + " | Pohon: " + driveText + "] > ";
    }

    private void printIntro(PrintStream out) {
        out.println("Záchrana z neznámé soustavy");
        out.println("---------------------------");
        out.println("Při průzkumném letu na okraji zmapovaného vesmíru tvou loď zasáhla");
        out.println("gravitační anomálie a vytrhla ji z hyperprostoru v neznámé soustavě pěti planet.");
        out.println("Nouzový výstup spálil čtyři klíčové moduly superpohonu a v hlavní nádrži");
        out.println("zůstaly jen 3 jednotky paliva.");
        out.println();
        out.println("Dálkové skenery ale zachytily naději: nejsi první, koho sem anomálie stáhla.");
        out.println("Na okolních planetách leží trosky starší průzkumné a těžební výpravy,");
        out.println("ze kterých můžeš získat náhradní díly i palivo na cestu domů.");
        out.println();

        Optional<Location> startLoc = world.getLocation(state.getCurrentLocationId());
        if (startLoc.isPresent()) {
            out.println(InspectCommand.formatLocationOverview(world, startLoc.get(), state));
        }
    }

    private void printEnding(PrintStream out) {
        out.println();
        switch (state.getStatus()) {
            case VICTORY:
                out.println("Vítězství! Dokázal jsi opravit loď a uniknout z neznámé soustavy.");
                break;
            case DEFEAT_DEAD:
                out.println("Konec hry: Tvůj průzkum neznámé soustavy skončil smrtí.");
                break;
            case DEFEAT_STRANDED:
                out.println("Konec hry: Došlo ti palivo a nemáš ho kde doplnit. Zůstáváš v soustavě uvězněn.");
                break;
            case EXITED:
                out.println("Hra ukončena.");
                break;
            default:
                break;
        }
    }
}
