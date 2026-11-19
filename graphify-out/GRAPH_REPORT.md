# Graph Report - wt-scroll  (2026-11-20)

## Corpus Check
- 205 files · ~132,370 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 11 file(s) not represented in the graph (top: (none) 5, .properties 5, .css 1)

## Summary
- 2961 nodes · 9930 edges · 98 communities (69 shown, 29 thin omitted)
- Extraction: 87% EXTRACTED · 13% INFERRED · 0% AMBIGUOUS · INFERRED: 1295 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `30c50583`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)
- Подключение без настройки (docs/plan/connectivity.md)
- JointDesktopApp
- README Joint
- Контракты: база, REST, WebSocket (docs/plan/contracts.md)
- Подводные камни (docs/plan/pitfalls.md)
- Status (после этапа 6)
- ChatMessagePayload
- План работ Joint: как им пользоваться (docs/plan/README.md)
- Canvas
- ClientStore
- UserSummary
- PlainClient.java
- ChatService
- Messenger
- ChatView
- docs/testing.md
- MessageType
- ScreenClient.java
- Messages
- .get
- TokenService
- JdkTransport
- AuthService
- RolesTest
- MainView
- docs/protocol.md
- WebSocketChannel
- ServerDiscovery
- MainView.java
- MulticastSelfTest
- com.googlecode.lanterna.input.KeyStroke
- docs/quickstart-linux.md
- ClientConnection
- VirtualScreen
- ServerAddress
- JointApi
- MdnsAdvertiser
- DatabaseConfig.java
- RecordingListener
- docs/mdns-docker-check.md
- AuthResponse
- ApiError
- RolePermissionTest
- ChatRepository
- ChatSummary
- Disconnect
- Override
- Карточка 10.3 Доски в десктопе (P0, сложность средняя, риск средний)
- LanAddresses
- MessagesTest
- steps
- JsonCodec
- .connect
- ServerView
- Envelope
- BuildInfo
- Ui
- Connection
- Override
- Override
- Logo
- UserSheet
- Этапы и карточки задач (docs/plan/stages.md)
- RoleConfigurationTest
- org.junit.jupiter.api.Test
- joint
- GoldenFilesTest
- lan-sim.sh
- users
- Focus
- project-map.py
- 🗺️ Карта проекта Joint
- Branding.java
- ChatListener
- ServerView
- Terminal
- Row
- list
- PeopleSheet
- ServerProcess
- joint-server.sh
- StringConverter<>
- mdns-host-check.sh
- iteration-build.sh
- install.sh
- uninstall.sh
- GitOutput
- ProtocolDocTest

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 133 edges
2. `Messenger` - 129 edges
3. `Этапы и карточки задач (docs/plan/stages.md)` - 120 edges
4. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
5. `ServerAddress` - 112 edges
6. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
7. `ChatSummary` - 91 edges
8. `Подключение без настройки (docs/plan/connectivity.md)` - 90 edges
9. `MainView` - 75 edges
10. `Status (после этапа 6)` - 74 edges

## Surprising Connections (you probably didn't know these)
- `Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack` --references--> `Messenger`  [EXTRACTED]
  docs/protocol.md → client-core/src/main/java/org/milk13/joint/client/core/Messenger.java
- `Одно состояние клиента для всех UI (Messenger)` --references--> `Messenger`  [EXTRACTED]
  README.md → client-core/src/main/java/org/milk13/joint/client/core/Messenger.java
- `Уровень 6. UI: ./gradlew :client-desktop:guiTest — JavaFX без дисплея (Monocle), -Pjoint.gui.display для окон; скриншоты` --references--> `DesktopUiTest`  [EXTRACTED]
  docs/testing.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
- `Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080` --references--> `ClientStore`  [EXTRACTED]
  docs/quickstart-linux.md → client-jvm/src/main/java/org/milk13/joint/client/jvm/ClientStore.java
