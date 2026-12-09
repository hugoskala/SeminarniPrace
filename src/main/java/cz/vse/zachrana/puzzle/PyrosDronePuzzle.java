package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;

/**
 * Pyros: rozhovor s Jarmilou, kontrola čidla (odhalí kód) a zadání kódu pro odklonění drona.
 * Akce: mluv (jarmila), prohledni (cidlo), zadej (kód).
 * Úspěch zpřístupní Jádro, palivo a opravnou sadu (hlídá TakeCommand podle flagu).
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
            return "Dron je odkloněn, sklad je volný.";
        }
        if (!state.hasFlag(FLAG_SENSOR_CHECKED)) {
            return "Jarmila radí: zkontrolujte čidlo, ukazuje něco důležitého.";
        }
        return "Kód je hodnota z čidla bez desetinné čárky. Zadejte ho příkazem zadej.";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        switch (action) {
            case "mluv":
                if (matches(target, "jarmil")) {
                    return "Jarmila: Dron hlídá sklad. Konzole ho odkloní, ale potřebuješ kód. "
                            + "Prohlédni čidlo.";
                }
                return "S kým chcete mluvit? (jarmila)";
            case "prohledni":
                if (matches(target, "cidl", "senzor")) {
                    state.addFlag(FLAG_SENSOR_CHECKED);
                    return "Čidlo ukazuje 472.1. Jarmila říká, že kód je ta hodnota bez desetinné čárky.";
                }
                return "Nic zajímavého jste nenašli.";
            case "zadej":
                return enterCode(target, state);
            default:
                return unknownAction(action);
        }
    }

    private String enterCode(String target, GameState state) {
        if (isSolved(state)) {
            return "Dron už je odkloněný.";
        }
        String digits = target.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return "Zadejte číselný kód, například: zadej 1234.";
        }
        if (digits.equals(CODE)) {
            state.addFlag(FLAG_DRONE_DIVERTED);
            return "Kód přijat! Dron se odklonil a sklad je volný: Jádro, palivo i opravná sada jsou dostupné.";
        }
        return "Konzole pípla - špatný kód.";
    }
}
