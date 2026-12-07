package kz.tamer.api.tests;

import io.qameta.allure.*;
import kz.tamer.api.clients.BookingApi;
import kz.tamer.api.models.Booking;
import kz.tamer.api.models.BookingDates;
import kz.tamer.api.specs.Specs;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;


@Epic("restful-booker")
@Feature("Бронирование")
@DisplayName("Тесты restful-booker")
public class BookingTest {

    private final BookingApi bookingApi = new BookingApi();

    // ---------- Позитивный сценарий ----------

    //    @Test
//    @DisplayName("Бронь: создать, получить, изменить, удалить, убедиться что удалена")
//    @Description("Полный жизненный цикл брони: данные сохраняются после "  // пояснение
//            + "создания и изменения, после удаления бронь недоступна.")
//    @Severity(SeverityLevel.CRITICAL)
//    @Story("Полный жизнненный цикл брони")
//    void bookingFullCrud() {
//        Booking booking = newBooking();
//
//        // 1. Создать
//        CreateBookingResponse created = given()
//                .spec(Specs.bookerRequest())
//                .body(booking)
//        .when()
//                .post("/booking")
//        .then()
//                .spec(Specs.ok200())
//                .extract().as(CreateBookingResponse.class);
//
//        int id = created.getBookingid();
//
//        // 2. Получить и сравнить с отправленным
//        Booking fetched = bookingApi.getBooking(id);
//        assertEquals(booking, fetched);
//
//        // 3. Токен
//        String token = bookingApi.getToken();
//
//        // 4. Изменить (PUT отправляет объект целиком)
//        booking.setFirstname("Tamerlan");
//        booking.setTotalprice(300);
//
//        Booking updated = given()
//                .spec(Specs.bookerAuth(token))
//                .pathParam("id", id)
//                .body(booking)
//        .when()
//                .put("/booking/{id}")
//        .then()
//                .spec(Specs.ok200())
//                .extract().as(Booking.class);
//
//        assertEquals(booking, updated);          // сервер принял изменения
//        assertEquals(booking, bookingApi.getBooking(id));   // и сохранил их
//
//        // 5. Удалить (restful-booker отвечает 201 вместо 200/204: расхождение со стандартом)
//        given()
//                .spec(Specs.bookerAuth(token))
//                .pathParam("id", id)
//        .when()
//                .delete("/booking/{id}")
//        .then()
//                .spec(Specs.status(201));
//
//        // 6. Убедиться, что удалено
//        given()
//                .spec(Specs.bookerRequest())
//                .pathParam("id", id)
//        .when()
//                .get("/booking/{id}")
//        .then()
//                .spec(Specs.status(404));
//    }
    @Test
    @DisplayName("Бронь: создать, получить, изменить, удалить")
    @Description("Полный жизненный цикл брони: данные сохраняются после создания "
            + "и после изменения, а после удаления бронь недоступна.")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Полный жизненный цикл брони")
    void bookingFullCrud() {
        Booking booking = newBooking();

        int id = bookingApi.createBooking(booking);
        Allure.step("Проверить, что бронь сохранилась с отправленными данными", () ->
                assertEquals(booking, bookingApi.getBooking(id)));

        String token = bookingApi.getToken();
        booking.setFirstname("Tamerlan");
        booking.setTotalprice(300);

        Booking updated = bookingApi.updateBooking(id, booking, token);

        Allure.step("Проверить, что сервер вернул изменённые данные", () ->
                assertEquals(booking, updated));
        Allure.step("Проверить, что изменения сохранились", () ->
                assertEquals(booking, bookingApi.getBooking(id)));

        bookingApi.deleteBooking(id, token);

        Allure.step("Проверить, что бронь удалена", () ->
                given()
                        .spec(Specs.bookerRequest())
                        .pathParam("id", id)
                        .when()
                        .get("/booking/{id}")
                        .then()
                        .spec(Specs.status(404)));
    }

