package me.tinyoverflow.bookbinder.example;

import java.util.Map;
import me.tinyoverflow.bookbinder.api.xml.XmlPage;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** This is how a mod finds mistakes in its pages without starting the game. */
class ExamplePagesTest {
    @Test void pagesFitTheirModels() {
        Map.of("settings", SettingsModel.class, "chests", ChestModel.class, "stock", StockModel.class, "places", StockModel.class, "table", StockModel.class, "table_settings", StockModel.class, "mobs", MobModel.class)
            .forEach((page, model) -> XmlPage.check(Identifier.fromNamespaceAndPath("bookbinder-example", page), model));
    }
}
