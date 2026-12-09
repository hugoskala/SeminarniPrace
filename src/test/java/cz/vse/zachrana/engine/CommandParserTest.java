package cz.vse.zachrana.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommandParserTest {

    private final CommandParser parser = new CommandParser();

    @Test
    void parseHandlesDiacriticsCaseAndExtraSpaces() {
        CommandParser.ParsedCommand parsed = parser.parse("  Prohlédni   Příď  vraku ");

        assertFalse(parsed.isEmpty());
        assertEquals("prohledni", parsed.name());
        assertArrayEquals(new String[]{"prid", "vraku"}, parsed.args());
        assertEquals("prid vraku", CommandParser.joinArgs(parsed.args()));
    }

    @Test
    void parseHandlesSingleWordCommand() {
        CommandParser.ParsedCommand parsed = parser.parse("Nápověda");

        assertFalse(parsed.isEmpty());
        assertEquals("napoveda", parsed.name());
        assertEquals(0, parsed.args().length);
    }

    @Test
    void parseHandlesBlankAndNullInput() {
        assertTrue(parser.parse(null).isEmpty());
        assertTrue(parser.parse("   ").isEmpty());
        assertEquals("", parser.parse("").name());
        assertEquals(0, parser.parse("").args().length);
    }
}
