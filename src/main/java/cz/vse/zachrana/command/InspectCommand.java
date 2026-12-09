package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.Location;
import cz.vse.zachrana.model.Npc;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.CryonisTemplePuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;
import cz.vse.zachrana.puzzle.PyrosDronePuzzle;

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
        return List.of("prozkoumej", "rozhlidni", "rozhledni", "koukni");
    }

    @Override
    public String getDescription() {
        return "Prohlédne aktuální lokalitu nebo konkrétní objekt, předmět či postavu.";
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
            return formatLocationOverview(world, location, state);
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

        if (!location.getInspectables().isEmpty()) {
            String objects = String.join(", ", location.getInspectables().keySet());
            return "Nic takového tady nevidíš. Prozkoumat tu můžeš: " + objects + ".";
        }
        return "Nic takového tady nevidíš.";
    }

    private String tryPuzzleInspect(String locationId, String target, GameState state) {
        String norm = TextNormalizer.stripPreposition(target);
        if (AtlantisDivePuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("prid") || norm.contains("lod") || norm.contains("schema"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prohledni", "pride", state))
                    .orElse(null);
        }
        if (PyrosDronePuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("cidl") || norm.contains("senzor"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prohledni", norm, state))
                    .orElse(null);
        }
        if (BrrakisDesertPuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("vrak") || norm.contains("tanker") || norm.contains("pisek") || norm.contains("poust"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prohledni", norm, state))
                    .orElse(null);
        }
        return null;
    }

    // Vytvoří přehledný popis aktuální scény s postavami, objekty, předměty a doporučeným dalším krokem
    public static String formatLocationOverview(WorldDefinition world, Location location, GameState state) {
        StringBuilder sb = new StringBuilder();
        sb.append("--- ").append(location.getName()).append(" ---\n");
        sb.append(location.getDescription());

        String statusNote = buildLocationStatusNote(location.getId(), state);
        if (!statusNote.isEmpty()) {
            sb.append("\n").append(statusNote);
        }

        List<Npc> talkableNpcs = world.getNpcsAt(location.getId()).stream()
                .filter(npc -> !npc.isHostile())
                .toList();
        if (!talkableNpcs.isEmpty()) {
            String npcNames = talkableNpcs.stream()
                    .map(Npc::getName)
                    .collect(Collectors.joining(", "));
            sb.append("\nPostavy: ").append(npcNames);
        }

        if (!location.getInspectables().isEmpty()) {
            String objects = String.join(", ", location.getInspectables().keySet());
            sb.append("\nLze prozkoumat: ").append(objects);
        }

        List<Item> unlockedItems = world.getAvailableItemsAt(location.getId(), state).stream()
                .filter(item -> TakeCommand.getItemLockMessage(item.getId(), state) == null)
                .toList();
        if (!unlockedItems.isEmpty()) {
            String itemNames = unlockedItems.stream()
                    .map(Item::getName)
                    .collect(Collectors.joining(", "));
            String label = AmazonVirusPuzzle.PLANET_ID.equals(location.getId()) && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)
                    ? "\nLéky v chýši: "
                    : "\nK sebrání: ";
            sb.append(label).append(itemNames);
        }

        String nextStep = buildNextStepHint(world, location.getId(), unlockedItems, state);
        if (!nextStep.isEmpty()) {
            sb.append("\n").append(nextStep);
        }

        return sb.toString();
    }

    private static String buildLocationStatusNote(String locationId, GameState state) {
        switch (locationId) {
            case GameState.START_LOCATION_ID:
                if (state.isDriveRepaired()) {
                    return "Superpohon hučí v pohotovostním režimu - loď je připravena ke skoku ze soustavy!";
                }
                long parts = state.getInventory().countDriveParts();
                if (parts >= GameState.REQUIRED_DRIVE_PARTS) {
                    return "Máš u sebe všechny 4 součástky superpohonu - můžeš se pustit do opravy!";
                }
                if (parts > 0) {
                    return "Na opravu superpohonu už máš " + parts + "/" + GameState.REQUIRED_DRIVE_PARTS + " součástek.";
                }
                return "";
            case AtlantisDivePuzzle.PLANET_ID:
                return state.hasFlag(AtlantisDivePuzzle.FLAG_SOLVED)
                        ? "Ponor do zatopené strojovny Kormoránu už máš úspěšně za sebou."
                        : "";
            case AmazonVirusPuzzle.PLANET_ID:
                return state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)
                        ? "Nákaza v osadě ustupuje a stráže tě volně pouští zpět k lodi."
                        : "";
            case PyrosDronePuzzle.PLANET_ID:
                return state.hasFlag(PyrosDronePuzzle.FLAG_DRONE_DIVERTED)
                        ? "Strážný dron vyčkává v doku a vrata skladu jsou dokořán."
                        : "";
            case CryonisTemplePuzzle.PLANET_ID:
                return state.hasFlag(CryonisTemplePuzzle.FLAG_DOOR_OPEN)
                        ? "Kamenné dveře vnitřní svatyně jsou otevřené."
                        : "";
            case BrrakisDesertPuzzle.PLANET_ID:
                return state.hasFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED)
                        ? "Stojíš přímo u otevřeného trupu zříceného tankeru."
                        : "";
            default:
                return "";
        }
    }

    private static String buildNextStepHint(
            WorldDefinition world,
            String locationId,
            List<Item> unlockedItems,
            GameState state
    ) {
        switch (locationId) {
            case GameState.START_LOCATION_ID:
                if (state.isDriveRepaired()) {
                    return "Další krok: odlet";
                }
                if (state.getInventory().countDriveParts() >= GameState.REQUIRED_DRIVE_PARTS) {
                    return "Další krok: oprav";
                }
                return "Možné akce: mapa | prohledni pohon | let <planeta> | ukoly";
            case AtlantisDivePuzzle.PLANET_ID:
                if (!state.hasFlag(AtlantisDivePuzzle.FLAG_SOLVED)) {
                    return state.hasFlag(AtlantisDivePuzzle.FLAG_SCHEMA_READ)
                            ? "Možné akce: ponor (podle schématu z přídě) | prohledni prid | let mustek"
                            : "Možné akce: prohledni prid | ponor | let mustek";
                }
                return !unlockedItems.isEmpty()
                        ? "Další krok: vezmi kondenzator"
                        : "Další krok: let mustek";
            case AmazonVirusPuzzle.PLANET_ID:
                if (!state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)) {
                    return state.hasFlag(AmazonVirusPuzzle.FLAG_TALKED_HEALER)
                            ? "Možné akce: prohledni chyse | pouzij <název léku>"
                            : "Možné akce: mluv nacelnice | mluv bojovnice | mluv lecitelka | prohledni chyse";
                }
                return "Další krok: let mustek";
            case PyrosDronePuzzle.PLANET_ID:
                if (!state.hasFlag(PyrosDronePuzzle.FLAG_DRONE_DIVERTED)) {
                    return state.hasFlag(PyrosDronePuzzle.FLAG_SENSOR_CHECKED)
                            ? "Možné akce: zadej <kód z čidla> | mluv jarmila"
                            : "Možné akce: mluv jarmila | prohledni cidlo | zadej <kód>";
                }
                return hasEssentialItemsLeft(world, locationId, state)
                        ? "Další krok: vezmi vse (nebo jednotlivě 'vezmi <předmět>')"
                        : "Další krok: let mustek";
            case CryonisTemplePuzzle.PLANET_ID:
                if (!state.hasFlag(CryonisTemplePuzzle.FLAG_DOOR_OPEN)) {
                    return state.hasFlag(CryonisTemplePuzzle.FLAG_HINT_GIVEN)
                            ? "Možné akce: stiskni <deska> (mesic / slunce / hvezda / kometa) | mluv nix"
                            : "Možné akce: mluv nix | prohledni desky | stiskni <deska>";
                }
                return !unlockedItems.isEmpty()
                        ? "Další krok: vezmi regulator"
                        : "Další krok: let mustek";
            case BrrakisDesertPuzzle.PLANET_ID:
                if (!state.hasFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED)) {
                    return state.isHasSandwalk()
                            ? "Další krok: jdi vrak"
                            : "Možné akce: mluv spargar | prohledni pisek | prohledni vrak";
                }
                return hasEssentialItemsLeft(world, locationId, state)
                        ? "Další krok: vezmi vse (nebo jednotlivě 'vezmi <předmět>')"
                        : "Další krok: let mustek";
            default:
                return "";
        }
    }

    private static boolean hasEssentialItemsLeft(WorldDefinition world, String locationId, GameState state) {
        return world.getAvailableItemsAt(locationId, state).stream()
                .anyMatch(TakeCommand::isEssentialItem);
    }
}
