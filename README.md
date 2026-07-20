# Payment Gateway

Event-driven payment gateway на Java 17 и Spring Boot. Проект моделирует денежный перевод между аккаунтами через choreography-based Saga: `payment-service` принимает запрос на перевод и хранит состояние трансфера, `account-service` резервирует, зачисляет или возвращает деньги, а Kafka связывает сервисы через доменные события.

`notification-service` пока не реализован. По архитектуре он должен слушать финальные события `transfer.completed` и `transfer.failed` и отправлять email-уведомление о результате перевода.

## Реализовано

- `payment-service`:
  - REST API для создания и чтения переводов.
  - Таблица `transfers` со статусами `INITIATED`, `RESERVED`, `COMPLETED`, `FAILED`.
  - Transactional Outbox для публикации событий в Kafka.
  - Kafka listeners для событий от `account-service`.
  - Финализация саги через `transfer.completed` или `transfer.failed`.
  - Compensation trigger при ошибке зачисления.

- `account-service`:
  - REST API для пользователей и аккаунтов.
  - Таблицы `users`, `accounts`, `holds`.
  - Резервирование средств через hold.
  - Зачисление средств получателю.
  - Возврат зарезервированных средств при компенсации.
  - Transactional Outbox и идемпотентная обработка входящих событий.

- `common-events`:
  - Общие event DTO и enum'ы.
  - Единый список Kafka topics через `EventType`.

- Observability:
  - Prometheus scrape для Spring Actuator, node-exporter и Postgres exporters.
  - Grafana dashboards: Overview, HTTP, Kafka & Resilience.
  - Loki + Promtail для Docker logs.

## Технологии

- Java 17
- Spring Boot 3.5.9
- Spring Web, Spring Data JPA, Spring Kafka
- PostgreSQL 16
- Liquibase
- Apache Kafka через Confluent Kafka image
- Micrometer + Prometheus
- Grafana, Loki, Promtail
- Gradle
- Docker Compose

## Архитектура

```mermaid
flowchart LR
    Client[Client] -->|POST /api/transfers| Payment[payment-service]
    Client -->|users/accounts API| Account[account-service]

    Payment --> PaymentDB[(payment-service-db)]
    Account --> AccountDB[(account-service-db)]

    Payment -->|outbox poller| Kafka[(Kafka)]
    Account -->|outbox poller| Kafka

    Kafka -->|transfer.initiated| Account
    Kafka -->|funds.reserved| Payment
    Kafka -->|funds.reservation.failed| Payment
    Kafka -->|credit.requested| Account
    Kafka -->|funds.credited| Payment
    Kafka -->|credit.failed| Payment
    Kafka -->|funds.release.requested| Account
    Kafka -->|transfer.completed / transfer.failed| Notification[notification-service planned]

    Payment -->|/actuator/prometheus| Prometheus[Prometheus]
    Account -->|/actuator/prometheus| Prometheus
    Prometheus --> Grafana[Grafana]

    Payment -.docker logs.-> Promtail[Promtail]
    Account -.docker logs.-> Promtail
    Promtail --> Loki[Loki]
    Loki --> Grafana
```

## Saga Pattern

Сага начинается в `payment-service`, когда клиент вызывает:

```http
POST /api/transfers
```

`payment-service` создает запись `transfers` со статусом `INITIATED`, сохраняет событие `transfer.initiated` в свою `outbox_events`, а `OutboxPublisherService` публикует его в Kafka. Публикация отделена от бизнес-транзакции через Transactional Outbox: сначала данные и событие атомарно попадают в PostgreSQL, затем poller каждые 500 ms отправляет unpublished события в Kafka.

### Успешный сценарий

```mermaid
sequenceDiagram
    participant C as Client
    participant P as payment-service
    participant K as Kafka
    participant A as account-service

    C->>P: POST /api/transfers
    P->>P: save transfer INITIATED
    P->>P: save outbox transfer.initiated
    P->>K: transfer.initiated

    K->>A: transfer.initiated
    A->>A: check accounts and balance
    A->>A: subtract amount from sender
    A->>A: create hold ACTIVE
    A->>K: funds.reserved

    K->>P: funds.reserved
    P->>P: transfer status RESERVED
    P->>K: credit.requested

    K->>A: credit.requested
    A->>A: add amount to receiver
    A->>A: hold status CAPTURED
    A->>K: funds.credited

    K->>P: funds.credited
    P->>P: transfer status COMPLETED
    P->>K: transfer.completed
```

Итог: деньги списаны у отправителя, зачислены получателю, hold закрыт как `CAPTURED`, transfer завершен со статусом `COMPLETED`.

### Ошибка при резервировании

