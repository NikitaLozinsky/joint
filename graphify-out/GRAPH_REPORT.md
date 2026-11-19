# Graph Report - joint  (2026-11-19)

## Corpus Check
- 207 files · ~138,769 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 10 file(s) not represented in the graph (top: .properties 5, (none) 4, .css 1)

## Summary
- 3159 nodes · 10681 edges · 110 communities (83 shown, 27 thin omitted)
- Extraction: 86% EXTRACTED · 14% INFERRED · 0% AMBIGUOUS · INFERRED: 1508 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Graph Freshness
- Built from commit: `affe7536`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- VPN, прокси и маршруты
- Подключение без настройки (D19–D25)
- Запуск десктоп-клиента
- Правила для агентов
- Доски задач: решения и контракты
- Приоритеты продукта
- Честное состояние и чаты
- Серверные тесты и ошибки API
- TUI: сессия и роли
- TUI: отрисовка Canvas
- ClientStore
- UserSummary
- Пользователи и история
- Messenger в client-core
- TUI: диалоги
- Причины блокировки mDNS
- DTO и стек сервера
- list
- Messages
- TUI: построчный клиент
- Безопасность: пароли и токены
- DesktopUiTest.java
- AuthService
- TUI: ChatView
- Десктоп: MainView
- REST: чаты и доставка
- JVM HTTP/WebSocket
- Тесты протокола: вход и чаты
- Десктоп: окна и листы
- MulticastSelfTest
- TUI: группы
- Установка и быстрый старт Linux
- Серверный WebSocket
- .width
- Отчёт mDNS на хосте
- JointApi: методы
- MdnsAdvertiser
- База данных и соединения
- CI: Qodana
- Отчёт этапа 5: роли
- ServerAddress
- Отчёт этапа 2: TUI и поиск
- Spring Web контроллеры
- Интеграционные тесты чата
- Отправка и повтор сообщений
- План ВКР: варианты и сроки
- Прочитанность и пути API
- TUI: журнал
- Отчёт этапа 6: TUI
- Отчёт этапа 4 и ревью
- TUI: виртуальный экран тестов
- CI: сборка
- README: устройство
- Roadmap: next stages towards the thesis
- ServerView
- Тесты ChatConnection
- ioexception
- Ui
- Тестовый WebSocket-сервер
- ServerInfo
- Чего нет: статус
- TUI: асинхронные операции
- Десктоп: лист пользователя
- client-core
- ErrorPayload
- Отчёт этапа 1 и проверка
- application.yml
- Брендинг и логотип
- Этап 15. Вложения и Git
- Симуляция LAN
- Схема БД V1
- .decode
- MigrationTest
- project-map.py
- 🗺️ Карта проекта Joint
- Disconnect
- P1 после P0
- GoldenFilesTest
- События Messenger
- Десктоп: выбор сервера
- TUI: терминал
- Тесты API чатов
- LanAddresses
- .showMessages
- Медленные клиенты
- UnknownMessageTypeException
- .t
- ServerDiscovery
- JointServerApplication
- P2: развитие
- AuthResponse
- Скрипт joint-server.sh
- Qodana: настройки
- Десктоп: конвертер
- TUI: фокус
- Скрипт mdns-host-check
- Запуск: JAR и Docker
- install.sh
- uninstall.sh
- ProtocolDocTest

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `Messenger` - 133 edges
3. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
4. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
5. `ServerAddress` - 113 edges
6. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
7. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
8. `ChatSummary` - 92 edges
9. `Status (после этапа 6)` - 85 edges
10. `server` - 82 edges

