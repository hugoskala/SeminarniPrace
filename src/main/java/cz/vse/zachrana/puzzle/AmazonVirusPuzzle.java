package cz.vse.zachrana.puzzle;

import cz.vse.zachrana.model.GameState;
import cz.vse.zachrana.model.GameStatus;

/**
 * Amazon: po přistání tě Amazonky zadrží a nákaza zasáhne i tebe.
 * Musíš prozkoumat nalezenou lidskou lékárničku, vyslechnout náčelnici a léčitelku
 * a vyvodit jedinou bezpečnou ampuli do bio-rozprašovače. Špatná volba zabije tebe i kmen.
 * Akce: pristani, prozkoumat (lekarnicka), mluv (nacelnice/lecitelka), pouzij/podej (ampule).
 */
public class AmazonVirusPuzzle extends AbstractPlanetPuzzle {

    public static final String PLANET_ID = "amazon";
    public static final String FLAG_CAPTURED = "amazon_captured";
    public static final String FLAG_INSPECTED_KIT = "amazon_inspected_kit";
    public static final String FLAG_TALKED_CHIEF = "amazon_talked_nacelnice";
    public static final String FLAG_TALKED_HEALER = "amazon_talked_lecitelka";
    public static final String FLAG_CURED = "amazon_cured";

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
            return "Na Amazonu jsi dokončil vše potřebné — nákaza je zažehnána a Termoizolační plášť máš u sebe. "
                    + "Vrať se na Lodní můstek ('let mustek').";
        }
        if (!state.hasFlag(FLAG_INSPECTED_KIT)) {
            return "Prohlédni lidskou lékárničku ('prozkoumat lekarnicka'), kterou před tebe Amazonky položily.";
        }
        if (!state.hasFlag(FLAG_TALKED_CHIEF)) {
            return "Promluv si s Náčelnicí ('mluv nacelnice') a zjisti, odkud se nákaza vzala.";
        }
        if (!state.hasFlag(FLAG_TALKED_HEALER)) {
            return "Zeptej se Kmenové léčitelky ('mluv lecitelka') na přesné příznaky nemocných.";
        }
        return "Spoj si zjištěné stopy (původce: houbové spory; příznaky: prudká zimnice, ale čistá kůže bez ran) "
                + "s varováními v lékárničce a spusť správnou ampuli příkazem 'pouzij <název>' "
                + "(kryogel / serum / pyroxin). Pozor, máš jen jeden pokus!";
    }

    @Override
    protected String process(String action, String target, GameState state) {
        if (!state.hasFlag(FLAG_CAPTURED) && !isSolved(state)) {
            state.addFlag(FLAG_CAPTURED);
            return "Sotva se rampa tvé lodi dotkla vlhké země, z pralesní mlhy vyrazily ozbrojené Amazonky "
                    + "a spěšně tě odvedly za palisádu své osady. Na první pohled je vidět, že kmen sužuje záhadná "
                    + "nemoc - kolem chýší leží zesláblé bojovnice a ve vzduchu visí těžký, nasládlý pach.\n"
                    + "Než tě stráže dovedly na náves, přejel po zádech ledový mráz i tobě a v hrdle tě ostře zabolelo.\n"
                    + "Před tebe na kámen položily otlučenou kovovou lékárničku s logem staré lidské výpravy. "
                    + "Jejímu písmu nerozumí a k lodi tě nepustí, dokud jim nepomůžeš najít lék.";
        }
        switch (action) {
            case "pristani":
                return "Už jsi v osadě na Amazonu.";
            case "prozkoumat":
            case "prohledni":
                return inspectKit(target, state);
            case "mluv":
                return talk(target, state);
            case "pouzij":
            case "podej":
                return useAmpoule(target, state);
            default:
                return unknownAction(action);
        }
    }

    private String inspectKit(String target, GameState state) {
        if (!matches(target, "lekarnick", "medikit", "bedn", "skrink", "ampul", "lek", "manual", "rozprasovac")) {
            return "Nic takového tady nevidíš.";
        }
        state.addFlag(FLAG_INSPECTED_KIT);
        if (isSolved(state)) {
            return "V otevřené expediční lékárničce je prázdný slot bio-rozprašovače po použité ampuli Séra V-9. "
                    + "Lék zafungoval na tebe i celou osadu.";
        }
        return "Expediční lékárnička staré lidské výpravy. Uvnitř je jednorázový bio-rozprašovač, který během vteřiny "
                + "rozptýlí jednu ampuli pro tebe i celou osadu, a tři zapečetěné kapsle s polním manuálem:\n"
                + "  1) Kryogel-7 (kryogel) - Ničí bakterie i spory v dýchacích cestách. "
                + "VAROVÁNÍ: Prudce sráží tělesnou teplotu - při zimnici nebo podchlazení je okamžitě smrtelný!\n"
                + "  2) Sérum V-9 (serum)   - Neutralizátor organických spor a plísní. "
                + "VAROVÁNÍ: Nesmí přijít do styku s otevřenou krví - při kožních ranách, puchýřích či krvácení zabíjí!\n"
                + "  3) Pyroxin (pyroxin)   - Silný stabilizátor proti tropickým jedům a horečkám. "
                + "VAROVÁNÍ: S houbovými sporami prudce reaguje - aplikace na spory je okamžitě smrtelná!\n\n"
                + "Máš jen JEDEN pokus - špatná ampule zabije tebe i celý kmen.\n"
                + "Až si budeš jistý, spusť rozprašovač příkazem: 'pouzij kryogel', 'pouzij serum' nebo 'pouzij pyroxin'.";
    }

    private String talk(String target, GameState state) {
        if (matches(target, "nacelnic", "velitel")) {
            if (isSolved(state)) {
                return "Náčelnice: Zachránil jsi náš kmen i sebe, cizinče. Termoizolační plášť ti patří právem "
                        + "a brána k tvé lodi je otevřená — vydej se zpět na můstek ('let mustek').";
            }
            state.addFlag(FLAG_TALKED_CHIEF);
            return "Náčelnice: Před lety tu ztroskotali lidé z nebe a nechali nám tenhle stříbrný plášť do žáru i mrazu "
                    + "- a tuhle železnou lékárničku. Pak po bouři v údolí obřích hub přivanul vítr mrak zlatých "
                    + "houbových spor. Kdo je vdechl, do večera padl.\n"
                    + "Vidím, že se ti už třesou ruce stejně jako mým bojovnicím. Naše byliny jsou bezmocné a tvému písmu "
                    + "nerozumíme. Prohlédni lékárničku, promluv si s naší léčitelkou o příznacích a vyber správný lék "
                    + "- dokud nás nezachráníš, k lodi tě nepustíme.";
        }
        if (matches(target, "lecitel", "kmenov", "bylink")) {
            if (isSolved(state)) {
                return "Kmenová léčitelka: Ta modrá mlha z vašeho přístroje zastavila zimnici během pár nádechů. "
                        + "Děkuju za záchranu celé osady! Šťastnou cestu zpět na tvou loď ('let mustek').";
            }
            state.addFlag(FLAG_TALKED_HEALER);
            return "Kmenová léčitelka: Zkoušela jsem všechny naše odvary, ale nic nezabírá. Tahle nákaza je zákeřná - "
                    + "nemocní vůbec nemají horečku, naopak jim prudce klesá tělesná teplota a zmítá jimi ledová zimnice, "
                    + "přesně jak už začíná třást tebou.\n"
                    + "Prohlédla jsem všechny od hlavy až k patě: kůži mají úplně čistou, bez jediného puchýře, rány "
                    + "nebo krvácení. Nemoc sedí čistě uvnitř, v dechu.";
        }
        return "S kým chceš mluvit? (nacelnice / lecitelka)";
    }

    private String useAmpoule(String target, GameState state) {
        if (isSolved(state)) {
            return "Bio-rozprašovač už jsi použil, nákaza je zažehnána a na Amazonu máš vše hotové. "
                    + "Můžeš se vrátit na Lodní můstek ('let mustek').";
        }
        String normalized = target.replace('_', ' ').replace('-', ' ').trim();
        if (matches(normalized, "serum", "v9", "v 9")) {
            state.addFlag(FLAG_CURED);
            return "Zacvakl jsi ampuli Séra V-9 do bio-rozprašovače a stiskl spoušť. Osadou se rozlila chladivá modrá mlha.\n"
                    + "Zhluboka ses nadechl - ledové sevření na hrudi během chvíle povolilo a třes v rukou ustal. "
                    + "Kolem tebe se bojovnice konečně zhluboka nadechují a nákaza ustupuje!\n"
                    + "Náčelnice před tebe předstoupí s úklonou, předává ti Termoizolační plášť (přidán do inventáře) "
                    + "a stráže otevírají bránu palisády zpět k tvé lodi.\n\n"
                    + "Na Amazonu jsi dokončil vše potřebné — osada je zachráněná a ochranný plášť máš u sebe. "
                    + "Můžeš se vrátit na Lodní můstek příkazem 'let mustek'.";
        }
        if (matches(normalized, "kryogel", "gel")) {
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return "Zacvakl jsi Kryogel-7 a spustil bio-rozprašovač. Ledová mlha zasáhla tvé zimnicí prochladlé tělo "
                    + "i celou osadu - tělesná teplota se všem okamžitě propadla pod smrtelnou hranici.\n"
                    + "Padáš k zemi vedle nehybných bojovnic. Špatná ampule zabila tebe i celý kmen.";
        }
        if (matches(normalized, "pyroxin")) {
            state.setStatus(GameStatus.DEFEAT_DEAD);
            return "Zacvakl jsi Pyroxin a spustil bio-rozprašovač. Jakmile mlha zasáhla houbové spory v plicích, "
                    + "vyvolala prudkou toxickou reakci. Během pár vteřin se osadou rozhostilo mrtvé ticho.\n"
                    + "Špatná ampule zabila tebe i celý kmen.";
        }
        if (!state.hasFlag(FLAG_INSPECTED_KIT)) {
            return "Nejdřív si prohlédni lékárničku ('prozkoumat lekarnicka'), ať víš, jaké ampule jsou uvnitř.";
        }
        return "Kterou ampuli chceš spustit v rozprašovači? Zadej: 'pouzij kryogel', 'pouzij serum' nebo 'pouzij pyroxin'.";
    }
}