Если `account-service` не нашел аккаунт или на счете недостаточно средств, он публикует `funds.reservation.failed`.

```mermaid
sequenceDiagram
    participant P as payment-service
    participant K as Kafka
    participant A as account-service

    P->>K: transfer.initiated
    K->>A: transfer.initiated
    A->>A: account missing or insufficient balance
    A->>K: funds.reservation.failed
    K->>P: funds.reservation.failed
    P->>P: transfer status FAILED
    P->>K: transfer.failed
```

Компенсация здесь не нужна, потому что деньги не были зарезервированы.

### Ошибка при зачислении и compensation event

Если деньги уже зарезервированы, но зачисление получателю не удалось, `account-service` публикует `credit.failed`. После этого `payment-service` переводит transfer в `FAILED`, публикует финальное `transfer.failed` и дополнительно отправляет compensating event `funds.release.requested`.

```mermaid
sequenceDiagram
    participant P as payment-service
    participant K as Kafka
    participant A as account-service

    P->>K: credit.requested
    K->>A: credit.requested
    A->>A: cannot credit receiver
    A->>K: credit.failed

    K->>P: credit.failed
    P->>P: transfer status FAILED
    P->>K: funds.release.requested
    P->>K: transfer.failed

    K->>A: funds.release.requested
    A->>A: return hold amount to sender
    A->>A: hold status RELEASED
```

`funds.release.requested` является compensating event. Его задача - отменить уже выполненную локальную транзакцию резервирования: вернуть сумму отправителю и перевести hold в `RELEASED`.

## Kafka Topics

| Topic | Producer | Consumer | Назначение |
| --- | --- | --- | --- |
| `transfer.initiated` | payment-service | account-service | Начать резервирование средств |
| `funds.reserved` | account-service | payment-service | Средства успешно зарезервированы |
| `funds.reservation.failed` | account-service | payment-service | Резервирование не удалось |
| `credit.requested` | payment-service | account-service | Запросить зачисление получателю |
| `funds.credited` | account-service | payment-service | Средства успешно зачислены |
| `credit.failed` | account-service | payment-service | Зачисление не удалось |
| `funds.release.requested` | payment-service | account-service | Компенсация: вернуть резерв отправителю |
| `transfer.completed` | payment-service | notification-service planned | Финальный успешный статус |
| `transfer.failed` | payment-service | notification-service planned | Финальный неуспешный статус |
| `funds.released` | planned in events/topics | - | Topic объявлен, но отдельная публикация сейчас не реализована |

## Надежность обработки событий

### Transactional Outbox

В обоих сервисах есть таблица `outbox_events`:

- `event_id` - id доменного события.
- `event_type` - Kafka topic.
- `payload` - JSON события.
- `published` - признак успешной публикации.
- `retry_count` - количество неуспешных попыток.
- `published_at` - время публикации.

`OutboxPublisherService` выбирает до 50 unpublished событий, отправляет их в Kafka с key = `event_id`, после успешной отправки выставляет `published = true`. При ошибке увеличивает `retry_count` и пишет error log.

### Идемпотентные consumers

В обоих сервисах есть таблица `processed_events` с composite primary key:

```text
(event_id, consumer_name)
```

Каждый listener перед бизнес-логикой проверяет, был ли event уже обработан этим consumer. Если да, он пишет log о duplicate event, увеличивает метрику `events.duplicate.detected` и вручную подтверждает Kafka offset.

Kafka consumers используют manual ack:

- `enable.auto.commit=false`
- `AckMode.MANUAL_IMMEDIATE`
- `max.poll.records=50`
- `concurrency=3`

Kafka producers настроены на более надежную доставку:

- `acks=all`
- `retries=3`
- `enable.idempotence=true`
- `max.in.flight.requests.per.connection=5`

## REST API

### payment-service

Base URL: `http://localhost:8080`

```http
POST /api/transfers
Content-Type: application/json

{
  "fromAccountId": "00000000-0000-0000-0000-000000000001",
  "toAccountId": "00000000-0000-0000-0000-000000000002",
  "amount": 1000.00,
  "currency": "KZT"
}
```

Response: `202 Accepted`

```json
{
  "id": "generated-transfer-id",
  "status": "INITIATED"
}
```

```http
GET /api/transfers/{id}
```

### account-service

Base URL: `http://localhost:8081`

```http
POST /api/users
Content-Type: application/json

{
  "email": "user@example.com",
  "firstName": "User",
  "lastName": "Example"
}
```

```http
GET /api/users/{id}
```

```http
POST /api/accounts/{userId}
Content-Type: application/json

{
  "currency": "KZT"
}
```

```http
GET /api/accounts/{userId}/all
```

## Observability

### Метрики приложений

