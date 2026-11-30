# Graph Report - joint  (2026-11-30)

## Corpus Check
- cluster-only mode — file stats not available

## Summary
- 3554 nodes · 11812 edges · 123 communities (82 shown, 41 thin omitted)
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
- client-core
- Доски задач: решения и контракты
- Подводные камни (docs/plan/pitfalls.md)
- Честное состояние и чаты
- Серверные тесты и ошибки API
- MessagesTest.java
- TUI: отрисовка Canvas
- ClientStore
- GoldenFilesTest.java
- DesktopUiTest.java
- Пользователи и история
- Messenger
- .get
- docs/testing.md
- Подводные камни (docs/plan/pitfalls.md)
- ClientStore.java
- Messages
- TUI: построчный клиент
- docs/protocol.md
- AuthService
- ScreenClient
- Десктоп: MainView
- План работ Joint: как им пользоваться (docs/plan/README.md)
- Channel
- ServerDiscovery
- Десктоп: окна и листы
- README Joint
- LineEditor
- Установка и быстрый старт Linux
- ClientConnection
- UserService
- Joint mDNS host check (отчёт о хосте)
- JointApi
- MdnsAdvertiser
- SecurityConfig.java
- CI: Qodana
- Joint stage 5: роли сервера (владелец, администратор, участник, гость)
- .open
- Joint stage 2: локальная проверка и передача Opus 5.5
- RestErrorHandler
- client-desktop
- RecordingListener
- JointDesktopApp
- ServerAddress
- Override
- Joint stage 6: полноэкранный терминальный клиент
- Отчёт этапа 4 и ревью
- .connect
- CI: сборка
- Listener
- Transport
- Roles
- RolePermissionTest
- org.junit.jupiter.api.Test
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
- Этапы и карточки задач (docs/plan/stages.md)
- .directChatsGroupsAndTheSavedSession
- Симуляция LAN
- Схема БД V1
- Override
- MessengerIntegrationTest
- project-map.py
- 🗺️ Карта проекта Joint
- javafx.scene.layout.StackPane
- Override
- BuildInfo
- Terminal
- TickingClock
- ServerView
- MessageType
- TokenService
- Row
- SecurityErrorWriter.java
- План ВКР v2: автономная система для команд разработчиков
- org.milk13.joint.protocol.api.UserSummary
- ProtocolDocTest
- .publishConversation
- ConnectionRegistry
- MigrationTest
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
- StringConverter<>
- Оформление десктопа (карточка 9.1)
- Motion.java
- GoldenFilesTest
- Override
- JsonCodec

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
- `Jackson 2.x в protocol` --references--> `JsonCodec`  [EXTRACTED]
  README.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Ограничение: ширина некоторых эмодзи различается в терминалах` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Тексты других пользователей очищаются от escape-последовательностей` --references--> `Terminal`  [INFERRED]
  README.md → client-tui/src/main/java/org/milk13/joint/client/tui/Terminal.java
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

## Communities (123 total, 41 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.04
Nodes (66): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать (+58 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.05
Nodes (61): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, Класс Fingerprints в protocol (C9), UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, Этап 17 своих миграций не добавляет (server-id — файл, заявки в V8), Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим), Подключение без настройки (docs/plan/connectivity.md), Та же машина в роли сервера не примет входящие, пока владелец не разрешит порт — приложение распознаёт и подсказывает (+53 more)

