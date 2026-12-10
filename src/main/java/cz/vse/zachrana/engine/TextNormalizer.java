package cz.vse.zachrana.engine;

import java.text.Normalizer;
import java.util.Locale;

/** Pomocná třída pro sjednocení textových vstupů od hráče... */
public final class TextNormalizer {

    private static final String[] PREPOSITIONS = {
            "na ", "do ", "k ", "ke ", "ku ", "s ", "se ", "z ", "ze ", "v ", "ve ", "o ", "pres "
    };

    private TextNormalizer() {
    }

    // Odstraní diakritiku, převede na malá písmena a sjednotí mezery
    public static String normalize(String input) {
        if (input == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
        String withoutDiacritics = decomposed.replaceAll("\\p{M}", "");
        return withoutDiacritics
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    // Odstraní běžnou předložku ze začátku cíle (např. "s jarmilou" -> "jarmilou", "na atlantis" -> "atlantis")
    public static String stripPreposition(String input) {
        String norm = normalize(input);
        for (String prep : PREPOSITIONS) {
            if (norm.startsWith(prep) && norm.length() > prep.length()) {
                return norm.substring(prep.length()).trim();
            }
        }
        return norm;
    }

    // Jednoduchý kořen slova bez koncové samohlásky pro skloňované jednoslovné názvy (mapa/mapu, stanice/stanici)
    public static String stemWord(String input) {
        String norm = stripPreposition(input);
        if (norm.length() >= 4 && !norm.contains(" ")) {
            char last = norm.charAt(norm.length() - 1);
            if ("aeiouy".indexOf(last) >= 0) {
                return norm.substring(0, norm.length() - 1);
            }
        }
        return norm;
    }
}
