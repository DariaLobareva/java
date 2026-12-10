# «Вкус Италии» — информационно-справочная система сети ресторанов

Курсовой проект: веб-приложение (сайт) сети итальянских ресторанов с бронированием столиков.

Реализована **трёхзвенная архитектура** (клиент — сервер + RESTful API — данные):

```
┌──────────────────────┐   HTTP (HTML)    ┌─────────────────────────────┐          ┌────────────┐
│ Браузер              │ ───────────────► │ Сервер Spring Boot          │ ───────► │ PostgreSQL │
│ страницы Thymeleaf   │   REST API JSON  │ MVC + REST API /api/**,     │  JPA /   │            │
│                      │ ◄─────────────── │ Security, сервисы           │ Hibernate│            │
└──────────────────────┘                  └─────────────────────────────┘          └────────────┘
```

- **Без входа** доступны только главная страница сети, «Об авторе», вход и регистрация; все функции
  системы открываются после авторизации (требование методических указаний).
- **Пользователь** (роль `GUEST`) регистрируется, ищет свободные столики на дату и время, бронирует,
  смотрит рестораны (поиск, сортировка, меню, зоны, столики, отзывы), отменяет свои брони,
  после визита оставляет отзыв, редактирует профиль.
- **Администратор** (роль `ADMIN`) подтверждает, отклоняет и завершает брони, управляет ресторанами,
  столиками, пользователями и ролями, смотрит статистику.

Кроме сайта есть REST API (`/api/**`) с тем же функционалом и документацией Swagger.

## Стек

| Что | Чем |
|---|---|
| Язык, сборка | Java 21, Maven (Maven Wrapper) |
| Каркас | Spring Boot 4.1.2 (Spring Framework 7) |
| Данные | PostgreSQL, Spring Data JPA / Hibernate 7, миграции **Flyway** |
| Безопасность | Spring Security: вход через форму (сайт), HTTP Basic (API), BCrypt, роли `GUEST`/`ADMIN` |
| Интерфейс | Thymeleaf + thymeleaf-extras-springsecurity6 |
| API и документация | REST-контроллеры + springdoc-openapi 3.2.0 (Swagger UI) |
| Логирование | SLF4J + Logback (`logback-spring.xml`) |
| Тесты | JUnit 5, Mockito, AssertJ, Spring Boot Test, Spring Security Test, H2, Testcontainers, JaCoCo |
| Запуск | Docker, Docker Compose |

## Структура пакетов

```
com.example.restaurant
├── configuration   SecurityConfiguration (две цепочки: /api/** и сайт), PasswordConfig,
│                   AppInitializer (создаёт admin/guest), OpenApiConfig, ApiSecurityHandlers (JSON 401/403)
├── controller      MVC-контроллеры сайта (возвращают HTML-шаблоны)
│   └── api         REST-контроллеры /api/** (возвращают JSON)
├── dto             формы сайта (RegistrationForm, BookingForm, ReviewForm)
│   └── api         запросы и ответы REST API (сущности и пароли наружу не отдаются)
├── exception       NotFoundException, BookingException, ConflictException,
│                   GlobalExceptionHandler (HTML-страница ошибки), ApiExceptionHandler (JSON)
├── logging         RequestLoggingFilter (каждый HTTP-запрос), AuthenticationEventLogger (входы),
│                   LogMasker (маскирование телефона и email)
├── model           JPA-сущности: User, Restaurant, RestaurantTable, Booking, Review; enum Role, BookingStatus, Zone
├── repository      Spring Data JPA репозитории
└── service         бизнес-логика: UserService, RestaurantService, TableService, BookingService,
                    ReviewService, StatisticsService, CustomUserDetailsService

src/main/resources
├── db/migration    V1__init_schema.sql, V2__seed_data.sql
├── templates       Thymeleaf-шаблоны страниц
├── static          css, js, images
├── application.properties          общие настройки
├── application-dev.properties      профиль dev (локальный запуск, по умолчанию)
├── application-docker.properties   профиль docker
└── logback-spring.xml
```

## Профили Spring

| Профиль | Когда | Особенности |
|---|---|---|
| `dev` | локальный запуск (включается по умолчанию) | SQL в консоли, логи в консоль и `logs/restaurant.log`, пароль admin по умолчанию `admin123` |
| `docker` | в контейнере | логи только в stdout, пароль admin обязателен (`APP_ADMIN_PASSWORD`) |
| `test` | автотесты | встроенная H2, схему создаёт Hibernate, Flyway выключен (интеграционный тест включает Flyway и PostgreSQL сам) |

Все параметры подключения к БД — переменные окружения:

