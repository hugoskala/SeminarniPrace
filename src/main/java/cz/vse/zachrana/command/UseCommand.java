package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.PlanetPuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class UseCommand implements Command {

    private final WorldDefinition world;
    private final PuzzleRegistry puzzles;

    public UseCommand(WorldDefinition world, PuzzleRegistry puzzles) {
        this.world = world;
        this.puzzles = puzzles;
    }

    @Override
    public String getName() {
        return "pouzij";
    }

    @Override
    public List<String> getAliases() {
        return List.of("podej", "aplikuj", "vypij");
    }

    @Override
    public String getDescription() {
        return "Použije předmět z inventáře (např. pouzij palivo, pouzij bylinny extrakt).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String raw = CommandParser.joinArgs(args);
        if (raw.isEmpty()) {
            if (state.getInventory().isEmpty()) {
                if (AmazonVirusPuzzle.PLANET_ID.equals(state.getCurrentLocationId())
                        && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)) {
                    return "Který lék z chýše chceš podat? K dispozici jsou: Ohnivý odvar, Stříbrná mast, Bylinný extrakt.";
                }
                return "Tvůj inventář je zatím prázdný.";
            }
            return "Který předmět chceš použít? V inventáři máš: " + state.getInventory().formatContents() + ".";
        }

        String itemName = stripTargetSuffix(raw);

        Optional<Item> itemOpt = state.getInventory().findByName(itemName);
        if (itemOpt.isEmpty() && AmazonVirusPuzzle.PLANET_ID.equals(state.getCurrentLocationId())) {
            Optional<Item> hutMedicine = world.getAvailableItemsAt(AmazonVirusPuzzle.PLANET_ID, state).stream()
                    .filter(item -> item.getType() == ItemType.MEDICINE && item.matchesName(itemName))
                    .findFirst();
            if (hutMedicine.isPresent()) {
                Item med = hutMedicine.get();
                state.getInventory().addItem(med);
                state.markItemCollected(med.getId());
                itemOpt = Optional.of(med);
            }
        }

        if (itemOpt.isEmpty()) {
            return "Předmět '" + itemName + "' nemáš v inventáři.";
        }

        Item item = itemOpt.get();
        switch (item.getType()) {
            case FUEL:
                return useFuel(item, state);
            case MEDICINE:
                return useMedicine(item, state);
            case PROTECTION:
                return "Termoizolační plášť tě chrání automaticky, stačí ho mít u sebe v inventáři.";
            case DRIVE_PART:
                return "Součástky superpohonu namontuješ všechny najednou na Lodním můstku příkazem 'oprav'.";
            case REPAIR_KIT:
                return "Opravnou sadu využiješ na Lodním můstku při montáži superpohonu ('oprav').";
            default:
                return "Předmět " + item.getName() + " tady teď nijak použít nejde.";
        }
    }

    private String stripTargetSuffix(String raw) {
        for (String sep : new String[]{" na ", " pro ", " do "}) {
            int idx = raw.indexOf(sep);
            if (idx > 0) {
                return raw.substring(0, idx).trim();
            }
        }
        return raw;
    }

    private String useFuel(Item item, GameState state) {
        int amount = Math.max(1, item.getFuelAmount());
        state.addFuel(amount);
        state.getInventory().removeItem(item.getId());
        state.markItemConsumed(item.getId());
        int remainingCanisters = state.getInventory().getByType(ItemType.FUEL).size();
        String extra = remainingCanisters > 0
                ? " (V inventáři máš ještě " + remainingCanisters + " ks paliva.)"
                : "";
        return "Přelil jsi " + item.getName() + " do nádrže (+" + amount + " palivo). "
                + "Aktuální stav nádrže: " + state.getFuel() + "." + extra;
    }

    private String useMedicine(Item item, GameState state) {
        if (!AmazonVirusPuzzle.PLANET_ID.equals(state.getCurrentLocationId())) {
            return "Přípravek " + item.getName() + " má smysl použít jen při léčbě kmene na planetě Amazon.";
        }

        Optional<PlanetPuzzle> amazonPuzzle = puzzles.find(AmazonVirusPuzzle.PLANET_ID);
        if (amazonPuzzle.isEmpty()) {
            return "Přípravek " + item.getName() + " tady teď použít nejde.";
        }

        boolean wasAlreadyCured = state.hasFlag(AmazonVirusPuzzle.FLAG_CURED);
        boolean hadHealerTalk = state.hasFlag(AmazonVirusPuzzle.FLAG_TALKED_HEALER);
        String result = amazonPuzzle.get().handleAction("pouzij", item.getId(), state);

        if (!wasAlreadyCured && hadHealerTalk) {
            state.getInventory().removeItem(item.getId());
            state.markItemConsumed(item.getId());
        }

        if (state.hasFlag(AmazonVirusPuzzle.FLAG_CURED) && !state.getInventory().hasProtection()) {
            Optional<Item> cloak = world.getItem("termoizolacni_plast");
            if (cloak.isPresent()) {
                state.getInventory().addItem(cloak.get());
                state.markItemCollected(cloak.get().getId());
            }
        }

        return result;
    }
}
