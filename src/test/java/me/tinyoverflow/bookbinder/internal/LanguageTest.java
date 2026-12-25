package me.tinyoverflow.bookbinder.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LanguageTest {
    private static Set<String> keys(String language) throws IOException {
        try (var stream = LanguageTest.class.getResourceAsStream("/assets/bookbinder/lang/" + language + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject().keySet();
        }
    }

    @Test void bothLanguagesAreComplete() throws IOException { assertEquals(keys("en_us"), keys("de_de")); }
}
