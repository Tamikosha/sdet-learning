package kz.tamer.api.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Чтение настроек")
public class ConfigTest {

    @Test
    @DisplayName("Config читает строковое значение из config.properties")
    void readsStringValue() {
        assertEquals("https://reqres.in", Config.get("reqres.base.url"));
    }

    @Test
    @DisplayName("Config читает число из config.properties")
    void readsIntValue() {
        assertEquals(30000, Config.getInt("timeout.socket"));
    }

    @Test
    @DisplayName("Несуществующий ключ даёт понятную ошибку с именем ключа")
    void missingKeyThrows() {
        RuntimeException e = assertThrows(RuntimeException.class,
                () -> Config.get("no.such.key"));
        assertTrue(e.getMessage().contains("no.such.key"));
    }
}
