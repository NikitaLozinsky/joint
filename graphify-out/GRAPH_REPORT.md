# Graph Report - joint  (2026-11-30)

## Corpus Check
- cluster-only mode — file stats not available

## Summary
- 3559 nodes · 11797 edges · 125 communities (84 shown, 41 thin omitted)
- Extraction: 85% EXTRACTED · 15% INFERRED · 0% AMBIGUOUS · INFERRED: 1756 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `eb1ae63f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- VPN, прокси и маршруты
- Подключение без настройки (D19–D25)
- DesktopUiTest
- client-core
- Доски задач: решения и контракты
- client-android
- Честное состояние и чаты
- Серверные тесты и ошибки API
- DesktopUiTest.java
- TUI: отрисовка Canvas
- ClientStore
- GoldenFilesTest.java
- ChatConnection.java
- Пользователи и история
- Messenger
- .get
- docs/testing.md
- Подводные камни (docs/plan/pitfalls.md)
- .width
- TUI: построчный клиент
- docs/protocol.md
- AuthService
- ScreenClient
- Десктоп: MainView
- Channel
- ServerDiscovery
- Десктоп: окна и листы
- client-core
- LineEditor
- Установка и быстрый старт Linux
- ClientConnection
- UserService
- Joint mDNS host check (отчёт о хосте)
- JointApi
- MdnsAdvertiser
- org.springframework.context.annotation.Bean
- CI: Qodana
- Joint stage 5: роли сервера (владелец, администратор, участник, гость)
- .open
- Joint stage 2: локальная проверка и передача Opus 5.5
- RestErrorHandler
- Profile
- RecordingListener
- .get
- ServerAddress
- Override
- Joint stage 6: полноэкранный терминальный клиент
- Отчёт этапа 4 и ревью
- .connect
- CI: сборка
- org.milk13.joint.client.core.ServerAddress
- Listener
- Roles
- RolePermissionTest
- org.junit.jupiter.api.Test
- Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий)
- Connection
- Dialog
- Ui
- VirtualScreen
- org.milk13.joint.protocol.api.ChatSummary
- .publishConversation
- MigrationTest
- Joint: проверка проекта и задание на доработку
- application.yml
- Этапы и карточки задач (docs/plan/stages.md)
- ScreenClientTest
- Симуляция LAN
- Схема БД V1
- ServerDiscovery
- MessengerIntegrationTest
- project-map.py
- 🗺️ Карта проекта Joint
- javafx.scene.layout.StackPane
- ChatListener
- BuildInfo
- Terminal
- ServerView
- MessageType
- TokenService
- Row
- LanAddresses
- План ВКР v2: автономная система для команд разработчиков
- org.milk13.joint.protocol.api.UserSummary
- ProtocolDocTest
- .submit
- ConnectionRegistry
- ModifiedKeys
- Скрипт joint-server.sh
- qodana.yaml
- .retry
- Disconnect
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- GitOutput
- PlainClient.java
- ClientStoreTest
- Оформление десктопа (карточка 9.1)
- Motion.java
- Focus
- GoldenFilesTest
- JsonCodec

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
3. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
4. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
5. `Messenger` - 103 edges
6. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
7. `Статус Joint после этапа 7` - 85 edges
8. `server` - 82 edges
9. `ClientStore` - 80 edges
10. `MainView` - 80 edges

## Surprising Connections (you probably didn't know these)
- `Jackson 2.x в protocol` --references--> `JsonCodec`  [EXTRACTED]
  README.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Тексты других пользователей очищаются от escape-последовательностей` --references--> `Terminal`  [INFERRED]
  README.md → client-tui/src/main/java/org/milk13/joint/client/tui/Terminal.java
- `Лог «mDNS announcement sent» не доказывает приём; фильтр может отбрасывать multicast` --references--> `MdnsAdvertiser`  [INFERRED]
  README.md → server/src/main/java/org/milk13/joint/server/discovery/MdnsAdvertiser.java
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

