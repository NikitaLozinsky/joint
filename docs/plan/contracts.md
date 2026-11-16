# Контракты: база, REST, WebSocket

Источник истины для реализации. Карточки в `stages.md` ссылаются на разделы этого файла.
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
  "features": ["boards", "profiles"], "registration": "open" }
```

`features`: что сервер умеет (`boards`, `profiles`, `admin`, `attachments`, `git`).
`registration` (с этапа 14): `open` | `invite` | `closed`; нет поля — `open`.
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

После (пере)подключения: перечитать список досок и каждую открытую доску (после открытия
WebSocket, инвариант I3). При появлении или исчезновении чата — перечитать список досок.

### C4.7 Активность и сводка (карточка 10.5, миграция V6)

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

Ключи настроек: `server-name`, `registration` (`open`|`invite`|`closed`), `default-role`,
`max-upload-bytes`. Порядок источников — решение D14.

| Запрос | Кто | Что |
|--------|-----|-----|
| `GET /api/admin/settings` | владелец, администратор | `ServerSettings(serverName, registration, defaultRole, maxUploadBytes, locked)`; `locked` — ключи, заданные конфигурацией |
| `PUT /api/admin/settings` | владелец | меняет незаблокированные ключи; запись в `audit_log` |
| `POST /api/admin/invites` `{role, maxUses, hours}` | владелец, администратор | `Invite(code, expiresAt)`; код показывается один раз |
| `GET /api/admin/audit?before=&limit=` | владелец | `[AuditEntry(id, at, actor, action, target, detail)]` |
| `PUT /api/server/owner` `{username, password}` | владелец, с текущим паролем | роли меняются в одной транзакции (сначала понизить себя до `admin`, потом повысить: уникальный индекс на владельца) |

`AuthRequest` получает необязательное поле `invite`. Регистрация при `closed`, либо при
`invite` без действующего кода → `registration_closed`. `ServerInfo.registration` позволяет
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

mDNS TXT получает `tls=1`. При старте сервер пишет в журнал отпечаток (64 шестнадцатеричных
знака группами по 4). Команда `java -jar joint-server.jar --print-fingerprint` печатает его и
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
