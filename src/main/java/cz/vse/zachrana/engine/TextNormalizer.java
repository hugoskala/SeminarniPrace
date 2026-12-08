package cz.vse.zachrana.engine;

import java.text.Normalizer;
import java.util.Locale;

/** Pomocná třída pro sjednocení textových vstupů od hráče. */
public final class TextNormalizer {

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
}
