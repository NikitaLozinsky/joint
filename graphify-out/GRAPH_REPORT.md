# Graph Report - joint  (2026-11-29)

## Corpus Check
- 226 files · ~158,277 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 13 file(s) not represented in the graph (top: .properties 5, (none) 4, .ttf 3)

## Summary
- 3532 nodes · 11743 edges · 131 communities (86 shown, 45 thin omitted)
- Extraction: 85% EXTRACTED · 15% INFERRED · 0% AMBIGUOUS · INFERRED: 1727 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Graph Freshness
- Built from commit: `29a678f7`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- VPN, прокси и маршруты
- Подключение без настройки (D19–D25)
- DesktopUiTest
- client-core
- Доски задач: решения и контракты
- Подводные камни (docs/plan/pitfalls.md)
- Честное состояние и чаты
- Серверные тесты и ошибки API
- ClientStore.java
- TUI: отрисовка Canvas
- ClientStore
- GoldenFilesTest.java
- ServerAddress
- Пользователи и история
- Messenger
- .get
- docs/testing.md
- server
- ScreenClient.java
- Messages
- TUI: построчный клиент
- Этап 11. TLS и защита сервера
- list
- AuthService
- ScreenClient
- Десктоп: MainView
- docs/protocol.md
- Channel
- Roadmap: next stages towards the thesis
- Десктоп: окна и листы
- ProtocolConstants
- com.googlecode.lanterna.input.KeyStroke
- Установка и быстрый старт Linux
- ClientConnection
- UserService
- Joint mDNS host check (отчёт о хосте)
- JointApi
- MdnsAdvertiser
- DatabaseConfig.java
- CI: Qodana
- LineEditor
- org.junit.jupiter.api.Test
- ApiError
- README Joint
- RecordingListener
- План ВКР v2: автономная система для команд разработчиков
- ServerView
- Override
- README Joint
- Отчёт этапа 4 и ревью
- Profile
- CI: сборка
- Override
- GoldenFilesTest
- org.junit.jupiter.api.Test
- .open
- ProtocolDocTest
- JointDesktopApp.java
- Тестовый WebSocket-сервер
- .error
- Ui
- VirtualScreen
- Purpose
- Collecting
- MessageType
- ChatApiTest
- application.yml
- Этапы и карточки задач (docs/plan/stages.md)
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
- LanAddresses
- JsonCodec
- TokenService
- Row
- .publishConversation
- Roadmap: next stages towards the thesis
- .t
- Override
- .submit
- P0. MVP (обязательно)
- TickingClock
- Скрипт joint-server.sh
- qodana.yaml
- Disconnect
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- GitOutput
- AccountsView
- .connect
- StringConverter<>
- Outcome
- design.md
- javafx.scene.Node
- RolePermissionTest
- Focus
- Words
- ChatApiTest
- GoldenFilesTest
- ChatListener
- RoleConfigurationTest
- Override
- P1. Если останется время
- WebSocketChannel
- Запуск: исполняемый JAR (основной) и Docker-образ (дополнительный)

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
3. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
4. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
5. `Messenger` - 103 edges
6. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
7. `ServerAddress` - 85 edges
8. `Status (после этапа 6)` - 85 edges
9. `server` - 82 edges
10. `MainView` - 80 edges

