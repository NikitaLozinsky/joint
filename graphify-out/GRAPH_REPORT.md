# Graph Report - joint  (2026-11-20)

## Corpus Check
- 220 files · ~155,986 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 13 file(s) not represented in the graph (top: .properties 5, (none) 4, .ttf 3)

## Summary
- 3436 nodes · 11556 edges · 123 communities (84 shown, 39 thin omitted)
- Extraction: 85% EXTRACTED · 15% INFERRED · 0% AMBIGUOUS · INFERRED: 1684 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Graph Freshness
- Built from commit: `b5882e4b`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- VPN, прокси и маршруты
- Подключение без настройки (D19–D25)
- DesktopUiTest
- AGENTS.md: контекст для агента
- Доски задач: решения и контракты
- Подводные камни (docs/plan/pitfalls.md)
- Честное состояние и чаты
- Серверные тесты и ошибки API
- План работ Joint: как им пользоваться (docs/plan/README.md)
- TUI: отрисовка Canvas
- ClientStore
- UserSummary
- com.googlecode.lanterna.input.KeyStroke
- Пользователи и история
- Messenger
- .get
- docs/testing.md
- server
- Messages
- TUI: построчный клиент
- client-core
- list
- AuthService
- ScreenClient
- Десктоп: MainView
- docs/protocol.md
- WebSocketChannel
- Roadmap: next stages towards the thesis
- Десктоп: окна и листы
- ServerDiscovery
- com.googlecode.lanterna.input.KeyStroke
- Установка и быстрый старт Linux
- Серверный WebSocket
- ChatController.java
- Joint mDNS host check (отчёт о хосте)
- JointApi
- MdnsAdvertiser
- UserService
- CI: Qodana
- LineEditor
- JdkTransport.java
- org.junit.jupiter.api.Test
- ApiError
- RolePermissionTest
- RecordingListener
- TokenService
- ServerView
- Override
- README Joint
- Отчёт этапа 4 и ревью
- Profile
- CI: сборка
- JsonCodec
- GoldenFilesTest
- Roles
- .open
- ConnectionProblem
- Ui
- Тестовый WebSocket-сервер
- PeopleDialog
- ServerAddress
- VirtualScreen
- Purpose
- Этапы и карточки задач (docs/plan/stages.md)
- MessageType
- ChatApiTest
- application.yml
- CLAUDE.md: контекст для агента
- ScreenClientTest
- Симуляция LAN
- Схема БД V1
- Cells
- MessengerIntegrationTest
- project-map.py
- 🗺️ Карта проекта Joint
- Branding
- .accounts
- BuildInfo
- Terminal
- Десктоп: выбор сервера
- Envelope
- TokenService
- Row
- Override
- org.junit.jupiter.api.Test
- .updateItem
- WebSocketConfig.java
- .submit
- Listener
- ChatApiTest
- Скрипт joint-server.sh
- qodana.yaml
- ChatPermissionTest
- Disconnect
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- GitOutput
- .AccountsView
- .connect
- ClientStoreTest.java
- Outcome
- design.md
- javafx.scene.Node
- ProtocolDocTest
- ChatSummary
- Focus
- Words

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
3. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
4. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
5. `Messenger` - 101 edges
6. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
7. `ServerAddress` - 95 edges
8. `ClientStore` - 91 edges
9. `Status (после этапа 6)` - 85 edges
10. `server` - 82 edges

