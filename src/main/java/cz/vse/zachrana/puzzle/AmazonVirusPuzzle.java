package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;

/**
 * Amazon: po přistání jsi zajat, rozhovory se 3 NPC a podání správného léku.
 * Akce: pristani, mluv (nacelnice/bojovnice/lecitelka), pouzij/podej (název léku).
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
            return "Kmen je vyléčený a Termoizolační plášť máš u sebe. Můžeš se vrátit na loď ('let mustek').";
        }
        if (!state.hasFlag(FLAG_TALKED_CHIEF)) {
            return "Promluv si s Náčelnicí ('mluv nacelnice'), rozhoduje o tvém propuštění.";
        }
        if (!state.hasFlag(FLAG_TALKED_WARRIOR)) {
            return "Zeptej se Nemocné bojovnice ('mluv bojovnice') na přesné příznaky nákazy.";
        }
        if (!state.hasFlag(FLAG_TALKED_HEALER)) {
            return "Promluv si s Kmenovou léčitelkou ('mluv lecitelka') o účincích léků v chýši.";
        }
        return "Prohlédni léky v chýši ('prohledni chyse'), vyřaď nevhodné a správný podej příkazem 'pouzij <lék>'.";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        if (!state.hasFlag(FLAG_CAPTURED) && !isSolved(state)) {
            state.addFlag(FLAG_CAPTURED);
            return "Sotva se rampa tvé lodi dotkla země, z pralesa vystoupily ozbrojené Amazonky a odvedly tě do osady. "
                    + "Cestu zpět k lodi hlídají stráže - nejdřív si promluv s Náčelnicí ('mluv nacelnice').";
        }
        switch (action) {
            case "pristani":
                return "Už jsi v osadě na Amazonu.";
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
        if (matches(target, "nacelnic", "velitel")) {
            if (isSolved(state)) {
                return "Náčelnice: Držíš slovo, cizinče. Nákaza ustupuje. Jsi volný a Termoizolační plášť ti patří právem.";
            }
            state.addFlag(FLAG_TALKED_CHIEF);
            return "Náčelnice: Před lety tu přistáli lidé z nebe jako ty a nechali nám tenhle stříbrný plášť do žáru i mrazu. "
                    + "Teď ale naši vesnici kosí nákaza ze spor pralesních hub. Dokud nám nenajdeš lék, neodletíš. "
                    + "Vyslechni nemocnou bojovnici i naši léčitelku - když nás zachráníš, plášť i svoboda jsou tvoje.";
        }
        if (matches(target, "bojovnic", "nemocn")) {
            if (isSolved(state)) {
                return "Nemocná bojovnice: Horečka konečně opadla a hlava se mi přestala točit. Děkuju za záchranu!";
            }
            state.addFlag(FLAG_TALKED_WARRIOR);
            return "Nemocná bojovnice: Sotva stojím na nohou... Hořím vnitřní horečkou, třeští mi hlava a motá se se mnou "
                    + "celý svět, div neomdlím. Kůži mám přitom úplně čistou, žádné rány ani popáleniny.";
        }
        if (matches(target, "lecitel", "kmenov", "bylink")) {
            if (isSolved(state)) {
                return "Kmenová léčitelka: Bylinný extrakt zabral přesně na kořen té horečky. Zachránil jsi celou osadu.";
            }
            state.addFlag(FLAG_TALKED_HEALER);
            return "Kmenová léčitelka: V chýši ('prohledni chyse') mám tři hotové přípravky, ale bojím se vybrat špatně. "
                    + "Ohnivý odvar prudce zahřívá krev při podchlazení, takže u vysoké horečky by nemocným jen přitížil. "
                    + "Stříbrná mast zase léčí výhradně vnější rány na kůži. Vyber ten správný lék a podej ho ('pouzij <lék>').";
        }
        return "S kým chceš mluvit? Jsou tu: Náčelnice ('mluv nacelnice'), Nemocná bojovnice ('mluv bojovnice'), "
                + "Kmenová léčitelka ('mluv lecitelka').";
    }

    private String useMedicine(String target, GameState state) {
        if (isSolved(state)) {
            return "Kmen je už vyléčený.";
        }
        if (!state.hasFlag(FLAG_TALKED_HEALER)) {
            return "Amazonky ti nedovolí podávat léky naslepo. Nejdřív si promluv s Kmenovou léčitelkou ('mluv lecitelka').";
        }
        String normalized = target.replace('_', ' ');
        if (normalized.contains("bylinny") || normalized.contains("extrakt") || normalized.contains("bylink")) {
            state.addFlag(FLAG_CURED);
            return "Podal jsi nemocné bojovnici Bylinný extrakt. Během chvíle jí klesla horečka a závrať ustoupila - "
                    + "léčitelka okamžitě začíná rozdávat lék ostatním.\n"
                    + "Náčelnice ti s úklonou předává Termoizolační plášť (přidán do inventáře) a stráže uvolňují cestu k lodi.\n"
                    + "Nyní se můžeš vrátit na palubu příkazem 'let mustek' - s pláštěm už přežiješ i na Pyrosu, Cryonisu a Brrakisu.";
        }
        if (matches(normalized, "ohnivy", "odvar")) {
            return "Podal jsi kapku Ohnivého odvaru, ale bojovnici okamžitě stoupla horečka ještě výš. Tohle není správný lék!";
        }
        if (matches(normalized, "stribrna", "stribrnou", "mast")) {
            return "Stříbrná mast na neporušené kůži vůbec nezabrala, vnitřní horečka ani závratě neustupují.";
        }
        return "Který lék chceš podat? V chýši jsou: ohnivy odvar, stribrna mast, bylinny extrakt.";
    }
}
