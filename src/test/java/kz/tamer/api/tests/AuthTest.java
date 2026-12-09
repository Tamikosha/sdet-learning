package kz.tamer.api.tests;


import io.qameta.allure.*;
import kz.tamer.api.config.Config;
import kz.tamer.api.specs.Specs;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@Epic("restful-booker")
@Feature("Авторизация")
@DisplayName("Авторизация restfull - booker")
public class AuthTest {

    @Test
    @DisplayName("POST /auth с верными данными возвращает токен")
    @Severity(SeverityLevel.BLOCKER)
    @Story("Получение токена")
    @TmsLink("TC-01")
    void authWithValidCredentialsToken() {
        given()
                .spec(Specs.bookerRequest())
                .body(Map.of(
                        "username", Config.get("booker.username"),
                        "password", Config.get("booker.password")))
                .when()
                .post("/auth")
                .then()
                .spec(Specs.ok200())
                .body("token", not(emptyOrNullString()));
    }

    @Test
    @DisplayName("POST /auth с невалидными данными отклоняет и не выдает токен")
    @Severity(SeverityLevel.BLOCKER)
    @Story("Получение токена")
    @TmsLink("TC-02")
    void authWithWrongPasswordRejected() {
        given()
                .spec(Specs.bookerRequest())
                .body(Map.of(
                        "username", Config.get("booker.username"),
                        "password", "wrong-password"
                ))
                .when()
                .post("/auth")
                .then()
                .statusCode(401)
                .body("token", nullValue());
    }
}