### Community 3 - "client-core"
Cohesion: 0.05
Nodes (51): AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, CLAUDE.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать (+43 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.04
Nodes (91): Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Ссылка joint://j?… и QR-код (ZXing core); подтверждение отпечатка не спрашивается, Миграция V6 — активность досок, Миграция V8 — настройки, журнал, приглашения, заявки, Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Таблица режимов open / approval / invite / closed × без/с приглашением, Перенос пространства на другой компьютер: зашифрованный паролем экспорт каталога данных (P1), GET /api/admin/addresses, настройка joint.public-addresses (+83 more)

### Community 5 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.07
Nodes (70): Уровень D: общей сети нет — создать/найти/войти в сеть на Android, Linux, Windows, Файрвол: раздел «Другие не видят меня?» с командами ufw/firewalld/nftables и шагами Windows; sudo не вызывается, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A11: ResourceBundle на Android читает .properties не как UTF-8 [знание], A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код] (+62 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (65): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Общие модули — только Android API 26 (animal-sniffer), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, TUI полноэкранный — ScreenClientTest, tmux (+57 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.08
Nodes (5): ApiException, JdkTransport, RestartPersistenceTest, SlowReceiverTest, SmallSendBuffer

### Community 8 - "MessagesTest.java"
Cohesion: 0.10
Nodes (9): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+1 more)

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.09
Nodes (7): AccountsView, Canvas, Cells, Area, Layout, Paint, CellsTest

### Community 10 - "ClientStore"
Cohesion: 0.06
Nodes (18): ClientStore, AccountsFile, LegacyServer, LegacySession, LegacySettings, Profile, SavedAccount, SavedServer (+10 more)

### Community 11 - "GoldenFilesTest.java"
Cohesion: 0.12
Nodes (13): POST /api/chats — открыть личный чат или создать группу, ChatSummary, CreateChatRequest, ReadRequest, RoleRequest, UserSummary, AuthPayload, ChatMessagePayload (+5 more)

### Community 13 - "Пользователи и история"
Cohesion: 0.11
Nodes (7): Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, ChatException, ChatRepository, Chat, Member, ChatService, PostResult

### Community 14 - "Messenger"
Cohesion: 0.13
Nodes (3): Messenger, History, Request

### Community 15 - ".get"
Cohesion: 0.08
Nodes (6): ChatView, Focus, CHATS, HISTORY, INPUT, Words

### Community 16 - "docs/testing.md"
Cohesion: 0.05
Nodes (36): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает (+28 more)

### Community 17 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.07
Nodes (55): Карточка 7.2. Реестр WebSocket-соединений, Карточка 7.4. Идемпотентность сообщений, Блокировка каталога данных: второй сервер на тех же данных не стартует, Уровень C: пространство в один щелчок — «Найти», «Создать пространство», «У меня приглашение», Файл состояния сервера (порт, отпечаток, id, PID) по C10; десктоп берёт отпечаток без подтверждения, B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], B2: Версия зависимости «из памяти» не существует, DB1: Правка слитой миграции V1–V3 ломает контрольную сумму (+47 more)

### Community 19 - "Messages"
Cohesion: 0.09
Nodes (14): Line, Messages, MessagesTest, Bubbles, Row, Segment, BubblesTest, HintsTest (+6 more)

### Community 21 - "docs/protocol.md"
Cohesion: 0.10
Nodes (23): ChatConnection, После реализации раздел переносится в docs/protocol.md на английском, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, Код ошибки bad_request (400/405) (+15 more)

### Community 23 - "AuthService"
Cohesion: 0.12
Nodes (6): Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, AuthController, AuthService, UserRepository, StoredUser

### Community 24 - "ScreenClient"
Cohesion: 0.09
Nodes (3): ScreenClient, Toast, View

### Community 25 - "Десктоп: MainView"
Cohesion: 0.16
Nodes (3): MainView, ChatCell, Exit

### Community 26 - "План работ Joint: как им пользоваться (docs/plan/README.md)"
Cohesion: 0.09
Nodes (31): Разрешённые типы DTO; запрещены Map, Optional, enum, byte[], наследование, Образцы JSON в protocol/src/test/resources/golden/ для каждого DTO и типа сообщения, Калибровка моделей на карточке 7.1 в отдельных ветках, Форма отчёта по карточке (сделано, проверки PASS/FAIL/SKIP, мутационная проверка, отступления, не проверено), Чистота: нет посторонних файлов, секретов в журналах, процессов, Логика в client-core, интерфейс тонкий, Проверка: пути, поля, коды ошибок, лимиты буквально как в contracts.md, Отчёт честен: каждое PASS подтверждено выводом (+23 more)

### Community 27 - "Channel"
Cohesion: 0.07
Nodes (9): HeartbeatTimeoutException, WebSocketChannel, Listener, Channel, ListenerAdapter, WebSocket heartbeat: клиент 15/10 с, сервер 30/60 с, Link, Transport (+1 more)

