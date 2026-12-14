# Шпаргалка к защите (разбор проекта)

Цель — чтобы вы могли объяснить любую строку и внести правку за 10–15 минут без подсказок.
Сначала пройдите проект в таком порядке (так же удобно делать коммиты — по одному на шаг):

1. `schema.sql`, `data.sql` → таблицы, ключи, ограничения.
2. `model/` и `dto/` → что такое `record`, зачем отдельные DTO.
3. `exception/`, `validation/` → иерархия исключений, regex-проверки.
4. `dao/` (интерфейсы) → `dao/jdbc/JdbcSupport`, `Jdbc*Dao`, `SelectQueryBuilder`.
5. `JdbcTransactionRunner`, `DatabaseInitializer`.
6. `security/`, `service/impl/` → права, тарификация, `BookingServiceImpl`.
7. `scheduler/`, `AppContext`, `Main`.
8. `ui/` → панели, `BackgroundRunner`.
9. `src/test` → как работают заглушки `InMemoryDatabase`.

## Главные сценарии — что происходит по шагам

**Оформление путёвки** (`BookingServiceImpl.create`)
1. Проверка роли и числа туристов (1–10).
2. `ReentrantLock` на тур (внутри приложения).
3. `TransactionRunner.execute` → `setAutoCommit(false)`.
4. `SELECT … FOR UPDATE` строки тура (блокировка в БД).
5. Проверки: статус тура, дата начала в будущем, хватает мест, клиент существует, нет дубля.
6. Расчёт цены (`PricingService`), `UPDATE` свободных мест, `INSERT` путёвки, `INSERT` договора.
7. `commit()`; при исключении — `rollback()`; в `finally` — `setAutoCommit(true)`.

**Поиск туров**: `TourSearchCriteria` → `JdbcTourDao.search` → `SelectQueryBuilder` собирает `WHERE … ORDER BY … LIMIT ? OFFSET ?`; значения идут только через `?`; столбец сортировки — только из белого списка.

**Чистый старт**: `DatabaseInitializer` → выполняет `schema.sql` (`CREATE TABLE IF NOT EXISTS`) → если в `users` 0 строк → `data.sql`.

## Вероятные вопросы

* Чем `PreparedStatement` лучше `Statement`? (защита от SQL-инъекций, параметры, кэш плана)
* Что делает `try-with-resources` и в каком порядке закрываются ресурсы?
* Что такое транзакция, ACID? Зачем `rollback()` и `setAutoCommit(true)` в `finally`?
* Что делает `SELECT … FOR UPDATE`? Зачем ещё и `ReentrantLock`?
* Почему деньги в `BigDecimal`, а не `double`? Зачем `RoundingMode.HALF_UP`?
* Зачем соль и почему PBKDF2, а не просто SHA-256? Почему сравнение через `MessageDigest.isEqual`?
* Почему интерфейс не знает про `java.sql`? Что такое DTO?
* Как защищён `ORDER BY` от инъекции? (белый список в `TourSortField` и `SelectQueryBuilder.orderBy`)
* Чем `record` отличается от класса? Почему сущности неизменяемые?
* Как работает `SwingWorker` и почему нельзя ходить в БД из потока EDT?
* Зачем `ScheduledExecutorService`, что будет, если задача бросит исключение? (поймано в `runSafely`)
* Что такое `JOIN`, `GROUP BY`, `HAVING`? Чем `HAVING` отличается от `WHERE`?
* 1НФ/2НФ/3НФ — почему схема в 3НФ?

## Тренировочные правки (как на защите, 10–15 минут)

1. **Новое правило скидки**: скидка 10 % для групп от 8 человек → `DefaultPricingService` + тест.
2. **Новое поле клиента** `birth_date` → `schema.sql` (+ удалить `data/`), `Client`, `ClientForm`, `JdbcClientDao`, `ClientServiceImpl` (валидация: не из будущего), `ClientPanel`.
3. **Новый статус** путёвки `REFUNDED` (возврат после оплаты) → `BookingStatus`, `CHECK` в `schema.sql`, переход `PAID → REFUNDED`, кнопка в `BookingPanel`.
4. **Новое правило валидации**: максимальная длительность тура 30 дней → `TourServiceImpl.validateCommon` + тест.
5. **Новый критерий фильтра**: фильтр туров по числу звёзд отеля → `TourSearchCriteria`, `JdbcTourDao.search` (одна строка `whereIfPresent`), `TourPanel`.
6. **Новый отчёт** «Популярные отели» → запрос в `JdbcAnalyticsDao`, строка DTO, ветка в `AnalyticsServiceImpl`, значение в `ReportType`.
7. **Изменить срок автоотмены** — только `config.properties`; объясните, где он читается.

## Про историю разработки

ТЗ требует 10–15 осмысленных коммитов. Делайте их **по мере реального прохождения проекта** (по пунктам списка выше: «изучил DAO, запустил, написал тест — коммит»), а не одним коммитом перед защитой.
