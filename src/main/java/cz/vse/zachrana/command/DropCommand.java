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
            if (state.getInventory().isEmpty()) {
                return "Tvůj inventář je prázdný, nemáš co odložit.";
            }
            return "Který předmět chceš odložit? V inventáři máš: " + state.getInventory().formatContents() + ".";
        }

        Optional<Item> itemOpt = state.getInventory().findByName(target);
        if (itemOpt.isEmpty()) {
            return "Předmět '" + target + "' nemáš v inventáři.";
        }

        Item item = itemOpt.get();
        if (isEssentialItem(item, state)) {
            return "Předmět " + item.getName() + " je klíčový pro přežití a opravu lodě, nemůžeš ho zahodit.";
        }

        state.getInventory().removeItem(item.getId());
        return "Odložil jsi předmět: " + item.getName() + ".";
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
