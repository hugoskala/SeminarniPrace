package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

/**
 * Pyros: Jarmila je uvězněná za bezpečnostními dveřmi krytu po nouzovém resetu hesla.
 * Hráč musí složit 4místný kód ze stop od Jarmily, z čidla a ze dveří (7652).
 * Při 3. chybném pokusu spustí bezpečnostní systém smrtící tepelnou čistku chodby.
 * Akce: mluv (jarmila), prohledni (cidlo/dvere), zadej (kód).
 */
public class PyrosShelterPuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "pyros";
    public static final String FLAG_TALKED_JARMILA = "pyros_talked_jarmila";
    public static final String FLAG_SENSOR_CHECKED = "pyros_sensor_checked";
    public static final String FLAG_DOOR_CHECKED = "pyros_door_checked";
    public static final String FLAG_SHELTER_OPEN = "pyros_shelter_open";

    public static final int MAX_ATTEMPTS = 3;
    private static final String CODE = "7652";

    private int failedAttempts = 0;

    public PyrosShelterPuzzle() {
        super(PLANET_ID);
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_SHELTER_OPEN);
    }

    @Override
    public void resetRuntimeState() {
        failedAttempts = 0;
    }

    public int getRemainingAttempts() {
        return Math.max(0, MAX_ATTEMPTS - failedAttempts);
    }

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            return "Na Pyrosu jsi dokončil vše potřebné — Jádro i opravnou sadu máš u sebe a palivo je v nádrži. "
                    + "Vrať se na Lodní můstek ('let mustek').";
        }
        if (!state.hasFlag(FLAG_TALKED_JARMILA)) {
            return "Promluv s Jarmilou přes interkom ('mluv jarmila') - zná základní pravidlo nouzového resetu dveří.";
        }
        if (!state.hasFlag(FLAG_SENSOR_CHECKED)) {
            return "Prozkoumej čidlo bouře ('prozkoumat cidlo'), odhalí pravidlo pro druhou číslici.";
        }
        if (!state.hasFlag(FLAG_DOOR_CHECKED)) {
            return "Prozkoumej bezpečnostní dveře krytu ('prozkoumat dvere'), na displeji je pravidlo pro třetí číslici.";
        }
        return "Spoj si 4 stopy: 1. číslice = sektor 7, 2. číslice = dvojnásobek stupně bouře (3), "
                + "3. číslice = o 1 menší než druhá, a součet všech čtyř číslic je 20. Zadej kód příkazem 'zadej <kód>'.";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        switch (action) {
            case "mluv":
                return talk(target, state);
            case "prozkoumat":
            case "prohledni":
                return inspect(target, state);
            case "zadej":
                return enterCode(target, state);
            default:
                return unknownAction(action);
        }
    }

    private String talk(String target, GameState state) {
        if (matches(target, "jarmil", "inzenyr", "interkom")) {
            if (isSolved(state)) {
                return "Inženýrka Jarmila: Díky, zachránil jsi mi krk! Vybavení ze skladu už máš u sebe a já mizím "
                        + "servisním tunelem ke svému záchrannému modulu. Vrať se na svou loď ('let mustek')!";
            }
            state.addFlag(FLAG_TALKED_JARMILA);
            return "Inženýrka Jarmila (přes interkom): Konečně živý člověk! Při té velké lávové bouři jsem se musela "
                    + "schovat dovnitř krytu, ale výpadek proudu spustil nouzový reset dveří. Nové heslo neznám!\n"
                    + "Pamatuju si ale základ našeho protokolu: první číslice je vždy číslo našeho sektoru (7) "
                    + "a součet všech čtyř číslic dává přesně 20. Zbytek pravidel je venku na čidle a na displeji dveří.\n"
                    + "Dej si pozor - klávesnice má jen 3 pokusy, při třetím omylu spustí tepelnou čistku chodby a zabije tě! "
                    + "Jestli mě pustíš ven, Jádro, palivo i opravná sada uvnitř jsou tvoje.";
        }
        return "S kým chceš mluvit? (jarmila)";
    }

    private String inspect(String target, GameState state) {
        if (matches(target, "cidl", "senzor", "bour")) {
            state.addFlag(FLAG_SENSOR_CHECKED);
            return "Čidlo bouře na stěně haly bliká oranžově: STUPEŇ BOUŘE: 3.\n"
                    + "Pod displejem je štítek nouzového resetu: Druhá číslice kódu = dvojnásobek aktuálního stupně bouře.";
        }
        if (matches(target, "dver", "sejf", "kryt", "klavesnic", "displej", "zamek")) {
            state.addFlag(FLAG_DOOR_CHECKED);
            if (isSolved(state)) {
                return "Masivní pancéřové dveře krytu jsou otevřené. Uvnitř je volný přístup k zásobám stanice.";
            }
            return "Masivní pancéřové dveře krytu s rozsvícenou klávesnicí. Za tlustým sklem vidíš uvězněnou Jarmilu.\n"
                    + "Na nouzovém displeji bliká hlášení:\n"
                    + "  NOUZOVÝ RESET AKTIVNÍ - ZADEJTE 4MÍSTNÝ KÓD\n"
                    + "  PRAVIDLO PROTOKOLU: Třetí číslice je přesně o 1 menší než druhá.\n"
                    + "  ZBÝVAJÍCÍ POKUSY: " + getRemainingAttempts() + "/" + MAX_ATTEMPTS
                    + " (při 0 se spustí tepelná čistka chodby!)\n"
                    + "Kód zadáš příkazem: 'zadej <4místný kód>' (např. 'zadej 1234').";
        }
        return "Nic takového tady nevidíš.";
    }

    private String enterCode(String target, GameState state) {
        if (isSolved(state)) {
            return "Pancéřové dveře krytu už jsou otevřené a na Pyrosu máš vše hotové. "
                    + "Můžeš se vrátit na Lodní můstek ('let mustek').";
        }
        String digits = target.replaceAll("\\D", "");
        if (digits.length() != 4) {
            return "Kód musí mít přesně 4 číslice (pokus se nepočítá), například: zadej 1234.";
        }
        if (digits.equals(CODE)) {
            failedAttempts = 0;
            state.addFlag(FLAG_SHELTER_OPEN);
            return "Klávesnice zapípala zeleně! Těžké západky povolily a pancéřové dveře krytu se se zasyčením otevřely.\n"
                    + "Inženýrka Jarmila si zhluboka oddechla: \"Díky, zachránil jsi mi krk! Zásoby uvnitř jsou tvoje - "
                    + "já se odsud přes vnitřní servisní tunel dostanu ke svému záchrannému modulu.\"\n"
                    + "Jádro a Opravná sada byly přidány do inventáře a kanystr paliva rovnou doplnil nádrž lodi o 1 jednotku paliva.\n\n"
                    + "Geotermální stanice je vyklizená a na Pyrosu už jsi dokončil vše potřebné. "
                    + "Můžeš se vrátit na Lodní můstek příkazem 'let mustek'.";
        }
        failedAttempts++;
        int remaining = getRemainingAttempts();
        if (remaining == 0) {
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return "Třetí neplatný kód! Bezpečnostní systém krytu se trvale uzamkl a ze stropních trysek chodby "
                    + "se vyvalila smrtící vlna přehřáté sopečné páry. Ani Termoizolační plášť tenhle žár nevydržel - "
                    + "tepelná čistka tě zabila.";
        }
        String attemptWord = remaining == 1 ? "poslední 1 pokus" : "ještě " + remaining + " pokusy";
        return "Klávesnice zabzučela červeně - neplatný kód! Nad stropem varovně zasyčely parní trysky tepelné čistky. "
                + "Zbývá ti " + attemptWord + " z " + MAX_ATTEMPTS + ".";
    }
}
