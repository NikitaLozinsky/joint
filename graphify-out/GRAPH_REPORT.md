# Graph Report - joint  (2026-11-30)

## Corpus Check
- cluster-only mode — file stats not available

## Summary
- 3553 nodes · 11808 edges · 125 communities (75 shown, 50 thin omitted)
- Extraction: 85% EXTRACTED · 15% INFERRED · 0% AMBIGUOUS · INFERRED: 1773 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `2671541b`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- VPN, прокси и маршруты
- Подключение без настройки (D19–D25)
- DesktopUiTest
- CLAUDE.md: контекст для агента
- Доски задач: решения и контракты
- Этапы и карточки задач (docs/plan/stages.md)
- Честное состояние и чаты
- Серверные тесты и ошибки API
- ConnectionProblem
- TUI: отрисовка Canvas
- ClientStore
- GoldenFilesTest.java
- Пользователи и история
- .connect
- .get
- docs/testing.md
- Подводные камни (docs/plan/pitfalls.md)
- Messages
- TUI: построчный клиент
- client-core
- list
- AuthService
- ScreenClient
- Десктоп: MainView
- ServerInfo
- Channel
- MulticastSelfTest
- Десктоп: окна и листы
- MigrationTest.java
- LineEditor
- Установка и быстрый старт Linux
- ClientConnection
- UserService
- Joint mDNS host check (отчёт о хосте)
- JointApi
- MdnsAdvertiser
- JointProperties
- CI: Qodana
- Joint stage 5: роли сервера (владелец, администратор, участник, гость)
- Этап 14. Свой сервер: мастер, контейнер, маршруты
- Joint stage 2: локальная проверка и передача Opus 5.5
- RestErrorHandler
- client-desktop
- RecordingListener
- .width
- ServerAddress
- Override
- Joint stage 6: полноэкранный терминальный клиент
- Отчёт этапа 4 и ревью
- Profile
- CI: сборка
- ClientStoreTest.java
- AuthClient
- docs/protocol.md
- RolePermissionTest
- ChatApiTest
- JointDesktopApp.java
- Connection
- Dialog
- Ui
- VirtualScreen
- org.milk13.joint.protocol.api.ChatSummary
- Collecting
- ChatPermissionTest
- Joint: проверка проекта и задание на доработку
- application.yml
- Этап 15. Вложения и Git
- .directChatsGroupsAndTheSavedSession
- Симуляция LAN
- Схема БД V1
- ServerDiscovery
- MessengerIntegrationTest
- project-map.py
- 🗺️ Карта проекта Joint
- javafx.scene.layout.StackPane
- TestClock
- BuildInfo
- Terminal
- ScreenClientTest
- ServerView
- TokenService
- .earlierAdded
- RoleConfigurationTest
- План ВКР v2: автономная система для команд разработчиков
- org.milk13.joint.protocol.api.UserSummary
- ProtocolDocTest
- .publishConversation
- History
- Скрипт joint-server.sh
- qodana.yaml
- org.junit.jupiter.api.Test
- Disconnect
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- GitOutput
- AccountsView
- Line
- StringConverter<>
- Оформление десктопа (карточка 9.1)
- Motion.java
- Messenger
- Focus
- Words
- GoldenFilesTest
- Override
- ChatConnection

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
3. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
4. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
5. `Messenger` - 103 edges
6. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
7. `Status (после этапа 6)` - 85 edges
8. `server` - 82 edges
9. `MainView` - 80 edges
10. `ServerAddress` - 79 edges

## Surprising Connections (you probably didn't know these)
- `Изменения` --references--> `ConnectionRegistry`  [INFERRED]
  CARD7_2_CONNECTION_REGISTRY_2026-11-29.md → server/src/main/java/org/milk13/joint/server/realtime/ConnectionRegistry.java
- `Jackson 2.x в protocol` --references--> `JsonCodec`  [EXTRACTED]
  README.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Ограничение: ширина некоторых эмодзи различается в терминалах` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Тексты других пользователей очищаются от escape-последовательностей` --references--> `Terminal`  [INFERRED]
  README.md → client-tui/src/main/java/org/milk13/joint/client/tui/Terminal.java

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

