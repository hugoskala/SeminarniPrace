package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;

/**
 * Pyros: rozhovor s Jarmilou, kontrola čidla (odhalí kód) a zadání kódu pro odklonění drona.
 * Akce: mluv (jarmila), prozkoumat (cidlo), zadej (kód).
 */
public class PyrosDronePuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "pyros";
    public static final String FLAG_SENSOR_CHECKED = "pyros_sensor_checked";
    public static final String FLAG_DRONE_DIVERTED = "pyros_drone_diverted";

    private static final String CODE = "4721";

    public PyrosDronePuzzle() {
        super(PLANET_ID);
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_DRONE_DIVERTED);
    }

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            return "Dron je v doku a sklad je otevřený - nezapomeň sebrat vybavení ('vezmi vse') a vrátit se na loď ('let mustek').";
        }
        if (!state.hasFlag(FLAG_SENSOR_CHECKED)) {
            return "Promluv s Jarmilou ('mluv jarmila') a zkontroluj venkovní čidlo stanice ('prozkoumat cidlo').";
        }
        return "Čidlo ukazovalo 472.1 - zadej čtyřmístný kód bez tečky příkazem 'zadej 4721'.";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        switch (action) {
            case "mluv":
                if (matches(target, "jarmil", "inzenyr")) {
                    if (isSolved(state)) {
                        return "Inženýrka Jarmila: Paráda, dron zajel do doku! Vezmi si ze skladu Jádro, palivo i opravnou sadu. "
                                + "Já tu v krytu počkám na evakuační loď - až odletíš ze soustavy, pošli záchranářům moje souřadnice.";
                    }
                    if (state.hasFlag(FLAG_SENSOR_CHECKED)) {
                        return "Inženýrka Jarmila: Už jsi viděl hodnotu na čidle? Stačí vynechat desetinnou tečku "
                                + "a zadat čtyřmístný kód do servisní konzole dronu.";
                    }
                    return "Inženýrka Jarmila: Konečně živý člověk! Po otřesech se náš strážný dron přepnul do karantény "
                            + "a odřízl mě od skladu s náhradním Jádrem i palivem. Můj únikový modul shořel, takže ti zásoby "
                            + "klidně přenechám, když po úniku pošleš záchranářům moje souřadnice.\n"
                            + "Servisní PIN dronu se bere z hodnoty tlaku na venkovním čidle bez desetinné tečky - zkontroluj ho a zadej kód konzoli.";
                }
                return "S kým chceš mluvit? (jarmila / dron)";
            case "prozkoumat":
            case "prohledni":
                if (matches(target, "cidl", "senzor")) {
                    state.addFlag(FLAG_SENSOR_CHECKED);
                    return "Venkovní tlakové čidlo stanice ukazuje na displeji hodnotu 472.1.\n"
                            + "Pod displejem je štítek: Servisní PIN dronu = hodnota tlaku bez desetinné tečky.";
                }
                return "Nic zajímavého jsi nenašel.";
            case "zadej":
                return enterCode(target, state);
            default:
                return unknownAction(action);
        }
    }

    private String enterCode(String target, GameState state) {
        if (isSolved(state)) {
            return "Dron už vyčkává v nabíjecím doku a sklad je otevřený.";
        }
        String digits = target.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return "Zadej číselný servisní kód, například: zadej 1234.";
        }
        if (digits.equals(CODE)) {
            state.addFlag(FLAG_DRONE_DIVERTED);
            return "Servisní konzole zapípala zeleně! Strážný dron sklopil zbraň, odletěl do nabíjecího doku a vrata skladu se otevřela.\n"
                    + "Uvnitř leží Jádro, Palivo (Pyros) a Opravná sada.";
        }
        return "Konzole zabzučela červeně - neplatný kód.";
    }
}
