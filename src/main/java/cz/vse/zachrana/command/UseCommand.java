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
        return "Použije předmět z inventáře nebo ampuli z lékárničky (např. pouzij palivo, pouzij serum).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String raw = CommandParser.joinArgs(args);
        boolean onAmazonUncured = AmazonVirusPuzzle.PLANET_ID.equals(state.getCurrentLocationId())
                && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED);

        if (raw.isEmpty()) {
            if (onAmazonUncured) {
                if (!state.hasFlag(AmazonVirusPuzzle.FLAG_INSPECTED_KIT)) {
                    return "Nejdřív prohlédni lékárničku ('prozkoumat lekarnicka'), abys věděl, jaké ampule jsou uvnitř.";
                }
                return "Kterou ampuli z lékárničky chceš spustit? Zadej: 'pouzij kryogel', 'pouzij serum' nebo 'pouzij pyroxin'.";
            }
            if (state.getInventory().isEmpty()) {
                return "Tvůj inventář je zatím prázdný.";
            }
            return "Který předmět chceš použít? V inventáři máš: " + state.getInventory().formatContents() + ".";
        }

        String itemName = stripTargetSuffix(raw);

        Optional<Item> itemOpt = state.getInventory().findByName(itemName);
        if (itemOpt.isEmpty() && onAmazonUncured) {
            return useAmazonAmpoule(itemName, state);
        }

        if (itemOpt.isEmpty()) {
            return "Předmět '" + itemName + "' nemáš v inventáři.";
        }

        Item item = itemOpt.get();
        switch (item.getType()) {
            case FUEL:
                return useFuel(item, state);
            case MEDICINE:
                return useAmazonAmpoule(item.getId(), state);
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

    private String useAmazonAmpoule(String target, GameState state) {
        if (!AmazonVirusPuzzle.PLANET_ID.equals(state.getCurrentLocationId())) {
            return "Lékárničku s ampulemi můžeš použít jen na planetě Amazon.";
        }

        Optional<PlanetPuzzle> amazonPuzzle = puzzles.find(AmazonVirusPuzzle.PLANET_ID);
        if (amazonPuzzle.isEmpty()) {
            return "Tady teď žádnou ampuli použít nejde.";
        }

        String result = amazonPuzzle.get().handleAction("pouzij", target, state);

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
