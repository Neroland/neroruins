package za.co.neroland.neroruins.demo;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** The demo exhibit's signs: every key exists and every line fits a floating label. */
class DemoLangTest {
    private static final int MAX_LINE = 47;

    @Test
    void everySignHasAShortLine() throws Exception {
        try (var input = getClass().getResourceAsStream("/assets/neroruins/lang/en_us.json")) {
            assertNotNull(input);
            var lang = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : List.of("name", "guide.1", "guide.2", "guide.3", "guide.4", "spire.title", "spire.try",
                    "guardians.title", "guardians.try", "logs.title", "logs.try", "glyphs.title", "glyphs.try",
                    "conduits.title", "conduits.try", "gate.title", "gate.try")) {
                String full = "demo.neroruins." + key;
                assertTrue(lang.has(full), full);
                assertTrue(lang.get(full).getAsString().length() <= MAX_LINE, full);
            }
        }
    }
}
