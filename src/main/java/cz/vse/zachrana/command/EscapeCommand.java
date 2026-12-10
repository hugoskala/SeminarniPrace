package cz.vse.zachrana.command;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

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

        if (state.getFuel() < 1) {
            return "Nemáš palivo na závěrečný skok do hyperprostoru.";
        }

        state.consumeFuel(1);
        state.setStatus(GameStatus.VICTORY);
        return "Zadáváš únikový vektor mimo dosah gravitačního majáku na Cryonisu a posouváš páku superpohonu na maximum.\n"
                + "Trup lodi se zachvěje, reaktor zaburácí a za průzorem se postupně vzdaluje pět světů, které se tě pokusily "
                + "pohltit - tichý oceán Atlantis s vrakem Kormoránu, pralesní osada Amazonek, které jsi zachránil život, "
                + "sopečná stanice na Pyrosu, ledový chrám na Cryonisu i rozpálené duny Brrakisu.\n\n"
                + "Ještě než loď skočí do hyperprostoru, palubní vysílač zachytí první signál ze zmapovaného vesmíru "
                + "a okamžitě předá nouzové souřadnice inženýrky Jarmily nejbližší záchranné hlídce.\n\n"
                + "Hvězdy se protáhnou do zářivých světelných čar a neznámá soustava mizí v záblesku za zádí. Míříš domů.";
    }
}
