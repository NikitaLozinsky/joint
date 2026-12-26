# Контракты: база, REST, WebSocket

Источник истины для реализации. Карточки в [tasks/](../../tasks/README.md) ссылаются на разделы этого файла.
Если код не может выполнить контракт, исполнитель останавливается и описывает противоречие;
контракт меняет владелец (или модель-архитектор), а не исполнитель по ходу дела.

После реализации раздела его содержание переносится в `docs/protocol.md` на английском (это
пользовательская документация протокола), а здесь остаётся ссылка.

## C0. Общие правила

- Тела запросов и ответов — JSON, поля со значением `null` не пишутся, неизвестные поля
  игнорируются. Времена — ISO-8601 UTC. Идентификаторы — целые.
- Типы полей DTO — только из списка решения D7. Каждый компонент записи имеет
  `@JsonProperty`.
- **«Нет поля» и `null` неразличимы.** В запросах частичного изменения (`PATCH`) отсутствие
  поля значит «не менять». Чтобы очистить строковое поле, клиент шлёт пустую строку `""`.
- Изменяющий запрос возвращает то же, что получат остальные по WebSocket (патч или сводку),
  чтобы у клиента был один путь обновления состояния.
- Чужой существующий объект → `forbidden`; несуществующий идентификатор → `not_found`
  (как сейчас для чатов). Тому, кто не вправе знать о существовании, всегда `forbidden`.
- Ограничения длины считаются в символах Java (`String.length()`), как сейчас у сообщений.

### Коды ошибок

Существующие: `bad_request` 400, `unauthorized` 401, `forbidden` 403, `not_found` 404,
`username_taken` 409, `internal_error` 500. Добавляются (каждый — вместе с текстами на двух
языках в `messages*.properties`, ключ `error.<код>`):

| Код | HTTP | Когда | Этап |
|-----|------|-------|------|
| `conflict` | 409 | действие невозможно в текущем состоянии (удаление непустой колонки) | 10 |
| `limit_reached` | 409 | превышен лимит количества (доски, колонки, карточки) | 10 |
| `rate_limited` | 429 | слишком много попыток входа; заголовок `Retry-After` | 11 |
| `registration_closed` | 403 | регистрация закрыта или нужен код приглашения | 14 |
| `too_large` | 413 | вложение больше лимита | 15 |

Клиент, получивший незнакомый код, показывает общий текст и английское `message` (так уже
работает `Messages.error`).

## C1. Возможности сервера (этап 7)

`GET /api/server` → `ServerInfo` с новыми необязательными полями:

```json
{ "name": "Lab 3", "protocolVersion": 3, "version": "0.2.0",
  "features": ["boards", "profiles"], "registration": "open",
  "serverId": "3f6c1c1e-6a0e-4d0b-9a3e-2f1f8c0f7b11" }
```

`features`: что сервер умеет (`boards`, `profiles`, `admin`, `attachments`, `git`).
`registration` (с этапа 14): `open` | `approval` | `invite` | `closed`; нет поля — `open`.
`serverId` (с карточки 17.1): постоянный идентификатор сервера (D21); нет поля — старый сервер.
В `ServerInfo` запись нормализует `features == null` в пустой список.
В `ProtocolConstants` — константы имён возможностей (класс `Features`).

## C2. Идемпотентность сообщений (этап 7, миграция V4)

```sql
ALTER TABLE messages ADD COLUMN client_id TEXT;
CREATE UNIQUE INDEX idx_messages_client_id ON messages (author_id, client_id)
    WHERE client_id IS NOT NULL;
```

- `client_id` = `Envelope.id` сообщения `chat.message` от клиента, если его длина 1..64;
  иначе `NULL` (сообщение принимается без защиты от повтора).
- Сервер, внутри той же упорядоченной секции, что и запись: ищет `(author_id, client_id)`.
  Нашёл в том же чате → **не сохраняет и не рассылает**, а шлёт этому соединению сохранённое
  сообщение и `ack`. Нашёл в другом чате → `bad_request`.
- Клиент: `ChatConnection.sendMessage(chatId, text, envelopeId)`; `Messenger` использует
  `Pending.localId` как идентификатор конверта и при `retry` шлёт тот же.

## C3. Профили и контакты (этап 12, миграция V7)

