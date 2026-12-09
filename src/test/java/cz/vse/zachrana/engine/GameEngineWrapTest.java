package cz.vse.zachrana.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameEngineWrapTest {

    @Test
    void wrapsLongParagraphAtWordBoundaries() {
        String text = "Rozpukaná čedičová pláň protkaná lávovými proudy a poničená geotermální stanice staré výpravy.";
        String wrapped = GameEngine.wrapText(text, 40);

        String[] lines = wrapped.split("\n");
        assertTrue(lines.length >= 3);
        for (String line : lines) {
            assertTrue(line.length() <= 40, "Řádek je delší než limit: " + line);
        }
        assertEquals(text, wrapped.replace("\n", " "));
    }

    @Test
    void preservesBlankLinesAndExistingNewlines() {
        String text = "První odstavec.\n\nDruhý odstavec.";
        assertEquals(text, GameEngine.wrapText(text, 84));
    }

    @Test
    void alignsContinuationLinesForHelpAndListItems() {
        String helpLine = "  prozkoumat   - Prozkoumá aktuální lokalitu nebo konkrétní objekt, předmět či postavu.";
        String wrappedHelp = GameEngine.wrapText(helpLine, 55);
        String[] helpLines = wrappedHelp.split("\n");
        assertEquals(2, helpLines.length);
        assertTrue(helpLines[1].startsWith("                 "), "Chybí zarovnání pokračovacího řádku: '" + helpLines[1] + "'");

        String listLine = "  - Termoizolační plášť (Ochranný plášť z výsadkového skafandru staré výpravy.)";
        String wrappedList = GameEngine.wrapText(listLine, 45);
        String[] listLines = wrappedList.split("\n");
        assertTrue(listLines.length >= 2);
        assertTrue(listLines[1].startsWith("    "), "Chybí odsazení odrážky: '" + listLines[1] + "'");
    }
}
