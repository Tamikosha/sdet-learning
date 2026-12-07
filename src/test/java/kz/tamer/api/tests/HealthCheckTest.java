package kz.tamer.api.tests;

import io.qameta.allure.*;
import kz.tamer.api.specs.Specs;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;

@Epic("restful-booker")
@Feature("Доступность сервиса")
@DisplayName("Проверка доступности restful-booker")
public class HealthCheckTest {

    @Test
    @DisplayName("GET /ping: сервис отвечает")
    @Severity(SeverityLevel.BLOCKER)
    @Story("Health check")
    @TmsLink("TC-20")
    void serviceIsAlive() {
        given()
                .spec(Specs.bookerRequest())
                .when()
                .get("/ping")
                .then()
                .spec(Specs.status(201));   // так в документации restful-booker; по смыслу ожидался бы 200
    }
}