```sql
ALTER TABLE users ADD COLUMN display_name TEXT;            -- NULL: показывать username
ALTER TABLE users ADD COLUMN display_name_folded TEXT;     -- для поиска без учёта регистра
ALTER TABLE users ADD COLUMN about TEXT NOT NULL DEFAULT '';
CREATE TABLE contacts (
    owner_id   INTEGER NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    contact_id INTEGER NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at INTEGER NOT NULL,
    PRIMARY KEY (owner_id, contact_id)
) WITHOUT ROWID;
```

DTO (добавления необязательны для старых клиентов):
`UserSummary(username, role, displayName)`; `ChatMessagePayload` + `authorName`;
`UserProfile(username, displayName, about, role, createdAt, contact)`.
`ChatSummary.title` личного чата = отображаемое имя собеседника (или username); `peer`
остаётся username.

| Запрос | Кто | Что |
|--------|-----|-----|
| `PATCH /api/me` `{displayName?, about?}` | любой | `displayName` 1..64 после обрезки пробелов, `""` — убрать; `about` до 500; ответ `UserProfile`; своим соединениям `user.updated` |
| `GET /api/users/{username}` | не гость; гость — только про участников своих чатов | `UserProfile` |
| `GET /api/users?q=` | не гость (как сейчас) | поиск по username и `display_name_folded` |
| `GET /api/contacts` | любой | `[UserSummary]` по алфавиту |
| `PUT /api/contacts/{username}` | не гость | добавить; повтор ничего не меняет; `204` |
| `DELETE /api/contacts/{username}` | любой | убрать; `204` |

Хвосты групп (карточка 12.3): `PATCH /api/chats/{id}` `{title}`;
`DELETE /api/chats/{id}/members/{username}` (управляющий группой — любого, кроме владельца
группы; участник — себя; владелец группы сначала передаёт владение);
`PUT /api/chats/{id}/owner` `{username}`. Оставшимся — `chat.updated`; ушедшему — новое
сообщение `chat.removed` `{chatId}`, клиент убирает чат и его доски.

## C4. Доски (этап 10, миграция V5)

### C4.1 База

```sql
CREATE TABLE boards (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    chat_id    INTEGER NOT NULL REFERENCES chats (id) ON DELETE CASCADE,
    title      TEXT    NOT NULL,
    template   TEXT    NOT NULL,              -- kanban | scrum | waterfall | empty (справочно)
    version    INTEGER NOT NULL DEFAULT 1,    -- +1 при любом изменении доски, колонки, карточки
    created_by INTEGER NOT NULL REFERENCES users (id),
    created_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL
);
CREATE INDEX idx_boards_chat ON boards (chat_id);

CREATE TABLE board_columns (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    board_id INTEGER NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    title    TEXT    NOT NULL,
    position INTEGER NOT NULL,                -- плотно: 0..n-1
    done     INTEGER NOT NULL DEFAULT 0 CHECK (done IN (0, 1))  -- колонка «готово» для счётчиков
);
CREATE INDEX idx_board_columns_board ON board_columns (board_id, position);

CREATE TABLE cards (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    board_id    INTEGER NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    column_id   INTEGER NOT NULL REFERENCES board_columns (id),   -- без CASCADE: колонку с карточками не удаляют
    position    INTEGER NOT NULL,             -- шаг 1024, см. D5
    title       TEXT    NOT NULL,
    description TEXT    NOT NULL DEFAULT '',
    assignee_id INTEGER REFERENCES users (id) ON DELETE SET NULL,
    created_by  INTEGER NOT NULL REFERENCES users (id),
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL
);
CREATE INDEX idx_cards_column ON cards (column_id, position, id);
CREATE INDEX idx_cards_assignee ON cards (assignee_id);
```

### C4.2 DTO (`protocol/api`)

```java
record BoardSummary(long id, long chatId, String title, String template, long version,
                    int cardCount, int doneCount, Instant updatedAt)
record BoardColumn(long id, long boardId, String title, int position, boolean done)
record Card(long id, long boardId, long columnId, long position, String title, String description,
            String assignee, String createdBy, Instant createdAt, Instant updatedAt)
record Board(BoardSummary summary, List<BoardColumn> columns, List<Card> cards)
record BoardPatch(long boardId, long chatId, long version, String actor,
                  BoardSummary summary,          // всегда свежая; null только при deleted
                  boolean deleted, boolean resync,
                  List<BoardColumn> columns, List<Card> cards,        // изменённые и новые, целиком
                  List<Long> removedColumnIds, List<Long> removedCardIds)
record CardRef(Card card, String boardTitle, String columnTitle, boolean done)

record CreateBoardRequest(Long chatId, String title, String template, List<String> columns)
record UpdateBoardRequest(String title)
record CreateColumnRequest(String title, Boolean done)
record UpdateColumnRequest(String title, Boolean done)
record MoveColumnRequest(Long beforeColumnId)                 // null: в конец
record CreateCardRequest(Long columnId, String title, String description, String assignee)
record UpdateCardRequest(String title, String description, String assignee)   // assignee "" — снять
record MoveCardRequest(Long columnId, Long beforeCardId)      // beforeCardId null: в конец
```

