package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.WorldDefinition;

import java.util.List;
import java.util.stream.Collectors;

public class MapCommand implements Command {

    private final WorldDefinition world;

    public MapCommand(WorldDefinition world) {
        this.world = world;
    }

    @Override
    public String getName() {
        return "mapa";
    }

    @Override
    public List<String> getAliases() {
        return List.of("galaxie");
    }

    @Override
    public String getDescription() {
        return "Zobrazí galaktickou mapu, sken zdrojů na planetách a stav paliva.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (world.getPlanets().isEmpty()) {
            return "Galaktická mapa neobsahuje žádné planety.";
        }

        boolean hasProtection = state.getInventory().hasProtection();

        List<Location> accessiblePlanets = world.getPlanets().stream()
                .filter(planet -> !planet.isRequiresProtection() || hasProtection)
                .toList();
        List<Location> lockedPlanets = world.getPlanets().stream()
                .filter(planet -> planet.isRequiresProtection() && !hasProtection)
                .toList();

        String currentName = world.getLocation(state.getCurrentLocationId())
                .map(Location::getName)
                .orElse(state.getCurrentLocationId());

        int inventoryFuel = state.getInventory().getByType(ItemType.FUEL).stream()
                .mapToInt(item -> Math.max(1, item.getFuelAmount()))
                .sum();

        StringBuilder sb = new StringBuilder();
        sb.append("Galaktická mapa soustavy:\n");
        sb.append("Aktuální poloha: ").append(currentName)
                .append(" | Palivo v nádrži: ").append(state.getFuel());
        if (inventoryFuel > 0) {
            sb.append(" (+").append(inventoryFuel).append(" v inventáři)");
        }
        sb.append(" | Součástky: ").append(state.getInventory().countDriveParts())
                .append("/").append(GameState.REQUIRED_DRIVE_PARTS).append("\n\n");

        sb.append("Dostupné planety:");
        if (accessiblePlanets.isEmpty()) {
            sb.append(" žádné");
        } else {
            for (Location planet : accessiblePlanets) {
                sb.append("\n  - ").append(formatPlanetScan(planet, state));
            }
        }

        if (!lockedPlanets.isEmpty()) {
            sb.append("\n\nVyžadují Termoizolační plášť:");
            for (Location planet : lockedPlanets) {
                sb.append("\n  - ").append(formatPlanetScan(planet, state));
            }
        }

        sb.append("\n\nLet z Lodního můstku na planetu stojí 1 palivo (příkaz 'let <planeta>'), návrat 'let mustek' je zdarma.");
        return sb.toString();
    }

    private String formatPlanetScan(Location planet, GameState state) {
        List<Item> remaining = world.getAvailableItemsAt(planet.getId(), state);
        long driveParts = remaining.stream().filter(i -> i.getType() == ItemType.DRIVE_PART).count();
        long protection = remaining.stream().filter(i -> i.getType() == ItemType.PROTECTION).count();
        int fuel = remaining.stream()
                .filter(i -> i.getType() == ItemType.FUEL)
                .mapToInt(i -> Math.max(1, i.getFuelAmount()))
                .sum();

        if (!planet.getInitialItemIds().isEmpty() && driveParts == 0 && protection == 0 && fuel == 0) {
            return planet.getName() + " [hotovo - vše podstatné už máš]";
        }

        List<String> signals = new java.util.ArrayList<>();
        if (driveParts > 0) {
            signals.add("součástka superpohonu");
        }
        if (protection > 0) {
            signals.add("ochranná výbava (Termoizolační plášť)");
        }
        if (fuel > 0) {
            signals.add("palivo: " + fuel + " ks");
        }
        if (signals.isEmpty()) {
            return planet.getName();
        }
        return planet.getName() + " (" + signals.stream().collect(Collectors.joining(", ")) + ")";
    }
}
