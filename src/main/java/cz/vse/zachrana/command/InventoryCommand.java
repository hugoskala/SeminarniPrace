package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;

import java.util.List;
import java.util.stream.Collectors;

public class InventoryCommand implements Command {

    @Override
    public String getName() {
        return "inventar";
    }

    @Override
    public List<String> getAliases() {
        return List.of("inv", "batoh");
    }

    @Override
    public String getDescription() {
        return "Zobrazí obsah tvého inventáře.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (state.getInventory().isEmpty()) {
            return "Tvůj inventář je zatím prázdný.";
        }
        String items = state.getInventory().getItems().stream()
                .map(item -> "  - " + item.getName() + " (" + item.getDescription() + ")")
                .collect(Collectors.joining("\n"));
        return "Obsah inventáře (" + state.getInventory().size() + "):\n" + items;
    }
}