    @Test
    @DisplayName("Имя и фамилия с казахскими буквами сохраняются без искажений")
    @Severity(SeverityLevel.NORMAL)
    @Story("Имена с казахскими буквами сохрянются без искажении")
    void bookingWithKazakhLettersIsStoredCorrectly() {
        Booking booking = newBooking();
        booking.setFirstname("Әсел");
        booking.setLastname("Құрманғали");

        int id = bookingApi.createBooking(booking);

        Booking fetched = bookingApi.getBooking(id);
        assertEquals("Әсел", fetched.getFirstname());
        assertEquals("Құрманғали", fetched.getLastname());

        bookingApi.deleteBooking(id, bookingApi.getToken());
    }
    @Disabled("BUG: POST /booking принимает бронь с датой выезда раньше даты заезда")
    @Issue("3")
    @Test
    @DisplayName("Бронь с датой выезда раньше даты заезда отклоняется")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Валидация дат")
    @TmsLink("TC-08")
    void bookingWithCheckoutBeforeCheckinIsRejected() {
        Booking booking = newBooking();
        booking.setBookingdates(new BookingDates("2026-12-05", "2026-12-01"));

        given()
                .spec(Specs.bookerRequest())
                .body(booking)

                .when()
                .post("/booking")
                .then()
                .spec(Specs.status(400))
                .body("", not(empty()))
                .body("bookingid", everyItem(notNullValue()));
    }


    // ---------- Авторизация ----------

    @Test
    @DisplayName("DELETE без токена отклоняется, бронь остаётся")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Удаление без токена отклоняется")
    void deleteWithoutTokenIsRejected() {
        int id = bookingApi.createBooking(newBooking());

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

        bookingApi.deleteBooking(id, bookingApi.getToken());
    }

    // ---------- Негативные: 404 ----------

    @ParameterizedTest(name = "GET /booking/{0} возвращает 404")
    @DisplayName("Несуществующие и некорректные id возвращают 404")
    @ValueSource(strings = {"0", "-1", "999999999", "abc"})
    @Severity(SeverityLevel.CRITICAL)
    @Story("Несуществующие и некорректные id")
    void getBookingWithInvalidIdReturns404(String id) {
        given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
                .when()
                .get("/booking/{id}")
                .then()
                .spec(Specs.status(404));
    }
    @Test
    @DisplayName("GET /booking возвращает непустой список id броней")
    @Severity(SeverityLevel.NORMAL)
    @Story("Список броней")
    @TmsLink("TC-11")
    void bookingListIsNotEmpty() {
        given()
                .spec(Specs.bookerRequest())
                .when()
                .get("/booking")
                .then()
                .spec(Specs.ok200())
                .body("", not(empty()))
                .body("bookingid", everyItem(notNullValue()));
    }

    @Test
    @DisplayName("Поиск по имени и фамилии находит созданную бронь")
    @Severity(SeverityLevel.NORMAL)
    @Story("Список броней")
    @TmsLink("TC-12")
    void bookingCanBeFoundByName() {
            Booking booking = newBooking();
            String uniqueName = "Tamer" + System.currentTimeMillis();
            booking.setFirstname(uniqueName);

            int id = bookingApi.createBooking(booking);

        List<Integer> found = bookingApi.findBookingIds(uniqueName, booking.getLastname());

        Allure.step("Проверить, что созданная бронь есть в результатах поиска", () ->
                assertTrue(found.contains(id), "Бронь" + id + " не найдена, результат: " + found));
        bookingApi.deleteBooking(id, bookingApi.getToken());
    }

    @Test
    @DisplayName("PATCH меняет только переданное поле, остальные остаются прежними")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Изменение брони")
    @TmsLink("TC-14")
    void patchChangesOnlySentField() {
        Booking original = newBooking();
        int id = bookingApi.createBooking(original);
        String token = bookingApi.getToken();

        bookingApi.patchBooking(id, Map.of("firstname", "Tamerlan"), token);

        Booking expected = newBooking();
        expected.setFirstname("Tamerlan");

        Allure.step("Проверить: изменилось только имя, остальные поля прежние", () ->
                assertEquals(expected, bookingApi.getBooking(id)));

        bookingApi.deleteBooking(id, token);
    }

