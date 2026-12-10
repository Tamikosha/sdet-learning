package kz.tamer.api.tests;

import io.qameta.allure.*;
import io.restassured.response.Response;
import kz.tamer.api.base.BaseTest;
import kz.tamer.api.data.TestData;
import kz.tamer.api.models.Booking;
import kz.tamer.api.specs.Specs;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


@Epic("restful-booker")
@Feature("Бронирование")
@DisplayName("Тесты restful-booker")
public class BookingTest extends BaseTest {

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
    @TmsLink("TC-03")
    @TmsLink("TC-09")
    @TmsLink("TC-13")
    @TmsLink("TC-17")
    void bookingFullCrud() {
        Booking booking = TestData.validBooking();

        // Создать и проверить (TC-03, TC-09)
        int id = createBooking(booking);

        Allure.step("Проверить, что бронь сохранилась с отправленными данными", () ->
                assertEquals(booking, bookingApi.getBooking(id)));

        // Изменить и проверить (TC-13)
        booking.setFirstname("Tamerlan");
        booking.setTotalprice(300);

        Booking updated = bookingApi.updateBooking(id, booking, token());

        Allure.step("Проверить, что сервер вернул изменённые данные", () ->
                assertEquals(booking, updated));

        Allure.step("Проверить, что изменения сохранились", () ->
                assertEquals(booking, bookingApi.getBooking(id)));

        // Удалить и проверить (TC-17)
        bookingApi.deleteBooking(id, token());
        markDeleted(id);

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


        int id = createBooking(TestData.bookingWithName("Әсел", "Құрманғали"));

        Booking fetched = bookingApi.getBooking(id);
        assertEquals("Әсел", fetched.getFirstname());
        assertEquals("Құрманғали", fetched.getLastname());

        bookingApi.deleteBooking(id, token());
    }

    @Disabled("BUG: POST /booking принимает бронь с датой выезда раньше даты заезда")
    @Issue("3")
    @Test
    @DisplayName("Бронь с датой выезда раньше даты заезда отклоняется")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Валидация дат")
    @TmsLink("TC-08")
    void bookingWithCheckoutBeforeCheckinIsRejected() {

        Booking booking = TestData.bookingWithDates("2026-12-05", "2026-12-01");

        given()
                .spec(Specs.bookerRequest())
                .body(booking)

                .when()
                .post("/booking")
                .then()
                .spec(Specs.status(400));
    }


    // ---------- Авторизация ----------

    @Test
    @DisplayName("DELETE без токена отклоняется, бронь остаётся")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Удаление без токена отклоняется")
    void deleteWithoutTokenIsRejected() {
        int id = createBooking(TestData.validBooking());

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

        bookingApi.deleteBooking(id, token());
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
        Booking booking = TestData.validBooking();
        String uniqueName = TestData.uniqueName("Tamer");
        booking.setFirstname(uniqueName);

        int id = createBooking(booking);

        List<Integer> found = bookingApi.findBookingIds(uniqueName, booking.getLastname());

        Allure.step("Проверить, что созданная бронь есть в результатах поиска", () ->
                assertTrue(found.contains(id), "Бронь" + id + " не найдена, результат: " + found));
        bookingApi.deleteBooking(id, token());
    }

    @Test
    @DisplayName("PATCH меняет только переданное поле, остальные остаются прежними")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Изменение брони")
    @TmsLink("TC-14")
    void patchChangesOnlySentField() {
        Booking original = TestData.validBooking();
        int id = createBooking(original);
        String token = token();

        bookingApi.patchBooking(id, Map.of("firstname", "Tamerlan"), token);

        Booking expected = TestData.validBooking();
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
        Booking original = TestData.validBooking();
        int id = createBooking(original);

        Booking changed = TestData.validBooking();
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

        bookingApi.deleteBooking(id, token());
    }

    @Test
    @DisplayName("PUT с Basic-авторизацией вместо токена работает")
    @Severity(SeverityLevel.NORMAL)
    @Story("Изменение брони")
    @TmsLink("TC-16")
    void putWithBasicAuthWorks() {
        int id = createBooking(TestData.validBooking());

        Booking changed = TestData.validBooking();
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

        bookingApi.deleteBooking(id, token());
    }