- `Клиенты тестов: временный -Djoint.configDir / JOINT_CONFIG_DIR и --lang en — реальная сессия ~/.config/joint не трогается` --references--> `ClientStore`  [EXTRACTED]
  docs/testing.md → client-jvm/src/main/java/org/milk13/joint/client/jvm/ClientStore.java

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Три ступени поиска + приглашение (mDNS, широковещательный зонд, обход адресов)** — docs_plan_connectivity_tier_mdns, docs_plan_connectivity_tier_broadcast, docs_plan_connectivity_tier_sweep, docs_plan_connectivity_tier_invite, docs_plan_stages_card_17_1 [EXTRACTED 1.00]
- **Цепочка P0 подключения без настройки: маяк → следование → приглашения → пространство в один щелчок** — docs_plan_stages_card_17_1, docs_plan_stages_card_17_3, docs_plan_stages_card_17_4, docs_plan_stages_card_17_5, docs_plan_stages_card_11_2, docs_plan_stages_card_14_1 [EXTRACTED 1.00]
- **Цикл исполнитель → проверяющий → слияние** — docs_plan_readme_executor_prompt, docs_plan_readme_reviewer_prompt, docs_plan_readme_reviewer_checklist, docs_plan_readme_definition_of_done, docs_plan_readme_wf_merge [EXTRACTED 1.00]
- **Типы WebSocket-сообщений в общем конверте** — docs_protocol_envelope, docs_protocol_ws_auth, docs_protocol_ws_chat_message, docs_protocol_ws_chat_updated, docs_protocol_ws_user_updated, docs_protocol_ws_ack, docs_protocol_ws_error [EXTRACTED 1.00]
- **Поток изменения доски: BoardService.change → board.changed → BoardStore** — docs_plan_architecture_board_service_change, docs_plan_contracts_c4_5, docs_plan_contracts_c4_6, docs_plan_contracts_board_patch_dto, docs_plan_architecture_boardstore [INFERRED 0.85]
- **Путь Android: сборка шаблона → модуль в общей сборке → один экран → полный клиент** — docs_plan_stages_card_8_1, docs_plan_stages_card_8_3, docs_plan_stages_card_8_4, docs_plan_stages_card_8_5, docs_plan_stages_stage_13, docs_plan_stages_card_17_7 [INFERRED 0.85]
- **Диагностика mDNS-обнаружения** — docs_mdns_docker_check_tool_tui_discover, docs_mdns_docker_check_multicast_self_test, docs_mdns_docker_check_mdns_host_check_script, docs_testing_level4_mdns, docs_mdns_docker_check_dev_machine_status [INFERRED 0.85]
- **Проверка прав ролей на сервере и её тесты** — docs_protocol_permission_matrix, docs_protocol_role_change_rules, docs_testing_chat_permission_test, docs_testing_role_permission_test, docs_testing_role_mutation_table [INFERRED 0.85]
- **Граница общего кода с Android** — agents_граница_общего_кода, readme_android_api26, docs_platforms_правило_общий_код, client_core_src_main_java_org_milk13_joint_client_core_transport_transport_transport [INFERRED 0.85]
- **Цепочка доверия: отпечаток TLS, краткий отпечаток, приглашение, следование за адресом** — docs_plan_architecture_d11, docs_plan_architecture_d21, docs_plan_architecture_d22, docs_plan_contracts_c9_1, docs_plan_contracts_c9_3, docs_plan_contracts_trust_state_table [INFERRED 0.85]

## Communities (98 total, 29 thin omitted)

### Community 0 - "Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)"
Cohesion: 0.05
Nodes (54): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, ClientStore v2: серверы и аккаунты (+46 more)

### Community 1 - "Подключение без настройки (docs/plan/connectivity.md)"
Cohesion: 0.04
Nodes (98): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, StartScreen, Класс Fingerprints в protocol (C9), Миграция V8 — настройки, журнал, приглашения, заявки, UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, UDP-маяк: запрос-ответ широковещательно и обход подсети; сервер сам не рассылает, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим), Блокировка каталога данных: второй сервер на тех же данных не стартует (+90 more)

### Community 2 - "JointDesktopApp"
Cohesion: 0.09
Nodes (5): JointDesktopApp, MainView.Exit, DesktopUiTest, Collecting, PulseWatch