### Community 28 - "ServerDiscovery"
Cohesion: 0.10
Nodes (18): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED (+10 more)

### Community 30 - "README Joint"
Cohesion: 0.07
Nodes (17): Неизвестный тип WS считался битым сообщением; теперь UnknownMessageTypeException, UnknownMessageTypeException, Пароли BCrypt; токены 256 бит, хранятся SHA-256 хеши, README Joint, Логотип и значок в branding/ (joint-icon-256.png, joint-logo-512.png), Перед сменой схемы БД копия в <data-dir>/backups/, Таблица документации, Запуск: :server:bootRun, joint-tui (--lang, --plain, --discover), :client-desktop:run (+9 more)

### Community 31 - "LineEditor"
Cohesion: 0.13
Nodes (3): LineEditor, LoginView, LineEditorTest

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.08
Nodes (26): ./gradlew buildAndInstall: сборка, все тесты, установка, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect (+18 more)

### Community 33 - "ClientConnection"
Cohesion: 0.09
Nodes (3): ChatWebSocketHandler, ClientConnection, Outgoing

### Community 34 - "UserService"
Cohesion: 0.06
Nodes (19): Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, GET /api/chats — чаты пользователя, самый активный первым, GET /api/chats/{id}/messages (limit, before, after) — история чата, GET /api/me — пользователь токена и его текущая роль (проверка сессии при переподключении), GET /api/server — имя, версия протокола и возможности, GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, POST /api/chats/{id}/members — добавить участника в группу (+11 more)

### Community 35 - "Joint mDNS host check (отчёт о хосте)"
Cohesion: 0.11
Nodes (24): 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN), 3. UDP 5353 держит adb (pid 783833) и ещё сокет без имени (+16 more)

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.11
Nodes (6): LanAddresses, LanAddress, Scan, Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, LanAddresses, MdnsAdvertiser

### Community 38 - "SecurityConfig.java"
Cohesion: 0.12
Nodes (4): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), SecurityConfig, WebSocketConfig

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "Joint stage 5: роли сервера (владелец, администратор, участник, гость)"
Cohesion: 0.10
Nodes (23): guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость), Git: ничего не закоммичено, сервер и данные пользователя не затрагивались (+15 more)

### Community 41 - ".open"
Cohesion: 0.21
Nodes (5): ChatConnectionTest, IgnoringListener, AckPayload, Envelope, JsonCodecTest

### Community 42 - "Joint stage 2: локальная проверка и передача Opus 5.5"
Cohesion: 0.10
Nodes (26): JointTui, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26) (+18 more)

### Community 43 - "RestErrorHandler"
Cohesion: 0.10
Nodes (10): Карточка 7.3. Возможности сервера и общее исключение, Демонстрация, Карточка 7.3. Возможности сервера и общее исключение, Проверки, Сделано, ServerInfo.features и общий HTTP-обработчик ошибок (7.3), AuthException, RestErrorHandler (+2 more)

### Community 44 - "client-desktop"
Cohesion: 0.08
Nodes (39): Чтение .properties как UTF-8 через Properties.load(Reader), без ResourceBundle.Control, Строка пространства: имя, замок или «без шифрования», «вы здесь уже были», режим входа, Раздел ловушек: Интерфейс, U1: Переименован id элемента — DesktopUiTest падает или перестаёт проверять, U10: Снимки экрана сделаны, но никто не посмотрел, U2: Строка прямо в коде, U3: Изменение интерфейса из чужого потока, U4: Класс стиля совпал со встроенным JavaFX [было: .sheet] (+31 more)

### Community 46 - "JointDesktopApp"
Cohesion: 0.17
Nodes (3): Background, JointDesktopApp, PulseWatch

### Community 47 - "ServerAddress"
Cohesion: 0.11
Nodes (6): ServerAddress, ServerAddressTest, ServerView, Entry, ServerProblem, P3. Адрес host: принимается как порт по умолчанию 8080

