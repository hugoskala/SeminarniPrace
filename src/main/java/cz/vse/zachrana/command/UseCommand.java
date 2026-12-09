package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.PlanetPuzzle;
import cz.vse.zachrana.puzzle.PuzzleRegistry;

import java.util.List;
import java.util.Optional;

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
        return List.of("podej", "aplikuj");
    }

    @Override
    public String getDescription() {
        return "Použije předmět z inventáře (např. pouzij palivo, pouzij bylinny extrakt).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String raw = CommandParser.joinArgs(args);
        if (raw.isEmpty()) {
            return "Který předmět chcete použít?";
        }

        String itemName = raw.contains(" na ") ? raw.substring(0, raw.indexOf(" na ")).trim() : raw;

        Optional<Item> itemOpt = state.getInventory().findByName(itemName);
        if (itemOpt.isEmpty()) {
            return "Předmět '" + itemName + "' nemáte v inventáři.";
        }

        Item item = itemOpt.get();
        switch (item.getType()) {
            case FUEL:
                return useFuel(item, state);
            case MEDICINE:
                return useMedicine(item, state);
            case PROTECTION:
                return "Termoizolační plášť vás chrání automaticky, stačí ho mít u sebe v inventáři.";
            case DRIVE_PART:
                return "Součástky superpohonu se instalují na Lodním můstku pomocí příkazu oprav.";
            case REPAIR_KIT:
                return "Opravnou sadu můžete využít na Lodním můstku při opravě superpohonu (oprav).";
            default:
                return "Předmět " + item.getName() + " tady teď nelze nijak použít.";
        }
    }

    private String useFuel(Item item, GameState state) {
        int amount = Math.max(1, item.getFuelAmount());
        state.addFuel(amount);
        state.getInventory().removeItem(item.getId());
        state.markItemConsumed(item.getId());
        return "Doplnili jste " + amount + " jednotku paliva. Aktuální palivo: " + state.getFuel() + ".";
    }

    private String useMedicine(Item item, GameState state) {
        if (!AmazonVirusPuzzle.PLANET_ID.equals(state.getCurrentLocationId())) {
            return "Lék " + item.getName() + " můžete použít jen pro léčbu kmene na planetě Amazon.";
        }

        Optional<PlanetPuzzle> amazonPuzzle = puzzles.find(AmazonVirusPuzzle.PLANET_ID);
        if (amazonPuzzle.isEmpty()) {
            return "Lék " + item.getName() + " tady teď nelze použít.";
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
