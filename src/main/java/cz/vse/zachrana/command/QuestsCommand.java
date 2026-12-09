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
        return "Zobrazí palubní deník s přehledem úkolů a jejich stavem.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (world.getQuests().isEmpty()) {
            return "V palubním deníku nejsou žádné úkoly.";
        }

        String currentLoc = state.getCurrentLocationId();
        String list = world.getQuests().values().stream()
                .map(quest -> {
                    String mark = quest.isCompleted(state) ? "[HOTOVO] " : "[AKTIVNÍ]";
                    String here = currentLoc.equals(quest.getLocationId()) && !quest.isCompleted(state)
                            ? " (aktuální lokalita)"
                            : "";
                    return "  " + mark + " " + quest.getName() + here + "\n            " + quest.getDescription();
                })
                .collect(Collectors.joining("\n"));

        return "Palubní deník úkolů:\n" + list;
    }
}