### Community 3 - "README Joint"
Cohesion: 0.03
Nodes (55): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Android-шаблон отдельно в jointandroid; цель — модуль client-android (+47 more)

### Community 4 - "Контракты: база, REST, WebSocket (docs/plan/contracts.md)"
Cohesion: 0.04
Nodes (79): Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, BoardService.change: права → транзакция (изменение + version+1 + активность) → board.changed, BoardStore (планируемый класс client-core), Ссылка joint://j?… и QR-код (ZXing core); подтверждение отпечатка не спрашивается, Миграция V9 — вложения, Порт занят — следующие девять; константы в ProtocolConstants, Режимы регистрации open/invite/closed (позже approval), роль новых, лимиты — в server_settings (+71 more)

### Community 5 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.05
Nodes (84): ConnectionRegistry (connect, disconnect, sendToUser, sendToUsers, ordered), A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код], A3: Модуль Android ломает сборку без SDK, A4: 2 files found with path 'META-INF/…' при сборке APK (+76 more)

### Community 6 - "Status (после этапа 6)"
Cohesion: 0.07
Nodes (50): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, Общие модули — только Android API 26 (animal-sniffer), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, TUI полноэкранный — ScreenClientTest, tmux, TUI строчный режим (--plain, Windows) — TuiProcessTest (+42 more)

### Community 8 - "План работ Joint: как им пользоваться (docs/plan/README.md)"
Cohesion: 0.06
Nodes (36): Порядок блокировок: сначала транзакция целиком, потом раздача, Миграция V5 — доски, N5: «Быстрое решение» через глобальные свойства JVM (trustStore, proxyHost), Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Калибровка моделей на карточке 7.1 в отдельных ветках, Форма отчёта по карточке (сделано, проверки PASS/FAIL/SKIP, мутационная проверка, отступления, не проверено), Чистота: нет посторонних файлов, секретов в журналах, процессов, Логика в client-core, интерфейс тонкий (+28 more)

### Community 9 - "Canvas"
Cohesion: 0.12
Nodes (3): Canvas, Area, Paint

### Community 10 - "ClientStore"
Cohesion: 0.12
Nodes (5): ClientStore, SavedServer, SavedSession, Settings, ClientStoreTest

### Community 11 - "UserSummary"
Cohesion: 0.09
Nodes (8): CreateChatRequest, ReadRequest, RoleRequest, UserSummary, AckPayload, AuthPayload, ErrorPayload, UserUpdatedPayload

### Community 12 - "PlainClient.java"
Cohesion: 0.09
Nodes (7): ApiException, GET /api/server — имя и версия протокола сервера, Версионирование: аддитивные изменения сохраняют версию, несовместимые — повышают; версия в TXT mDNS и /api/server, ServerInfo, ChatKinds, ProtocolConstants, ServerInfoController

### Community 13 - "ChatService"
Cohesion: 0.14
Nodes (3): User, ChatException, ChatService

### Community 14 - "Messenger"
Cohesion: 0.07
Nodes (10): Messenger, Events, History, Listener, Pending, Request, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST, MessengerIntegrationTest (+2 more)

### Community 15 - "ChatView"
Cohesion: 0.06
Nodes (10): State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT, ChatView, ScreenClient (+2 more)

### Community 16 - "docs/testing.md"
Cohesion: 0.08
Nodes (21): HintsTest, Опыт для диплома: матрица «условие сети × способ» в пространствах имён (lan-sim.sh), Таблица прав: кто что может (отказ — forbidden и ничего не меняется), ChatPermissionTest: эксперимент «доступ без прав» — код ошибки и неизменность БД, ./gradlew build = уровни 1+2+3; то, что запускает CI на Linux и Windows, Симуляция LAN в своих user/net/PID namespaces — при завершении ядро всё убирает, Требования: util-linux, iproute2, непривилегированные user namespaces (linux-hardened их отключает), scripts/lan-sim.sh: server 10.77.0.1, alice 10.77.0.2, bob 10.77.0.3 на мосту br0 (+13 more)

### Community 17 - "MessageType"
Cohesion: 0.19
Nodes (9): PR1: Новый тип сообщения добавлен не везде, MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED (+1 more)

