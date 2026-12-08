package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;

/**
 * Amazon: po přistání jste zajati, rozhovory se 3 NPC a podání správného léku.
 * Akce: pristani, mluv (nacelnice/bojovnice/lecitelka), pouzij/podej (název léku).
 * Vlastnictví léku v inventáři ověřuje volající příkaz (UseCommand), ne hádanka.
 */
public class AmazonVirusPuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "amazon";
    public static final String FLAG_CAPTURED = "amazon_captured";
    public static final String FLAG_TALKED_CHIEF = "amazon_talked_nacelnice";
    public static final String FLAG_TALKED_WARRIOR = "amazon_talked_bojovnice";
    public static final String FLAG_TALKED_HEALER = "amazon_talked_lecitelka";
    public static final String FLAG_CURED = "amazon_cured";

    public static final String CORRECT_MEDICINE = "bylinny_extrakt";

    public AmazonVirusPuzzle() {
        super(PLANET_ID);
    }

    @Override
    public boolean isSolved(GameState state) {
        return state.hasFlag(FLAG_CURED);
    }

    @Override
    public String getHint(GameState state) {
        if (isSolved(state)) {
            return "Kmen je vyléčený a Termoizolační plášť je váš.";
        }
        if (!state.hasFlag(FLAG_TALKED_CHIEF)) {
            return "Promluvte si s Náčelnicí, rozhoduje o vašem osudu.";
        }
        if (!state.hasFlag(FLAG_TALKED_WARRIOR)) {
            return "Zjistěte od Nemocné bojovnice, jak se nákaza projevuje.";
        }
        if (!state.hasFlag(FLAG_TALKED_HEALER)) {
            return "Kmenová léčitelka ví, co nákaza potřebuje.";
        }
        return "Léčitelka doporučila bylinný extrakt - použijte ho.";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        if (!state.hasFlag(FLAG_CAPTURED) && !isSolved(state)) {
            state.addFlag(FLAG_CAPTURED);
            return "Sotva jste přistáli, obklíčili vás bojovníci kmene a odvedli vás do vesnice jako zajatce. "
                    + "Zkuste si promluvit s Náčelnicí.";
        }
        switch (action) {
            case "pristani":
                return "Už jste na Amazonu.";
            case "mluv":
                return talk(target, state);
            case "pouzij":
            case "podej":
                return useMedicine(target, state);
            default:
                return unknownAction(action);
        }
    }

    private String talk(String target, GameState state) {
        if (matches(target, "nacelnic")) {
            state.addFlag(FLAG_TALKED_CHIEF);
            return "Náčelnice: Naši lidé umírají na podivnou nákazu. Pomozte nám a propustíme vás.";
        }
        if (matches(target, "bojovnic", "nemocn")) {
            state.addFlag(FLAG_TALKED_WARRIOR);
            return "Nemocná bojovnice: Pálí mě horečka a třesu se zimou... Ohnivý odvar ani mast nepomohly.";
        }
        if (matches(target, "lecitel", "kmenov")) {
            state.addFlag(FLAG_TALKED_HEALER);
            return "Kmenová léčitelka: Tohle není obyčejná horečka. Zkuste bylinný extrakt.";
        }
        return "S kým chcete mluvit? (nacelnice / bojovnice / lecitelka)";
    }

    private String useMedicine(String target, GameState state) {
        if (isSolved(state)) {
            return "Kmen je už vyléčený.";
        }
        if (!state.hasFlag(FLAG_TALKED_HEALER)) {
            return "Kmen vám nedovolí léčit naslepo. Nejdřív si promluvte s Kmenovou léčitelkou.";
        }
        String normalized = target.replace('_', ' ');
        if (normalized.contains("bylinny") || normalized.contains("extrakt")) {
            state.addFlag(FLAG_CURED);
            return "Bojovnice vypila extrakt a horečka ustoupila. Kmen vás propouští a daruje vám "
                    + "Termoizolační plášť.";
        }
        if (matches(normalized, "ohnivy", "odvar", "stribrna", "mast")) {
            return "Lék nezabral, nemocným se nezlepšilo. Nákaza trvá dál.";
        }
        return "Co chcete podat? (ohnivy odvar / stribrna mast / bylinny extrakt)";
    }
}
