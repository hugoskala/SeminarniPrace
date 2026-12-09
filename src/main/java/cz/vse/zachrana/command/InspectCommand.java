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
        return "prozkoumat";
    }

    @Override
    public List<String> getAliases() {
        return List.of("prohledni", "prozkoumej", "rozhlidni", "rozhledni", "koukni");
    }

    @Override
    public String getDescription() {
        return "Prozkoumá aktuální lokalitu nebo konkrétní objekt, předmět či postavu.";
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
                    .map(p -> p.handleAction("prozkoumat", "pride", state))
                    .orElse(null);
        }
        if (AmazonVirusPuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("lekarnick") || norm.contains("medikit") || norm.contains("bedn")
                || norm.contains("skrink") || norm.contains("ampul") || norm.contains("lek")
                || norm.contains("manual") || norm.contains("rozprasovac"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prozkoumat", norm, state))
                    .orElse(null);
        }
        if (PyrosDronePuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("cidl") || norm.contains("senzor") || norm.contains("bour")
                || norm.contains("dver") || norm.contains("sejf") || norm.contains("kryt")
                || norm.contains("klavesnic") || norm.contains("displej") || norm.contains("zamek"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prozkoumat", norm, state))
                    .orElse(null);
        }
        if (BrrakisDesertPuzzle.PLANET_ID.equals(locationId)
                && (norm.contains("vrak") || norm.contains("tanker") || norm.contains("pisek") || norm.contains("poust"))) {
            return puzzles.find(locationId)
                    .map(p -> p.handleAction("prozkoumat", norm, state))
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
            sb.append("\nK sebrání: ").append(itemNames);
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
                if (state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)) {
                    return "Nákaza ustoupila a stráže tě volně pouští zpět k lodi.";
                }
                return state.hasFlag(AmazonVirusPuzzle.FLAG_CAPTURED)
                        ? "Tělem ti projíždí ledová zimnice - nákaza zasáhla i tebe. Stráže tě nepustí k lodi, dokud nevyléčíš sebe i kmen."
                        : "";
            case PyrosDronePuzzle.PLANET_ID:
                return state.hasFlag(PyrosDronePuzzle.FLAG_DRONE_DIVERTED)
                        ? "Pancéřové dveře krytu jsou dokořán a Jarmila je v bezpečí."
                        : "Pancéřové dveře krytu jsou zablokované nouzovým resetem (3 pokusy na zadání kódu).";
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
}