### Community 19 - "Messages"
Cohesion: 0.08
Nodes (10): Conversation, Line, Messages, Bubbles, Row, Segment, Cells, Layout (+2 more)

### Community 20 - ".get"
Cohesion: 0.11
Nodes (6): PlainClient, Events, Outcome, LOG_IN_AGAIN, QUIT, Session

### Community 21 - "TokenService"
Cohesion: 0.06
Nodes (7): S6: Новый путь без токена или вне /api/**, Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, SecurityConfig

### Community 22 - "JdkTransport"
Cohesion: 0.22
Nodes (15): HeartbeatTimeoutException, Transport, JdkTransport, Условие замены JdkTransport: контрактные тесты, ChatConnectionTest, integrationTest, TuiProcessTest, guiTest, lanSimulation, Цена OkHttp: Kotlin stdlib и Okio (~3 МБ), перенос тонкостей завершающего события и ping, Запасной путь D8: JdkTransport на десктопе, OkHttp на Android, SOCKS на десктопе не поддерживается, N1: HttpClient без .proxy(...) и OkHttp используют системный прокси [код + знание], N10: Ping OkHttp: один параметр, обрыв за 1–2 интервала [знание] (+7 more)

### Community 23 - "AuthService"
Cohesion: 0.10
Nodes (9): DB8: Подстановка пользовательского текста в LIKE, Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), PUT /api/users/{name}/role — смена роли пользователя, AuthService, UserController, UserRepository, StoredUser (+1 more)

### Community 24 - "RolesTest"
Cohesion: 0.20
Nodes (3): Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, RolePermissionTest: 4×4×4 комбинаций смены ролей против таблицы 13 разрешённых изменений, RolesTest

### Community 26 - "docs/protocol.md"
Cohesion: 0.06
Nodes (37): ChatConnection, После реализации раздел переносится в docs/protocol.md на английском, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт (+29 more)

### Community 27 - "WebSocketChannel"
Cohesion: 0.09
Nodes (6): WebSocketChannel, Listener, Channel, ListenerAdapter, Link, Messenger.Listener

### Community 28 - "ServerDiscovery"
Cohesion: 0.20
Nodes (11): ServerDiscovery, InterfaceReport, Result, ServerDiscoveryTest, JointTui, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId (+3 more)

### Community 29 - "MainView.java"
Cohesion: 0.10
Nodes (3): LoginView, SettingsSheet, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет

### Community 30 - "MulticastSelfTest"
Cohesion: 0.17
Nodes (8): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED

### Community 31 - "com.googlecode.lanterna.input.KeyStroke"
Cohesion: 0.05
Nodes (12): ConfirmDialog, Dialog, GroupDialog, HelpDialog, Keys, LineEditor, PeopleDialog, UserPicker (+4 more)

### Community 32 - "docs/quickstart-linux.md"
Cohesion: 0.07
Nodes (26): ./gradlew buildAndInstall: сборка, все тесты, установка, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect (+18 more)

### Community 33 - "ClientConnection"
Cohesion: 0.16
Nodes (3): ChatWebSocketHandler, ClientConnection, Outgoing

### Community 35 - "ServerAddress"
Cohesion: 0.12
Nodes (5): AuthClient, ServerAddress, LoginView, Запасной путь 1: ручной адрес host[:port] (реализован), AuthApiTest

### Community 36 - "JointApi"
Cohesion: 0.15
Nodes (4): JointApi, HttpResult, DB5: Тест миграции строит старую базу копированием файла, MigrationTest

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.10
Nodes (11): Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, Ступень 1: mDNS (JmDNS, _joint._tcp), N8: mDNS принят за надёжный или доверенный [было], Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, mDNS-сервис _joint._tcp.local. (TXT version, ws; порт 8080), joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), mDNS: только IPv4; виртуальные интерфейсы тоже объявляются, MdnsAdvertiser использует waitForAnnounced из impl JmDNS (+3 more)

### Community 38 - "DatabaseConfig.java"
Cohesion: 0.09
Nodes (4): Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), DatabaseConfig, WebSocketConfig, SmallSendBuffer

### Community 39 - "RecordingListener"
Cohesion: 0.13
Nodes (5): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatIntegrationTest, RecordingListener, RestartPersistenceTest, SlowReceiverTest

### Community 41 - "docs/mdns-docker-check.md"
Cohesion: 0.09
Nodes (20): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает (+12 more)

### Community 42 - "AuthResponse"
Cohesion: 0.17
Nodes (7): GET /api/me — пользователь токена и его текущая роль (проверка сессии при переподключении), POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, POST /api/auth/register — регистрация (201), возвращает токен, AuthRequest, AuthResponse, AuthController

### Community 43 - "ApiError"
Cohesion: 0.15
Nodes (6): S5: Новое исключение сервиса превращается в 500, Карточка 7.3 Возможности сервера и общее исключение (P0, сложность низкая, риск низкий), JointException(code, message) (планируется), ApiError, AuthException, RestErrorHandler

### Community 44 - "RolePermissionTest"
Cohesion: 0.14
Nodes (4): S3: Тест прав проверяет только код ответа, ChatPermissionTest, RolePermissionTest, TestUser

### Community 45 - "ChatRepository"
Cohesion: 0.14
Nodes (4): Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, ChatRepository, Chat, Member

### Community 47 - "Disconnect"
Cohesion: 0.13
Nodes (7): Disconnect, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 48 - "Override"
Cohesion: 0.07
Nodes (6): ModifiedKeys, Handler, OutputStream, QuietTerminal, SessionEvents, ModifiedKeysTest

### Community 49 - "Карточка 10.3 Доски в десктопе (P0, сложность средняя, риск средний)"
Cohesion: 0.22
Nodes (14): Именованные цвета -joint-* в CSS и Compose, значения в docs/design.md, Каркас: узкая панель разделов слева + содержимое; MainView делится по пакетам, Раздел ловушек: Интерфейс, U1: Переименован id элемента — DesktopUiTest падает или перестаёт проверять, U10: Снимки экрана сделаны, но никто не посмотрел, U3: Изменение интерфейса из чужого потока, U4: Класс стиля совпал со встроенным JavaFX [было: .sheet], U5: Эмодзи в JavaFX квадратами или одноцветно (+6 more)

### Community 50 - "LanAddresses"
Cohesion: 0.21
Nodes (5): LanAddresses, LanAddress, Scan, LanAddresses существует дважды (server и client-core), LanAddresses

### Community 51 - "MessagesTest"
Cohesion: 0.29
Nodes (4): MessagesTest, Чтение .properties как UTF-8 через Properties.load(Reader), без ResourceBundle.Control, A11: ResourceBundle на Android читает .properties не как UTF-8 [знание], Карточка 7.5 Модуль client-texts (P0, сложность низкая, риск низкий)

### Community 52 - "steps"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 53 - "JsonCodec"
Cohesion: 0.12
Nodes (3): Протокол Joint, версия 3, Соглашения REST: JSON UTF-8, null-поля опускаются, неизвестные поля игнорируются, время ISO-8601 UTC, JsonCodec

### Community 55 - "ServerView"
Cohesion: 0.19
Nodes (3): ServerView, Entry, ServerProblem

### Community 56 - "Envelope"
Cohesion: 0.21
Nodes (4): ChatConnectionTest, IgnoringListener, Envelope, JsonCodecTest

### Community 57 - "BuildInfo"
Cohesion: 0.10
Nodes (10): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+2 more)

### Community 58 - "Ui"
Cohesion: 0.15
Nodes (4): Background, ChatCell, StartScreen, Ui

### Community 59 - "Connection"
Cohesion: 0.14
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 63 - "UserSheet"
Cohesion: 0.21
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.03
Nodes (113): Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Миграция V4 — идемпотентность сообщений, Миграция V6 — активность досок, Миграция V7 — профили и контакты, Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), C2. Идемпотентность сообщений (этап 7, миграция V4), C3. Профили и контакты (этап 12, миграция V7), C4.7 Активность и сводка: board_activity, GET /api/boards/{id}/activity, /api/activity (+105 more)

### Community 67 - "joint"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 70 - "lan-sim.sh"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "users"
Cohesion: 0.23
Nodes (13): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+5 more)

### Community 72 - "Focus"
Cohesion: 0.50
Nodes (4): Focus, CHATS, HISTORY, INPUT

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 81 - "Terminal"
Cohesion: 0.19
Nodes (5): Terminal, TerminalTest, U8: Текст другого пользователя управляет терминалом [было], Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 84 - "Row"
Cohesion: 0.14
Nodes (3): MessageCell, Row, EarlierMessagesTest

### Community 86 - "list"
Cohesion: 0.07
Nodes (6): Delivery, DELIVERED, FAILED, SENDING, Words, Roles

### Community 87 - "PeopleSheet"
Cohesion: 0.18
Nodes (3): PeopleSheet, PersonCell, StringConverter<>

### Community 89 - "ServerProcess"
Cohesion: 0.08
Nodes (12): DesktopLauncher, ServerProcess, ScreenClientTest, Messenger.Listener, TuiProcess, TuiProcessTest, joint.beacon.enabled, joint.beacon.port; ProtocolConstants.BEACON_PORT; ServerProcess выключает маяк, L9: Тесты поднимают много серверов — общий порт маяка (+4 more)

### Community 92 - "joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 96 - "mdns-host-check.sh"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.18
Nodes (3): git(), GitOutput, Params

## Knowledge Gaps
- **115 isolated node(s):** `CLOSED`, `SERVER_STOPPED`, `CONNECTION_LOST`, `NO_ANSWER`, `REJECTED` (+110 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 401 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **29 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)`, `Подключение без настройки (docs/plan/connectivity.md)`, `README Joint`, `Подводные камни (docs/plan/pitfalls.md)`, `Status (после этапа 6)`, `ChatMessagePayload`, `План работ Joint: как им пользоваться (docs/plan/README.md)`, `PlainClient.java`, `ChatView`, `MessageType`, `ScreenClient.java`, `Messages`, `.get`, `JdkTransport`, `MainView`, `docs/protocol.md`, `MainView.java`, `ServerAddress`, `JointApi`, `DesktopUiTest.java`, `ApiError`, `ChatRepository`, `ChatSummary`, `Disconnect`, `Override`, `UserSheet`, `Этапы и карточки задач (docs/plan/stages.md)`, `list`, `ServerProcess`?**
  _High betweenness centrality (0.132) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CLOSED`, `SERVER_STOPPED`, `CONNECTION_LOST` to the rest of the system?**
  _115 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` be split into smaller, more focused modules?**
  _Cohesion score 0.04859335038363171 - nodes in this community are weakly interconnected._
- **Why does `ServerAddress` connect `ServerAddress` to `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)`, `JointDesktopApp`, `README Joint`, `ChatMessagePayload`, `ClientStore`, `PlainClient.java`, `Messenger`, `ChatView`, `ScreenClient.java`, `Messages`, `.get`, `MainView`, `ServerDiscovery`, `MainView.java`, `JointApi`, `RecordingListener`, `DesktopUiTest.java`, `RolePermissionTest`, `ServerView`, `Envelope`, `BuildInfo`, `Ui`, `Connection`, `RoleConfigurationTest`, `org.junit.jupiter.api.Test`, `ServerView`, `list`, `PeopleSheet`, `ServerProcess`?**
  _High betweenness centrality (0.071) - this node is a cross-community bridge._
- **Should `Подключение без настройки (docs/plan/connectivity.md)` be split into smaller, more focused modules?**
  _Cohesion score 0.03827519379844961 - nodes in this community are weakly interconnected._
- **Why does `ScreenClient` connect `ChatView` to `VirtualScreen`, `ServerAddress`, `Canvas`, `ClientStore`, `Messenger`, `Override`, `Карточка 10.3 Доски в десктопе (P0, сложность средняя, риск средний)`, `ScreenClient.java`, `Messages`, `.get`, `docs/testing.md`, `JdkTransport`, `ServerView`, `BuildInfo`, `com.googlecode.lanterna.input.KeyStroke`?**
  _High betweenness centrality (0.059) - this node is a cross-community bridge._