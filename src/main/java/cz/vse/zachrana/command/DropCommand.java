package cz.vse.zachrana.command;

import cz.vse.zachrana.engine.CommandParser;
import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;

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
        state.getInventory().removeItem(item.getId());
        return "Odložili jste předmět: " + item.getName() + ".";
    }
}