## Communities (125 total, 50 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.04
Nodes (75): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать, BoardService.change: права → транзакция (изменение + version+1 + активность) → board.changed (+67 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (88): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, ServerProcess, Порт занят — следующие девять; константы в ProtocolConstants, UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Этап 17 своих миграций не добавляет (server-id — файл, заявки в V8), UDP-маяк: запрос-ответ широковещательно и обход подсети; сервер сам не рассылает, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим) (+80 more)

### Community 3 - "CLAUDE.md: контекст для агента"
Cohesion: 0.03
Nodes (57): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Android-шаблон отдельно в jointandroid; цель — модуль client-android, CLAUDE.md: контекст для агента (+49 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.04
Nodes (81): Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Миграция V6 — активность досок, Режимы регистрации open/invite/closed (позже approval), роль новых, лимиты — в server_settings, Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Таблица режимов open / approval / invite / closed × без/с приглашением, GET /api/admin/addresses, настройка joint.public-addresses, BoardPatch(boardId, chatId, version, actor, summary, deleted, resync, columns, cards, removed…) (+73 more)

### Community 5 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.07
Nodes (68): Уровень D: общей сети нет — создать/найти/войти в сеть на Android, Linux, Windows, Своё второе устройство: QR на две минуты, вход тем же пользователем без пароля (P1), C9. Приглашения, заявки, второе устройство, C9.4 Второе устройство: POST /api/me/device-links, /api/auth/device-link (2 мин, одноразовый), A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android» (+60 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (64): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Общие модули — только Android API 26 (animal-sniffer), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, TUI полноэкранный — ScreenClientTest, tmux (+56 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.09
Nodes (4): ApiException, ChatKinds, SlowReceiverTest, SmallSendBuffer

### Community 8 - "ConnectionProblem"
Cohesion: 0.22
Nodes (9): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+1 more)

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.11
Nodes (4): AccountsView, Canvas, Area, Paint

### Community 10 - "ClientStore"
Cohesion: 0.12
Nodes (8): ClientStore, AccountsFile, LegacyServer, LegacySession, LegacySettings, SavedServer, ServersFile, ClientStoreTest

### Community 11 - "GoldenFilesTest.java"
Cohesion: 0.06
Nodes (28): POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, ApiError, AuthRequest, AuthResponse, ChatSummary, CreateChatRequest, ReadRequest (+20 more)

### Community 13 - "Пользователи и история"
Cohesion: 0.09
Nodes (10): Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, Отметка прочтения не движется назад и не дальше новейшего сообщения, ChatException, ChatRepository, Chat, Member (+2 more)

### Community 14 - ".connect"
Cohesion: 0.14
Nodes (7): Request, State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT

### Community 16 - "docs/testing.md"
Cohesion: 0.05
Nodes (41): ServerDiscoveryTest, Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает (+33 more)

### Community 17 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.07
Nodes (76): B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], B2: Версия зависимости «из памяти» не существует, B3: repositoriesMode = FAIL_ON_PROJECT_REPOS [код], B5: Новый тест с сервером попал в test или не запускается, B6: Конфликт каталогов версий Android-шаблона и проекта (junit 4.13.2 и 6.0.3) [код], B7: Правка скриптов сборки вносит устаревшие вызовы, DB1: Правка слитой миграции V1–V3 ломает контрольную сумму, DB2: ALTER TABLE в SQLite не добавляет внешние ключи; NOT NULL требует DEFAULT (+68 more)

### Community 19 - "Messages"
Cohesion: 0.09
Nodes (16): Messages, MessagesTest, Bubbles, Row, Segment, BubblesTest, HintsTest, TerminalTest (+8 more)

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.13
Nodes (6): PlainClient, Events, Outcome, LOG_IN_AGAIN, QUIT, SWITCH

### Community 21 - "client-core"
Cohesion: 0.06
Nodes (53): Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, HeartbeatTimeoutException, Transport, WebSocketChannel, Listener, JdkTransport, ConnectionDiagnostics (планируемый класс client-core) (+45 more)

### Community 23 - "AuthService"
Cohesion: 0.14
Nodes (5): Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), AuthService, UserRepository, StoredUser

### Community 24 - "ScreenClient"
Cohesion: 0.12
Nodes (4): ScreenClient, Toast, View, Строка клавиш внизу; в узком окне подсказки убираются

### Community 25 - "Десктоп: MainView"
Cohesion: 0.11
Nodes (4): MainView, Exit, MessageCell, Row

