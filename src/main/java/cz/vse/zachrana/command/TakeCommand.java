package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.engine.TextNormalizer;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.CryonisTemplePuzzle;
import cz.vse.zachrana.puzzle.PyrosDronePuzzle;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class TakeCommand implements Command {

    private final WorldDefinition world;

    public TakeCommand(WorldDefinition world) {
        this.world = world;
    }

    @Override
    public String getName() {
        return "vezmi";
    }

    @Override
    public List<String> getAliases() {
        return List.of("seber", "vem");
    }

    @Override
    public String getDescription() {
        return "Sebere předmět z lokality do inventáře (nebo 'vezmi vse').";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String target = CommandParser.joinArgs(args);
        String locationId = state.getCurrentLocationId();
        List<Item> availableHere = world.getAvailableItemsAt(locationId, state);
        List<Item> unlockedHere = availableHere.stream()
                .filter(item -> getItemLockMessage(item.getId(), state) == null)
                .toList();

        if (target.isEmpty()) {
            if (unlockedHere.isEmpty()) {
                if (!availableHere.isEmpty()) {
                    return getItemLockMessage(availableHere.get(0).getId(), state);
                }
                return "Tady teď nic k sebrání neleží.";
            }
            if (unlockedHere.size() == 1) {
                return collectItems(unlockedHere, locationId, state);
            }
            String names = unlockedHere.stream().map(Item::getName).collect(Collectors.joining(", "));
            return "Co chceš sebrat? K dispozici je: " + names + " (nebo napiš 'vezmi vse').";
        }

        String normTarget = TextNormalizer.stripPreposition(target);
        if ("vse".equals(normTarget) || "vsechno".equals(normTarget)) {
            if (unlockedHere.isEmpty()) {
                if (!availableHere.isEmpty()) {
                    return getItemLockMessage(availableHere.get(0).getId(), state);
                }
                return "Tady teď nic k sebrání neleží.";
            }
            return collectItems(unlockedHere, locationId, state);
        }

        Optional<Item> itemOpt = availableHere.stream()
                .filter(item -> item.matchesName(target))
                .findFirst();

        if (itemOpt.isEmpty()) {
            if (!unlockedHere.isEmpty()) {
                String names = unlockedHere.stream().map(Item::getName).collect(Collectors.joining(", "));
                return "Předmět '" + target + "' tady neleží. Můžeš sebrat: " + names + ".";
            }
            return "Předmět '" + target + "' tady neleží nebo už ho máš u sebe.";
        }

        Item item = itemOpt.get();
        String lockMessage = getItemLockMessage(item.getId(), state);
        if (lockMessage != null) {
            return lockMessage;
        }

        return collectItems(List.of(item), locationId, state);
    }

    private String collectItems(List<Item> toCollect, String locationId, GameState state) {
        List<String> names = new ArrayList<>();
        boolean pickedFuel = false;
        for (Item item : toCollect) {
            state.getInventory().addItem(item);
            state.markItemCollected(item.getId());
            names.add(item.getName());
            if (item.getType() == ItemType.FUEL) {
                pickedFuel = true;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Sebral jsi: ").append(String.join(", ", names)).append(".");

        if (pickedFuel) {
            sb.append(" (Palivo můžeš přelít do nádrže příkazem 'pouzij palivo', případně se doplní samo před letem.)");
        }

        List<Item> remainingEssential = world.getAvailableItemsAt(locationId, state).stream()
                .filter(TakeCommand::isEssentialItem)
                .toList();
        if (!GameState.START_LOCATION_ID.equals(locationId)
                && !AmazonVirusPuzzle.PLANET_ID.equals(locationId)
                && remainingEssential.isEmpty()) {
            sb.append("\nVše důležité z této planety už máš u sebe - na loď se vrátíš příkazem 'let mustek'.");
        } else if (remainingEssential.stream().anyMatch(i -> getItemLockMessage(i.getId(), state) == null)) {
            String left = remainingEssential.stream()
                    .filter(i -> getItemLockMessage(i.getId(), state) == null)
                    .map(Item::getName)
                    .collect(Collectors.joining(", "));
            sb.append("\nNa místě ještě zůstává: ").append(left).append(" (můžeš použít 'vezmi vse').");
        }

        return sb.toString();
    }

    public static boolean isEssentialItem(Item item) {
        return item.getType() == ItemType.DRIVE_PART
                || item.getType() == ItemType.FUEL
                || item.getType() == ItemType.PROTECTION;
    }

    public static String getItemLockMessage(String itemId, GameState state) {
        switch (itemId) {
            case "kvantovy_kondenzator":
                return state.hasFlag(AtlantisDivePuzzle.FLAG_SOLVED)
                        ? null
                        : "Kvantový kondenzátor leží až v zatopené strojovně vraku. Nejdřív prohlédni příď ('prohledni prid') a ponoř se ('ponor').";
            case "termoizolacni_plast":
                return state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)
                        ? null
                        : "Termoizolační plášť má u sebe Náčelnice - vydá ti ho až po vyléčení nákazy v osadě.";
            case "jadro":
            case "palivo_pyros":
            case "opravna_sada":
                return state.hasFlag(PyrosDronePuzzle.FLAG_DRONE_DIVERTED)
                        ? null
                        : "Vstup do skladu blokuje ozbrojený strážný dron. Domluv se s Jarmilou ('mluv jarmila') a odstav ho servisním kódem.";
            case "tepelny_regulator":
                return state.hasFlag(CryonisTemplePuzzle.FLAG_DOOR_OPEN)
                        ? null
                        : "Tepelný regulátor je zamčený za kamennými dveřmi svatyně. Promluv s golemem Nixem ('mluv nix') a vyřeš desky na zdi.";
            case "fazovy_stabilizator":
            case "palivo_brrakis_1":
            case "palivo_brrakis_2":
                return state.hasFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED)
                        ? null
                        : "Vrak tankeru leží daleko za otevřeným pískem. Nejdřív se od Spargara nauč písečnou chůzi ('mluv spargar') a pak vyraz ('jdi vrak').";
            default:
                return null;
        }
    }
}
