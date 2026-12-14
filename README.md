# Автоматизация туристического агентства

Курсовой проект по дисциплине «Программирование на языке Java».
Настольное приложение (Java 21, Swing, JDBC, H2) для работы сотрудников турагентства:
база туров (страна, отель, даты, стоимость), клиенты, журнал оформленных путёвок и договоров с клиентами.

## Возможности

| Раздел | Что умеет |
|---|---|
| **Туры** | Каталог туров: страна, отель, даты, цена, свободные места. Поиск и фильтры (страна, отель/город, период заезда, диапазон цен, «только со свободными местами»), сортировка, постраничный вывод — всё на уровне SQL. Администратор: добавление, изменение, удаление туров и справочников стран/отелей |
| **Клиенты** | Добавление, изменение, удаление, поиск по ФИО / телефону / паспорту |
| **Журнал путёвок** | Оформление путёвки на тур, оплата, отмена; фильтры по клиенту, статусу, дате; экспорт журнала в CSV |
| **Договоры** | Договор создаётся автоматически вместе с путёвкой (`CT-2026-000001`), подписывается при оплате, расторгается при отмене; экспорт договора в CSV |
| **Отчёты** (админ) | Продажи по странам, эффективность менеджеров, выручка по месяцам; экспорт в CSV |
| **Пользователи** (админ) | Создание учётных записей сотрудников |
| **Фоновая задача** | Раз в минуту: автоотмена путёвок, не оплаченных за 48 часов; перевод прошедших туров и оплаченных путёвок в «Завершён» |

### Бизнес-правила

* Статусы путёвки: `NEW → PAID → COMPLETED`, отмена (`CANCELLED`) возможна из `NEW` и `PAID`. Недопустимые переходы запрещены (`BookingStatus.canTransitionTo`).
* При оформлении места в туре списываются, при отмене — возвращаются. Нельзя оформить больше мест, чем свободно; нельзя бронировать начавшийся/отменённый тур; у клиента не может быть двух действующих путёвок на один тур.
* Тарификация (`DefaultPricingService`, `BigDecimal`): скидка 5 % для групп от 4 человек, скидка 3 % при бронировании за 60+ дней до начала; скидки суммируются.
* Права: **ADMIN** — всё; **MANAGER** — клиенты, оформление/оплата/отмена путёвок, просмотр туров и договоров. Проверки выполняются в сервисах (`AccessGuard`), а не в интерфейсе.

## Архитектура

```
ui (Swing)  ──►  service (интерфейсы + impl)  ──►  dao (интерфейсы)  ──►  dao.jdbc (чистый JDBC)  ──►  H2
                        │                                                   │
                        └──────────────  model (record, enum) / dto  ◄──────┘
```

* `travelagency.ui` — окна и панели Swing; **не** импортируют `java.sql.*`; данные получают в виде `record`-DTO. Тяжёлые операции выполняются в `SwingWorker` (`BackgroundRunner`).
* `travelagency.service` — бизнес-логика, валидация, права, транзакции. Интерфейсы в `service`, реализации в `service.impl`.
* `travelagency.dao` — интерфейсы DAO, `TransactionRunner`, `DaoContext`; `travelagency.dao.jdbc` — реализации на `PreparedStatement`; общий JDBC-код вынесен в `JdbcSupport`.
* **Внедрение зависимостей — вручную**, в одной точке: `AppContext` (создаётся из `Main`). Глобального изменяемого состояния нет.
* **Транзакции**: `JdbcTransactionRunner` — `setAutoCommit(false)` → `commit()` / `rollback()`, в `finally` автокоммит восстанавливается. В транзакциях: оформление путёвки (тур + путёвка + договор), оплата (путёвка + договор), отмена (тур + путёвка + договор), изменение тура.
* **Защита от гонки данных**: `ReentrantLock` на каждый тур в `BookingServiceImpl` + `SELECT … FOR UPDATE` строки тура в БД.
* **Инженерный модуль**: `SelectQueryBuilder` — динамический конструктор параметризованных SELECT с необязательными фильтрами, белым списком столбцов сортировки и пагинацией `LIMIT/OFFSET`.

## База данных

H2 в **файловом** режиме (папка `data/`). При первом запуске приложение само выполняет `src/main/resources/db/schema.sql` и `data.sql` («чистый старт»).

