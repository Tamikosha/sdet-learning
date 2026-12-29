package kz.tamer.api.tests;

import io.restassured.response.Response;
import kz.tamer.api.models.CreateUserRequest;
import kz.tamer.api.models.CreateUserResponse;
import kz.tamer.api.models.SingleUserResponse;
import kz.tamer.api.models.UserData;
import kz.tamer.api.models.UserListResponse;
import kz.tamer.api.specs.Specs;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тесты reqres.in")
@Tag("reqres")
public class ReqresTest {

    // ---------- GET: список и пагинация ----------

    @Test
    @DisplayName("GET /users?page=2: параметры пагинации верные")
    void usersPageHasCorrectPagination() {
        given()
                .spec(Specs.reqresRequest())
                .queryParam("page", 2)
        .when()
                .get("/users")
        .then()
                .spec(Specs.ok200())
                .body(
                        "page", equalTo(2),
                        "per_page", equalTo(6),
                        "total", equalTo(12),
                        "total_pages", equalTo(2)
                );
    }

    @ParameterizedTest(name = "Страница {0} возвращает 200")
    @DisplayName("Страницы списка пользователей")
    @ValueSource(ints = {1, 2})
    void usersPagesReturn200(int page) {
        given()
                .spec(Specs.reqresRequest())
                .queryParam("page", page)
        .when()
                .get("/users")
        .then()
                .spec(Specs.ok200())
                .body("page", equalTo(page));
    }

    @Test
    @DisplayName("Страница 2 содержит 6 пользователей с корпоративными уникальными email")
    void usersEmailsAreValidAndUnique() {
        List<String> emails = given()
                .spec(Specs.reqresRequest())
                .queryParam("page", 2)
        .when()
                .get("/users")
        .then()
                .spec(Specs.ok200())
                .body("data", hasSize(6))
                .extract().path("data.email");

        assertTrue(emails.stream().allMatch(e -> e.endsWith("@reqres.in")),
                "Есть email не с домена reqres.in: " + emails);

        Set<String> unique = new HashSet<>(emails);
        assertEquals(emails.size(), unique.size(), "Есть повторяющиеся email: " + emails);
    }

    @Test
    @DisplayName("Страница за пределами диапазона возвращает 200 и пустой список")
    void usersPageOutOfRangeReturnsEmptyList() {
        given()
                .spec(Specs.reqresRequest())
                .queryParam("page", 3)
        .when()
                .get("/users")
        .then()
                .spec(Specs.ok200())
                .body("page", equalTo(3))
                .body("data", empty());
    }

    @Test
    @DisplayName("GPath: поиск по условию, фильтр и сумма прямо в пути")
    void usersGpathQueries() {
        given()
                .spec(Specs.reqresRequest())
                .queryParam("page", 2)
        .when()
                .get("/users")
        .then()
                .spec(Specs.ok200())
                .body("data.find { it.id == 10 }.last_name", equalTo("Fields"))
                .body("data.findAll { it.id > 9 }", hasSize(3))
                .body("data.id.sum()", equalTo(57));
    }

    // ---------- GET: один пользователь ----------

    @ParameterizedTest(name = "GET /users/{0} возвращает {1}")
    @DisplayName("Возвращаем юзера по ИД и ожидаемый статус")
    @CsvSource({
            "2, 200",
            "23, 404"
    })
    void userByIdReturnsExpectedStatus(int id, int expectedStatus) {
        given()
                .spec(Specs.reqresRequest())
                .pathParam("id", id)
        .when()
                .get("/users/{id}")
        .then()
                .spec(Specs.status(expectedStatus));
    }

    @Test
    @DisplayName("GET /users/23: несуществующий пользователь, 404 и пустое тело")
    void unknownUserReturns404WithEmptyBody() {
        given()
                .spec(Specs.reqresRequest())
                .pathParam("id", 23)
        .when()
                .get("/users/{id}")
        .then()
                .spec(Specs.status(404))
                .body("", anEmptyMap());
    }

    @Test
    @DisplayName("GET /users/2 возвращает пользователя Janet Weaver (POJO)")
    void singleUserAsPojo() {
        SingleUserResponse response = given()
                .spec(Specs.reqresRequest())
                .pathParam("id", 2)
        .when()
                .get("/users/{id}")
        .then()
                .spec(Specs.ok200())
                .extract().as(SingleUserResponse.class);

        UserData user = response.getData();
        assertEquals(2, user.getId());
        assertEquals("janet.weaver@reqres.in", user.getEmail());
        assertEquals("Janet", user.getFirstName());
    }