## Communities (125 total, 41 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.03
Nodes (80): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать, BoardService.change: права → транзакция (изменение + version+1 + активность) → board.changed (+72 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (82): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, ServerProcess, Класс Fingerprints в protocol (C9), Порт занят — следующие девять; константы в ProtocolConstants, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим), Блокировка каталога данных: второй сервер на тех же данных не стартует, Опыт для диплома: матрица «условие сети × способ» в пространствах имён (lan-sim.sh) (+74 more)

### Community 2 - "DesktopUiTest"
Cohesion: 0.06
Nodes (9): JointDesktopApp, AccountsView.Choice, MainView.Exit, DesktopUiTest, Collecting, PulseWatch, TickingClock, TuiProcess (+1 more)

### Community 3 - "client-core"
Cohesion: 0.03
Nodes (94): AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, CLAUDE.md: контекст для агента, mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов (+86 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.05
Nodes (70): Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Поле ServerInfo.features (boards, profiles, tls, attachments, git, admin), Ссылка joint://j?… и QR-код (ZXing core); подтверждение отпечатка не спрашивается, PROTOCOL_VERSION остаётся 3, Режимы регистрации open/invite/closed (позже approval), роль новых, лимиты — в server_settings, Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Таблица режимов open / approval / invite / closed × без/с приглашением, GET /api/admin/addresses, настройка joint.public-addresses (+62 more)

### Community 5 - "client-android"
Cohesion: 0.11
Nodes (41): Android-шаблон отдельно в jointandroid; цель — модуль client-android, Android-шаблон отдельно в jointandroid; цель — модуль client-android, Сценарий: «Создать сеть» → точка Joint-XXXX → QR с сетью, паролем и приглашением; обычный QR Wi-Fi для гостя без приложения, Уровень D: общей сети нет — создать/найти/войти в сеть на Android, Linux, Windows, Файрвол: раздел «Другие не видят меня?» с командами ufw/firewalld/nftables и шагами Windows; sudo не вызывается, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение (+33 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (63): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Общие модули — только Android API 26 (animal-sniffer), Статус Joint после этапа 7, mDNS между машинами в симуляции LAN S1; на машине разработчика — нет (+55 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.08
Nodes (8): ApiException, AuthClient, Transport, JdkTransport, AuthApiTest, RestartPersistenceTest, SlowReceiverTest, SmallSendBuffer

### Community 8 - "DesktopUiTest.java"
Cohesion: 0.07
Nodes (10): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+2 more)

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.13
Nodes (3): Canvas, Area, Paint

### Community 10 - "ClientStore"
Cohesion: 0.13
Nodes (8): ClientStore, AccountsFile, LegacyServer, LegacySession, LegacySettings, SavedAccount, SavedServer, ServersFile

### Community 11 - "GoldenFilesTest.java"
Cohesion: 0.07
Nodes (21): GET /api/server — имя, версия протокола и возможности, POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, POST /api/chats — открыть личный чат или создать группу, POST /api/chats/{id}/read — отметка прочтения (204), не движется назад, WS auth {token}: первое сообщение за 10 с; отказ или тайм-аут завершают соединение с 1008, ApiError, AuthRequest (+13 more)

### Community 12 - "ChatConnection.java"
Cohesion: 0.06
Nodes (3): ProtocolConstants, Features, ProtocolException

### Community 13 - "Пользователи и история"
Cohesion: 0.11
Nodes (7): Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, ChatException, ChatRepository, Chat, Member, ChatService, PostResult

### Community 14 - "Messenger"
Cohesion: 0.14
Nodes (4): Messenger, Request, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 16 - "docs/testing.md"
Cohesion: 0.05
Nodes (40): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает, Docker Desktop (Windows/macOS): контейнеры в VM, обнаружение не ожидается; работает ручной адрес с -p (+32 more)

### Community 17 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.06
Nodes (83): B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], B2: Версия зависимости «из памяти» не существует, B4: Общий модуль использует API, которого нет на Android 8, B5: Новый тест с сервером попал в test или не запускается, B7: Правка скриптов сборки вносит устаревшие вызовы, DB1: Правка слитой миграции V1–V3 ломает контрольную сумму, DB2: ALTER TABLE в SQLite не добавляет внешние ключи; NOT NULL требует DEFAULT, DB3: Все транзакции — BEGIN IMMEDIATE [код: DatabaseConfig] (+75 more)

### Community 19 - ".width"
Cohesion: 0.09
Nodes (14): Bubbles, Row, Segment, Cells, Layout, BubblesTest, CellsTest, HintsTest (+6 more)

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.14
Nodes (3): PlainClient, Events, Words

### Community 21 - "docs/protocol.md"
Cohesion: 0.11
Nodes (21): После реализации раздел переносится в docs/protocol.md на английском, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, Код ошибки bad_request (400/405), Код ошибки forbidden (403) (+13 more)

### Community 23 - "AuthService"
Cohesion: 0.09
Nodes (6): Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), AuthController, AuthException, AuthService, UserRepository, StoredUser