### Community 26 - "ServerInfo"
Cohesion: 0.53
Nodes (3): GET /api/server — имя, версия протокола и возможности, ServerInfo, ServerInfoController

### Community 27 - "Channel"
Cohesion: 0.09
Nodes (5): Channel, ListenerAdapter, Link, Transport, Messenger.Listener

### Community 28 - "MulticastSelfTest"
Cohesion: 0.11
Nodes (11): LanAddresses, LanAddress, Scan, MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR (+3 more)

### Community 31 - "LineEditor"
Cohesion: 0.13
Nodes (3): LineEditor, LoginView, LineEditorTest

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.08
Nodes (24): ./gradlew buildAndInstall: сборка, все тесты, установка, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect, Вывод «mDNS check» и детали в ~/.local/state/joint/discovery-check.txt; ручные адреса localhost:8080 и LAN-IP (+16 more)

### Community 33 - "ClientConnection"
Cohesion: 0.09
Nodes (4): ChatWebSocketHandler, ClientConnection, Outgoing, ClientConnectionTest

### Community 34 - "UserService"
Cohesion: 0.06
Nodes (18): Карточка 7.2. Реестр WebSocket-соединений, Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, GET /api/chats — чаты пользователя, самый активный первым, GET /api/chats/{id}/messages (limit, before, after) — история чата, GET /api/me — пользователь токена и его текущая роль (проверка сессии при переподключении), GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, POST /api/chats — открыть личный чат или создать группу (+10 more)

### Community 35 - "Joint mDNS host check (отчёт о хосте)"
Cohesion: 0.11
Nodes (25): Этап 3 (выполнен), 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN) (+17 more)

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.16
Nodes (3): Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, LanAddresses, MdnsAdvertiser

### Community 38 - "JointProperties"
Cohesion: 0.10
Nodes (10): Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, DatabaseConfig, JointProperties, WebSocketConfig, Миграция V2__chats.sql: chats, chat_members, копия базы в backups перед миграцией (+2 more)

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "Joint stage 5: роли сервера (владелец, администратор, участник, гость)"
Cohesion: 0.10
Nodes (23): guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость) (+15 more)

### Community 41 - "Этап 14. Свой сервер: мастер, контейнер, маршруты"
Cohesion: 0.12
Nodes (17): direct: прокси явно выключен; сбой маршрута без перехода на другой, «Первый зарегистрировавшийся — владелец» только для разработки, с предупреждением, VPN — это адрес сервера внутри VPN и ручной ввод; mDNS через VPN не ожидается, Создание Wi-Fi — P1; через интернет — VPN-адрес или Tor через socks5; NAT/DHT/libp2p не делаем, Контейнер: в сети-мосте маяк не слышен; --network host или приглашение; joint.public-addresses, Скрытый сервис Tor: .onion без публичного IP, маршрут socks5 из D12 (P1, 17.11), VPN-оверлей (WireGuard, ZeroTier, Tailscale, Headscale): работает уже — адрес VPN в приглашении, L21: Адрес .onion разрешается локально (утечка в DNS) (+9 more)

### Community 42 - "Joint stage 2: локальная проверка и передача Opus 5.5"
Cohesion: 0.12
Nodes (23): Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26), Проверка client-desktop guiTest: PASS (1 JavaFX UI-тест, скриншоты), Установленный joint-server start/status/stop: PASS, Проверка lanSimulation: PASS, 10 из 10 (три виртуальных узла) (+15 more)

### Community 43 - "RestErrorHandler"
Cohesion: 0.10
Nodes (10): Карточка 7.3. Возможности сервера и общее исключение, Демонстрация, Карточка 7.3. Возможности сервера и общее исключение, Проверки, Сделано, ServerInfo.features и общий HTTP-обработчик ошибок (7.3), AuthException, RestErrorHandler (+2 more)

### Community 44 - "client-desktop"
Cohesion: 0.15
Nodes (30): Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, Текущее устройство модулей (коммит d9f64aa), TUI: /invite рисует QR, /requests, /approve N, /reject N, Раздел ловушек: Интерфейс, U1: Переименован id элемента — DesktopUiTest падает или перестаёт проверять, U10: Снимки экрана сделаны, но никто не посмотрел, U2: Строка прямо в коде, U3: Изменение интерфейса из чужого потока (+22 more)

