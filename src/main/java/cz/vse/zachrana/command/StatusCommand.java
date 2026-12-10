package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;

import java.util.List;

public class StatusCommand implements Command {

    private final WorldDefinition world;

    public StatusCommand(WorldDefinition world) {
        this.world = world;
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
        String locationName = world.getLocation(state.getCurrentLocationId())
                .map(Location::getName)
                .orElse(state.getCurrentLocationId());

        long driveParts = state.getInventory().countDriveParts();
        String driveStatus = state.isDriveRepaired()
                ? "Opravený"
                : "Poškozený (" + driveParts + "/" + GameState.REQUIRED_DRIVE_PARTS + " součástek)";

        return "Lokalita: " + locationName
                + "\nPalivo: " + state.getFuel()
                + " | Kyslík: " + state.getOxygen() + "/" + GameState.MAX_OXYGEN
                + "\nSuperpohon: " + driveStatus
                + "\nTermoizolační plášť: " + (state.getInventory().hasProtection() ? "Ano" : "Ne")
                + " | Písečná chůze: " + (state.isHasSandwalk() ? "Ano" : "Ne");
    }
}
