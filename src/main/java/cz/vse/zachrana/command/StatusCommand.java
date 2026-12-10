package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.PuzzleRegistry;

import java.util.List;

public class StatusCommand implements Command {

    private final WorldDefinition world;
    private final PuzzleRegistry puzzles;

    public StatusCommand(WorldDefinition world) {
        this(world, PuzzleRegistry.createDefault(world));
    }

    public StatusCommand(WorldDefinition world, PuzzleRegistry puzzles) {
        this.world = world;
        this.puzzles = puzzles;
    }

    @Override
    public String getName() {
        return "stav";
    }

    @Override
    public List<String> getAliases() {
        return List.of("status");
    }

    @Override
    public String getDescription() {
        return "Zobrazí aktuální lokalitu, palivo, kyslík a stav superpohonu.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String locationId = state.getCurrentLocationId();
        String locationName = world.getLocation(locationId)
                .map(Location::getName)
                .orElse(locationId);
        boolean planetSolved = puzzles.find(locationId)
                .map(puzzle -> puzzle.isSolved(state))
                .orElse(false);
        String locationLine = planetSolved
                ? locationName + " [dokončeno — můžeš se vrátit na Lodní můstek: 'let mustek']"
                : locationName;

        long driveParts = state.getInventory().countDriveParts();
        String driveStatus = state.isDriveRepaired()
                ? "Opravený"
                : "Poškozený (" + driveParts + "/" + GameState.REQUIRED_DRIVE_PARTS + " součástek)";

        return "Lokalita: " + locationLine
                + "\nPalivo: " + state.getFuel()
                + " | Kyslík: " + state.getOxygen() + "/" + GameState.MAX_OXYGEN
                + "\nSuperpohon: " + driveStatus
                + "\nTermoizolační plášť: " + (state.getInventory().hasProtection() ? "Ano" : "Ne")
                + " | Písečná chůze: " + (state.isHasSandwalk() ? "Ano" : "Ne");
    }
}