Списки в записях нормализуются: `null` → пустой неизменяемый список (как в `ChatSummary`).
Шаблоны — в `protocol`, класс `BoardTemplates`: ключи колонок по шаблону
(`kanban`: todo, in_progress, done; `scrum`: backlog, todo, in_progress, review, done;
`waterfall`: requirements, design, implementation, verification, maintenance; `empty`: нет),
английские названия по умолчанию и признак `done` у последней колонки `kanban` и `scrum`.
Клиент передаёт локализованные названия в `columns`; без них сервер берёт английские.

### C4.3 Лимиты (`ProtocolConstants`)

Название доски и колонки 1..64; заголовок карточки 1..200; описание 0..4000; колонок на доске
≤ 20; карточек на доске ≤ 1000; досок в чате ≤ 20. Нарушение длины — `bad_request`,
количества — `limit_reached`.

### C4.4 REST

Все запросы требуют токен. «Читать» = участник чата доски. «Карточки» = участник и не гость.
«Управлять» = `Roles.canManageBoard(role, groupOwner)` (то же правило, что `canManageGroup`).

| Запрос | Право | Ответ |
|--------|-------|-------|
| `GET /api/boards` , `?chatId=` | читать | `[BoardSummary]`: доски всех чатов пользователя, новые изменения первыми |
| `GET /api/boards/{id}` | читать | `Board` |
| `POST /api/boards` `CreateBoardRequest` | управлять чатом `chatId` | `BoardPatch` (сводка и все колонки) |
| `PATCH /api/boards/{id}` `UpdateBoardRequest` | управлять | `BoardPatch` |
| `DELETE /api/boards/{id}` | управлять | `BoardPatch` с `deleted = true` |
| `POST /api/boards/{id}/columns` | управлять | `BoardPatch` |
| `PATCH /api/columns/{id}` | управлять | `BoardPatch` |
| `POST /api/columns/{id}/move` | управлять | `BoardPatch` (все колонки доски) |
| `DELETE /api/columns/{id}` | управлять | `BoardPatch`; колонка с карточками → `conflict` |
| `POST /api/boards/{id}/cards` | карточки | `BoardPatch`; новая карточка — в конец колонки |
| `PATCH /api/cards/{id}` | карточки | `BoardPatch` |
| `POST /api/cards/{id}/move` | карточки | `BoardPatch` |
| `DELETE /api/cards/{id}` | карточки | `BoardPatch` |
| `GET /api/cards?assignee=me` | любой | `[CardRef]`: мои карточки на всех досках, не в колонках `done` первыми |

Правила:
- `chatId` личного чата → `bad_request`.
- `assignee` — имя участника чата доски (в общем чате — любой пользователь); иначе `bad_request`.
- `MoveCardRequest.columnId` обязателен и принадлежит той же доске, иначе `bad_request`.
  `beforeCardId`, которого нет в целевой колонке, трактуется как «в конец» (D5).
- Перенос карточки на то же место — допустимый запрос; версия всё равно растёт на 1.

### C4.5 Событие WebSocket

Тип `board.changed`, сервер → клиент, payload `BoardChangedPayload(BoardPatch patch)`.
Получатели: все соединения всех участников чата доски, включая автора.
Если патч содержал бы больше 200 карточек (массовая перенумерация), сервер шлёт
`resync = true` с пустыми списками: клиент перечитывает доску.

### C4.6 Правило применения патча (клиент, `BoardStore`)

```
если доска открыта (загружена):
    patch.version <= board.version        → ничего не делать
    patch.deleted                          → убрать доску, сообщить интерфейсу
    patch.resync или patch.version != board.version + 1 → перечитать GET /api/boards/{id}
    иначе: заменить summary; колонки и карточки — вставить или заменить по id;
           убрать removedColumnIds (и их карточки) и removedCardIds; version = patch.version
в списке досок: заменить BoardSummary, если patch.version > известной; deleted → убрать
порядок показа: колонки по position; карточки по (position, id)
```