### Community 27 - "Channel"
Cohesion: 0.08
Nodes (7): WebSocketChannel, Listener, Channel, ListenerAdapter, Link, Transport, Messenger.Listener

### Community 28 - "ServerDiscovery"
Cohesion: 0.16
Nodes (8): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED

### Community 29 - "Десктоп: окна и листы"
Cohesion: 0.10
Nodes (5): AccountsView, LoginView, SettingsSheet, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 30 - "client-core"
Cohesion: 0.07
Nodes (43): HeartbeatTimeoutException, ConnectionDiagnostics (планируемый класс client-core), direct: прокси явно выключен; сбой маршрута без перехода на другой, Route (планируемый класс client-core), Целевая картина модулей: client-texts, client-okhttp, client-android, packaging/docker, TrustPolicy (планируемый класс client-core), VPN — это адрес сервера внутри VPN и ручной ввод; mDNS через VPN не ожидается, Создание Wi-Fi — P1; через интернет — VPN-адрес или Tor через socks5; NAT/DHT/libp2p не делаем (+35 more)

### Community 31 - "LineEditor"
Cohesion: 0.13
Nodes (3): LineEditor, LoginView, LineEditorTest

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.08
Nodes (24): ./gradlew buildAndInstall: сборка, все тесты, установка, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect (+16 more)

### Community 33 - "ClientConnection"
Cohesion: 0.10
Nodes (3): ChatWebSocketHandler, ClientConnection, Outgoing

### Community 34 - "UserService"
Cohesion: 0.10
Nodes (12): Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, GET /api/chats — чаты пользователя, самый активный первым, GET /api/chats/{id}/messages (limit, before, after) — история чата, GET /api/me — пользователь токена и его текущая роль (проверка сессии при переподключении), GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), POST /api/chats/{id}/members — добавить участника в группу, PUT /api/users/{name}/role — смена роли пользователя, AddMemberRequest (+4 more)

### Community 35 - "Joint mDNS host check (отчёт о хосте)"
Cohesion: 0.18
Nodes (13): JointTui, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080 (+5 more)

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.10
Nodes (10): Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), mDNS: только IPv4; виртуальные интерфейсы тоже объявляются, MdnsAdvertiser использует waitForAnnounced из impl JmDNS, RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, JointProperties, MdnsAdvertiser (+2 more)

### Community 38 - "org.springframework.context.annotation.Bean"
Cohesion: 0.16
Nodes (4): Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), DatabaseConfig, WebSocketConfig, Миграция V2__chats.sql: chats, chat_members, копия базы в backups перед миграцией

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "Joint stage 5: роли сервера (владелец, администратор, участник, гость)"
Cohesion: 0.11
Nodes (22): guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость), Git: ничего не закоммичено, сервер и данные пользователя не затрагивались (+14 more)

