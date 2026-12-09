package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;
import cz.vse.zachrana.puzzle.AmazonVirusPuzzle;

import java.util.List;
import java.util.Optional;

public class DropCommand implements Command {

    @Override
    public String getName() {
        return "poloz";
    }

    @Override
    public List<String> getAliases() {
        return List.of("zahod");
    }

    @Override
    public String getDescription() {
        return "Odloží vybraný předmět z inventáře.";
    }

    @Override
    public String execute(String[] args, GameState state) {
        String target = CommandParser.joinArgs(args);
        if (target.isEmpty()) {
            return "Který předmět chcete položit?";
        }

        Optional<Item> itemOpt = state.getInventory().findByName(target);
        if (itemOpt.isEmpty()) {
            return "Předmět '" + target + "' nemáte v inventáři.";
        }

        Item item = itemOpt.get();
        if (isEssentialItem(item, state)) {
            return "Předmět " + item.getName() + " je klíčový pro dokončení mise, nemůžete ho zahodit.";
        }

        state.getInventory().removeItem(item.getId());
        return "Odložili jste předmět: " + item.getName() + ".";
    }

    private boolean isEssentialItem(Item item, GameState state) {
        ItemType type = item.getType();
        if (type == ItemType.DRIVE_PART || type == ItemType.PROTECTION || type == ItemType.FUEL) {
            return true;
        }
        return AmazonVirusPuzzle.CORRECT_MEDICINE.equals(item.getId())
                && !state.hasFlag(AmazonVirusPuzzle.FLAG_CURED);
    }
}
