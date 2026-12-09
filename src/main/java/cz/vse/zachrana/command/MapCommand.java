package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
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
        return "Zobrazí galaktickou mapu a dostupné planety.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (world.getPlanets().isEmpty()) {
            return "Galaktická mapa neobsahuje žádné planety.";
        }

        boolean hasProtection = state.getInventory().hasProtection();

        String accessible = world.getPlanets().stream()
                .filter(planet -> !planet.isRequiresProtection() || hasProtection)
                .map(Location::getName)
                .collect(Collectors.joining(", "));

        String locked = world.getPlanets().stream()
                .filter(planet -> planet.isRequiresProtection() && !hasProtection)
                .map(Location::getName)
                .collect(Collectors.joining(", "));

        String currentName = world.getLocation(state.getCurrentLocationId())
                .map(Location::getName)
                .orElse(state.getCurrentLocationId());

        StringBuilder sb = new StringBuilder();
        sb.append("Aktuální poloha: ").append(currentName).append("\n");
        sb.append("Dostupné planety: ").append(accessible.isEmpty() ? "žádné" : accessible);
        if (!locked.isEmpty()) {
            sb.append("\nVyžadují Termoizolační plášť: ").append(locked);
        }
        sb.append("\nLet na planetu z Lodního můstku spotřebuje 1 palivo, návrat na můstek je zdarma.");
        return sb.toString();
    }
}