При потере доступа удалить доску и её карточки из кэша и сводки. Ответы на запросы,
начатые до смены сессии или удаления чата, не должны возвращать данные на экран.
После (пере)подключения: перечитать список досок и каждую открытую доску (после открытия
WebSocket, инвариант I3). При появлении или исчезновении чата — перечитать список досок.

### C4.7 Активность и сводка (10.5 и 10.6)

Сводка 10.5 использует BoardSummary и CardRef из C4.4, с фильтрацией по текущему членству.
Таблица и методы активности ниже относятся только к 10.6 (плановая V6).

```sql
CREATE TABLE board_activity (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    board_id   INTEGER NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    actor_id   INTEGER NOT NULL REFERENCES users (id),
    kind       TEXT    NOT NULL,   -- card.created | card.updated | card.moved | card.assigned | card.deleted
                                   -- column.created | column.updated | column.deleted | board.created | board.updated
    card_id    INTEGER,            -- без внешнего ключа: запись переживает удаление карточки
    card_title TEXT,
    detail     TEXT,               -- для card.moved: "Колонка A → Колонка B"; для card.assigned: имя
    created_at INTEGER NOT NULL
);
CREATE INDEX idx_board_activity_board ON board_activity (board_id, id);
```

`GET /api/boards/{id}/activity?before=&limit=` и `GET /api/activity?limit=` (по всем доскам
пользователя) → `[BoardActivity(id, boardId, boardTitle, actor, kind, cardId, cardTitle, detail, at)]`.
Запись активности делается в той же транзакции, что изменение (в `BoardService.change`).

## C5. Настройки сервера, регистрация, владелец (этап 14, миграция V8)

```sql
CREATE TABLE server_settings (
    key TEXT PRIMARY KEY, value TEXT NOT NULL,
    updated_at INTEGER NOT NULL, updated_by INTEGER REFERENCES users (id)
);
CREATE TABLE audit_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT, at INTEGER NOT NULL,
    actor_id INTEGER REFERENCES users (id),      -- NULL: сам сервер (мастер, запуск)
    action TEXT NOT NULL,                        -- role.changed | settings.changed | owner.transferred | invite.created | ...
    target TEXT, detail TEXT
);
CREATE TABLE invites (
    code_hash TEXT PRIMARY KEY,                  -- SHA-256 кода, как у токенов
    created_by INTEGER NOT NULL REFERENCES users (id), created_at INTEGER NOT NULL,
    expires_at INTEGER NOT NULL, max_uses INTEGER NOT NULL, uses INTEGER NOT NULL DEFAULT 0,
    role TEXT NOT NULL CHECK (role IN ('member', 'guest'))
);
```

Ключи настроек: `server-name`, `registration` (`open`|`approval`|`invite`|`closed`), `default-role`,
`max-upload-bytes`. Порядок источников — решение D14.

| Запрос | Кто | Что |
|--------|-----|-----|
| `GET /api/admin/settings` | владелец, администратор | `ServerSettings(serverName, registration, defaultRole, maxUploadBytes, locked)`; `locked` — ключи, заданные конфигурацией |
| `PUT /api/admin/settings` | владелец | меняет незаблокированные ключи; запись в `audit_log` |
| `POST /api/admin/invites` `{role, maxUses, hours}` | владелец, администратор | `Invite(code, expiresAt)`; код показывается один раз |
| `GET /api/admin/audit?before=&limit=` | владелец | `[AuditEntry(id, at, actor, action, target, detail)]` |
| `PUT /api/server/owner` `{username, password}` | владелец, с текущим паролем | роли меняются в одной транзакции (сначала понизить себя до `admin`, потом повысить: уникальный индекс на владельца) |

`AuthRequest` получает необязательное поле `invite`. Что происходит при регистрации в каждом
режиме — таблица в C9.2; отказ — `registration_closed`. Таблица `join_requests` (C9.2)
создаётся этой же миграцией V8. `ServerInfo.registration` позволяет
клиенту не показывать регистрацию.

Создание владельца: мастер передаёт имя и пароль в память процесса (в файл пароль не пишется);
без мастера — `JOINT_OWNER_USERNAME` и `JOINT_OWNER_PASSWORD` или `JOINT_OWNER_PASSWORD_FILE`;
срабатывает, только если в базе нет пользователей.