### Community 46 - ".width"
Cohesion: 0.23
Nodes (3): Cells, Layout, CellsTest

### Community 47 - "ServerAddress"
Cohesion: 0.12
Nodes (5): ServerAddress, ServerAddressTest, ServerView, Entry, ServerProblem

### Community 48 - "Override"
Cohesion: 0.13
Nodes (4): Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "Joint stage 6: полноэкранный терминальный клиент"
Cohesion: 0.10
Nodes (24): StartScreen, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen) (+16 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.08
Nodes (25): Logo, P1. Транспорт передаёт пароль и сообщения открытым текстом, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-core: JointApi, ChatConnection v2, Messenger (автопереподключение 1/2/5/10/30 с, состояния доставки) (+17 more)

### Community 51 - "Profile"
Cohesion: 0.18
Nodes (3): Profile, SavedAccount, Session

### Community 52 - "CI: сборка"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 54 - "AuthClient"
Cohesion: 0.11
Nodes (7): AuthClient, Роли после обновления: старейший аккаунт — владелец, остальные — участники, Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), MigrationTest: сохранение аккаунтов, чатов и сообщений при миграции схем 1–3, AuthApiTest, MigrationTest, RestartPersistenceTest

### Community 55 - "docs/protocol.md"
Cohesion: 0.07
Nodes (31): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, После реализации раздел переносится в docs/protocol.md на английском, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, Код ошибки bad_request (400/405), Код ошибки forbidden (403), Формат ошибки {code, message}: клиент ветвится по code и показывает свой локализованный текст (+23 more)

### Community 58 - "JointDesktopApp.java"
Cohesion: 0.12
Nodes (3): Background, AccountsView.Choice, MainView.Exit

### Community 59 - "Connection"
Cohesion: 0.07
Nodes (11): Демонстрация и границы проверки, Изменения, Карточка 7.2. Реестр WebSocket-соединений, Проверки, FakeWebSocketServer, Connection, Script, Медленный клиент: отдельная очередь из 500 кадров, код 4500 при переполнении (+3 more)

### Community 60 - "Dialog"
Cohesion: 0.08
Nodes (10): ConfirmDialog, Dialog, GroupDialog, HelpDialog, PeopleDialog, UserPicker, Hint, Клавиши TUI: Tab, ↑/↓, Enter, Ctrl+N, Ctrl+G, Ctrl+A, Ctrl+P, F2 язык, F1 справка, Ctrl+L выход, Esc (+2 more)

### Community 61 - "Ui"
Cohesion: 0.12
Nodes (7): LoginView, SettingsSheet, StartScreen, Ui, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 62 - "VirtualScreen"
Cohesion: 0.09
Nodes (5): Keys, VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста, Ограничение: Ctrl-сочетания при русской раскладке зависят от терминала

### Community 63 - "org.milk13.joint.protocol.api.ChatSummary"
Cohesion: 0.18
Nodes (7): ChatCell, UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 66 - "Joint: проверка проекта и задание на доработку"
Cohesion: 0.14
Nodes (17): Этап 1 (выполнен), clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService), P2. Ошибочный ответ WebSocket при входе приводит к ожиданию тайм-аута 10 с (+9 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Этап 15. Вложения и Git"
Cohesion: 0.19
Nodes (15): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Миграция V9 — вложения, C7. Вложения и Git (этап 15, миграция V9), Имя файла — только для показа; сервер не строит путь; непривязанные старше суток удаляются, meta git-bundle: branch, head, commits, Таблица attachments (kind file|git-bundle, sha256, meta) + messages.attachment_id, Привязка к плану ВКР по месяцам: ноябрь–апрель, заморозка функций в апреле (+7 more)

### Community 69 - ".directChatsGroupsAndTheSavedSession"
Cohesion: 0.26
Nodes (3): TuiProcess, TuiProcessTest, Процессы тестов (ServerProcess, TuiProcess) останавливаются в finally; малая куча -Xmx256m/-Xmx96m

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.19
Nodes (14): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+6 more)

### Community 72 - "ServerDiscovery"
Cohesion: 0.14
Nodes (8): ServerDiscovery, InterfaceReport, Result, ServiceListener, JointTui, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows)