    @Test
    @DisplayName("PUT без токена отклоняется, бронь не меняется")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Изменение брони")
    @TmsLink("TC-15")
    void putWithoutTokenIsRejected() {
        Booking original = newBooking();
        int id = bookingApi.createBooking(original);

        Booking changed = newBooking();
        changed.setFirstname("Hacker");

        given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
                .body(changed)
                .when()
                .put("/booking/{id}")
                .then()
                .spec(Specs.status(403));   // restful-booker возвращает 403; по стандарту правильнее 401

        Allure.step("Проверить, что бронь не изменилась", () ->
                assertEquals(original, bookingApi.getBooking(id)));

        bookingApi.deleteBooking(id, bookingApi.getToken());
    }

    @Test
    @DisplayName("PUT с Basic-авторизацией вместо токена работает")
    @Severity(SeverityLevel.NORMAL)
    @Story("Изменение брони")
    @TmsLink("TC-16")
    void putWithBasicAuthWorks() {
        int id = bookingApi.createBooking(newBooking());

        Booking changed = newBooking();
        changed.setTotalprice(500);

        given()
                .spec(Specs.bookerBasicAuth())
                .pathParam("id", id)
                .body(changed)
                .when()
                .put("/booking/{id}")
                .then()
                .spec(Specs.ok200());

        Allure.step("Проверить, что изменения сохранились", () ->
                assertEquals(changed, bookingApi.getBooking(id)));

        bookingApi.deleteBooking(id, bookingApi.getToken());
    }
    @Disabled("BUG: повторный DELETE удалённой брони возвращает 405 вместо 404")
    @Issue("4")
    @Test
    @DisplayName("Повторное удаление уже удалённой брони возвращает 404")
    @Severity(SeverityLevel.NORMAL)
    @Story("Удаление брони")
    @TmsLink("TC-19")
    void deleteAlreadyDeletedBookingReturns404() {
        int id = bookingApi.createBooking(newBooking());
        String token = bookingApi.getToken();

        bookingApi.deleteBooking(id, token);

        given()
                .spec(Specs.bookerAuth(token))
                .pathParam("id", id)
                .when()
                .delete("/booking/{id}")
                .then()
                .spec(Specs.status(404));
    }

    // ---------- Негативные: 400 (найденные баги) ----------

    @Disabled("BUG: POST /booking без обязательного поля возвращает 500 вместо 400")
    @Issue("1")
    @ParameterizedTest(name = "POST /booking без поля {0} возвращает 400")
    @DisplayName("Создание брони без обязательного поля")
    @ValueSource(strings = {"firstname", "lastname", "totalprice", "depositpaid", "bookingdates"})
    @Severity(SeverityLevel.CRITICAL)
    @Story("Без нужного поля ошибка 400")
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
    @Issue("2")
    @ParameterizedTest(name = "POST /booking с {0} = \"{1}\" возвращает 400")
    @DisplayName("Создание брони с неверными типами данных")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Валидация типов данных")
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
    @Severity(SeverityLevel.CRITICAL)
    @Story("Неправильный JSON возвращает 400")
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

//    private int createBooking(Booking booking) {
//        return given()
//                .spec(Specs.bookerRequest())
//                .body(booking)
//        .when()
//                .post("/booking")
//        .then()
//                .spec(Specs.ok200())
//                .extract().path("bookingid");
//    }
//
//    private Booking getBooking(int id) {
//        return given()
//                .spec(Specs.bookerRequest())
//                .pathParam("id", id)
//        .when()
//                .get("/booking/{id}")
//        .then()
//                .spec(Specs.ok200())
//                .extract().as(Booking.class);
//    }
//
//    private String getToken() {
//        Map<String, String> credentials = new HashMap<>();
//        credentials.put("username", Config.get("booker.username"));
//        credentials.put("password", Config.get("booker.password"));
//
//        return given()
//                .spec(Specs.bookerRequest())
//                .body(credentials)
//        .when()
//                .post("/auth")
//        .then()
//                .spec(Specs.ok200())
//                .extract().path("token");
//    }
//
//    private void deleteBooking(int id) {
//        given()
//                .spec(Specs.bookerAuth(getToken()))
//                .pathParam("id", id)
//        .when()
//                .delete("/booking/{id}")
//        .then()
//                .spec(Specs.status(201));
//    }
}
