package kz.tamer.api.config;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Чтение настроек. Порядок приоритета:
 * 1) -Dключ=значение при запуске;
 * 2) переменная окружения (booker.base.url -> BOOKER_BASE_URL);
 * 3) файл config.properties.
 */
public class Config {

    private static final Properties props = new Properties();

    static {
        try (InputStream stream = Config.class.getClassLoader()
                .getResourceAsStream("config.properties")) {
            if (stream == null) {
                throw new RuntimeException(
                        "Файл config.properties не найден. Скопируй config.example.properties в config.properties");
            }
            props.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new RuntimeException("Не удалось прочитать config.properties", e);
        }
    }

    public static String get(String key) {
        String value = System.getProperty(key);
        if (value == null) {
            value = System.getenv(key.toUpperCase().replace('.', '_'));
        }
        if (value == null) {
            value = props.getProperty(key);
        }
        if (value == null) {
            throw new RuntimeException(
                    "Настройка не найдена ни в -D, ни в переменных окружения, ни в файле: " + key);
        }
        return value;
    }

    public static int getInt(String key) {
        return Integer.parseInt(get(key));
    }
}