    @Test
    @DisplayName("GET /users?page=2 как POJO: 2 страницы, 6 пользователей")
    void userListAsPojo() {
        UserListResponse response = given()
                .spec(Specs.reqresRequest())
                .queryParam("page", 2)
        .when()
                .get("/users")
        .then()
                .spec(Specs.ok200())
                .extract().as(UserListResponse.class);

        assertEquals(2, response.getTotalPages());
        List<UserData> users = response.getData();
        assertEquals(6, users.size());
        assertTrue(users.stream().allMatch(u -> u.getEmail().endsWith("@reqres.in")),
                "Есть email не с домена reqres.in");
    }

    @Test
    @DisplayName("Карточка пользователя совпадает с данными из списка")
    void userCardMatchesListData() {
        Response list = given()
                .spec(Specs.reqresRequest())
                .queryParam("page", 2)
        .when()
                .get("/users")
        .then()
                .spec(Specs.ok200())
                .extract().response();

        int id = list.path("data[0].id");
        String email = list.path("data[0].email");

        given()
                .spec(Specs.reqresRequest())
                .pathParam("id", id)
        .when()
                .get("/users/{id}")
        .then()
                .spec(Specs.ok200())
                .body("data.id", equalTo(id))
                .body("data.email", equalTo(email));
    }

    // ---------- POST: создание ----------

    @Test
    @DisplayName("POST /users: ответ содержит отправленные данные, id и createdAt")
    void createUserFromPojo() {
        CreateUserRequest request = new CreateUserRequest("Tamer", "QA");

        CreateUserResponse response = given()
                .spec(Specs.reqresRequest())
                .body(request)
        .when()
                .post("/users")
        .then()
                .spec(Specs.status(201))
                .extract().as(CreateUserResponse.class);

        assertEquals(request.getName(), response.getName());
        assertEquals(request.getJob(), response.getJob());
        assertNotNull(response.getCreatedAt());
        // id приходит строкой: проверяем, что это строка из цифр
        assertTrue(response.getId().matches("\\d+"), "id должен состоять из цифр: " + response.getId());
    }

    // ---------- Регистрация и логин ----------

    @Test
    @DisplayName("POST /register с корректными данными возвращает 200 и токен")
    void registerSuccessReturnsToken() {
        given()
                .spec(Specs.reqresRequest())
                .body(Map.of("email", "eve.holt@reqres.in", "password", "pistol"))
        .when()
                .post("/register")
        .then()
                .spec(Specs.ok200())
                .body("id", notNullValue())
                .body("token", not(emptyOrNullString()));
    }

    @ParameterizedTest(name = "email={0}, password={1}: ошибка \"{2}\"")
    @DisplayName("Регистрация с некоректными данными")
    @CsvSource({
            "eve.holt@reqres.in, , Missing password",
            ", pistol, Missing email or username",
            ", , Missing email or username"
    })
    void registerWithMissingFieldsReturns400(String email, String password, String expectedError) {
        Map<String, Object> body = new HashMap<>();
        if (email != null) {
            body.put("email", email);
        }
        if (password != null) {
            body.put("password", password);
        }

        given()
                .spec(Specs.reqresRequest())
                .body(body)
        .when()
                .post("/register")
        .then()
                .spec(Specs.status(400))
                .body("error", equalTo(expectedError));
    }

    @Test
    @DisplayName("POST /login возвращает непустой токен")
    void loginReturnsToken() {
        String token1 = login();
        assertNotNull(token1);
        assertFalse(token1.isEmpty(), "Пустой токен");

        String token2 = login();
        // reqres всегда выдаёт один и тот же токен.
        // На реальном проекте здесь ожидался бы assertNotEquals:
        // каждый вход должен давать новый токен.
        assertEquals(token1, token2);
    }

    private String login() {
        return given()
                .spec(Specs.reqresRequest())
                .body(Map.of("email", "eve.holt@reqres.in", "password", "cityslicka"))
        .when()
                .post("/login")
        .then()
                .spec(Specs.ok200())
                .extract().path("token");
    }
}