## C6. TLS и доверие (этап 11)

Сервер:

| Свойство | По умолчанию | Смысл |
|----------|--------------|-------|
| `joint.tls.enabled` | `true` (после этапа 11) | HTTPS и WSS на том же порту; `false` — тестовый режим |
| `<data-dir>/tls/joint.p12` | создаётся | ключ EC P-256 и сертификат на 10 лет; права `rw-------` |
| `server.ssl.*` | не заданы | заданы → Joint использует их и ничего не создаёт |

mDNS TXT получает `tls=1`. При старте сервер пишет в журнал отпечаток: краткий (C9.1) и
полный (64 шестнадцатеричных знака). Команда `java -jar joint-server.jar --print-fingerprint` печатает его и
выходит.

Клиент (`client-core`):

```java
interface TrustPolicy { void check(X509Certificate[] chain) throws CertificateException; }
// PinnedTrust(sha256Hex)  — принять только сертификат с этим отпечатком
// RecordingTrust()        — для пробы: принять, запомнить отпечаток и срок
record ProbeResult(boolean reachable, String scheme, String certSha256, Instant certNotAfter,
                   ServerInfo info, String failure)
```

Порядок пробы адреса без схемы: HTTPS с `RecordingTrust` и запрос `GET /api/server` (без
секретов) → если рукопожатие TLS не удалось из-за того, что сервер отвечает открытым текстом,
то HTTP; ошибка соединения (отказ, тайм-аут) второй попытки не вызывает.

Состояния сохранённого сервера и действия клиента:

| Сохранено | Сервер предъявил | Клиент |
|-----------|------------------|--------|
| нет отпечатка, схема неизвестна | TLS | показать отпечаток → подтверждение → сохранить |
| нет отпечатка | открытый HTTP | предупреждение «без шифрования, тестовый режим» → подтверждение → `scheme = http` |
| отпечаток A | A | подключиться молча |
| отпечаток A | B | стоп: «сертификат сервера изменился»; только явное «доверять новому» |
| отпечаток A | открытый HTTP | стоп: «сервер перестал шифровать»; без возможности продолжить |
| `scheme = http` | TLS | сообщить «сервер включил шифрование» → обычное первое подтверждение |

Токен отправляется только после прохождения этой таблицы (I8).

## C7. Вложения и Git (этап 15, миграция V9)

```sql
CREATE TABLE attachments (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    chat_id INTEGER NOT NULL REFERENCES chats (id) ON DELETE CASCADE,
    uploader_id INTEGER NOT NULL REFERENCES users (id),
    kind TEXT NOT NULL CHECK (kind IN ('file', 'git-bundle')),
    filename TEXT NOT NULL, size INTEGER NOT NULL, sha256 TEXT NOT NULL,
    meta TEXT,                                   -- до 2000 знаков, JSON от клиента, только для показа
    created_at INTEGER NOT NULL
);
ALTER TABLE messages ADD COLUMN attachment_id INTEGER REFERENCES attachments (id);
```

| Запрос | Что |
|--------|-----|
| `POST /api/chats/{id}/attachments?kind=&filename=` тело `application/octet-stream`, заголовок `Content-Length`, необязательный `X-Joint-Meta` | участник чата, который может в него писать; поток во временный файл, SHA-256 на лету, лимит `max-upload-bytes` (по умолчанию 50 МиБ) → `too_large`; ответ `Attachment(id, chatId, kind, filename, size, sha256, meta)` |
| `chat.message` с новым необязательным `attachmentId` | вложение того же чата, того же автора, ещё не привязанное, иначе `bad_request`; в рассылке сообщение несёт объект `attachment` |
| `GET /api/attachments/{id}` | участник чата; поток с `Content-Length` |

Имя файла — только текст для показа: сервер не строит из него путь (файл лежит под своим
SHA-256), клиент при сохранении берёт последний компонент и убирает разделители.
Непривязанные вложения старше суток удаляются.
`Transport` получает два потоковых метода (`upload`, `download` с пределом размера).

`meta` для `git-bundle`: `{"branch":"feature/x","head":"<sha1>","commits":3}`. Текст сообщения
составляет отправитель так, чтобы клиент без поддержки Git показал осмысленную строку.

## C8. Маяк: поиск сервера по UDP (карточка 17.1)