### Community 41 - ".open"
Cohesion: 0.13
Nodes (10): ChatConnectionTest, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, AckPayload, ChatMessagePayload (+2 more)

### Community 42 - "Joint stage 2: локальная проверка и передача Opus 5.5"
Cohesion: 0.13
Nodes (20): Резервная ветка backup/pre-stage2-2026-11-15, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26), Проверка client-desktop guiTest: PASS (1 JavaFX UI-тест, скриншоты), Установленный joint-server start/status/stop: PASS, Проверка lanSimulation: PASS, 10 из 10 (три виртуальных узла), Ручной обмен двух пользователей в TUI: PASS по сообщению владельца, Проверка uninstallJoint и переустановки: PASS, SQLite сохранена (+12 more)

### Community 43 - "RestErrorHandler"
Cohesion: 0.11
Nodes (8): Карточка 7.3. Возможности сервера и общее исключение, Демонстрация, Карточка 7.3. Возможности сервера и общее исключение, Проверки, Сделано, RestErrorHandler, JointException, RestErrorHandlerTest

### Community 46 - ".get"
Cohesion: 0.14
Nodes (3): Messages, MessagesTest, Тексты в messages.properties и messages_ru.properties; MessagesTest сверяет ключи

### Community 47 - "ServerAddress"
Cohesion: 0.12
Nodes (6): ServerAddress, ServerAddressTest, ServerView, Entry, ServerProblem, P3. Адрес host: принимается как порт по умолчанию 8080

### Community 48 - "Override"
Cohesion: 0.13
Nodes (4): Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "Joint stage 6: полноэкранный терминальный клиент"
Cohesion: 0.10
Nodes (23): Keys, StartScreen, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen) (+15 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.11
Nodes (20): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-core: JointApi, ChatConnection v2, Messenger (автопереподключение 1/2/5/10/30 с, состояния доставки), Joint stage 4: чаты, личные диалоги, группы, Ограничение среды: около 1 ГБ свободной памяти, сторож памяти, Android не собирался (+12 more)

### Community 51 - ".connect"
Cohesion: 0.13
Nodes (6): Медленный клиент: отдельная очередь из 500 кадров, код 4500 при переполнении, Штатная остановка WebSocket с кодом 1001 (7.2), Heartbeat сервера: ping через 30 с, срок ответа 60 с (7.2), ConnectionLifecycleTest, StalledClient, Frame

### Community 52 - "CI: сборка"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 53 - "org.milk13.joint.client.core.ServerAddress"
Cohesion: 0.19
Nodes (5): Outcome, LOG_IN_AGAIN, QUIT, SWITCH, Session

### Community 54 - "Listener"
Cohesion: 0.14
Nodes (8): Listener, State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST

### Community 55 - "Roles"
Cohesion: 0.11
Nodes (13): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, Роль admin (администратор): member↔guest, добавление в свои группы, Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, Роль guest (гость): читает общий чат, пишет только в чаты, куда его добавили, Роль member (участник): чаты, пользователи, личные чаты, группы, Роль owner (владелец): первый пользователь, ровно один, Роли сервера: owner, admin, member, guest (одна роль на весь сервер, не на чат), Права досок: гость читает, участник меняет карточки, управляющий группой — доски и колонки (+5 more)

### Community 56 - "RolePermissionTest"
Cohesion: 0.12
Nodes (6): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatPermissionTest, RoleConfigurationTest, RolePermissionTest, TestUser, Проверка «тесты прав умеют падать»: 7 из 7 отключённых проверок роли пойманы

### Community 58 - "Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий)"
Cohesion: 0.25
Nodes (9): Карточка 7.4. Идемпотентность сообщений, C2. Идемпотентность сообщений (этап 7, миграция V4), Повтор в том же чате — не сохранять и не рассылать, вернуть сообщение и ack; в другом чате — bad_request, messages.client_id + уникальный индекс (author_id, client_id), ChatConnection.sendMessage(chatId, text, envelopeId); Messenger шлёт Pending.localId, Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий), Карточка 7.4b Досылка после обрыва (P1, сложность средняя, риск средний), Автоматический повтор после переподключения (7.4b, P1) (+1 more)