### Community 48 - "Override"
Cohesion: 0.08
Nodes (5): ModifiedKeys, Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "Joint stage 6: полноэкранный терминальный клиент"
Cohesion: 0.09
Nodes (27): Keys, StartScreen, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент (+19 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.06
Nodes (28): joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, P1. Транспорт передаёт пароль и сообщения открытым текстом, DatabaseConfig, JointProperties, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12 (+20 more)

### Community 51 - ".connect"
Cohesion: 0.19
Nodes (4): Медленный клиент: отдельная очередь из 500 кадров, код 4500 при переполнении, ConnectionLifecycleTest, StalledClient, Frame

### Community 52 - "CI: сборка"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 53 - "Listener"
Cohesion: 0.14
Nodes (8): Listener, State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST

### Community 54 - "Transport"
Cohesion: 0.12
Nodes (9): AuthClient, Transport, Первая веха Android: connectedCheck — регистрация через AuthClient, ChatConnection, история, сообщение, JsonCodec, POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, ApiError, AuthRequest, AuthResponse (+1 more)

### Community 55 - "Roles"
Cohesion: 0.11
Nodes (14): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, Таблица прав: кто что может (отказ — forbidden и ничего не меняется), Роль admin (администратор): member↔guest, добавление в свои группы, Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, Роль guest (гость): читает общий чат, пишет только в чаты, куда его добавили, Роль member (участник): чаты, пользователи, личные чаты, группы, Роль owner (владелец): первый пользователь, ровно один, Роли сервера: owner, admin, member, guest (одна роль на весь сервер, не на чат) (+6 more)

### Community 59 - "Connection"
Cohesion: 0.14
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 60 - "Dialog"
Cohesion: 0.07
Nodes (10): ConfirmDialog, Dialog, GroupDialog, HelpDialog, PeopleDialog, UserPicker, Hint, Клавиши TUI: Tab, ↑/↓, Enter, Ctrl+N, Ctrl+G, Ctrl+A, Ctrl+P, F2 язык, F1 справка, Ctrl+L выход, Esc (+2 more)

### Community 61 - "Ui"
Cohesion: 0.09
Nodes (4): Choice, StartScreen, Ui, Стартовый экран без аккаунтов: Найти / Создать пространство / У меня приглашение + строка для опытных

### Community 62 - "VirtualScreen"
Cohesion: 0.11
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 63 - "org.milk13.joint.protocol.api.ChatSummary"
Cohesion: 0.23
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 65 - "ChatPermissionTest"
Cohesion: 0.15
Nodes (3): ChatPermissionTest, RoleConfigurationTest, Проверка «тесты прав умеют падать»: 7 из 7 отключённых проверок роли пойманы

### Community 66 - "Joint: проверка проекта и задание на доработку"
Cohesion: 0.14
Nodes (17): Этап 1 (выполнен), clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P1. Обнаружение mDNS не проходит в текущей среде, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService) (+9 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.04
Nodes (78): Android-шаблон отдельно в jointandroid; цель — модуль client-android, Android-шаблон отдельно в jointandroid; цель — модуль client-android, Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, Поле ServerInfo.features (boards, profiles, tls, attachments, git, admin), Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, PROTOCOL_VERSION остаётся 3, Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт» (+70 more)

### Community 69 - ".directChatsGroupsAndTheSavedSession"
Cohesion: 0.17
Nodes (7): ServerProcess, ScreenClientTest, Messenger.Listener, TuiProcess, TuiProcessTest, T5: Дочерние процессы тестов без ограничения памяти, Процессы тестов (ServerProcess, TuiProcess) останавливаются в finally; малая куча -Xmx256m/-Xmx96m

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.19
Nodes (14): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+6 more)

### Community 73 - "MessengerIntegrationTest"
Cohesion: 0.24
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

### Community 77 - "Override"
Cohesion: 0.17
Nodes (4): IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener

### Community 78 - "BuildInfo"
Cohesion: 0.13
Nodes (4): DesktopLauncher, BuildInfo, BuildInfoTest, JointServerApplication

### Community 79 - "Terminal"
Cohesion: 0.21
Nodes (4): Terminal, Тексты не управляют терминалом — CellsTest, TerminalTest, Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 81 - "ServerView"
Cohesion: 0.26
Nodes (5): ServerView, Entry, SettingsSheet, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 82 - "MessageType"
Cohesion: 0.19
Nodes (8): MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED, Payload