Решение D19. Порт — `ProtocolConstants.BEACON_PORT` (равен порту по умолчанию, D20).
Настройки сервера: `joint.beacon.enabled` (по умолчанию `true`), `joint.beacon.port`.
Тестовый `ServerProcess` выключает маяк; тесты маяка задают свой порт.

Датаграмма: ASCII-префикс `JOINT1 ` (с пробелом), затем JSON в UTF-8. Запрос — не длиннее
512 байт, ответ — 1024. Всё, что не разбирается, отбрасывается молча и без записи в журнал.

```
запрос  JOINT1 {"t":"probe","n":"9f1c2a7b03d4e685","id":"<serverId>"}      id необязателен
ответ   JOINT1 {"t":"here","n":"9f1c2a7b03d4e685","id":"<serverId>","name":"Lab 3",
                "port":27346,"tls":true,"fp":"Y2K17VBEXFJ0YCXB9GZH","proto":3,
                "version":"0.3.0","reg":"approval"}
```

`n` — 16 шестнадцатеричных знаков, случайные у каждого запроса. `fp` — краткий отпечаток
(C9.1) без дефисов; появляется вместе с TLS (карточка 17.3). `reg` — режим регистрации.

Сервер:
- отвечает на адрес и порт отправителя запроса; на запрос с чужим `id` не отвечает;
- отвечает только отправителям из подсетей своих интерфейсов и с адреса обратной петли;
- не чаще 5 ответов в секунду одному адресу и 100 в секунду всего; лишнее отбрасывает;
- сокет маяка привязан к адресу «любой» с разрешённым повторным использованием адреса;
- отказ привязки (порт занят) — предупреждение в журнале, сервер работает без маяка.

Клиент (`client-core`, классы на `java.net`, без платформенных API):
- общий порт не занимает; на каждый пригодный интерфейс — свой сокет с временным портом,
  привязанный к адресу интерфейса, широковещание разрешено;
- ступень 2: запрос на широковещательный адрес интерфейса и на `255.255.255.255`, трижды с
  шагом 300 мс;
- ступень 3 (обход): тот же запрос каждому адресу подсети, кроме своего. Только диапазоны
  `10/8`, `172.16/12`, `192.168/16`, `169.254/16`; префикс /23 и длиннее — вся подсеть, короче
  — /24 вокруг своего адреса; не больше 512 адресов на интерфейс; по 32 адреса каждые 50 мс;
  два прохода с паузой 700 мс;
- принимает ответ только со своим `n`; при обходе — только с адреса, которому писал;
- адрес сервера — адрес отправителя ответа, порт — поле `port` (1..65535);
- `name` перед показом: убрать управляющие и невидимые знаки, обрезать до 64;
- привязку сокета к сети задаёт вызывающий (`Consumer<DatagramSocket>`): так Android
  направляет пакеты в Wi-Fi (L10).

Результат поиска (заменяет список `ServerAddress` в `ServerDiscovery.Result`, прежний метод
`discover` остаётся):

```java
record DiscoveredServer(ServerAddress address, String serverId, String name, boolean tls,
                        String shortFingerprint, String registration, Set<String> foundBy)
// foundBy: "mdns", "probe", "sweep". Слияние: одинаковый serverId; без него — адрес и порт.
```

## C9. Приглашения, заявки, второе устройство

### C9.1 Краткий отпечаток (класс `Fingerprints` в `protocol`, карточка 11.1)

Первые 100 бит SHA-256 от DER-кодировки сертификата, старшие биты первыми, 20 знаков алфавита
Crockford `0123456789ABCDEFGHJKMNPQRSTVWXYZ`. Показ: четыре группы по пять через дефис.
Разбор: без учёта регистра; дефисы и пробелы пропускаются; `O` читается как `0`, `I` и `L` —
как `1`; иное — ошибка.

Контрольные значения (вход — 32 байта SHA-256 в шестнадцатеричном виде):

| SHA-256 | Краткий отпечаток |
|---------|-------------------|
| `000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f` | `000G4-0R40M-30E20-9185G` |
| `f0a613ed6eebe40f33ab4c3f17ec84ac3bb76c2f9e1c734a2942c7d6e6d165f4` | `Y2K17-VBEXF-J0YCX-B9GZH` |
| `ff…ff` (32 байта) | `ZZZZZ-ZZZZZ-ZZZZZ-ZZZZZ` |

Метод `matches(shortFingerprint, fullSha256Hex)` — единственный способ сравнения.