## Surprising Connections (you probably didn't know these)
- `Соглашения REST: JSON UTF-8, null-поля опускаются, неизвестные поля игнорируются, время ISO-8601 UTC` --references--> `JsonCodec`  [EXTRACTED]
  docs/protocol.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Jackson 2.x в protocol` --references--> `JsonCodec`  [EXTRACTED]
  README.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Ограничение: ширина некоторых эмодзи различается в терминалах` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Ограничение: Ctrl-сочетания при русской раскладке зависят от терминала` --references--> `Keys`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Keys.java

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

## Communities (110 total, 27 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.03
Nodes (85): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать (+77 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (96): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, Класс Fingerprints в protocol (C9), Порт занят — следующие девять; константы в ProtocolConstants, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Этап 17 своих миграций не добавляет (server-id — файл, заявки в V8), UDP-маяк: запрос-ответ широковещательно и обход подсети; сервер сам не рассылает, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим), Блокировка каталога данных: второй сервер на тех же данных не стартует (+88 more)

### Community 2 - "Запуск десктоп-клиента"
Cohesion: 0.07
Nodes (11): Background, DesktopLauncher, JointDesktopApp, MainView.Exit, DesktopUiTest, Collecting, ServerProcess, TuiProcess (+3 more)

### Community 3 - "Правила для агентов"
Cohesion: 0.04
Nodes (77): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Android-шаблон отдельно в jointandroid; цель — модуль client-android (+69 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.04
Nodes (85): Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, Позиции колонок плотные 0..n-1, Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Поле ServerInfo.features (boards, profiles, tls, attachments, git, admin), Ссылка joint://j?… и QR-код (ZXing core); подтверждение отпечатка не спрашивается, Миграция V6 — активность досок, position — целое с шагом 1024, середина между соседями, перенумерация колонки, PROTOCOL_VERSION остаётся 3 (+77 more)

### Community 5 - "Приоритеты продукта"
Cohesion: 0.06
Nodes (73): Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт», Контейнер: в сети-мосте маяк не слышен; --network host или приглашение; joint.public-addresses, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код] (+65 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (62): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Офлайн-очередь с ключом идемпотентности, Общие модули — только Android API 26 (animal-sniffer), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет (+54 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.10
Nodes (7): ChatConnection, JdkTransport, ErrorCodes, AuthApiTest, RestartPersistenceTest, SlowReceiverTest, SmallSendBuffer

### Community 8 - "TUI: сессия и роли"
Cohesion: 0.09
Nodes (6): LoginView, ScreenClient, Toast, View, ChatSummary, Строка клавиш внизу; в узком окне подсказки убираются

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.12
Nodes (3): Canvas, Area, Paint

### Community 10 - "ClientStore"
Cohesion: 0.13
Nodes (5): ClientStore, SavedServer, SavedSession, Settings, ClientStoreTest

### Community 11 - "UserSummary"
Cohesion: 0.11
Nodes (11): AddMemberRequest, CreateChatRequest, ReadRequest, RoleRequest, UserSummary, AuthPayload, ChatUpdatedPayload, Envelope (+3 more)

### Community 13 - "Пользователи и история"
Cohesion: 0.09
Nodes (8): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, User, ChatException, ChatRepository, Chat, Member, ChatService

### Community 14 - "Messenger в client-core"
Cohesion: 0.10
Nodes (11): Messenger, History, Listener, Request, State, CLOSED, CONNECTING, OFFLINE (+3 more)

### Community 15 - "TUI: диалоги"
Cohesion: 0.06
Nodes (11): ConfirmDialog, Dialog, GroupDialog, HelpDialog, Keys, PeopleDialog, UserPicker, Hint (+3 more)

### Community 16 - "Причины блокировки mDNS"
Cohesion: 0.05
Nodes (37): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает (+29 more)

### Community 17 - "DTO и стек сервера"
Cohesion: 0.06
Nodes (75): B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], B2: Версия зависимости «из памяти» не существует, B5: Новый тест с сервером попал в test или не запускается, B7: Правка скриптов сборки вносит устаревшие вызовы, DB1: Правка слитой миграции V1–V3 ломает контрольную сумму, DB2: ALTER TABLE в SQLite не добавляет внешние ключи; NOT NULL требует DEFAULT, DB3: Все транзакции — BEGIN IMMEDIATE [код: DatabaseConfig], DB4: «Проверил, потом вставил» двумя запросами — гонка (+67 more)

### Community 18 - "list"
Cohesion: 0.07
Nodes (8): Delivery, DELIVERED, FAILED, SENDING, Words, ChatKinds, ProtocolConstants, Roles

### Community 19 - "Messages"
Cohesion: 0.09
Nodes (9): Conversation, Line, Messages, MessagesTest, Bubbles, Row, Segment, BubblesTest (+1 more)

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.12
Nodes (6): PlainClient, Events, Outcome, LOG_IN_AGAIN, QUIT, Session

### Community 21 - "Безопасность: пароли и токены"
Cohesion: 0.09
Nodes (6): POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 22 - "DesktopUiTest.java"
Cohesion: 0.08
Nodes (4): HeartbeatTimeoutException, WebSocketChannel, Listener, Heartbeat: WebSocket ping каждые 15 с, нет pong 10 с — соединение мёртвое

### Community 23 - "AuthService"
Cohesion: 0.09
Nodes (12): Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), PUT /api/users/{name}/role — смена роли пользователя, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), AuthService, UserController, UserRepository, StoredUser (+4 more)

### Community 25 - "Десктоп: MainView"
Cohesion: 0.13
Nodes (4): MainView, ChatCell, Exit, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 26 - "REST: чаты и доставка"
Cohesion: 0.07
Nodes (33): После реализации раздел переносится в docs/protocol.md на английском, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), Код ошибки bad_request (400/405) (+25 more)

### Community 27 - "JVM HTTP/WebSocket"
Cohesion: 0.10
Nodes (4): Channel, ListenerAdapter, Link, Messenger.Listener

### Community 28 - "Тесты протокола: вход и чаты"
Cohesion: 0.11
Nodes (4): ServerAddressTest, Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, RolePermissionTest: 4×4×4 комбинаций смены ролей против таблицы 13 разрешённых изменений, RolesTest

### Community 30 - "MulticastSelfTest"
Cohesion: 0.17
Nodes (8): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED

### Community 31 - "TUI: группы"
Cohesion: 0.12
Nodes (7): LineEditor, HintsTest, LineEditorTest, TerminalTest, ./gradlew build = уровни 1+2+3; то, что запускает CI на Linux и Windows, Уровень 1. Unit: ./gradlew test (~10 с), Модульные тесты CellsTest, LineEditorTest, BubblesTest, HintsTest, TerminalTest: PASS, 13 тестов

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.07
Nodes (27): ./gradlew buildAndInstall: сборка, все тесты, установка, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect (+19 more)

### Community 33 - "Серверный WebSocket"
Cohesion: 0.14
Nodes (4): JsonCodec, ChatWebSocketHandler, ClientConnection, Outgoing

### Community 34 - ".width"
Cohesion: 0.22
Nodes (3): Cells, Layout, CellsTest

### Community 35 - "Отчёт mDNS на хосте"
Cohesion: 0.11
Nodes (23): 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN), 3. UDP 5353 держит adb (pid 783833) и ещё сокет без имени (+15 more)

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.15
Nodes (4): Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, mDNS: только IPv4; виртуальные интерфейсы тоже объявляются, MdnsAdvertiser использует waitForAnnounced из impl JmDNS, MdnsAdvertiser

### Community 38 - "База данных и соединения"
Cohesion: 0.07
Nodes (6): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), DatabaseConfig, SecurityConfig, WebSocketConfig, Миграция V2__chats.sql: chats, chat_members, копия базы в backups перед миграцией

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "Отчёт этапа 5: роли"
Cohesion: 0.11
Nodes (21): clean build: PASS (67 обычных, 56 интеграционных), guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость), Git: ничего не закоммичено, сервер и данные пользователя не затрагивались (+13 more)

### Community 41 - "ServerAddress"
Cohesion: 0.16
Nodes (6): AuthClient, ServerAddress, Transport, Запасной путь 1: ручной адрес host[:port] (реализован), Первая веха Android: connectedCheck — регистрация через AuthClient, ChatConnection, история, сообщение, JsonCodec, 3. TLS: самоподписанный сертификат, доверие при первом подключении (как SSH)

### Community 42 - "Отчёт этапа 2: TUI и поиск"
Cohesion: 0.12
Nodes (23): Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26), Проверка client-desktop guiTest: PASS (1 JavaFX UI-тест, скриншоты), Установленный joint-server start/status/stop: PASS, Проверка lanSimulation: PASS, 10 из 10 (три виртуальных узла) (+15 more)

### Community 43 - "Spring Web контроллеры"
Cohesion: 0.18
Nodes (3): ApiError, AuthException, RestErrorHandler

### Community 44 - "Интеграционные тесты чата"
Cohesion: 0.12
Nodes (6): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatIntegrationTest, RecordingListener, RolePermissionTest, TestUser, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS

### Community 45 - "Отправка и повтор сообщений"
Cohesion: 0.21
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 46 - "План ВКР: варианты и сроки"
Cohesion: 0.10
Nodes (22): План ВКР v2: автономная система для команд разработчиков, Вариант A: Kotlin + Jetpack Compose (рекомендуется), Вариант B: Android на Java 17 (XML-разметка), Критерии сравнения: интернет, установка, доски, Git, Android, лицензия, закрытая сеть, Месяц 1: структура, CI, срез, вход, формат сообщений, mDNS, выбор Android, Месяц 2: личные и групповые чаты, поиск сервера, решение по TLS (TOFU как SSH), Месяц 3: роли и права, настройки сервера, мастер, начало JavaFX, Месяц 4: доска задач, шаблоны scrum/waterfall, механизм Git (bundle) (+14 more)

### Community 47 - "Прочитанность и пути API"
Cohesion: 0.18
Nodes (4): RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, ChatPermissionTest, RoleConfigurationTest, Проверка «тесты прав умеют падать»: 7 из 7 отключённых проверок роли пойманы

### Community 48 - "TUI: журнал"
Cohesion: 0.13
Nodes (4): Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "Отчёт этапа 6: TUI"
Cohesion: 0.10
Nodes (25): StartScreen, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen) (+17 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.10
Nodes (22): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-core: JointApi, ChatConnection v2, Messenger (автопереподключение 1/2/5/10/30 с, состояния доставки), client-jvm: ClientStore (settings.json, session.json rw-------) и Messages (ru/en), Joint stage 4: чаты, личные диалоги, группы (+14 more)

### Community 51 - "TUI: виртуальный экран тестов"
Cohesion: 0.12
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 52 - "CI: сборка"
Cohesion: 0.09
Nodes (22): name, runs-on, steps, strategy, jobs, build, os, name (+14 more)

### Community 53 - "README: устройство"
Cohesion: 0.08
Nodes (16): Нет TLS, нет таймаута неаутентифицированных WS, нет лимита входов, Пароли BCrypt; токены 256 бит, хранятся SHA-256 хеши, README Joint, Логотип и значок в branding/ (joint-icon-256.png, joint-logo-512.png), Перед сменой схемы БД копия в <data-dir>/backups/, Таблица документации, Запуск: :server:bootRun, joint-tui (--lang, --plain, --discover), :client-desktop:run, Клавиши TUI: Tab, Enter, Ctrl+N/G/A/P/L, F2 язык, F1, Esc; команды строчного режима (+8 more)

### Community 54 - "Roadmap: next stages towards the thesis"
Cohesion: 0.13
Nodes (20): Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Проверка TLS: wss://, закрепление отпечатка, второй сертификат отклонён, TUI: доски, мышь, профили нескольких аккаунтов, Модель доски: board → columns → cards; шаблоны scrum/waterfall, Права досок: гость читает, участник меняет карточки, управляющий группой — доски и колонки (+12 more)

### Community 55 - "ServerView"
Cohesion: 0.21
Nodes (3): ServerView, Entry, ServerProblem

### Community 56 - "Тесты ChatConnection"
Cohesion: 0.13
Nodes (7): ChatConnectionTest, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, ChatMessagePayload

### Community 57 - "ioexception"
Cohesion: 0.06
Nodes (10): ApiException, ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED (+2 more)

### Community 58 - "Ui"
Cohesion: 0.15
Nodes (5): LoginView, StartScreen, Ui, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 59 - "Тестовый WebSocket-сервер"
Cohesion: 0.15
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 60 - "ServerInfo"
Cohesion: 0.23
Nodes (3): GET /api/server — имя и версия протокола сервера, ServerInfo, ServerInfoController

### Community 61 - "Чего нет: статус"
Cohesion: 0.14
Nodes (20): Git на десктопе отсутствует, JAR готов; мастер и образ — нет, TLS отсутствует, TUI — полноэкранный клиент в этапе 6, Доска задач отсутствует, Поиск сервера: готово, но mDNS не работает на машине разработчика, Роли и права — готово в этапе 5; нет закрытой регистрации и передачи владения, Где стоит P0 после этапа 6 (+12 more)

### Community 63 - "Десктоп: лист пользователя"
Cohesion: 0.20
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - "client-core"
Cohesion: 0.12
Nodes (32): ConnectionDiagnostics (планируемый класс client-core), Route (планируемый класс client-core), UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, Целевая картина модулей: client-texts, client-okhttp, client-android, packaging/docker, TrustPolicy (планируемый класс client-core), VPN-оверлей (WireGuard, ZeroTier, Tailscale, Headscale): работает уже — адрес VPN в приглашении, C6. TLS и доверие (этап 11), TrustPolicy: PinnedTrust, RecordingTrust; ProbeResult (+24 more)

### Community 65 - "ErrorPayload"
Cohesion: 0.15
Nodes (5): Receiver, ChatListener, AckPayload, ErrorPayload, JsonCodecTest

### Community 66 - "Отчёт этапа 1 и проверка"
Cohesion: 0.11
Nodes (24): ServerDiscoveryTest, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, Уровень 4. mDNS: ./gradlew :client-core:mdnsTest — реальный multicast; сейчас падает на машине разработчика, Этап 1 (выполнен), clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, ServerDiscoveryTest при JOINT_MDNS_TEST=1: ошибка, два запуска, Запуск серверного JAR: регистрация 201, вход 200 (+16 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Брендинг и логотип"
Cohesion: 0.16
Nodes (5): Branding, Logo, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Брендинг: joint-logo-512.png с прозрачным фоном, пересозданный joint-icon-256.png, Терминальный клиент: новые команды /chats /open /dm /group /add /users /older /lang /logout; построчный режим

### Community 69 - "Этап 15. Вложения и Git"
Cohesion: 0.18
Nodes (16): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Миграция V9 — вложения, C7. Вложения и Git (этап 15, миграция V9), Имя файла — только для показа; сервер не строит путь; непривязанные старше суток удаляются, meta git-bundle: branch, head, commits, Таблица attachments (kind file|git-bundle, sha256, meta) + messages.attachment_id, Transport получает upload и download с пределом размера (+8 more)

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.23
Nodes (13): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+5 more)

### Community 72 - ".decode"
Cohesion: 0.08
Nodes (12): Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, WS ack {ref}: auth принят или сообщение сохранено, WS auth {token}: первое сообщение; ack или error unauthorized + закрытие 1008, WS chat.message: клиент chatId,text; сервер добавляет messageId, author, sentAt; text 1–2000, MessageType, ACK, AUTH, CHAT_MESSAGE (+4 more)

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 76 - "Disconnect"
Cohesion: 0.22
Nodes (3): Disconnect, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 77 - "P1 после P0"
Cohesion: 0.29
Nodes (7): E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, P1. Если останется время, Уведомления от CI, Сквозное шифрование личных чатов, Комментарии у карточек, права на уровне досок, Поиск по истории, Отправка файлов

### Community 81 - "TUI: терминал"
Cohesion: 0.24
Nodes (3): Terminal, Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 83 - "LanAddresses"
Cohesion: 0.20
Nodes (5): LanAddresses, LanAddress, Scan, LanAddresses существует дважды (server и client-core), LanAddresses

### Community 84 - ".showMessages"
Cohesion: 0.18
Nodes (3): Messenger.Listener, MessageCell, Row

### Community 87 - ".t"
Cohesion: 0.23
Nodes (3): PeopleSheet, PersonCell, StringConverter<>

### Community 88 - "ServerDiscovery"
Cohesion: 0.15
Nodes (8): ServerDiscovery, InterfaceReport, Result, ServiceListener, JointTui, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows)

### Community 90 - "P2: развитие"
Cohesion: 0.40
Nodes (5): P2. Возможное развитие (только в тексте диплома), Git-функции на Android, Работа без сервера и синхронизация (Rust для ядра), Общие документы, код-ревью в чате, Встроенный терминал, сетевые инструменты, туннели

### Community 91 - "AuthResponse"
Cohesion: 0.14
Nodes (5): POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, AuthRequest, AuthResponse, AuthController

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "Qodana: настройки"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 95 - "TUI: фокус"
Cohesion: 0.50
Nodes (4): Focus, CHATS, HISTORY, INPUT

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

## Knowledge Gaps
- **140 isolated node(s):** `CLOSED`, `CONNECTING`, `OFFLINE`, `ONLINE`, `SIGNED_OUT` (+135 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 431 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **27 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger в client-core` to `VPN, прокси и маршруты`, `Правила для агентов`, `Доски задач: решения и контракты`, `Приоритеты продукта`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `TUI: сессия и роли`, `JVM-клиент: служебные классы`, `Пользователи и история`, `DTO и стек сервера`, `list`, `Messages`, `TUI: построчный клиент`, `DesktopUiTest.java`, `TUI: ChatView`, `Десктоп: MainView`, `REST: чаты и доставка`, `Десктоп: окна и листы`, `Серверный WebSocket`, `JointApi: методы`, `Отчёт этапа 5: роли`, `ServerAddress`, `Отправка и повтор сообщений`, `TUI: журнал`, `Отчёт этапа 6: TUI`, `Отчёт этапа 4 и ревью`, `README: устройство`, `TUI: асинхронные операции`, `Десктоп: лист пользователя`, `client-core`, `Disconnect`, `События Messenger`?**
  _High betweenness centrality (0.111) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CLOSED`, `CONNECTING`, `OFFLINE` to the rest of the system?**
  _140 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.032506887052341595 - nodes in this community are weakly interconnected._
- **Why does `ServerAddress` connect `ServerAddress` to `VPN, прокси и маршруты`, `Запуск десктоп-клиента`, `Правила для агентов`, `Серверные тесты и ошибки API`, `TUI: сессия и роли`, `TUI: отрисовка Canvas`, `ClientStore`, `JVM-клиент: служебные классы`, `Messenger в client-core`, `list`, `TUI: построчный клиент`, `DesktopUiTest.java`, `TUI: ChatView`, `Десктоп: MainView`, `Тесты протокола: вход и чаты`, `Десктоп: окна и листы`, `JointApi: методы`, `Интеграционные тесты чата`, `Отправка и повтор сообщений`, `Прочитанность и пути API`, `Отчёт этапа 4 и ревью`, `ServerView`, `Тесты ChatConnection`, `ioexception`, `Ui`, `Тестовый WebSocket-сервер`, `TUI: асинхронные операции`, `Отчёт этапа 1 и проверка`, `MigrationTest`, `Десктоп: выбор сервера`, `Тесты API чатов`, `ServerDiscovery`?**
  _High betweenness centrality (0.083) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.03815426997245179 - nodes in this community are weakly interconnected._
- **Why does `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` connect `Доски задач: решения и контракты` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `Запуск десктоп-клиента`, `Правила для агентов`, `client-core`, `Этап 15. Вложения и Git`, `Приоритеты продукта`, `🗺️ Карта проекта Joint`, `ServerDiscovery`, `REST: чаты и доставка`?**
  _High betweenness centrality (0.053) - this node is a cross-community bridge._