### Community 59 - "Connection"
Cohesion: 0.15
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 60 - "Dialog"
Cohesion: 0.07
Nodes (12): AccountsView, ConfirmDialog, Dialog, GroupDialog, HelpDialog, PeopleDialog, UserPicker, View (+4 more)

### Community 61 - "Ui"
Cohesion: 0.08
Nodes (5): Choice, Background, StartScreen, StringConverter<>, Ui

### Community 62 - "VirtualScreen"
Cohesion: 0.11
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 63 - "org.milk13.joint.protocol.api.ChatSummary"
Cohesion: 0.16
Nodes (7): ChatCell, UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - ".publishConversation"
Cohesion: 0.33
Nodes (3): Conversation, History, Line

### Community 65 - "MigrationTest"
Cohesion: 0.29
Nodes (4): Роли после обновления: старейший аккаунт — владелец, остальные — участники, MigrationTest: сохранение аккаунтов, чатов и сообщений при миграции схем 1–3, MigrationTest, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle)

### Community 66 - "Joint: проверка проекта и задание на доработку"
Cohesion: 0.08
Nodes (32): Этап 1 (выполнен), clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P1. Обнаружение mDNS не проходит в текущей среде, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService) (+24 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.05
Nodes (68): Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, «Первый зарегистрировавшийся — владелец» только для разработки, с предупреждением, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Миграция V6 — активность досок, Миграция V9 — вложения, Контейнер: в сети-мосте маяк не слышен; --network host или приглашение; joint.public-addresses (+60 more)

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.19
Nodes (14): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+6 more)

### Community 72 - "ServerDiscovery"
Cohesion: 0.17
Nodes (9): ServerDiscovery, InterfaceReport, Result, ServiceListener, ServerDiscoveryTest, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId, joint-tui --discover — что mDNS находит на каждом интерфейсе, ServerDiscoveryTest при JOINT_MDNS_TEST=1: ошибка, два запуска (+1 more)

### Community 73 - "MessengerIntegrationTest"
Cohesion: 0.22
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 76 - "javafx.scene.layout.StackPane"
Cohesion: 0.16
Nodes (5): Branding, Logo, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Брендинг: joint-logo-512.png с прозрачным фоном, пересозданный joint-icon-256.png, Терминальный клиент: новые команды /chats /open /dm /group /add /users /older /lang /logout; построчный режим

### Community 77 - "ChatListener"
Cohesion: 0.15
Nodes (3): ChatListener, WS error {ref, code, message}, ErrorPayload

### Community 78 - "BuildInfo"
Cohesion: 0.13
Nodes (4): DesktopLauncher, BuildInfo, BuildInfoTest, JointServerApplication

### Community 79 - "Terminal"
Cohesion: 0.21
Nodes (4): Terminal, U8: Текст другого пользователя управляет терминалом [было], Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 82 - "MessageType"
Cohesion: 0.21
Nodes (9): PR1: Новый тип сообщения добавлен не везде, MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED (+1 more)

### Community 83 - "TokenService"
Cohesion: 0.08
Nodes (6): POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 84 - "Row"
Cohesion: 0.13
Nodes (4): Messenger.Listener, MessageCell, Row, EarlierMessagesTest

### Community 85 - "LanAddresses"
Cohesion: 0.28
Nodes (4): LanAddresses, LanAddress, Scan, LanAddresses существует дважды (server и client-core)

### Community 86 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.05
Nodes (69): Закрытие этапа 7: отчёт STAGE7_FOUNDATION, тег stage-7-foundation, Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, Docker/Podman: образ, compose с томом и health check; mDNS только --network host, E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Android-клиент отсутствует (шаблон вне репозитория) (+61 more)