| Переменная | По умолчанию | Назначение |
|---|---|---|
| `DB_HOST` | `localhost` | адрес PostgreSQL |
| `DB_PORT` | `5432` | порт |
| `DB_NAME` | `restaurants_db` | имя базы |
| `DB_USERNAME` | `postgres` | пользователь |
| `DB_PASSWORD` | — (нет в репозитории) | пароль |
| `APP_ADMIN_PASSWORD` | `admin123` только в профиле `dev` | пароль учётной записи `admin` |
| `APP_GUEST_PASSWORD` | `guest123` | пароль учётной записи `guest` |
| `SERVER_PORT` | `8081` | порт приложения |

Пароли в репозитории не хранятся. Их кладут в файл **`.env`** в корне проекта (он в `.gitignore`);
образец — `.env.example`. Файл `.env` читает и `docker compose`, и локально запущенное приложение.

## Запуск локально

Нужны: JDK 21 и PostgreSQL (Maven ставить не обязательно — есть `mvnw`).

1. Создайте базу: `CREATE DATABASE restaurants_db;`
2. Скопируйте `.env.example` в `.env` и укажите пароль от PostgreSQL в `DB_PASSWORD`.
3. Запустите:

```powershell
.\mvnw.cmd spring-boot:run
```

Или запустите класс `RestaurantApplication` из IDE. При старте Flyway создаст таблицы и рестораны,
а `AppInitializer` — учётные записи `admin` и `guest`.

## Запуск через Docker

Нужен Docker Desktop (или Docker Engine с плагином compose).

```powershell
Copy-Item .env.example .env
```

Отредактируйте `.env` (пароли БД и администратора), затем:

```powershell
docker compose up --build
```

Поднимутся два контейнера: `postgres` (PostgreSQL 17, данные в volume `pgdata`) и `app`.
Приложение стартует только после того, как БД ответит на `pg_isready`; у контейнера приложения
есть HEALTHCHECK по `/actuator/health`. Логи: `docker compose logs -f app`.
Остановить: `docker compose down` (данные сохранятся), удалить и данные: `docker compose down -v`.

## Адреса

| Что | Адрес |
|---|---|
| Сайт | http://localhost:8081 |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| OpenAPI (JSON) | http://localhost:8081/v3/api-docs |
| Состояние приложения | http://localhost:8081/actuator/health |

## Тестовые учётные записи

| Логин | Пароль | Роль |
|---|---|---|
| `admin` | `admin123` в профиле dev, в Docker — значение `APP_ADMIN_PASSWORD` из `.env` | Администратор |
| `guest` | `guest123` (или `APP_GUEST_PASSWORD`) | Пользователь |

Учётные записи создаются только если их ещё нет; пароль хранится в БД в виде BCrypt-хеша.

## REST API

Без входа доступна только регистрация; остальное — после входа (HTTP Basic), `/api/admin/**` — только ADMIN.

| Метод и адрес | Доступ | Что делает |
|---|---|---|
| `POST /api/auth/register` | все | регистрация (роль GUEST) |
| `GET /api/auth/me` | вошедший | проверка входа, данные и роль пользователя |
| `GET`, `PUT /api/profile` | вошедший | мои данные / изменить их |
| `GET /api/reference` | вошедший | справочники: зоны, роли, статусы |
| `GET /api/restaurants?search=&sort=name\|city\|rating&dir=asc\|desc` | вошедший | поиск и сортировка ресторанов |
| `GET /api/restaurants/{id}` | вошедший | ресторан |
| `GET /api/restaurants/{id}/zones`, `/tables`, `/reviews` | вошедший | зоны, все столики, отзывы |
| `GET /api/restaurants/{id}/available-tables?date=&start=&end=&guests=&zone=` | вошедший | свободные столики |
| `GET /api/bookings/my?status=` | вошедший | мои брони |
| `POST /api/bookings` | вошедший | создать бронь |
| `POST /api/bookings/{id}/cancel` | вошедший | отменить свою бронь |
| `POST /api/reviews` | вошедший | отзыв о завершённом визите |
| `GET /api/admin/bookings?restaurantId=&status=&date=&guest=&sort=&dir=` | ADMIN | все брони: поиск и сортировка |
| `POST /api/admin/bookings/{id}/confirm\|reject\|complete` | ADMIN | обработка брони (`reject` — тело `{"reason": "..."}`) |
| `GET /api/admin/statistics` | ADMIN | статистика для диаграмм |
| `POST /api/admin/restaurants`, `PUT`/`DELETE /api/admin/restaurants/{id}` | ADMIN | рестораны: добавить, изменить, удалить |
| `POST /api/admin/tables`, `PUT`/`DELETE /api/admin/tables/{id}` | ADMIN | столики: добавить, изменить, удалить |
| `GET /api/admin/users?search=&role=` | ADMIN | пользователи |
| `PUT /api/admin/users/{id}/role`, `DELETE /api/admin/users/{id}` | ADMIN | изменить роль, удалить пользователя |

