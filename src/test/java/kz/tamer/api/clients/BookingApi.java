package kz.tamer.api.clients;

import io.qameta.allure.Step;
import kz.tamer.api.config.Config;
import kz.tamer.api.models.Booking;
import kz.tamer.api.specs.Specs;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;

public class BookingApi {

    @Step("Создать бронь для {booking.firstname} {booking.lastname}")
    public int createBooking(Booking booking) {
        return given()
                .spec(Specs.bookerRequest())
                .body(booking)
                .when()
                .post("/booking")
                .then()
                .spec(Specs.ok200())
                .extract().path("bookingid");
    }

    @Step("Получить бронь с id {id}")
    public Booking getBooking(int id) {
        return given()
                .spec(Specs.bookerRequest())
                .pathParam("id", id)
                .when()
                .get("/booking/{id}")
                .then()
                .spec(Specs.ok200())
                .extract().as(Booking.class);
    }

    @Step("Изменить бронь с id {id}")
    public Booking updateBooking(int id, Booking booking, String token) {
        return given()
                .spec(Specs.bookerAuth(token))
                .pathParam("id", id)
                .body(booking)
                .when()
                .put("/booking/{id}")
                .then()
                .spec(Specs.ok200())
                .extract().as(Booking.class);
    }
    @Step("Частично изменить бронь с id {id}")
    public Booking patchBooking(int id, Map<String, Object> fields, String token) {
        return given()
                .spec(Specs.bookerAuth(token))
                .pathParam("id", id)
                .body(fields)
                .when()
                .patch("/booking/{id}")
                .then()
                .spec(Specs.ok200())
                .extract().as(Booking.class);
    }

    @Step("Найти брони по имени {firstname} {lastname}")
    public List<Integer> findBookingIds(String firstname, String lastname) {
        return given()
                .spec(Specs.bookerRequest())
                .queryParam("firstname", firstname)
                .queryParam("lastname", lastname)
                .when()
                .get("/booking")
                .then()
                .spec(Specs.ok200())
                .extract().path("bookingid");
    }


    @Step("Удалить бронь с id {id}")
    public void deleteBooking(int id, String token) {
        given()
                .spec(Specs.bookerAuth(token))
                .pathParam("id", id)
                .when()
                .delete("/booking/{id}")
                .then()
                .spec(Specs.status(201));   // restful-booker отвечает 201 вместо 200/204
    }

    @Step("Получить токен авторизации")
    public String getToken() {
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

}
