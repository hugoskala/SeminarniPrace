package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.WorldDefinition;

import java.util.List;
import java.util.stream.Collectors;

public class QuestsCommand implements Command {

    private final WorldDefinition world;

    public QuestsCommand(WorldDefinition world) {
        this.world = world;
    }

    @Override
    public String getName() {
        return "ukoly";
    }

    @Override
    public List<String> getAliases() {
        return List.of("denik", "questy");
    }

    @Override
    public String getDescription() {
        return "Zobrazí přehled úkolů a jejich stav.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (world.getQuests().isEmpty()) {
            return "Žádné úkoly nejsou definovány.";
        }

        String list = world.getQuests().values().stream()
                .map(quest -> {
                    String mark = quest.isCompleted(state) ? "[SPLNĚNO]" : "[AKTIVNÍ]";
                    return "  " + mark + " " + quest.getName() + " - " + quest.getDescription();
                })
                .collect(Collectors.joining("\n"));

        return "Přehled úkolů:\n" + list;
    }
}