Авторизация в API — HTTP Basic (в Swagger UI кнопка **Authorize**), CSRF для `/api/**` выключен,
сессии не создаются. Ошибки возвращаются в JSON с кодами 400 / 401 / 403 / 404 / 405 / 409 / 500:

```json
{"timestamp":"2026-12-05T18:03:32","status":400,"error":"Некорректные данные",
 "message":"Столик уже занят на это время, выберите другое","path":"/api/bookings"}
```

Пример из PowerShell:

```powershell
curl.exe -u guest:guest123 http://localhost:8081/api/bookings/my
```

## Устойчивость к ошибкам

- Ввод проверяется на сервере (Bean Validation): при ошибке форма открывается снова с сообщениями
  у каждого поля, введённые данные сохраняются.
- Ошибки бронирования (занятый столик, прошедшее время, вне часов работы, вместимость) показываются
  сообщением на странице.
- Несуществующая страница или объект — страница ошибки 404, неверный адрес — 400, нет прав — 403,
  конфликт данных (удаление ресторана со столиками и т. п.) — 409, любая другая ошибка — 500;
  на каждой странице ошибки понятное описание и подсказка, что делать.

## Миграции базы данных (Flyway)

Схему БД создаёт и меняет только Flyway; Hibernate при старте лишь проверяет, что схема совпадает
с сущностями (`spring.jpa.hibernate.ddl-auto=validate`).

- `V1__init_schema.sql` — таблицы `users`, `restaurants`, `restaurant_tables`, `bookings`, `reviews`
  с ограничениями NOT NULL, UNIQUE, внешними ключами, CHECK для enum-полей и индексами
  (внешние ключи, `bookings.booking_date`, `bookings.status`).
- `V2__seed_data.sql` — начальные рестораны сети и их столики.
- `V3__remove_restaurant_3.sql` — удаление ресторана без названия («Ресторан 3») и зоны «Комната с PS5».

Применённые миграции записываются в таблицу `flyway_schema_history`, повторно они не выполняются.
**Чтобы изменить схему, добавьте новый файл** `V3__описание.sql` (уже применённые файлы менять нельзя —
Flyway сверяет контрольные суммы).

Если база была создана раньше, ещё без Flyway (через `ddl-auto=update`), в профиле `dev` она
автоматически отмечается версией 2 (`baseline-on-migrate`) — таблицы и рестораны не пересоздаются.
Индексы из V1 в такой старой базе не появятся; чтобы получить базу ровно по миграциям, создайте её заново.

## Логирование

- Каждый HTTP-запрос: `HTTP GET /restaurants -> 200 (12 мс)` (без статики и без строки запроса).
- Бизнес-события (`INFO`): регистрация, вход, создание/подтверждение/отклонение/отмена/завершение брони,
  изменения ресторанов, столиков, ролей, удаления, отзывы.
- Ожидаемые ошибки пользователя (`WARN`): неудачный вход, занятый столик, «не найдено» и т. п.
- Непредвиденные ошибки (`ERROR`) — со stack trace.
- Пароли не пишутся никогда; телефон и email маскируются (`***67`, `i***@mail.ru`).
- Профиль `dev`: консоль + `logs/restaurant.log`, ротация по дням и по 10 МБ, хранится 14 дней.
  Профиль `docker`: только stdout.

## Тесты и покрытие

```powershell
.\mvnw.cmd clean verify
```

Команда запускает все тесты, строит отчёт JaCoCo и **проверяет покрытие: не меньше 90% строк
и 90% ветвлений** — иначе сборка падает. Отчёт: `target/site/jacoco/index.html`.

Что проверяется:

- unit-тесты сервисов (Mockito): все проверки бронирования (прошлое время, конец раньше начала,
  часы работы, неактивный столик, вместимость, пересечение), все разрешённые и запрещённые переходы статусов;
- `@DataJpaTest` репозиториев, в том числе граничные случаи пересечения броней
  (касание по времени не считается пересечением, отменённые/отклонённые/завершённые брони не мешают);
- `@WebMvcTest` MVC- и REST-контроллеров: доступ анонима/GUEST/ADMIN, редиректы на вход, flash-сообщения,
  ошибки валидации, JSON-ответы и коды (в том числе 409 при удалении связанных объектов);
- обработчики ошибок, фильтр логирования, события входа, AppInitializer, конфигурация безопасности, Swagger;
- сквозной тест на настоящем PostgreSQL (Testcontainers + Flyway), через REST API: регистрация → вход → бронь →
  подтверждение администратором → завершение визита → отзыв.

Интеграционный тест с Testcontainers требует запущенного Docker; без Docker он пропускается,
а порог покрытия достигается за счёт остальных тестов.

Из подсчёта покрытия исключены только `RestaurantApplication` (метод `main`) и код,
сгенерированный Lombok (`lombok.config`: `lombok.addLombokGeneratedAnnotation = true`).