### Community 87 - "org.milk13.joint.protocol.api.UserSummary"
Cohesion: 0.26
Nodes (4): PeopleSheet, PersonCell, StringConverter<>, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 90 - "ConnectionRegistry"
Cohesion: 0.20
Nodes (6): Карточка 7.2. Реестр WebSocket-соединений, Демонстрация и границы проверки, Изменения, Карточка 7.2. Реестр WebSocket-соединений, Проверки, ConnectionRegistry

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 94 - ".retry"
Cohesion: 0.22
Nodes (5): Delivery, DELIVERED, FAILED, SENDING, Pending

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.18
Nodes (3): git(), GitOutput, Params

### Community 112 - "ClientStoreTest"
Cohesion: 0.12
Nodes (4): Settings, ClientStoreTest, ConcurrentWriter, TestClock

### Community 120 - "Focus"
Cohesion: 0.50
Nodes (4): Focus, CHATS, HISTORY, INPUT

### Community 129 - "JsonCodec"
Cohesion: 0.08
Nodes (7): ChatConnection, Receiver, Первая веха Android: connectedCheck — регистрация через AuthClient, ChatConnection, история, сообщение, JsonCodec, Соглашения REST: JSON UTF-8, null-поля опускаются, неизвестные поля игнорируются, время ISO-8601 UTC, Неизвестный тип WS считался битым сообщением; теперь UnknownMessageTypeException, JsonCodec, UnknownMessageTypeException

## Knowledge Gaps
- **141 isolated node(s):** `CHATS`, `HISTORY`, `INPUT`, `CANNOT_LISTEN`, `ERROR` (+136 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 502 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **41 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `VPN, прокси и маршруты`, `JsonCodec`, `Подключение без настройки (D19–D25)`, `client-core`, `client-android`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `ChatConnection.java`, `Пользователи и история`, `.get`, `Подводные камни (docs/plan/pitfalls.md)`, `TUI: построчный клиент`, `docs/protocol.md`, `ScreenClient`, `client-core`, `JointApi`, `Joint stage 5: роли сервера (владелец, администратор, участник, гость)`, `RestErrorHandler`, `ServerAddress`, `Joint stage 6: полноэкранный терминальный клиент`, `Отчёт этапа 4 и ревью`, `Listener`, `Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий)`, `org.milk13.joint.protocol.api.ChatSummary`, `.publishConversation`, `Этапы и карточки задач (docs/plan/stages.md)`, `ScreenClientTest`, `MessengerIntegrationTest`, `MessageType`, `org.milk13.joint.protocol.api.UserSummary`, `.submit`, `.retry`, `Disconnect`?**
  _High betweenness centrality (0.068) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHATS`, `HISTORY`, `INPUT` to the rest of the system?**
  _141 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.03397893306150187 - nodes in this community are weakly interconnected._
- **Why does `Этапы и карточки задач (docs/plan/stages.md)` connect `Этапы и карточки задач (docs/plan/stages.md)` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `client-core`, `Доски задач: решения и контракты`, `client-android`, `🗺️ Карта проекта Joint`, `Подводные камни (docs/plan/pitfalls.md)`, `План ВКР v2: автономная система для команд разработчиков`, `Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий)`, `client-core`?**
  _High betweenness centrality (0.047) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.04042715484363082 - nodes in this community are weakly interconnected._
- **Why does `ServerAddress` connect `ServerAddress` to `VPN, прокси и маршруты`, `client-core`, `Серверные тесты и ошибки API`, `Messenger`, `.get`, `docs/testing.md`, `ioexception`, `list`, `ScreenClient`, `ScreenClient.java`, `LineEditor`, `JointApi`, `.open`, `RecordingListener`, `Отчёт этапа 4 и ревью`, `.connect`, `Listener`, `RolePermissionTest`, `Connection`, `ScreenClientTest`, `ServerDiscovery`?**
  _High betweenness centrality (0.045) - this node is a cross-community bridge._