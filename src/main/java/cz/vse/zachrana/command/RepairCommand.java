package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;

import java.util.List;

public class RepairCommand implements Command {

    @Override
    public String getName() {
        return "oprav";
    }

    @Override
    public List<String> getAliases() {
        return List.of("opravit");
    }

    @Override
    public String getDescription() {
        return "Opraví superpohon na Lodním můstku (vyžaduje všechny 4 součástky).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (!GameState.START_LOCATION_ID.equals(state.getCurrentLocationId())) {
            return "Superpohon můžete opravit pouze na Lodním můstku.";
        }
        if (state.isDriveRepaired()) {
            return "Superpohon je už opravený. Můžete odletět příkazem odlet.";
        }

        long partCount = state.getInventory().countDriveParts();
        if (partCount < GameState.REQUIRED_DRIVE_PARTS) {
            return "K opravě superpohonu potřebujete všechny " + GameState.REQUIRED_DRIVE_PARTS
                    + " součástky. Zatím máte " + partCount + "/" + GameState.REQUIRED_DRIVE_PARTS + ".";
        }

        List<Item> parts = state.getInventory().getByType(ItemType.DRIVE_PART);
        for (Item part : parts) {
            state.getInventory().removeItem(part.getId());
            state.markItemConsumed(part.getId());
        }

        for (Item kit : state.getInventory().getByType(ItemType.REPAIR_KIT)) {
            state.getInventory().removeItem(kit.getId());
            state.markItemConsumed(kit.getId());
        }

        state.setDriveRepaired(true);
        state.addFlag("drive_repaired");
        return "Úspěšně jste namontovali všechny součástky a opravili superpohon! "
                + "Nyní můžete opustit soustavu příkazem odlet.";
    }
}
