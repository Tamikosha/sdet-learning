package kz.tamer.api.specs;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import kz.tamer.api.config.Config;

/** Общие настройки запросов и ответов. */
public class Specs {

    /** Таймауты, логирование только упавших тестов, скрытие Authorization в логах. */
    private static RestAssuredConfig baseConfig() {
        return RestAssured.config()
                .httpClient(HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", Config.getInt("timeout.connection"))
                        .setParam("http.socket.timeout", Config.getInt("timeout.socket")))
                .logConfig(LogConfig.logConfig()
                        .enableLoggingOfRequestAndResponseIfValidationFails()
                        .blacklistHeader("Authorization"));
    }

    // ---------- restful-booker ----------

    public static RequestSpecification bookerRequest() {
        return new RequestSpecBuilder()
                .setBaseUri(Config.get("booker.base.url"))
                .setContentType(ContentType.JSON)
                // restful-booker отвечает 418, если Accept не ровно application/json
                .addHeader("Accept", "application/json")
                .setConfig(baseConfig())
                .addFilter(new AllureRestAssured())
                .build();
    }

    public static RequestSpecification bookerAuth(String token) {
        return new RequestSpecBuilder()
                .addRequestSpecification(bookerRequest())
                .setAuth(RestAssured.preemptive().basic(
                        Config.get("booker.username"),
                        Config.get("booker.password")
                ))
                .build();
    }

    public static RequestSpecification bookerBasicAuth() {
        return new RequestSpecBuilder()
                .addRequestSpecification(bookerRequest())
                .setAuth(RestAssured.preemptive().basic(
                        Config.get("booker.username"),
                        Config.get("booker.password")))
                .build();
    }


    // ---------- reqres ----------

    public static RequestSpecification reqresRequest() {
        return new RequestSpecBuilder()
                .setBaseUri(Config.get("reqres.base.url"))
                .setBasePath(Config.get("reqres.base.path"))
                .setContentType(ContentType.JSON)
                .setConfig(baseConfig())
                .addFilter(new AllureRestAssured())
                .build();
    }

    // ---------- ответы ----------

    public static ResponseSpecification ok200() {
        return new ResponseSpecBuilder()
                .expectStatusCode(200)
                .expectContentType(ContentType.JSON)
                .build();
    }

    public static ResponseSpecification status(int code) {
        return new ResponseSpecBuilder()
                .expectStatusCode(code)
                .build();
    }
}