## Surprising Connections (you probably didn't know these)
- `Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Ограничение: ширина некоторых эмодзи различается в терминалах` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Тексты других пользователей очищаются от escape-последовательностей` --references--> `Terminal`  [INFERRED]
  README.md → client-tui/src/main/java/org/milk13/joint/client/tui/Terminal.java
- `joint-tui --discover — что mDNS находит на каждом интерфейсе` --references--> `ServerDiscovery`  [EXTRACTED]
  docs/quickstart-linux.md → client-core/src/main/java/org/milk13/joint/client/core/ServerDiscovery.java
- `Лог «mDNS announcement sent» не доказывает приём; фильтр может отбрасывать multicast` --references--> `MdnsAdvertiser`  [INFERRED]
  README.md → server/src/main/java/org/milk13/joint/server/discovery/MdnsAdvertiser.java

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

## Communities (131 total, 45 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.03
Nodes (93): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать (+85 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (97): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, ServerProcess, Порт занят — следующие девять; константы в ProtocolConstants, UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Этап 17 своих миграций не добавляет (server-id — файл, заявки в V8), UDP-маяк: запрос-ответ широковещательно и обход подсети; сервер сам не рассылает (+89 more)

### Community 3 - "client-core"
Cohesion: 0.04
Nodes (59): AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, CLAUDE.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать (+51 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.04
Nodes (80): Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Поле ServerInfo.features (boards, profiles, tls, attachments, git, admin), «Первый зарегистрировавшийся — владелец» только для разработки, с предупреждением, Миграция V6 — активность досок, Миграция V8 — настройки, журнал, приглашения, заявки, PROTOCOL_VERSION остаётся 3, Режимы регистрации open/invite/closed (позже approval), роль новых, лимиты — в server_settings (+72 more)

### Community 5 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.10
Nodes (44): Android-шаблон отдельно в jointandroid; цель — модуль client-android, Android-шаблон отдельно в jointandroid; цель — модуль client-android, Своё второе устройство: QR на две минуты, вход тем же пользователем без пароля (P1), C9.4 Второе устройство: POST /api/me/device-links, /api/auth/device-link (2 мин, одноразовый), A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android» (+36 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (65): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Общие модули — только Android API 26 (animal-sniffer), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, TUI полноэкранный — ScreenClientTest, tmux (+57 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.09
Nodes (4): AuthApiTest, RestartPersistenceTest, SlowReceiverTest, SmallSendBuffer

### Community 8 - "ClientStore.java"
Cohesion: 0.06
Nodes (10): ApiException, ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED (+2 more)

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.10
Nodes (5): Canvas, Area, Paint, Toast, StartScreen

### Community 10 - "ClientStore"
Cohesion: 0.12
Nodes (9): ClientStore, AccountsFile, LegacyServer, LegacySession, LegacySettings, SavedAccount, SavedServer, ServersFile (+1 more)

### Community 11 - "GoldenFilesTest.java"
Cohesion: 0.11
Nodes (17): POST /api/chats — открыть личный чат или создать группу, ChatSummary, CreateChatRequest, ReadRequest, RoleRequest, ServerInfo, UserSummary, AckPayload (+9 more)

### Community 12 - "ServerAddress"
Cohesion: 0.10
Nodes (8): AuthClient, ServerAddress, HeartbeatTimeoutException, Transport, JdkTransport, Первая веха Android: connectedCheck — регистрация через AuthClient, ChatConnection, история, сообщение, JsonCodec, Heartbeat: WebSocket ping каждые 15 с, нет pong 10 с — соединение мёртвое, 3. TLS: самоподписанный сертификат, доверие при первом подключении (как SSH)

### Community 13 - "Пользователи и история"
Cohesion: 0.11
Nodes (7): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, ChatException, ChatRepository, Chat, Member, ChatService

### Community 14 - "Messenger"
Cohesion: 0.12
Nodes (6): Messenger, Listener, Request, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 16 - "docs/testing.md"
Cohesion: 0.05
Nodes (37): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает, Docker Desktop (Windows/macOS): контейнеры в VM, обнаружение не ожидается; работает ручной адрес с -p (+29 more)

### Community 17 - "server"
Cohesion: 0.07
Nodes (66): Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], B5: Новый тест с сервером попал в test или не запускается, B7: Правка скриптов сборки вносит устаревшие вызовы, DB1: Правка слитой миграции V1–V3 ломает контрольную сумму, DB2: ALTER TABLE в SQLite не добавляет внешние ключи; NOT NULL требует DEFAULT, DB3: Все транзакции — BEGIN IMMEDIATE [код: DatabaseConfig], DB4: «Проверил, потом вставил» двумя запросами — гонка (+58 more)

### Community 19 - "Messages"
Cohesion: 0.09
Nodes (13): Line, Messages, MessagesTest, Bubbles, Row, Segment, BubblesTest, HintsTest (+5 more)

### Community 21 - "Этап 11. TLS и защита сервера"
Cohesion: 0.10
Nodes (30): C6. TLS и доверие (этап 11), C9.1 Краткий отпечаток (Fingerprints): 100 бит, Crockford, 4 группы по 5, matches(), Контрольные значения краткого отпечатка, Порядок пробы: HTTPS с RecordingTrust, при ответе открытым текстом — HTTP; ошибка соединения второй попытки не даёт, joint.tls.enabled (true), <data-dir>/tls/joint.p12, server.ssl.*; mDNS TXT tls=1; --print-fingerprint, TrustPolicy: PinnedTrust, RecordingTrust; ProbeResult, B2: Версия зависимости «из памяти» не существует, Раздел ловушек: Сеть, TLS, прокси (+22 more)

### Community 22 - "list"
Cohesion: 0.06
Nodes (6): Delivery, DELIVERED, FAILED, SENDING, ChatKinds, Roles

### Community 23 - "AuthService"
Cohesion: 0.07
Nodes (12): Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, PUT /api/users/{name}/role — смена роли пользователя, AuthController, AuthException, AuthService, User (+4 more)

### Community 24 - "ScreenClient"
Cohesion: 0.09
Nodes (4): ScreenClient, View, Hint, Строка клавиш внизу; в узком окне подсказки убираются

### Community 25 - "Десктоп: MainView"
Cohesion: 0.14
Nodes (3): MainView, Exit, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 26 - "docs/protocol.md"
Cohesion: 0.07
Nodes (35): ChatConnection, После реализации раздел переносится в docs/protocol.md на английском, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request (+27 more)

### Community 28 - "Roadmap: next stages towards the thesis"
Cohesion: 0.11
Nodes (17): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED (+9 more)

### Community 30 - "ProtocolConstants"
Cohesion: 0.09
Nodes (3): ProtocolConstants, Features, ProtocolException

### Community 31 - "com.googlecode.lanterna.input.KeyStroke"
Cohesion: 0.14
Nodes (3): LineEditor, LoginView, LineEditorTest

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.08
Nodes (26): ./gradlew buildAndInstall: сборка, все тесты, установка, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect, Вывод «mDNS check» и детали в ~/.local/state/joint/discovery-check.txt; ручные адреса localhost:8080 и LAN-IP (+18 more)

### Community 33 - "ClientConnection"
Cohesion: 0.06
Nodes (8): Демонстрация и границы проверки, Изменения, Карточка 7.2. Реестр WebSocket-соединений, Проверки, ChatWebSocketHandler, ClientConnection, Outgoing, ConnectionRegistry

### Community 34 - "UserService"
Cohesion: 0.14
Nodes (6): POST /api/chats/{id}/members — добавить участника в группу, POST /api/chats/{id}/read — отметка прочтения (204), не движется назад, AddMemberRequest, ChatController, ServerInfoController, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 35 - "Joint mDNS host check (отчёт о хосте)"
Cohesion: 0.11
Nodes (24): 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN), 3. UDP 5353 держит adb (pid 783833) и ещё сокет без имени (+16 more)

### Community 36 - "JointApi"
Cohesion: 0.09
Nodes (7): JointApi, HttpResult, POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, ApiError, AuthRequest, AuthResponse

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.16
Nodes (3): Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, LanAddresses, MdnsAdvertiser

### Community 38 - "DatabaseConfig.java"
Cohesion: 0.07
Nodes (10): Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, DatabaseConfig, JointProperties, WebSocketConfig, Миграция V2__chats.sql: chats, chat_members, копия базы в backups перед миграцией (+2 more)

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "LineEditor"
Cohesion: 0.10
Nodes (23): guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость), Git: ничего не закоммичено, сервер и данные пользователя не затрагивались (+15 more)

### Community 42 - "org.junit.jupiter.api.Test"
Cohesion: 0.10
Nodes (26): JointTui, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26) (+18 more)

### Community 43 - "ApiError"
Cohesion: 0.15
Nodes (3): RestErrorHandler, JointException, RestErrorHandlerTest

### Community 44 - "README Joint"
Cohesion: 0.09
Nodes (14): Пароли BCrypt; токены 256 бит, хранятся SHA-256 хеши, README Joint, Логотип и значок в branding/ (joint-icon-256.png, joint-logo-512.png), Перед сменой схемы БД копия в <data-dir>/backups/, Таблица документации, Запуск: :server:bootRun, joint-tui (--lang, --plain, --discover), :client-desktop:run, Клавиши TUI: Tab, Enter, Ctrl+N/G/A/P/L, F2 язык, F1, Esc; команды строчного режима, Настройки и сессия клиента в ~/.config/joint (JOINT_CONFIG_DIR) (+6 more)

### Community 45 - "RecordingListener"
Cohesion: 0.14
Nodes (3): ChatIntegrationTest, ChatPermissionTest, RecordingListener

### Community 46 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.09
Nodes (27): Привязка к плану ВКР по месяцам: ноябрь–апрель, заморозка функций в апреле, План ВКР v2: автономная система для команд разработчиков, P2. Возможное развитие (только в тексте диплома), Git-функции на Android, Работа без сервера и синхронизация (Rust для ядра), Общие документы, код-ревью в чате, Встроенный терминал, сетевые инструменты, туннели, Вариант A: Kotlin + Jetpack Compose (рекомендуется) (+19 more)

### Community 47 - "ServerView"
Cohesion: 0.23
Nodes (3): ServerView, Entry, ServerProblem

### Community 48 - "Override"
Cohesion: 0.09
Nodes (5): ModifiedKeys, Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "README Joint"
Cohesion: 0.11
Nodes (22): Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen), Git: feature/chats-and-roles и feature/tui-fullscreen перенесены в master fast-forward, теги stage-5-roles, stage-6-tui (+14 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.09
Nodes (21): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-core: JointApi, ChatConnection v2, Messenger (автопереподключение 1/2/5/10/30 с, состояния доставки), client-jvm: ClientStore (settings.json, session.json rw-------) и Messages (ru/en), Joint stage 4: чаты, личные диалоги, группы (+13 more)

### Community 52 - "CI: сборка"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 56 - ".open"
Cohesion: 0.15
Nodes (6): ChatConnectionTest, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener

### Community 58 - "JointDesktopApp.java"
Cohesion: 0.13
Nodes (4): Background, JointDesktopApp, AccountsView.Choice, MainView.Exit

### Community 59 - "Тестовый WebSocket-сервер"
Cohesion: 0.15
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 60 - ".error"
Cohesion: 0.10
Nodes (7): ConfirmDialog, GroupDialog, PeopleDialog, UserPicker, Клавиши TUI: Tab, ↑/↓, Enter, Ctrl+N, Ctrl+G, Ctrl+A, Ctrl+P, F2 язык, F1 справка, Ctrl+L выход, Esc, Полноэкранный TUI: список чатов слева, чат справа, поле ввода, строка клавиш внизу, Диалоги: личный чат, группа, добавить участника, люди и роли, подтверждение выхода, справка

### Community 61 - "Ui"
Cohesion: 0.15
Nodes (5): LoginView, StartScreen, Ui, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 62 - "VirtualScreen"
Cohesion: 0.07
Nodes (8): AccountsView, Dialog, Keys, VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста, Клавиши: Tab, стрелки, Ctrl+N/G/A/P/L/R/K, F1, F2, Esc, Ограничение: Ctrl-сочетания при русской раскладке зависят от терминала

### Community 63 - "Purpose"
Cohesion: 0.16
Nodes (7): ChatCell, UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 65 - "MessageType"
Cohesion: 0.15
Nodes (7): MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED

### Community 66 - "ChatApiTest"
Cohesion: 0.14
Nodes (17): Этап 1 (выполнен), clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService), P2. Ошибочный ответ WebSocket при входе приводит к ожиданию тайм-аута 10 с (+9 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.06
Nodes (73): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт», VPN-оверлей (WireGuard, ZeroTier, Tailscale, Headscale): работает уже — адрес VPN в приглашении, C7. Вложения и Git (этап 15, миграция V9), Имя файла — только для показа; сервер не строит путь; непривязанные старше суток удаляются, meta git-bundle: branch, head, commits (+65 more)

### Community 69 - "ScreenClientTest"
Cohesion: 0.19
Nodes (4): ScreenClientTest, Messenger.Listener, TuiProcess, TuiProcessTest

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.23
Nodes (13): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+5 more)

### Community 72 - "Cells"
Cohesion: 0.22
Nodes (3): Cells, Layout, CellsTest

### Community 73 - "MessengerIntegrationTest"
Cohesion: 0.22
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
Cohesion: 0.16
Nodes (3): ClientStoreTest, ConcurrentWriter, TestClock

### Community 78 - "BuildInfo"
Cohesion: 0.13
Nodes (4): DesktopLauncher, BuildInfo, BuildInfoTest, JointServerApplication

### Community 79 - "Terminal"
Cohesion: 0.15
Nodes (4): Terminal, TerminalTest, Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 81 - "LanAddresses"
Cohesion: 0.33
Nodes (3): LanAddresses, LanAddress, Scan

### Community 82 - "JsonCodec"
Cohesion: 0.10
Nodes (4): Протокол Joint, версия 3, Соглашения REST: JSON UTF-8, null-поля опускаются, неизвестные поля игнорируются, время ISO-8601 UTC, JsonCodec, JsonCodecTest

### Community 83 - "TokenService"
Cohesion: 0.07
Nodes (6): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, SecurityConfig

### Community 84 - "Row"
Cohesion: 0.13
Nodes (3): MessageCell, Row, EarlierMessagesTest

### Community 86 - "Roadmap: next stages towards the thesis"
Cohesion: 0.11
Nodes (23): Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Проверка TLS: wss://, закрепление отпечатка, второй сертификат отклонён, TUI: доски, мышь, профили нескольких аккаунтов, Модель доски: board → columns → cards; шаблоны scrum/waterfall, Права досок: гость читает, участник меняет карточки, управляющий группой — доски и колонки (+15 more)

### Community 87 - ".t"
Cohesion: 0.24
Nodes (3): PeopleSheet, PersonCell, StringConverter<>

### Community 88 - "Override"
Cohesion: 0.16
Nodes (4): Listener, Link, Transport, Messenger.Listener

### Community 90 - "P0. MVP (обязательно)"
Cohesion: 0.14
Nodes (20): Git на десктопе отсутствует, JAR готов; мастер и образ — нет, TLS отсутствует, TUI — полноэкранный клиент в этапе 6, Доска задач отсутствует, Поиск сервера: готово, но mDNS не работает на машине разработчика, Роли и права — готово в этапе 5; нет закрытой регистрации и передачи владения, Где стоит P0 после этапа 6 (+12 more)

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 95 - "Disconnect"
Cohesion: 0.11
Nodes (7): Disconnect, State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.18
Nodes (3): git(), GitOutput, Params

### Community 111 - ".connect"
Cohesion: 0.20
Nodes (4): Медленные клиенты: очередь на соединение; отключение 1011 при 500 сообщениях или блокировке записи 20 с, ConnectionLifecycleTest, StalledClient, Frame

### Community 113 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, LOG_IN_AGAIN, QUIT, SWITCH

### Community 117 - "RolePermissionTest"
Cohesion: 0.27
Nodes (4): Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, RolePermissionTest: 4×4×4 комбинаций смены ролей против таблицы 13 разрешённых изменений, RolePermissionTest, TestUser

### Community 119 - "Focus"
Cohesion: 0.50
Nodes (4): Focus, CHATS, HISTORY, INPUT

### Community 121 - "ChatApiTest"
Cohesion: 0.17
Nodes (4): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatApiTest, MigrationTest, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle)

### Community 128 - "P1. Если останется время"
Cohesion: 0.29
Nodes (7): E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, P1. Если останется время, Уведомления от CI, Сквозное шифрование личных чатов, Комментарии у карточек, права на уровне досок, Поиск по истории, Отправка файлов

## Knowledge Gaps
- **141 isolated node(s):** `LOG_IN_AGAIN`, `QUIT`, `SWITCH`, `CHATS`, `HISTORY` (+136 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 500 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **45 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `client-core`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `ServerAddress`, `Пользователи и история`, `.get`, `server`, `Messages`, `TUI: построчный клиент`, `list`, `ScreenClient`, `docs/protocol.md`, `ProtocolConstants`, `ClientConnection`, `JointApi`, `LineEditor`, `ApiError`, `README Joint`, `README Joint`, `Отчёт этапа 4 и ревью`, `Purpose`, `Этапы и карточки задач (docs/plan/stages.md)`, `MessengerIntegrationTest`, `.publishConversation`, `.submit`, `.readsCapabilitiesFromOldAndNewServerResponses`, `Disconnect`?**
  _High betweenness centrality (0.060) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `LOG_IN_AGAIN`, `QUIT`, `SWITCH` to the rest of the system?**
  _141 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.0307461567304087 - nodes in this community are weakly interconnected._
- **Why does `Этапы и карточки задач (docs/plan/stages.md)` connect `Этапы и карточки задач (docs/plan/stages.md)` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `client-core`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `🗺️ Карта проекта Joint`, `План ВКР v2: автономная система для команд разработчиков`, `server`, `Этап 11. TLS и защита сервера`?**
  _High betweenness centrality (0.051) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.036834733893557424 - nodes in this community are weakly interconnected._
- **Why does `ServerAddress` connect `ServerAddress` to `VPN, прокси и маршруты`, `client-core`, `Серверные тесты и ошибки API`, `ClientStore.java`, `TUI: отрисовка Canvas`, `Messenger`, `docs/testing.md`, `ScreenClient.java`, `Messages`, `list`, `ScreenClient`, `Roadmap: next stages towards the thesis`, `com.googlecode.lanterna.input.KeyStroke`, `JointApi`, `RecordingListener`, `ServerView`, `Отчёт этапа 4 и ревью`, `Profile`, `GoldenFilesTest`, `.open`, `Тестовый WebSocket-сервер`, `ChatApiTest`, `ScreenClientTest`, `Terminal`, `RolePermissionTest`, `RoleConfigurationTest`?**
  _High betweenness centrality (0.048) - this node is a cross-community bridge._