### C9.2 Режимы регистрации и заявки (карточки 14.1 и 17.4, миграция V8)

| Режим | Без приглашения | С действующим приглашением |
|-------|-----------------|----------------------------|
| `open` | `200`, роль по умолчанию | `200`, роль из приглашения |
| `approval` | `202`, создана заявка | `200`, роль из приглашения |
| `invite` | `registration_closed` | `200`, роль из приглашения |
| `closed` | `registration_closed` | `registration_closed` |

```sql
CREATE TABLE join_requests (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL COLLATE NOCASE,
    password_hash TEXT    NOT NULL,              -- очищается ('') после решения
    device        TEXT    NOT NULL DEFAULT '',   -- имя устройства от клиента, до 64, только для показа
    code          TEXT    NOT NULL,              -- 4 цифры, выдаёт сервер
    poll_hash     TEXT    NOT NULL,              -- SHA-256 токена ожидания, как у токенов сессий
    status        TEXT    NOT NULL CHECK (status IN ('pending', 'approved', 'rejected', 'expired')),
    created_at    INTEGER NOT NULL,
    decided_at    INTEGER,
    decided_by    INTEGER REFERENCES users (id)
);
CREATE UNIQUE INDEX idx_join_requests_pending ON join_requests (username) WHERE status = 'pending';
```

| Запрос | Кто | Что |
|--------|-----|-----|
| `POST /api/auth/register` в режиме `approval` без приглашения | любой | `202` и `JoinPending(requestId, pollToken, code, expiresAt)`. Имя занято пользователем или другой заявкой → `username_taken`. Ожидающих заявок уже 20 → `limit_reached`. Срок заявки — 24 часа |
| `POST /api/auth/join-status` `{requestId, pollToken}` | владелец токена ожидания | `JoinStatus(status)`; неверная пара → `not_found`. Клиент спрашивает не чаще раза в 3 с |
| `GET /api/admin/join-requests` | владелец, администратор | `[JoinRequest(id, username, device, code, createdAt)]`, только ожидающие |
| `POST /api/admin/join-requests/{id}/approve` `{role}` | владелец, администратор | `role` — `member` или `guest`. В одной транзакции: создать пользователя с сохранённым хэшем пароля, закрыть заявку, запись в `audit_log`. Повторное решение → `conflict` |
| `POST /api/admin/join-requests/{id}/reject` | владелец, администратор | закрыть заявку, запись в `audit_log` |

После `approved` клиент входит обычным `POST /api/auth/login` (пароль у него в памяти).
Вход под именем из ожидающей заявки — обычный `unauthorized`.
Право — `Roles.canApproveJoin(role)`. Новое сообщение WebSocket `join.requested`, сервер →
соединения владельца и администраторов: `JoinRequestedPayload(JoinRequest request, int pending)`.
`features` получает `join-requests`.

### C9.3 Приглашение (карточка 17.4)

Код приглашения: 16 знаков алфавита C9.1 (80 случайных бит), показ группами по четыре. Сервер
хранит SHA-256 кода (таблица `invites`, C5). `GET /api/admin/addresses` (владелец,
администратор) → `["192.0.2.10:27346", …]`: адреса интерфейсов сервера и значения настройки
`joint.public-addresses`.

Ссылка (класс `InviteLink` в `protocol`: разбор и запись, без сети):

```
joint://j?a=<узел:порт>[,<узел:порт>…]&f=<краткий отпечаток без дефисов>[&i=<код>][&d=<код>]
          [&t=0][&n=<имя>][&w=<сеть Wi-Fi>&wp=<пароль>]
```

- `a` — от 1 до 4 адресов. Узел: IPv4, имя DNS, имя `.onion`, глобальный IPv6 в квадратных
  скобках. Клиент ставит первым адрес, по которому подключён сам (если это не обратная петля).
- `f` обязателен, кроме `t=0` (сервер без TLS; клиент показывает предупреждение тестового режима).
- `i` — приглашение; `d` — код второго устройства (C9.4); вместе не встречаются.
- `n` — имя для показа до подключения, до 64 знаков, кодируется процентами; `w`, `wp` — P1.
- Порядок параметров при записи фиксирован (`a f i d t n w wp`), неизвестные параметры при
  разборе пропускаются, длина ссылки — до 512 знаков.
- Файл `*.joint`: текст UTF-8, первая строка — ссылка.

