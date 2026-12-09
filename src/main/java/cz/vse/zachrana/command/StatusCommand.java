package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.ItemType;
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

        int inventoryFuel = state.getInventory().getByType(ItemType.FUEL).stream()
                .mapToInt(item -> Math.max(1, item.getFuelAmount()))
                .sum();
        String fuelText = inventoryFuel > 0
                ? state.getFuel() + " (+" + inventoryFuel + " v inventáři)"
                : String.valueOf(state.getFuel());

        return "Lokalita: " + locationName
                + "\nPalivo: " + fuelText
                + " | Kyslík: " + state.getOxygen() + "/" + GameState.MAX_OXYGEN
                + "\nSuperpohon: " + driveStatus
                + "\nTermoizolační plášť: " + (state.getInventory().hasProtection() ? "Ano" : "Ne")
                + " | Písečná chůze: " + (state.isHasSandwalk() ? "Ano" : "Ne");
    }
}
