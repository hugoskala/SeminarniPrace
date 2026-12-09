package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;
import cz.vse.zachrana.model.WorldDefinition;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;
import cz.vse.zachrana.puzzle.AtlantisDivePuzzle;
import cz.vse.zachrana.puzzle.BrrakisDesertPuzzle;
import cz.vse.zachrana.puzzle.CryonisTemplePuzzle;
import cz.vse.zachrana.puzzle.PyrosDronePuzzle;

import java.util.List;
import java.util.Optional;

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
        return "Sebere předmět z aktuální lokality do inventáře.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String target = CommandParser.joinArgs(args);
        if (target.isEmpty()) {
            return "Co chcete vzít? Zadejte název předmětu.";
        }

        String locationId = state.getCurrentLocationId();
        Optional<Item> itemOpt = world.getAvailableItemsAt(locationId, state).stream()
                .filter(item -> item.matchesName(target))
                .findFirst();

        if (itemOpt.isEmpty()) {
            return "Předmět '" + target + "' tady neleží nebo už jste ho sebrali.";
        }

        Item item = itemOpt.get();
        String lockMessage = checkItemLock(item.getId(), state);
        if (lockMessage != null) {
            return lockMessage;
        }

        state.markItemCollected(item.getId());
        if (item.getType() == ItemType.FUEL) {
            int amount = Math.max(1, item.getFuelAmount());
            state.addFuel(amount);
            state.markItemConsumed(item.getId());
            return "Sebrali jste předmět: " + item.getName()
                    + ". Doplněno " + amount + " paliva (aktuální palivo: " + state.getFuel() + ").";
        }
        state.getInventory().addItem(item);
        return "Sebrali jste předmět: " + item.getName() + ".";
    }

    private String checkItemLock(String itemId, GameState state) {
        switch (itemId) {
            case "kvantovy_kondenzator":
                return state.hasFlag(AtlantisDivePuzzle.FLAG_SOLVED)
                        ? null
                        : "Kvantový kondenzátor je v zatopené strojovně. Nejprve musíte zvládnout ponor.";
            case "termoizolacni_plast":
                return state.hasFlag(AmazonVirusPuzzle.FLAG_CURED)
                        ? null
                        : "Termoizolační plášť vám Amazonky vydají až po vyléčení nákazy.";
            case "jadro":
            case "palivo_pyros":
            case "opravna_sada":
                return state.hasFlag(PyrosDronePuzzle.FLAG_DRONE_DIVERTED)
                        ? null
                        : "Cestu do skladu blokuje bezpečnostní dron. Nejprve ho musíte odklonit kódem.";
            case "tepelny_regulator":
                return state.hasFlag(CryonisTemplePuzzle.FLAG_DOOR_OPEN)
                        ? null
                        : "Tepelný regulátor je za zavřenými chrámovými dveřmi. Vyřešte nejprve hádanku desek.";
            case "fazovy_stabilizator":
            case "palivo_brrakis_1":
            case "palivo_brrakis_2":
                return state.hasFlag(BrrakisDesertPuzzle.FLAG_WRECK_REACHED)
                        ? null
                        : "Předmět je až u vraku tankeru za pouští. Nejprve se k vraku musíte bezpečně dostat.";
            default:
                return null;
        }
    }
}
