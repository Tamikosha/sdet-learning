# sdet-learning

Учебный проект по автоматизации тестирования API на Java.

**Стек:** Java 17, Maven, JUnit 5, RestAssured, Jackson, Lombok.

## Что тестируется

- **reqres.in** — получение пользователей, пагинация, создание, регистрация и логин, негативные сценарии.
- **restful-booker** — полный CRUD брони с авторизацией, негативные тесты (404, 400, доступ без токена).

Тесты с аннотацией `@Disabled` фиксируют найденные баги restful-booker
(сервер отвечает 500 вместо 400, принимает неверные типы данных).

## Как запустить

1. Скопировать `src/test/resources/config.example.properties` в `config.properties`
   в той же папке и вписать пароль restful-booker (`password123`).
2. Запустить тесты:

```bash
mvn clean test
```

Любую настройку можно переопределить при запуске: `mvn test -Dbooker.base.url=...`
или переменной окружения `BOOKER_BASE_URL`.
