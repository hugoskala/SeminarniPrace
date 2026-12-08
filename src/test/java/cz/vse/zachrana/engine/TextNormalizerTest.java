package cz.vse.zachrana.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextNormalizerTest {

    @Test
    void normalizeRemovesDiacriticsAndWhitespace() {
        assertEquals("prohledni prid", TextNormalizer.normalize("Prohlédni Příď"));
        assertEquals("lodni mustek", TextNormalizer.normalize("  Lodní   Můstek "));
        assertEquals("", TextNormalizer.normalize(null));
    }
}
