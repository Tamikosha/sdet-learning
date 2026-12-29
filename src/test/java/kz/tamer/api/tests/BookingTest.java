package kz.tamer.api.tests;

import groovy.transform.TypeChecked;
import io.qameta.allure.*;
import io.restassured.response.Response;
import kz.tamer.api.base.BaseTest;
import kz.tamer.api.data.TestData;
import kz.tamer.api.models.Booking;
import kz.tamer.api.models.BookingDates;
import kz.tamer.api.specs.Specs;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.print.Book;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;


@Epic("restful-booker")
@Feature("Бронирование")
@DisplayName("Тесты restful-booker")
public class BookingTest extends BaseTest {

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

    @Test
    @DisplayName("GET /booking/{id}: ответ соответствует схеме брони")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Контракт API")
    @TmsLink("TC-26")
    void getBookingMatchesSchema() {
        int id = createBooking(TestData.validBooking());

        given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
                .when()
                .get("/booking/{id}")
                .then()
                .spec(Specs.ok200())
                .body(matchesJsonSchemaInClasspath("schemas/booking.json"));

    }

    @Test
    @DisplayName("POST /booking: ответ соответствует схеме создания брони")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Контракт API")
    @TmsLink("TC-27")
    void createBookingResponseMatchesSchema() {
        Response response = given()
                .spec(Specs.bookerRequest())
                .body(TestData.validBooking())
                .when()
                .post("/booking");

        trackIfCreated(response);

        response.then()
                .spec(Specs.ok200())
                .body(matchesJsonSchemaInClasspath("schemas/create-booking-response.json"));
    }

    @Test
    @DisplayName("GET /booking соответсвует схеме")
    @Severity(SeverityLevel.NORMAL)
    @Story("Контракт API")
    @TmsLink("TC-28")
    void bookingListMatchesSchema() {
        given()
                .spec(Specs.bookerRequest())
                .when()
                .get("/booking")
                .then()
                .spec(Specs.ok200())
                .body(matchesJsonSchemaInClasspath("schemas/booking-list.json"));
    }
    @Test
    @DisplayName("PATCH без токена не применяется, бронт не меняется")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Изменение брони")
    @TmsLink("TC-29")
    void patchWitoutTokenIsRejected() {
        Booking original = TestData.validBooking();
        int id = createBooking(original);

        given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
                .body(Map.of("firstname", "Hacker"))
                .when()
                .patch("/booking/{id}")
                .then()
                .spec(Specs.status(403));
                Allure.step("Проверить, что бронь не изменилась", () ->
                        assertEquals(original, bookingApi.getBooking(id))
                        );
    }
    @Test
    @DisplayName("DELETE с неверным токеном отклоняется, бронь остаестя")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Удаление брони")
    @TypeChecked
    void deleteWithInvalidTokenIsRejected() {
        int id = createBooking(TestData.validBooking());

        given()
                .spec(Specs.bookerAuth("invalid-token-123"))
                .log().all()
                .pathParam("id", id)
                .when()
                .delete("booking/{id}")
                .then()
                .spec(Specs.status(403));
        Allure.step("Проверить, что бронь не удалена", () ->
                bookingApi.getBooking(id));
    }
    static Stream<String> specialNames() {
        return Stream.of(
                "O'Brien",
                "Жан-Пьер",
                "Name \"Quoted\"",
                "<script>alert(1)</script>",
                "Tamer 🚀"
        );
    }
    @ParameterizedTest(name = "Имя {0} сохраняется без изменений")
    @DisplayName("Имена со спецсимволами сохраняются без изменений")
    @MethodSource("specialNames")
    @Severity(SeverityLevel.NORMAL)
    @Story("Валидация значении")
    @TmsLink("TC-31")
    void specialCharactersInNameAreStoredAsIs(String name) {
        int id = createBooking(TestData.bookingWithName(name, "Kokenov"));
        assertEquals(name, bookingApi.getBooking(id).getFirstname());
    }

    @Test
    @Disabled("Bug #11: PUT несуществующей брони возвращает 405")
    @Issue("11")
    @DisplayName("PUT с несуществующей брони возвращает 404")
    @Severity(SeverityLevel.NORMAL)
    @Story("Изменение брони")
    @TmsLink("TC-32")
    void putNonExistentBookingReturn404() {
        Response response = given()
                .spec(Specs.bookerAuth(token()))
                .pathParam("id", 99999999)
                .body(TestData.validBooking())
                .when()
                .put("/booking/{id}")
                .then()
                .extract().response();
        trackIfCreated(response);
        assertEquals(404, response.statusCode(),
                "Ответ на PUT несуществующей брони: " + response.asString()
                );
    }

    @Test
    @Disabled("Bug #10: text/plain возвращает 500")
    @Issue("10")
    @DisplayName("POST /booking с Content-Type text/plain возвращает 415")
    @Severity(SeverityLevel.NORMAL)
    @Story("Формат запроса")
    @TmsLink("TC-32")
    void createBookingWithWrongContentTypeReturns415() {
        Response response = given()
                .spec(Specs.bookerRequest())
                .contentType("text/plain")
                .body("firstname=Tamer")
                .when()
                .post("/booking")
                .then()
                .extract().response();

        trackIfCreated(response);
        assertEquals(415, response.statusCode(),
                "Ответ на тело text/plain: " + response.asString()
                );
    }

    static Stream<Arguments> validBookings() {
        BookingDates dates = new BookingDates("2026-12-20", "2026-12-25");
        return Stream.of(
                argumentSet("казахские имена",
                        new Booking("Әлихан", "Құрманғазы", 150, true, dates, "Breakfast")),
                argumentSet("длинное имя, 50 символов",
                        new Booking("A".repeat(50), "Kokenov", 150, true, dates, "Breakfast")),
                argumentSet("нулевая цена",
                        new Booking("Tamerlan", "Kokenov", 0, true, dates, "Breakfast")),
                argumentSet("без депозита",
                        new Booking("Tamerlan", "Kokenov", 150, false, dates, "Breakfast")),
                argumentSet("без доп. пожеланий",
                        new Booking("Tamerlan", "Kokenov", 150, true, dates, null))
        );
    }

    @ParameterizedTest(name = "{argumentSetName}")
    @MethodSource("validBookings")
    @DisplayName("POST + GET: бронь сохраняется без изменений")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Создание брони")
    @TmsLink("TC-38")
    void createdBookingMatchesRequest(Booking expected) {
        int id = createBooking(expected);

        Booking actual = bookingApi.getBooking(id);

        assertEquals(expected, actual);
    }
}
