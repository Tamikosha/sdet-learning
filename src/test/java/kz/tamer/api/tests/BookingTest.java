package kz.tamer.api.tests;

import kz.tamer.api.config.Config;
import kz.tamer.api.models.Booking;
import kz.tamer.api.models.BookingDates;
import kz.tamer.api.models.CreateBookingResponse;
import kz.tamer.api.specs.Specs;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тесты restful-booker")
public class BookingTest {

    // ---------- Позитивный сценарий ----------

    @Test
    @DisplayName("Бронь: создать, получить, изменить, удалить, убедиться что удалена")
    void bookingFullCrud() {
        Booking booking = newBooking();

        // 1. Создать
        CreateBookingResponse created = given()
                .spec(Specs.bookerRequest())
                .body(booking)
        .when()
                .post("/booking")
        .then()
                .spec(Specs.ok200())
                .extract().as(CreateBookingResponse.class);

        int id = created.getBookingid();

        // 2. Получить и сравнить с отправленным
        Booking fetched = getBooking(id);
        assertEquals(booking, fetched);

        // 3. Токен
        String token = getToken();

        // 4. Изменить (PUT отправляет объект целиком)
        booking.setFirstname("Tamerlan");
        booking.setTotalprice(300);

        Booking updated = given()
                .spec(Specs.bookerAuth(token))
                .pathParam("id", id)
                .body(booking)
        .when()
                .put("/booking/{id}")
        .then()
                .spec(Specs.ok200())
                .extract().as(Booking.class);

        assertEquals(booking, updated);          // сервер принял изменения
        assertEquals(booking, getBooking(id));   // и сохранил их

        // 5. Удалить (restful-booker отвечает 201 вместо 200/204: расхождение со стандартом)
        given()
                .spec(Specs.bookerAuth(token))
                .pathParam("id", id)
        .when()
                .delete("/booking/{id}")
        .then()
                .spec(Specs.status(201));

        // 6. Убедиться, что удалено
        given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
        .when()
                .get("/booking/{id}")
        .then()
                .spec(Specs.status(404));
    }

    @Test
    @DisplayName("Имя и фамилия с казахскими буквами сохраняются без искажений")
    void bookingWithKazakhLettersIsStoredCorrectly() {
        Booking booking = newBooking();
        booking.setFirstname("Әсел");
        booking.setLastname("Құрманғали");

        int id = createBooking(booking);

        Booking fetched = getBooking(id);
        assertEquals("Әсел", fetched.getFirstname());
        assertEquals("Құрманғали", fetched.getLastname());

        deleteBooking(id);
    }

    // ---------- Авторизация ----------

    @Test
    @DisplayName("DELETE без токена отклоняется, бронь остаётся")
    void deleteWithoutTokenIsRejected() {
        int id = createBooking(newBooking());

        given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
        .when()
                .delete("/booking/{id}")
        .then()
                .spec(Specs.status(403));   // restful-booker возвращает 403; по стандарту правильнее 401

        // Главная проверка: бронь не удалена
        given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
        .when()
                .get("/booking/{id}")
        .then()
                .spec(Specs.status(200));

        deleteBooking(id);
    }

    // ---------- Негативные: 404 ----------

    @ParameterizedTest(name = "GET /booking/{0} возвращает 404")
    @ValueSource(strings = {"0", "-1", "999999999", "abc"})
    void getBookingWithInvalidIdReturns404(String id) {
        given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
        .when()
                .get("/booking/{id}")
        .then()
                .spec(Specs.status(404));
    }

    // ---------- Негативные: 400 (найденные баги) ----------

    @Disabled("BUG: POST /booking без обязательного поля возвращает 500 вместо 400")
    @ParameterizedTest(name = "POST /booking без поля {0} возвращает 400")
    @ValueSource(strings = {"firstname", "lastname", "totalprice", "depositpaid", "bookingdates"})
    void createBookingWithoutRequiredFieldReturns400(String missingField) {
        Map<String, Object> body = validBookingBody();
        body.remove(missingField);

        given()
                .spec(Specs.bookerRequest())
                .body(body)
        .when()
                .post("/booking")
        .then()
                .spec(Specs.status(400));
    }

    @Disabled("BUG: POST /booking принимает неверные типы (totalprice=\"abc\" сохраняется как null) и отвечает 200")
    @ParameterizedTest(name = "POST /booking с {0} = \"{1}\" возвращает 400")
    @CsvSource({
            "totalprice, abc",
            "depositpaid, yes",
            "depositpaid, no",
            "depositpaid, false"
    })
    void createBookingWithWrongTypeReturns400(String field, String wrongValue) {
        Map<String, Object> body = validBookingBody();
        body.put(field, wrongValue);

        given()
                .spec(Specs.bookerRequest())
                .body(body)
        .when()
                .post("/booking")
        .then()
                .spec(Specs.status(400));
    }

    @Test
    @DisplayName("POST /booking с синтаксически неверным JSON возвращает 400")
    void createBookingWithMalformedJsonReturns400() {
        String brokenJson = """
                {"firstname": "Tamer", "lastname":
                """;

        given()
                .spec(Specs.bookerRequest())
                .body(brokenJson)
        .when()
                .post("/booking")
        .then()
                .spec(Specs.status(400));
    }

    // ---------- Вспомогательные методы ----------

    private Booking newBooking() {
        return new Booking("Tamer", "Kokenov", 150, true,
                new BookingDates("2026-12-01", "2026-12-05"), "Breakfast");
    }

    private Map<String, Object> validBookingBody() {
        Map<String, Object> dates = new HashMap<>();
        dates.put("checkin", "2026-12-01");
        dates.put("checkout", "2026-12-05");

        Map<String, Object> body = new HashMap<>();
        body.put("firstname", "Tamer");
        body.put("lastname", "Kokenov");
        body.put("totalprice", 150);
        body.put("depositpaid", true);
        body.put("bookingdates", dates);
        body.put("additionalneeds", "Breakfast");
        return body;
    }

    private int createBooking(Booking booking) {
        return given()
                .spec(Specs.bookerRequest())
                .body(booking)
        .when()
                .post("/booking")
        .then()
                .spec(Specs.ok200())
                .extract().path("bookingid");
    }

    private Booking getBooking(int id) {
        return given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
        .when()
                .get("/booking/{id}")
        .then()
                .spec(Specs.ok200())
                .extract().as(Booking.class);
    }

    private String getToken() {
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", Config.get("booker.username"));
        credentials.put("password", Config.get("booker.password"));

        return given()
                .spec(Specs.bookerRequest())
                .body(credentials)
        .when()
                .post("/auth")
        .then()
                .spec(Specs.ok200())
                .extract().path("token");
    }

    private void deleteBooking(int id) {
        given()
                .spec(Specs.bookerAuth(getToken()))
                .pathParam("id", id)
        .when()
                .delete("/booking/{id}")
        .then()
                .spec(Specs.status(201));
    }
}