```mermaid
erDiagram
    COUNTRIES ||--o{ HOTELS : "1 : N"
    HOTELS ||--o{ TOURS : "1 : N"
    TOURS ||--o{ BOOKINGS : "1 : N"
    CLIENTS ||--o{ BOOKINGS : "1 : N"
    USERS ||--o{ BOOKINGS : "оформил"
    BOOKINGS ||--|| CONTRACTS : "1 : 1"
    USERS { bigint id PK
            varchar username UK
            varchar role
            varchar password_hash
            varchar password_salt }
    CLIENTS { bigint id PK
              varchar full_name
              varchar passport_number UK
              varchar phone
              varchar email }
    COUNTRIES { bigint id PK
                varchar name UK
                varchar iso_code UK }
    HOTELS { bigint id PK
             bigint country_id FK
             varchar name
             varchar city
             int stars }
    TOURS { bigint id PK
            bigint hotel_id FK
            date start_date
            date end_date
            decimal price
            int seats_total
            int seats_available
            varchar status }
    BOOKINGS { bigint id PK
               bigint tour_id FK
               bigint client_id FK
               bigint manager_id FK
               int persons_count
               decimal discount_percent
               decimal total_price
               varchar status
               timestamp created_at
               timestamp paid_at }
    CONTRACTS { bigint id PK
                bigint booking_id FK
                varchar contract_number UK
                decimal amount
                varchar status
                date signed_date }
```

Все таблицы в 3НФ, связи 1:N (договор — 1:1 с путёвкой), внешние ключи, `CHECK`-ограничения на статусы, цены и места.

## Сборка и запуск

Нужно: **JDK 21** и IntelliJ IDEA (Maven встроен в IDEA). Интернет нужен один раз — чтобы Maven скачал драйвер H2 и JUnit.

1. Откройте IntelliJ IDEA → `File → Open…` → выберите файл `pom.xml` проекта → `Open as Project`.
2. `File → Project Structure → Project → SDK` — выберите JDK 21 (если его нет: `Download JDK…` → версия 21). Language level — 21.
3. Дождитесь загрузки зависимостей Maven (панель справа → значок обновления, если не началось само).
4. Скопируйте `config.properties.example` в `config.properties` (в проекте он уже есть; файл в `.gitignore`).
5. Запустите класс `travelagency.Main` (ПКМ по файлу → `Run 'Main.main()'`).
   Из терминала: `mvn compile exec:java`.
6. Тесты: ПКМ по папке `src/test/java` → `Run 'All Tests'`, либо `mvn test`.

Рабочая папка запуска должна быть корнем проекта (по умолчанию в IDEA так и есть): там создаются `data/` (файл БД) и `logs/` (журнал с ротацией).
Чтобы сбросить данные к начальным — остановите программу и удалите файлы из папки `data/`.

## Тестовые учётные записи

| Роль | Логин | Пароль |
|---|---|---|
| Администратор | `admin` | `admin123` |
| Менеджер | `manager1` | `manager123` |
| Менеджер | `manager2` | `manager123` |

Пароли в БД хранятся как PBKDF2WithHmacSHA256-хеш с уникальной солью.

## Конфигурация (`config.properties`)

| Параметр | Значение по умолчанию | Назначение |
|---|---|---|
| `db.url` | `jdbc:h2:file:./data/travel-agency` | путь к файлу БД (относительный) |
| `db.user` / `db.password` | `sa` / пусто | учётные данные БД |
| `booking.unpaid-ttl-hours` | `48` | срок оплаты путёвки до автоотмены |
| `scheduler.period-seconds` | `60` | период фоновой задачи |
| `log.directory` | `logs` | каталог журналов |

## Тесты

JUnit 5, ручные заглушки `InMemoryDatabase` (реализует все DAO и `TransactionRunner` с откатом к снимку). Покрыто: тарификация, хеширование паролей, статусная модель, конструктор запросов, вход и права, валидация клиентов и туров, оформление/оплата/отмена путёвок, откат транзакции при сбое, автоотмена и автозавершение, конкурентное бронирование (16 потоков на 5 мест — продано ровно 5), права на отчёты.

## Структура проекта

```
src/main/java/travelagency
├── Main.java, AppContext.java          точка входа и сборка зависимостей
├── config/                             AppConfig (config.properties)
├── model/                              record-сущности и enum-статусы
├── dto/                                record-DTO, критерии поиска, Page
├── exception/                          иерархия исключений
├── security/                           PasswordHasher, UserSession, AccessGuard
├── validation/                         Validators
├── dao/  dao/jdbc/  dao/jdbc/query/    интерфейсы DAO, JDBC-реализации, SelectQueryBuilder
├── service/  service/impl/  export/    интерфейсы, реализации, CSV-экспорт
├── scheduler/                          MaintenanceScheduler
├── util/                               AppLogging, CsvWriter, Money
└── ui/  ui/panel/  ui/support/         Swing-интерфейс
src/main/resources/db/                  schema.sql, data.sql
src/test/java/travelagency/             тесты и заглушки
```

## Использование ИИ

> Этот раздел требуется по ТЗ. **Заполните его честно и своими словами**, ниже — исходная отметка.

* Инструмент: **Claude (Anthropic)**.
* Задачи: подготовка исходной версии проекта по ТЗ (проектирование слоёв, схема БД, SQL, код сервисов/DAO/интерфейса, модульные тесты, README и черновик пояснительной записки).
* Моя работа: *(допишите: что вы изучили, разобрали построчно, проверили, запустили, изменили или добавили сами; какие решения приняли; какие правки вносили)*.