Клиент, открывший ссылку: пробует все адреса одновременно (тайм-аут 3 с), на каждом —
рукопожатие TLS с запоминающей политикой и `GET /api/server` без секретов; принимает первый,
где `Fingerprints.matches(f, …)`; сохраняет сервер с полным отпечатком и дальше работает по
C6 как со знакомым. Ни один адрес не совпал → ошибка «приглашение не подходит к серверу по
этому адресу», продолжить нельзя, ничего не сохраняется. Достижимых адресов нет → «сервер
недоступен» со ссылкой на диагностику.

QR-код: байтовый режим, уровень коррекции L для терминала и M для экрана; терминал — два
модуля на знак по высоте (полублоки), поле в два модуля, тёмные модули на светлом фоне
независимо от темы терминала.

### C9.4 Второе устройство (карточка 17.4b, P1)

`POST /api/me/device-links` → `DeviceLink(code, expiresAt)`: код как в C9.3, срок 2 минуты,
одноразовый, не больше трёх действующих на пользователя. `POST /api/auth/device-link`
`{code}` → `AuthResponse` того же пользователя; запись в `audit_log`.

## C10. Локальный хост: пространство в один щелчок (карточка 17.5)

Решение D24. Всё ниже — свойства и поведение `joint-server.jar`; десктоп ими только пользуется.

| Свойство или действие | Смысл |
|-----------------------|-------|
| `<data-dir>/server.lock` | исключительная блокировка файла на всё время работы. Не получена → выход с кодом 3 и текстом «уже запущен» |
| `joint.port-fallback=N` | порт занят → пробовать следующие N (десктоп задаёт 9); по умолчанию 0 |
| `joint.runtime-file=<путь>` | после готовности веб-сервера записать JSON (через временный файл и переименование): `{"pid","port","scheme","certSha256","serverId","name","version","startedAt"}`; удалить при штатной остановке |
| `joint.registration=<режим>` | начальное значение настройки при первом запуске (десктоп и мастер задают `approval`) |
| `JOINT_OWNER_USERNAME`, `JOINT_OWNER_PASSWORD_FILE` | создание владельца (C5); файл пароля сервер удаляет сразу после чтения |
| `POST /api/admin/shutdown` | только владелец и только с адреса обратной петли → `204`, затем штатная остановка; иначе `forbidden` |
| коды выхода | 0 — штатно; 2 — ошибка настройки; 3 — уже запущен; 4 — нет свободного порта |

Десктоп (класс `LocalHost` в `client-jvm`, без JavaFX):
- JAR сервера ищется так: свойство `joint.server.jar` → переменная `JOINT_SERVER_JAR` →
  каталог `server` рядом с каталогом приложения. Не найден — действие «Создать пространство»
  не показывается, вместо него объяснение.
- Java — та же, что у десктопа: `ProcessHandle.current().info().command()`, запасной путь —
  `java.home`. Память сервера `-Xmx256m`.
- Каталог данных — `server-data` в каталоге данных Joint (как у установщика); вывод сервера —
  в файл журнала в каталоге состояния; пароль — файлом с правами `rw-------`, не в командной
  строке и не в окружении.
- Готовность: появился файл состояния **и** `GET /api/server` на его порту вернул тот же
  `serverId`. Ожидание до 60 с; при неудаче — последние 20 строк журнала.
- Файл состояния есть, а процесс мёртв или отвечает другой сервер → файл считается устаревшим.
- Файл состояния доступен только пользователю ОС, как и его каталог. Для собственного
  сервера при первом запуске доверять отпечатку из такого файла только на loopback.
  Проверять TLS до передачи секретов. При конфликте с сохранённым отпечатком применять C6.
- Остановка — запросом `shutdown`; уничтожение процесса — только если запрос не ответил за 10 с
  и это всё ещё собственный дочерний процесс с подтверждённой идентичностью. Старый PID
  не даёт права посылать сигнал. При явном отказе или неопределённости — показать ошибку.

Экспорт и импорт пространства (карточка 17.10, P1): `--export <файл>` и `--import <файл>`
при остановленном сервере. Содержимое: копия базы (`VACUUM INTO`), `tls/`, `server-id`,
`blobs/`. Формат: заголовок `JOINTSPACE1`, соль, ключ PBKDF2-HMAC-SHA256 (не меньше 210 000
итераций), данные — блоками по 1 МиБ AES-256-GCM, у каждого блока свой счётчик в nonce, номер
блока и признак последнего — в дополнительных данных. Импорт в непустой каталог запрещён.
