package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.Npc;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AtlantlisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.PyrosDronePuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class InspectCommand implements Command {

    private final WorldDefinition world;
    private final PuzzleRegistry puzzles;

    public InspectCommand(WorldDefinition world, PuzzleRegistry puzzles) {
        this.world = world;
        this.puzzles = puzzles;
    }

    @Override
    public String getName() {
        return "prohledni";
    }

    @Override
    public List<String> getAliases() {
        return List.of("prozkoumej", "rozhlidni");
    }

    @Override
    public String getDescription() {
        return "Prohlédne lokalitu nebo konkrétní objekt, předmět či postavu.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String locationId = state.getCurrentLocationId();
        Optional<Location> locationOpt = world.getLocation(locationId);
        if (locationOpt.isEmpty()) {
            return "Neznámá lokalita.";
        }
        Location location = locationOpt.get();
        String target = CommandParser.joinArgs(args);

        if (target.isEmpty()) {
            return describeLocation(location, state);
        }

        String puzzleResult = tryPuzzleInspect(locationId, target, state);
        if (puzzleResult != null) {
            return puzzleResult;
        }

        Optional<String> inspectable = location.inspectObject(target);
        if (inspectable.isPresent()) {
            return inspectable.get();
        }

        Optional<Item> invItem = state.getInventory().findByName(target);
        if (invItem.isPresent()) {
            return invItem.get().getName() + ": " + invItem.get().getDescription();
        }

        Optional<Item> roomItem = world.getAvailableItemsAt(locationId, state).stream()
                .filter(item -> item.matchesName(target))
                .findFirst();
        if (roomItem.isPresent()) {
            return roomItem.get().getName() + ": " + roomItem.get().getDescription();
        }

        Optional<Npc> npc = world.getNpcsAt(locationId).stream()
                .filter(n -> n.matchesName(target))
                .findFirst();
        if (npc.isPresent()) {
            return npc.get().getName() + ": " + npc.get().getDescription();
        }

        return "Nic takového tady nevidíte.";
    }

    private String tryPuzzleInspect(String locationId, String target, GameState state) {
        String norm = TextNormalizer.normalize(target);
        if (AtlantlisDivePuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("prid") || norm.contains("lod") || norm.contains("vrak") || norm.contains("schema"))) {
            String puzzleTarget = norm.contains("prid") ? "pride" : norm;
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prohledni", puzzleTarget, state))
                    .orElse(null);
        }
        if (PyrosDronePuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("cidl") || norm.contains("senzor"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prohledni", norm, state))
                    .orElse(null);
        }
        if (BrrakisDesertPuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("vrak") || norm.contains("pisek") || norm.contains("poust"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prohledni", norm, state))
                    .orElse(null);
        }
        return null;
    }

    private String describeLocation(Location location, GameState state) {
        StringBuilder sb = new StringBuilder();
        sb.append(location.getName()).append("\n").append(location.getDescription());

        List<Item> items = world.getAvailableItemsAt(location.getId(), state);
        if (!items.isEmpty()) {
            String itemNames = items.stream()
                    .map(Item::getName)
                    .collect(Collectors.joining(", "));
            sb.append("\nPředměty v okolí: ").append(itemNames);
        }

        List<Npc> npcs = world.getNpcsAt(location.getId());
        if (!npcs.isEmpty()) {
            String npcNames = npcs.stream()
                    .map(Npc::getName)
                    .collect(Collectors.joining(", "));
            sb.append("\nPostavy: ").append(npcNames);
        }

        if (!location.getInspectables().isEmpty()) {
            String objects = String.join(", ", location.getInspectables().keySet());
            sb.append("\nLze prohlédnout: ").append(objects);
        }

        return sb.toString();
    }
}