Оба сервиса экспортируют Actuator metrics через:

- `payment-service`: `http://localhost:8080/actuator/prometheus`
- `account-service`: `http://localhost:8081/actuator/prometheus`

Реализованные кастомные метрики:

| Micrometer name | Prometheus name | Где | Что показывает |
| --- | --- | --- | --- |
| `transfers.total` | `transfers_total` | payment-service | Количество завершенных и failed переводов, label `status`, для failed также `reason` |
| `transfer.duration` | `transfer_duration_seconds` | payment-service | End-to-end duration успешной саги от `createdAt` transfer до `COMPLETED` |
| `saga.compensation.triggered` | `saga_compensation_triggered_total` | payment-service | Количество запущенных компенсаций, label `reason` |
| `events.duplicate.detected` | `events_duplicate_detected_total` | оба сервиса | Количество повторных событий, label `consumer` |
| `outbox.unpublished.count` | `outbox_unpublished_count` | оба сервиса | Текущее количество unpublished outbox events |

Также автоматически доступны стандартные Spring/Micrometer метрики:

- `http_server_requests_seconds_*` - latency, count, status, uri, method.
- `jvm_memory_used_bytes`, JVM GC/thread/classloader metrics.
- `hikaricp_connections_*` - состояние connection pool.
- Kafka producer/consumer metrics через `MicrometerProducerListener` и `MicrometerConsumerListener`.

### Инфраструктурные метрики

Prometheus дополнительно собирает:

- `node-exporter:9100` - CPU, memory и host-level metrics.
- `payment-service-db-exporter:9187` - PostgreSQL метрики payment DB.
- `account-service-db-exporter:9187` внутри Docker network, наружу проброшен порт `9188` - PostgreSQL метрики account DB.

В `observability/prometheus.yml` также есть scrape target для `notification-service:8082`, но сам сервис пока не добавлен в `compose.yaml`.

### Grafana

Grafana доступна на:

```text
http://localhost:3000
login: admin
password: admin
```

Provisioned dashboards:

- `Payment Gateway - Overview`
  - transfers per second by status
  - success rate
  - compensation rate
  - saga duration p50/p95/p99
  - HTTP p95 by service
  - duplicate events
  - JVM heap
  - HikariCP active connections
  - node CPU/memory

- `Payment Gateway - HTTP`
  - requests per second by status
  - 4xx/5xx error rate
  - request count by endpoint
  - p95 latency by endpoint
  - p50/p95/p99 overall latency
  - slowest endpoints

- `Payment Gateway - Kafka & Resilience`
  - unpublished outbox events
  - Kafka consumer lag
  - consumer consumed records rate
  - producer send rate
  - producer send errors
  - Postgres active connections
  - Postgres commit/rollback rate

Некоторые панели в этом dashboard подготовлены под будущую instrumentation, например `outbox_publish_retry_total` и Resilience4j circuit breaker metrics. В текущем коде эти custom counters/circuit breakers еще не зарегистрированы.

### Логи

Логи собираются Promtail из Docker containers и отправляются в Loki. Promtail добавляет labels:

- `container`
- `service`
- `level`
- `app`

Для `payment-service`, `account-service` и будущего `notification-service` настроен parsing стандартной Spring Boot log-строки.

В коде сейчас логируются:

- raw Kafka message перед deserialization;
- полученное доменное событие;
- пропуск duplicate event;
- ошибка обработки Kafka event;
- ошибка публикации outbox event с номером attempt.

Loki доступен Grafana как datasource `Loki`.

## Запуск

`payment-service` и `account-service` подключают `common-events` через Gradle composite build:

```groovy
includeBuild("../common-events")
```

Поэтому отдельная публикация `common-events` в локальный Maven repository не нужна.

Сборка сервисов:

```powershell
cd ..\\payment-service
..\\gradlew.bat clean build

cd ..\\account-service
..\\gradlew.bat clean build
```

Запуск всей инфраструктуры:

```powershell
cd ..
docker compose up --build
```

Полезные URL:

- payment-service: `http://localhost:8080`
- account-service: `http://localhost:8081`
- Kafka UI: `http://localhost:8090`
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000`
- Loki: `http://localhost:3100`

## Текущее состояние notification-service

Сервис уведомлений пока не реализован. Планируемое поведение:

1. Слушать `transfer.completed` и `transfer.failed`.
2. Получать финальный статус transfer.
3. Формировать email пользователю.
4. Отправлять уведомление о результате перевода.
5. Экспортировать свои `/actuator/prometheus` метрики на порту `8082`.

Когда сервис будет добавлен, нужно также добавить его в `compose.yaml` и оставить существующий Prometheus target `notification-service:8082`.
