package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;

import java.util.List;
import java.util.stream.Collectors;

public class RepairCommand implements Command {

    @Override
    public String getName() {
        return "oprav";
    }

    @Override
    public List<String> getAliases() {
        return List.of("opravit", "namontuj");
    }

    @Override
    public String getDescription() {
        return "Opraví superpohon na Lodním můstku (vyžaduje všechny 4 součástky).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (!GameState.START_LOCATION_ID.equals(state.getCurrentLocationId())) {
            return "Superpohon můžeš opravit pouze na Lodním můstku ('let mustek').";
        }
        if (state.isDriveRepaired()) {
            return "Superpohon už běží. Můžeš opustit soustavu příkazem 'odlet'.";
        }

        List<Item> parts = state.getInventory().getByType(ItemType.DRIVE_PART);
        long partCount = parts.size();
        if (partCount < GameState.REQUIRED_DRIVE_PARTS) {
            String owned = parts.isEmpty()
                    ? "zatím žádnou"
                    : parts.stream().map(Item::getName).collect(Collectors.joining(", "));
            return "K opravě superpohonu potřebuješ všechny " + GameState.REQUIRED_DRIVE_PARTS
                    + " moduly (" + partCount + "/" + GameState.REQUIRED_DRIVE_PARTS + "). U sebe máš: " + owned + ".";
        }

        for (Item part : parts) {
            state.getInventory().removeItem(part.getId());
            state.markItemConsumed(part.getId());
        }

        List<Item> kits = state.getInventory().getByType(ItemType.REPAIR_KIT);
        boolean usedKit = !kits.isEmpty();
        for (Item kit : kits) {
            state.getInventory().removeItem(kit.getId());
            state.markItemConsumed(kit.getId());
        }

        state.setDriveRepaired(true);
        state.addFlag("drive_repaired");

        String kitNote = usedKit
                ? " S kalibračním nářadím ze stanice na Pyrosu šla montáž hladce na první pokus."
                : "";
        return "Postupně jsi osadil Kvantový kondenzátor, Jádro, Tepelný regulátor i Fázový stabilizátor." + kitNote + "\n"
                + "Superpohon naskočil s hlubokým bzukotem a diagnostika hlásí zelenou! "
                + "Teď můžeš opustit soustavu příkazem 'odlet'.";
    }
}
