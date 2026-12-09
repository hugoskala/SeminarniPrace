package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;
import cz.vse.zachrana.model.Item;
import cz.vse.zachrana.model.ItemType;

import java.util.List;

public class EscapeCommand implements Command {

    @Override
    public String getName() {
        return "odlet";
    }

    @Override
    public List<String> getAliases() {
        return List.of("unik");
    }

    @Override
    public String getDescription() {
        return "Opustí soustavu (vyžaduje opravený superpohon a alespoň 1 jednotku paliva).";
    }

    @Override
    public String execute(String[] args, GameState state) {
        if (!GameState.START_LOCATION_ID.equals(state.getCurrentLocationId())) {
            return "Odletět ze soustavy můžeš jen z Lodního můstku ('let mustek').";
        }
        if (!state.isDriveRepaired()) {
            return "Superpohon ještě není opravený. Nejdřív posbírej 4 součástky a na můstku použij příkaz 'oprav'.";
        }

        StringBuilder sb = new StringBuilder();
        if (state.getFuel() < 1) {
            List<Item> fuelItems = state.getInventory().getByType(ItemType.FUEL);
            if (fuelItems.isEmpty()) {
                return "Nemáš palivo na závěrečný skok do hyperprostoru.";
            }
            Item canister = fuelItems.get(0);
            int added = Math.max(1, canister.getFuelAmount());
            state.addFuel(added);
            state.getInventory().removeItem(canister.getId());
            state.markItemConsumed(canister.getId());
            sb.append("Přeléváš poslední zásobu paliva (").append(canister.getName()).append(") do hlavní nádrže.\n");
        }

        state.consumeFuel(1);
        state.setStatus(GameStatus.VICTORY);
        sb.append("Zadáváš únikový vektor mimo dosah gravitačního majáku na Cryonisu a posouváš páku superpohonu na maximum.\n")
                .append("Trup lodi se zachvěje, reaktor zaburácí a za průzorem se postupně vzdaluje pět světů, které se tě pokusily ")
                .append("pohltit - tichý oceán Atlantis s vrakem Kormoránu, pralesní osada Amazonek, které jsi zachránil život, ")
                .append("sopečná stanice na Pyrosu, ledový chrám na Cryonisu i rozpálené duny Brrakisu.\n\n")
                .append("Ještě než loď skočí do hyperprostoru, palubní vysílač zachytí první signál ze zmapovaného vesmíru ")
                .append("a okamžitě předá nouzové souřadnice inženýrky Jarmily nejbližší záchranné hlídce.\n\n")
                .append("Hvězdy se protáhnou do zářivých světelných čar a neznámá soustava mizí v záblesku za zádí. Míříš domů.");
        return sb.toString();
    }
}