### Community 83 - "TokenService"
Cohesion: 0.10
Nodes (4): BearerTokenFilter, TokenService, IssuedToken, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 84 - "Row"
Cohesion: 0.16
Nodes (3): MessageCell, Row, EarlierMessagesTest

### Community 86 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.05
Nodes (71): Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, Docker/Podman: образ, compose с томом и health check; mDNS только --network host, E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Android-клиент отсутствует (шаблон вне репозитория), Git на десктопе отсутствует (+63 more)

### Community 87 - "org.milk13.joint.protocol.api.UserSummary"
Cohesion: 0.21
Nodes (4): PeopleSheet, PersonCell, StringConverter<>, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 90 - "ConnectionRegistry"
Cohesion: 0.22
Nodes (5): Демонстрация и границы проверки, Изменения, Карточка 7.2. Реестр WebSocket-соединений, Проверки, ConnectionRegistry

### Community 91 - "MigrationTest"
Cohesion: 0.29
Nodes (3): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), MigrationTest, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle)

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 95 - "Disconnect"
Cohesion: 0.20
Nodes (3): Disconnect, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.18
Nodes (3): git(), GitOutput, Params

### Community 111 - "PlainClient.java"
Cohesion: 0.11
Nodes (5): Delivery, DELIVERED, FAILED, SENDING, ChatKinds

### Community 129 - "JsonCodec"
Cohesion: 0.10
Nodes (5): Receiver, ChatListener, Протокол Joint, версия 3, Соглашения REST: JSON UTF-8, null-поля опускаются, неизвестные поля игнорируются, время ISO-8601 UTC, JsonCodec

## Knowledge Gaps
- **141 isolated node(s):** `ACK`, `AUTH`, `CHAT_MESSAGE`, `CHAT_UPDATED`, `ERROR` (+136 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 501 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **41 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `VPN, прокси и маршруты`, `client-core`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `DesktopUiTest.java`, `Пользователи и история`, `.get`, `Подводные камни (docs/plan/pitfalls.md)`, `Messages`, `TUI: построчный клиент`, `docs/protocol.md`, `README Joint`, `UserService`, `JointApi`, `Joint stage 5: роли сервера (владелец, администратор, участник, гость)`, `RestErrorHandler`, `client-desktop`, `ServerAddress`, `Joint stage 6: полноэкранный терминальный клиент`, `Отчёт этапа 4 и ревью`, `Listener`, `Dialog`, `Этапы и карточки задач (docs/plan/stages.md)`, `MessengerIntegrationTest`, `.publishConversation`, `.retry`, `Disconnect`, `PlainClient.java`, `.openDirect`?**
  _High betweenness centrality (0.082) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `ACK`, `AUTH`, `CHAT_MESSAGE` to the rest of the system?**
  _141 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.03878787878787879 - nodes in this community are weakly interconnected._
- **Why does `Этапы и карточки задач (docs/plan/stages.md)` connect `Этапы и карточки задач (docs/plan/stages.md)` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `client-core`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `🗺️ Карта проекта Joint`, `client-desktop`, `Подводные камни (docs/plan/pitfalls.md)`, `План ВКР v2: автономная система для команд разработчиков`, `План работ Joint: как им пользоваться (docs/plan/README.md)`?**
  _High betweenness centrality (0.059) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.04546823246010238 - nodes in this community are weakly interconnected._
- **Why does `План ВКР v2: автономная система для команд разработчиков` connect `План ВКР v2: автономная система для команд разработчиков` to `VPN, прокси и маршруты`, `Joint: проверка проекта и задание на доработку`, `client-core`, `Этапы и карточки задач (docs/plan/stages.md)`, `Подводные камни (docs/plan/pitfalls.md)`, `Честное состояние и чаты`, `🗺️ Карта проекта Joint`, `client-desktop`, `Подводные камни (docs/plan/pitfalls.md)`?**
  _High betweenness centrality (0.046) - this node is a cross-community bridge._