## Surprising Connections (you probably didn't know these)
- `guiTest: PASS, брендинг сохранился` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE3_LOCAL_VERIFICATION_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
- `guiTest без дисплея: PASS, 2 сценария, 15 снимков` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE5_ROLES_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
- `DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE5_ROLES_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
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
- **Путь Android: шаблон, общий код, риски, первая веха** — docs_platforms_android_шаблон, docs_platforms_android_из_общего, docs_platforms_риск_records_jackson, docs_platforms_первая_веха_android, module_client_android [INFERRED 0.85]
- **Поток изменения доски: BoardService.change → board.changed → BoardStore** — docs_plan_architecture_board_service_change, docs_plan_contracts_c4_5, docs_plan_contracts_c4_6, docs_plan_contracts_board_patch_dto, docs_plan_architecture_boardstore [INFERRED 0.85]
- **Путь Android: сборка шаблона → модуль в общей сборке → один экран → полный клиент** — docs_plan_stages_card_8_1, docs_plan_stages_card_8_3, docs_plan_stages_card_8_4, docs_plan_stages_card_8_5, docs_plan_stages_stage_13, docs_plan_stages_card_17_7 [INFERRED 0.85]
- **Диагностика mDNS-обнаружения** — docs_mdns_docker_check_tool_tui_discover, docs_mdns_docker_check_multicast_self_test, docs_mdns_docker_check_mdns_host_check_script, docs_testing_level4_mdns, docs_mdns_docker_check_dev_machine_status [INFERRED 0.85]
- **Свидетельства отказа mDNS на хосте** — stage2_local_verification_2026_11_15_issue_mdns_host_fail, stage3_local_verification_2026_11_15_multicast_self_test, stage4_chats_2026_11_15_mdns_observations, mdns_host_report_20261115_061122_diagnosis_packet_filter, review_report_2026_11_15_finding_p1_mdns [INFERRED 0.85]
- **P0 плана → состояние в roadmap → этап плана** — план_вкр_v2_автономная_система_для_команд_разработчиков_p0_mvp, docs_roadmap_p0_состояние, docs_status_doc, docs_plan_stages_doc [INFERRED 0.85]
- **Проверки «тесты прав умеют падать»** — stage4_chats_2026_11_15_check_permission_mutation, stage5_roles_2026_11_15_check_role_mutation, server_src_test_java_org_milk13_joint_server_chatpermissiontest_chatpermissiontest, server_src_test_java_org_milk13_joint_server_rolepermissiontest_rolepermissiontest [INFERRED 0.85]
- **Проверка прав ролей на сервере и её тесты** — docs_protocol_permission_matrix, docs_protocol_role_change_rules, docs_testing_chat_permission_test, docs_testing_role_permission_test, docs_testing_role_mutation_table [INFERRED 0.85]
- **Граница общего кода с Android** — agents_граница_общего_кода, readme_android_api26, docs_platforms_правило_общий_код, client_core_src_main_java_org_milk13_joint_client_core_transport_transport_transport [INFERRED 0.85]
- **Отсутствие TLS как сквозной риск** — review_report_2026_11_15_finding_p1_no_tls, stage4_chats_2026_11_15_risk_no_tls, stage5_roles_2026_11_15_limit_no_tls [INFERRED 0.85]
- **Цепочка доверия: отпечаток TLS, краткий отпечаток, приглашение, следование за адресом** — docs_plan_architecture_d11, docs_plan_architecture_d21, docs_plan_architecture_d22, docs_plan_contracts_c9_1, docs_plan_contracts_c9_3, docs_plan_contracts_trust_state_table [INFERRED 0.85]

## Communities (123 total, 39 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.05
Nodes (45): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать, BoardService.change: права → транзакция (изменение + version+1 + активность) → board.changed (+37 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (80): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, ServerProcess, Порт занят — следующие девять; константы в ProtocolConstants, UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Этап 17 своих миграций не добавляет (server-id — файл, заявки в V8), UDP-маяк: запрос-ответ широковещательно и обход подсети; сервер сам не рассылает, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим) (+72 more)

### Community 2 - "DesktopUiTest"
Cohesion: 0.05
Nodes (9): JointDesktopApp, AccountsView.Choice, MainView.Exit, DesktopUiTest, Collecting, PulseWatch, TickingClock, TuiProcess (+1 more)

### Community 3 - "AGENTS.md: контекст для агента"
Cohesion: 0.05
Nodes (30): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Чтение .properties как UTF-8 через Properties.load(Reader), без ResourceBundle.Control, A11: ResourceBundle на Android читает .properties не как UTF-8 [знание] (+22 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.03
Nodes (98): Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Поле ServerInfo.features (boards, profiles, tls, attachments, git, admin), «Первый зарегистрировавшийся — владелец» только для разработки, с предупреждением, Миграция V6 — активность досок, Миграция V7 — профили и контакты, PROTOCOL_VERSION остаётся 3 (+90 more)

### Community 5 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.11
Nodes (46): Сценарий: «Создать сеть» → точка Joint-XXXX → QR с сетью, паролем и приглашением; обычный QR Wi-Fi для гостя без приложения, Уровень D: общей сети нет — создать/найти/войти в сеть на Android, Linux, Windows, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код], A3: Модуль Android ломает сборку без SDK (+38 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (67): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Общие модули — только Android API 26 (animal-sniffer), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, TUI полноэкранный — ScreenClientTest, tmux (+59 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.09
Nodes (8): ApiException, JdkTransport, ChatKinds, ErrorCodes, AuthApiTest, RestartPersistenceTest, SlowReceiverTest, SmallSendBuffer

### Community 8 - "План работ Joint: как им пользоваться (docs/plan/README.md)"
Cohesion: 0.12
Nodes (28): Калибровка моделей на карточке 7.1 в отдельных ветках, Форма отчёта по карточке (сделано, проверки PASS/FAIL/SKIP, мутационная проверка, отступления, не проверено), Чистота: нет посторонних файлов, секретов в журналах, процессов, Логика в client-core, интерфейс тонкий, Проверка: пути, поля, коды ошибок, лимиты буквально как в contracts.md, Отчёт честен: каждое PASS подтверждено выводом, Порядок и блокировки: транзакция, потом раздача; нет ввода-вывода под блокировкой (I4, S1), Миграция новая, с тестом обновления старой базы; применённые не тронуты (+20 more)

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.11
Nodes (4): AccountsView, Canvas, Area, Paint

### Community 10 - "ClientStore"
Cohesion: 0.14
Nodes (8): ClientStore, AccountsFile, LegacyServer, LegacySession, LegacySettings, SavedAccount, SavedServer, ServersFile

### Community 11 - "UserSummary"
Cohesion: 0.10
Nodes (15): AuthRequest, CreateChatRequest, ReadRequest, RoleRequest, ServerInfo, UserSummary, AuthPayload, ChatMessagePayload (+7 more)

### Community 13 - "Пользователи и история"
Cohesion: 0.10
Nodes (8): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, User, ChatException, ChatRepository, Chat, Member, ChatService

### Community 14 - "Messenger"
Cohesion: 0.17
Nodes (7): Messenger, Conversation, History, Pending, Карточка 7.4b Досылка после обрыва (P1, сложность средняя, риск средний), Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 16 - "docs/testing.md"
Cohesion: 0.05
Nodes (38): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает, Docker Desktop (Windows/macOS): контейнеры в VM, обнаружение не ожидается; работает ручной адрес с -p (+30 more)

### Community 17 - "server"
Cohesion: 0.05
Nodes (96): Текущее устройство модулей (коммит d9f64aa), C9.1 Краткий отпечаток (Fingerprints): 100 бит, Crockford, 4 группы по 5, matches(), Контрольные значения краткого отпечатка, B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], B2: Версия зависимости «из памяти» не существует, B4: Общий модуль использует API, которого нет на Android 8, B5: Новый тест с сервером попал в test или не запускается, B7: Правка скриптов сборки вносит устаревшие вызовы (+88 more)

### Community 19 - "Messages"
Cohesion: 0.14
Nodes (6): Line, Messages, Bubbles, Row, Segment, BubblesTest

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.14
Nodes (3): PlainClient, Events, Session

### Community 21 - "client-core"
Cohesion: 0.06
Nodes (49): BoardStore (планируемый класс client-core), ConnectionDiagnostics (планируемый класс client-core), direct: прокси явно выключен; сбой маршрута без перехода на другой, Route (планируемый класс client-core), Целевая картина модулей: client-texts, client-okhttp, client-android, packaging/docker, TrustPolicy (планируемый класс client-core), VPN — это адрес сервера внутри VPN и ручной ввод; mDNS через VPN не ожидается, Создание Wi-Fi — P1; через интернет — VPN-адрес или Tor через socks5; NAT/DHT/libp2p не делаем (+41 more)

### Community 22 - "list"
Cohesion: 0.06
Nodes (6): Delivery, DELIVERED, FAILED, SENDING, ProtocolConstants, Roles

### Community 23 - "AuthService"
Cohesion: 0.10
Nodes (7): POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, AuthResponse, AuthController, AuthService, UserRepository, StoredUser

### Community 24 - "ScreenClient"
Cohesion: 0.09
Nodes (6): ScreenClient, Toast, UserPicker, View, Клавиши TUI: Tab, ↑/↓, Enter, Ctrl+N, Ctrl+G, Ctrl+A, Ctrl+P, F2 язык, F1 справка, Ctrl+L выход, Esc, Полноэкранный TUI: список чатов слева, чат справа, поле ввода, строка клавиш внизу

### Community 26 - "docs/protocol.md"
Cohesion: 0.08
Nodes (30): После реализации раздел переносится в docs/protocol.md на английском, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, Код ошибки bad_request (400/405) (+22 more)

### Community 27 - "WebSocketChannel"
Cohesion: 0.10
Nodes (4): Channel, ListenerAdapter, Link, Messenger.Listener

### Community 28 - "Roadmap: next stages towards the thesis"
Cohesion: 0.14
Nodes (10): ServerDiscovery, InterfaceReport, Result, ServiceListener, ServerDiscoveryTest, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId, Уровень 4. mDNS: ./gradlew :client-core:mdnsTest — реальный multicast; сейчас падает на машине разработчика (+2 more)

### Community 30 - "ServerDiscovery"
Cohesion: 0.11
Nodes (11): LanAddresses, LanAddress, Scan, MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR (+3 more)

### Community 31 - "com.googlecode.lanterna.input.KeyStroke"
Cohesion: 0.11
Nodes (4): GroupDialog, LineEditor, LoginView, LineEditorTest

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.08
Nodes (26): ./gradlew buildAndInstall: сборка, все тесты, установка, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect, Вывод «mDNS check» и детали в ~/.local/state/joint/discovery-check.txt; ручные адреса localhost:8080 и LAN-IP (+18 more)

### Community 33 - "Серверный WebSocket"
Cohesion: 0.16
Nodes (3): ChatWebSocketHandler, ClientConnection, Outgoing

### Community 34 - "ChatController.java"
Cohesion: 0.11
Nodes (10): Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, GET /api/chats — чаты пользователя, самый активный первым, GET /api/chats/{id}/messages (limit, before, after) — история чата, GET /api/me — пользователь токена и его текущая роль (проверка сессии при переподключении), POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, POST /api/chats — открыть личный чат или создать группу, POST /api/chats/{id}/members — добавить участника в группу, POST /api/chats/{id}/read — отметка прочтения (204), не движется назад (+2 more)

### Community 35 - "Joint mDNS host check (отчёт о хосте)"
Cohesion: 0.11
Nodes (25): Этап 3 (выполнен), 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN) (+17 more)

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.16
Nodes (3): Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, LanAddresses, MdnsAdvertiser

### Community 38 - "UserService"
Cohesion: 0.12
Nodes (10): Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), PUT /api/users/{name}/role — смена роли пользователя, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, UserController, UserService, JointProperties (+2 more)

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "LineEditor"
Cohesion: 0.10
Nodes (24): clean build: PASS (67 обычных, 56 интеграционных), guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость) (+16 more)

### Community 41 - "JdkTransport.java"
Cohesion: 0.12
Nodes (4): HeartbeatTimeoutException, WebSocketChannel, Listener, Heartbeat: WebSocket ping каждые 15 с, нет pong 10 с — соединение мёртвое

### Community 42 - "org.junit.jupiter.api.Test"
Cohesion: 0.10
Nodes (26): JointTui, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26) (+18 more)

### Community 43 - "ApiError"
Cohesion: 0.17
Nodes (3): ApiError, AuthException, RestErrorHandler

### Community 46 - "TokenService"
Cohesion: 0.04
Nodes (80): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Миграция V9 — вложения, Привязка к плану ВКР по месяцам: ноябрь–апрель, заморозка функций в апреле, Карточка 15.1 Сервер вложений (P0, сложность высокая, риск высокий), Этап 15. Вложения и Git, Закрытие этапа 7: отчёт STAGE7_FOUNDATION, тег stage-7-foundation, Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений (+72 more)

### Community 47 - "ServerView"
Cohesion: 0.27
Nodes (3): ServerView, Entry, ServerProblem

### Community 48 - "Override"
Cohesion: 0.08
Nodes (5): ModifiedKeys, Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "README Joint"
Cohesion: 0.09
Nodes (27): StartScreen, HintsTest, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Модульные тесты CellsTest, LineEditorTest, BubblesTest, HintsTest, TerminalTest: PASS, 13 тестов, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa (+19 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.10
Nodes (22): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-core: JointApi, ChatConnection v2, Messenger (автопереподключение 1/2/5/10/30 с, состояния доставки), client-jvm: ClientStore (settings.json, session.json rw-------) и Messages (ru/en), Joint stage 4: чаты, личные диалоги, группы (+14 more)

### Community 52 - "CI: сборка"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 53 - "JsonCodec"
Cohesion: 0.08
Nodes (15): Пароли BCrypt; токены 256 бит, хранятся SHA-256 хеши, README Joint, Логотип и значок в branding/ (joint-icon-256.png, joint-logo-512.png), Перед сменой схемы БД копия в <data-dir>/backups/, Таблица документации, Запуск: :server:bootRun, joint-tui (--lang, --plain, --discover), :client-desktop:run, Клавиши TUI: Tab, Enter, Ctrl+N/G/A/P/L, F2 язык, F1, Esc; команды строчного режима, Настройки и сессия клиента в ~/.config/joint (JOINT_CONFIG_DIR) (+7 more)

### Community 55 - "Roles"
Cohesion: 0.20
Nodes (3): Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, RolePermissionTest: 4×4×4 комбинаций смены ролей против таблицы 13 разрешённых изменений, RolesTest

### Community 56 - ".open"
Cohesion: 0.32
Nodes (3): ChatConnectionTest, IgnoringListener, AckPayload

### Community 57 - "ConnectionProblem"
Cohesion: 0.20
Nodes (9): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+1 more)

### Community 58 - "Ui"
Cohesion: 0.11
Nodes (6): Background, ChatCell, StartScreen, StringConverter<>, Ui, Стартовый экран без аккаунтов: Найти / Создать пространство / У меня приглашение + строка для опытных

### Community 59 - "Тестовый WebSocket-сервер"
Cohesion: 0.14
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 60 - "PeopleDialog"
Cohesion: 0.17
Nodes (4): ConfirmDialog, PeopleDialog, Hint, Диалоги: личный чат, группа, добавить участника, люди и роли, подтверждение выхода, справка

### Community 61 - "ServerAddress"
Cohesion: 0.13
Nodes (10): AuthClient, ChatConnection, ServerAddress, Transport, Первая веха Android: connectedCheck — регистрация через AuthClient, ChatConnection, история, сообщение, JsonCodec, Протокол Joint, версия 3, WS chat.message: клиент chatId,text; сервер добавляет messageId, author, sentAt; text 1–2000, 3. TLS: самоподписанный сертификат, доверие при первом подключении (как SSH) (+2 more)

### Community 62 - "VirtualScreen"
Cohesion: 0.11
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 63 - "Purpose"
Cohesion: 0.25
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.08
Nodes (57): Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт», Контейнер: в сети-мосте маяк не слышен; --network host или приглашение; joint.public-addresses, TUI: /invite рисует QR, /requests, /approve N, /reject N, Раздел ловушек: Интерфейс, L25: Среда Java из jpackage/jlink урезана и не запускает сервер (+49 more)

### Community 65 - "MessageType"
Cohesion: 0.10
Nodes (8): MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED, Payload

### Community 66 - "ChatApiTest"
Cohesion: 0.16
Nodes (15): clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P1. Обнаружение mDNS не проходит в текущей среде, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService), P2. Ошибочный ответ WebSocket при входе приводит к ожиданию тайм-аута 10 с (+7 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "CLAUDE.md: контекст для агента"
Cohesion: 0.14
Nodes (7): Android-шаблон отдельно в jointandroid; цель — модуль client-android, CLAUDE.md: контекст для агента, mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.23
Nodes (13): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+5 more)

### Community 72 - "Cells"
Cohesion: 0.23
Nodes (3): Cells, Layout, CellsTest

### Community 73 - "MessengerIntegrationTest"
Cohesion: 0.21
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 76 - "Branding"
Cohesion: 0.16
Nodes (5): Branding, Logo, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Брендинг: joint-logo-512.png с прозрачным фоном, пересозданный joint-icon-256.png, Терминальный клиент: новые команды /chats /open /dm /group /add /users /older /lang /logout; построчный режим

### Community 77 - ".accounts"
Cohesion: 0.15
Nodes (3): ClientStoreTest, ConcurrentWriter, TestClock

### Community 78 - "BuildInfo"
Cohesion: 0.13
Nodes (4): DesktopLauncher, BuildInfo, BuildInfoTest, JointServerApplication

### Community 79 - "Terminal"
Cohesion: 0.27
Nodes (3): Terminal, Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 80 - "Десктоп: выбор сервера"
Cohesion: 0.23
Nodes (6): ServerView, Entry, SettingsSheet, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 83 - "TokenService"
Cohesion: 0.07
Nodes (7): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, SecurityConfig, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 84 - "Row"
Cohesion: 0.15
Nodes (3): MessageCell, Row, EarlierMessagesTest

### Community 85 - "Override"
Cohesion: 0.17
Nodes (4): IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener

### Community 86 - "org.junit.jupiter.api.Test"
Cohesion: 0.09
Nodes (8): ServerAddressTest, MessagesTest, ModifiedKeysTest, TerminalTest, Уровень 1. Unit: ./gradlew test (~10 с), P3. Адрес host: принимается как порт по умолчанию 8080, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle), Тексты в messages.properties и messages_ru.properties; MessagesTest сверяет ключи

### Community 87 - ".updateItem"
Cohesion: 0.21
Nodes (4): PeopleSheet, PersonCell, StringConverter<>, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 90 - "Listener"
Cohesion: 0.14
Nodes (9): Listener, Request, State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT (+1 more)

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 94 - "ChatPermissionTest"
Cohesion: 0.18
Nodes (5): ./gradlew build = уровни 1+2+3; то, что запускает CI на Linux и Windows, Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatPermissionTest, RoleConfigurationTest, Проверка «тесты прав умеют падать»: 7 из 7 отключённых проверок роли пойманы

### Community 95 - "Disconnect"
Cohesion: 0.17
Nodes (3): Receiver, ChatListener, Disconnect

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.18
Nodes (3): git(), GitOutput, Params

### Community 113 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, LOG_IN_AGAIN, QUIT, SWITCH

### Community 119 - "Focus"
Cohesion: 0.50
Nodes (4): Focus, CHATS, HISTORY, INPUT

## Knowledge Gaps
- **141 isolated node(s):** `LOG_IN_AGAIN`, `QUIT`, `SWITCH`, `CHATS`, `HISTORY` (+136 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 474 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **39 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `AGENTS.md: контекст для агента`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `Пользователи и история`, `.get`, `server`, `Messages`, `client-core`, `list`, `Десктоп: MainView`, `docs/protocol.md`, `JointApi`, `LineEditor`, `JdkTransport.java`, `README Joint`, `Отчёт этапа 4 и ревью`, `JsonCodec`, `ServerAddress`, `Этапы и карточки задач (docs/plan/stages.md)`, `ScreenClientTest`, `MessengerIntegrationTest`, `.submit`, `Listener`, `Disconnect`, `ChatSummary`?**
  _High betweenness centrality (0.060) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `LOG_IN_AGAIN`, `QUIT`, `SWITCH` to the rest of the system?**
  _141 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.04832572298325723 - nodes in this community are weakly interconnected._
- **Why does `ScreenClient` connect `ScreenClient` to `DesktopUiTest`, `TUI: отрисовка Canvas`, `ClientStore`, `com.googlecode.lanterna.input.KeyStroke`, `.get`, `docs/testing.md`, `DesktopUiTest.java`, `Messages`, `TUI: построчный клиент`, `list`, `Roadmap: next stages towards the thesis`, `ServerView`, `Override`, `README Joint`, `Profile`, `PeopleDialog`, `VirtualScreen`, `Этапы и карточки задач (docs/plan/stages.md)`, `ScreenClientTest`, `ClientStore.java`?**
  _High betweenness centrality (0.054) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.03997715591090805 - nodes in this community are weakly interconnected._
- **Why does `Подключение без настройки (docs/plan/connectivity.md)` connect `Подключение без настройки (D19–D25)` to `VPN, прокси и маршруты`, `Этапы и карточки задач (docs/plan/stages.md)`, `ChatApiTest`, `AGENTS.md: контекст для агента`, `CLAUDE.md: контекст для агента`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Joint mDNS host check (отчёт о хосте)`, `План работ Joint: как им пользоваться (docs/plan/README.md)`, `org.junit.jupiter.api.Test`, `docs/testing.md`, `server`, `client-core`, `Ui`?**
  _High betweenness centrality (0.053) - this node is a cross-community bridge._