### Community 73 - "MessengerIntegrationTest"
Cohesion: 0.23
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 78 - "BuildInfo"
Cohesion: 0.14
Nodes (4): DesktopLauncher, BuildInfo, BuildInfoTest, JointServerApplication

### Community 79 - "Terminal"
Cohesion: 0.18
Nodes (3): Terminal, Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 80 - "ScreenClientTest"
Cohesion: 0.22
Nodes (3): TickingClock, ScreenClientTest, Messenger.Listener

### Community 83 - "TokenService"
Cohesion: 0.07
Nodes (6): BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, SecurityConfig, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 86 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.04
Nodes (77): Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, Docker/Podman: образ, compose с томом и health check; mDNS только --network host, E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Git на десктопе отсутствует (+69 more)

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.18
Nodes (3): git(), GitOutput, Params

### Community 111 - "Line"
Cohesion: 0.22
Nodes (7): Conversation, Delivery, DELIVERED, FAILED, SENDING, Line, Pending

### Community 116 - "Messenger"
Cohesion: 0.17
Nodes (5): Messenger, Listener, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 119 - "Focus"
Cohesion: 0.50
Nodes (4): Focus, CHATS, HISTORY, INPUT

### Community 129 - "ChatConnection"
Cohesion: 0.07
Nodes (15): ChatConnection, Receiver, ChatListener, ChatConnectionTest, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener (+7 more)

## Knowledge Gaps
- **141 isolated node(s):** `DELIVERED`, `FAILED`, `SENDING`, `CHATS`, `HISTORY` (+136 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 501 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **50 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `VPN, прокси и маршруты`, `ChatConnection`, `Подключение без настройки (D19–D25)`, `CLAUDE.md: контекст для агента`, `Доски задач: решения и контракты`, `Этапы и карточки задач (docs/plan/stages.md)`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `Пользователи и история`, `.connect`, `.get`, `Подводные камни (docs/plan/pitfalls.md)`, `TUI: построчный клиент`, `client-core`, `list`, `Десктоп: MainView`, `JointApi`, `Joint stage 5: роли сервера (владелец, администратор, участник, гость)`, `ServerAddress`, `Joint stage 6: полноэкранный терминальный клиент`, `Отчёт этапа 4 и ревью`, `docs/protocol.md`, `org.milk13.joint.protocol.api.ChatSummary`, `MessengerIntegrationTest`, `ScreenClientTest`, `ChatConnection.java`, `.publishConversation`, `History`, `.readsCapabilitiesFromOldAndNewServerResponses`, `Disconnect`, `Line`?**
  _High betweenness centrality (0.079) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `DELIVERED`, `FAILED`, `SENDING` to the rest of the system?**
  _141 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.03522012578616352 - nodes in this community are weakly interconnected._
- **Why does `ServerAddress` connect `ServerAddress` to `VPN, прокси и маршруты`, `ChatConnection`, `Серверные тесты и ошибки API`, `ScreenClient.java`, `.get`, `docs/testing.md`, `DesktopUiTest.java`, `client-core`, `list`, `ScreenClient`, `MigrationTest.java`, `LineEditor`, `JointApi`, `RecordingListener`, `Отчёт этапа 4 и ревью`, `Profile`, `AuthClient`, `RolePermissionTest`, `ChatApiTest`, `Connection`, `ChatPermissionTest`, `Joint: проверка проекта и задание на доработку`, `ServerDiscovery`, `Terminal`, `ScreenClientTest`, `RoleConfigurationTest`, `Messenger`?**
  _High betweenness centrality (0.050) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.03824273072060683 - nodes in this community are weakly interconnected._
- **Why does `ClientStore` connect `ClientStore` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `ScreenClient.java`, `docs/testing.md`, `DesktopUiTest.java`, `Messages`, `TUI: построчный клиент`, `client-core`, `list`, `ScreenClient`, `Установка и быстрый старт Linux`, `ClientConnection`, `ServerAddress`, `Joint stage 6: полноэкранный терминальный клиент`, `Отчёт этапа 4 и ревью`, `Profile`, `ClientStoreTest.java`, `Ui`, `.directChatsGroupsAndTheSavedSession`, `Terminal`, `ScreenClientTest`?**
  _High betweenness centrality (0.045) - this node is a cross-community bridge._