    @Disabled("BUG: повторный DELETE удалённой брони возвращает 405 вместо 404")
    @Issue("4")
    @Test
    @DisplayName("Повторное удаление уже удалённой брони возвращает 404")
    @Severity(SeverityLevel.NORMAL)
    @Story("Удаление брони")
    @TmsLink("TC-19")
    void deleteAlreadyDeletedBookingReturns404() {
        int id = createBooking(TestData.validBooking());
        String token = token();

        bookingApi.deleteBooking(id, token);
        markDeleted(id);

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
        Map<String, Object> body = TestData.validBookingBody();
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
        Map<String, Object> body = TestData.validBookingBody();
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
    @Disabled("BUG: XML возвращается с Content-Type text/html")
    @Issue("9")
    @Test
    @DisplayName("GET /booking/{id} с Accept: application/xml возвращает XML")
    @Severity(SeverityLevel.MINOR)
    @Story("Формат ответа")
    @TmsLink("ТС-21")
    void bookingCanBeReturnedAsXml() {
        int id = createBooking(TestData.validBooking());

        given()
                .spec(Specs.bookerRequest())
                .accept("application/xml")
                .pathParam("id", id)
                .when()
                .get("/booking/{id}")
                .then()
                .statusCode(200)
                .contentType(containsString("xml"))
                .body(containsString("<firstname>Tamer</firstname>"));
    }

    @Disabled("BUG: фильтр checkin не включает граничную дату")
    @Issue("8")
    @Test
    @DisplayName("Поиск па дате заезда находит созданную бронь")
    @Severity(SeverityLevel.NORMAL)
    @Story("Список брони")
    @TmsLink("TC-22")
    void bookingCanBeFoundCheckinDate() {
        int id = createBooking(TestData.validBooking());

        List<Integer> found = given()
                .spec(Specs.bookerRequest())
                .queryParam("checkin", "2026-12-01")
                .when()
                .get("/booking")
                .then()
                .spec(Specs.ok200())
                .extract().path("bookingId");

Allure.step("Проверить, что бронь есть в результатах поиска по дате", () ->
        assertTrue(found.contains(id), "Бронь " + id + " не найдена по дате заезда")
        );
    }
    @Disabled("BUG: POST /booking принимает отрицательную цену")
    @Issue("6")
    @Test
    @DisplayName("Бронь с отрицательной ценой отклоняется")
    @Severity(SeverityLevel.NORMAL)
    @Story("Валидация значений")
    @TmsLink("TC-23")
    void bookingWithNegativePriceIsRejected() {
        Booking booking = TestData.validBooking();
        booking.setTotalprice(-100);

        Response response = postBooking(booking);
        trackIfCreated(response);

        assertEquals(400, response.statusCode(),
                "Бронь с отрицательной ценой принята: " + response.asString()
                );
    }
    @Disabled("BUG: POST /booking принимает несуществующую дату и сохраняет её как 0NaN-aN-aN")
    @Issue("5")
    @Test
    @DisplayName("Бронь с несуществующей датой отклоняется")
    @Severity(SeverityLevel.NORMAL)
    @Story("Валидация дат")
    @TmsLink("TC-24")
    void bookingWithInvalidDateIsRejected() {
        Booking booking = TestData.bookingWithDates("2026-13-45", "2026-12-05");

        Response response = postBooking(booking);
        trackIfCreated(response);

        assertEquals(400, response.statusCode(),
        "Бронь с датой 2026-13-45 принята: " + response.asString());
    }
    @Disabled("BUG: POST /booking принимает пустое имя")
    @Issue("7")
    @Test
    @DisplayName("Бронь с пустым именем отклоняется")
    @Severity(SeverityLevel.NORMAL)
    @Story("Валидация значений")
    @TmsLink("TC-25")
    void bookingWithEmptyFirstnameIsRejected() {
        Booking booking = TestData.bookingWithName("", "Kokenov");

        Response response = postBooking(booking);
        trackIfCreated(response);

        assertEquals(400, response.statusCode(),
                "Бронь с пустым именем принята: " + response.asString());
    }

    private Response postBooking(Booking booking) {
        return given()
                .spec(Specs.bookerRequest())
                .body(booking)
                .when()
                .post("/booking")
                .then()
                .extract().response();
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
