# Graph Report - joint  (2026-11-20)

## Corpus Check
- 219 files · ~154,972 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 13 file(s) not represented in the graph (top: .properties 5, (none) 4, .ttf 3)

## Summary
- 3408 nodes · 11493 edges · 119 communities (84 shown, 35 thin omitted)
- Extraction: 85% EXTRACTED · 15% INFERRED · 0% AMBIGUOUS · INFERRED: 1673 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Graph Freshness
- Built from commit: `ea2115c9`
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
- ScreenClient
- TUI: отрисовка Canvas
- ClientStore
- UserSummary
- Пользователи и история
- Messenger
- .get
- docs/testing.md
- server
- Messages
- TUI: построчный клиент
- Этап 11. TLS и защита сервера
- list
- AuthService
- .m
- Десктоп: MainView
- docs/protocol.md
- WebSocketChannel
- Roadmap: next stages towards the thesis
- Десктоп: окна и листы
- ServerDiscovery
- com.googlecode.lanterna.input.KeyStroke
- Установка и быстрый старт Linux
- Серверный WebSocket
- ProtocolConstants
- Карточка 17.4 Приглашения и заявки (P0, сложность высокая, риск высокий)
- JointApi
- ServerDiscovery.java
- Этап 12. Профили пользователей, контакты, хвосты групп
- CI: Qodana
- LineEditor
- docs/mdns-docker-check.md
- org.junit.jupiter.api.Test
- ApiError
- RolePermissionTest
- .showAccounts
- TokenService
- ServerView
- Override
- README Joint
- Отчёт этапа 4 и ревью
- Profile
- CI: сборка
- JsonCodec
- Joint mDNS host check (отчёт о хосте)
- Roles
- Envelope
- ProtocolDocTest.java
- Ui
- Тестовый WebSocket-сервер
- Override
- ServerAddress
- VirtualScreen
- Purpose
- Этапы и карточки задач (docs/plan/stages.md)
- MessageType
- ChatApiTest
- application.yml
- Roadmap: next stages towards the thesis
- ScreenClientTest
- Симуляция LAN
- Схема БД V1
- Cells
- MessengerIntegrationTest
- project-map.py
- 🗺️ Карта проекта Joint
- .AccountsView
- .accounts
- BuildInfo
- Этап 6 (выполнен)
- Десктоп: выбор сервера
- DesktopUiTest.java
- LanAddresses
- TokenService
- Row
- C10. Локальный хост: пространство в один щелчок (карточка 17.5)
- ModifiedKeysTest
- .updateItem
- .retry
- .submit
- Listener
- .switchesBetweenSavedAccountsWithoutThePassword
- Скрипт joint-server.sh
- qodana.yaml
- RoleConfigurationTest
- Disconnect
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- GitOutput
- org.milk13.joint.client.core.Disconnect
- LoginView
- .connect
- Collecting
- Outcome
- design.md
- .command

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `ServerAddress` - 121 edges
3. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
4. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
5. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
6. `Messenger` - 101 edges
7. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
8. `ClientStore` - 87 edges
9. `Status (после этапа 6)` - 85 edges
10. `server` - 82 edges

## Surprising Connections (you probably didn't know these)
- `Jackson 2.x в protocol` --references--> `JsonCodec`  [EXTRACTED]
  README.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Ограничение: ширина некоторых эмодзи различается в терминалах` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Ограничение: Ctrl-сочетания при русской раскладке зависят от терминала` --references--> `Keys`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Keys.java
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

## Communities (119 total, 35 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.03
Nodes (79): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, ClientStore v2: серверы и аккаунты, Пометки достоверности: [код], [знание], [выбор] (+71 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.05
Nodes (65): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим), Блокировка каталога данных: второй сервер на тех же данных не стартует, Подключение без настройки (docs/plan/connectivity.md), Та же машина в роли сервера не примет входящие, пока владелец не разрешит порт — приложение распознаёт и подсказывает, Отчёт mDNS на машине владельца: не получает даже свои многоадресные пакеты; правила nf_tables загружены, Код приглашения i: 80 случайных бит, одноразовый или на N входов, со сроком и ролью, Уровень B: ссылка-приглашение joint://j?a=…&f=…&i=… и QR-код (+57 more)

### Community 2 - "DesktopUiTest"
Cohesion: 0.12
Nodes (3): JointDesktopApp, DesktopUiTest, PulseWatch

### Community 3 - "AGENTS.md: контекст для агента"
Cohesion: 0.04
Nodes (68): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Android-шаблон отдельно в jointandroid; цель — модуль client-android (+60 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.04
Nodes (85): Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, BoardService.change: права → транзакция (изменение + version+1 + активность) → board.changed, Позиции колонок плотные 0..n-1, Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Поле ServerInfo.features (boards, profiles, tls, attachments, git, admin), Миграция V6 — активность досок, position — целое с шагом 1024, середина между соседями, перенумерация колонки (+77 more)

### Community 5 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.11
Nodes (44): Сценарий: «Создать сеть» → точка Joint-XXXX → QR с сетью, паролем и приглашением; обычный QR Wi-Fi для гостя без приложения, Уровень D: общей сети нет — создать/найти/войти в сеть на Android, Linux, Windows, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A11: ResourceBundle на Android читает .properties не как UTF-8 [знание], A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код] (+36 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.07
Nodes (56): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, Наблюдение: veth_host — хостовый конец namespace агента, не часть Joint, Выход отзывает токен и закрывает WebSocket, Гости читают общий чат, не пишут, не видят пользователей (+48 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.11
Nodes (12): ApiException, ChatConnection, JdkTransport, Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), AuthApiTest, ChatApiTest, ChatIntegrationTest, ChatPermissionTest (+4 more)

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.11
Nodes (4): Canvas, Area, Paint, Toast

### Community 10 - "ClientStore"
Cohesion: 0.11
Nodes (9): ClientStore, AccountsFile, LegacyServer, LegacySession, LegacySettings, SavedAccount, SavedServer, ServersFile (+1 more)

### Community 11 - "UserSummary"
Cohesion: 0.09
Nodes (16): Неизвестный тип WS считался битым сообщением; теперь UnknownMessageTypeException, AddMemberRequest, ReadRequest, RoleRequest, UserSummary, AckPayload, AuthPayload, ChatMessagePayload (+8 more)

### Community 13 - "Пользователи и история"
Cohesion: 0.08
Nodes (8): Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, ChatSummary, User, ChatException, ChatRepository, Chat, Member, ChatService

### Community 14 - "Messenger"
Cohesion: 0.19
Nodes (4): Messenger, Conversation, History, Карточка 7.4b Досылка после обрыва (P1, сложность средняя, риск средний)

### Community 15 - ".get"
Cohesion: 0.08
Nodes (6): ChatView, Focus, CHATS, HISTORY, INPUT, Keys

### Community 16 - "docs/testing.md"
Cohesion: 0.09
Nodes (19): Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Опыт для диплома: матрица «условие сети × способ» в пространствах имён (lan-sim.sh), Таблица прав: кто что может (отказ — forbidden и ничего не меняется), ChatPermissionTest: эксперимент «доступ без прав» — код ошибки и неизменность БД, Симуляция LAN в своих user/net/PID namespaces — при завершении ядро всё убирает, Требования: util-linux, iproute2, непривилегированные user namespaces (linux-hardened их отключает), scripts/lan-sim.sh: server 10.77.0.1, alice 10.77.0.2, bob 10.77.0.3 на мосту br0, Уровень 6. UI: ./gradlew :client-desktop:guiTest — JavaFX без дисплея (Monocle), -Pjoint.gui.display для окон; скриншоты (+11 more)

### Community 17 - "server"
Cohesion: 0.06
Nodes (82): Контейнер: в сети-мосте маяк не слышен; --network host или приглашение; joint.public-addresses, Уровень C: пространство в один щелчок — «Найти», «Создать пространство», «У меня приглашение», B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], B2: Версия зависимости «из памяти» не существует, B3: repositoriesMode = FAIL_ON_PROJECT_REPOS [код], B5: Новый тест с сервером попал в test или не запускается, B6: Конфликт каталогов версий Android-шаблона и проекта (junit 4.13.2 и 6.0.3) [код], B7: Правка скриптов сборки вносит устаревшие вызовы (+74 more)

### Community 19 - "Messages"
Cohesion: 0.10
Nodes (12): Line, Messages, MessagesTest, Bubbles, Row, Segment, BubblesTest, HintsTest (+4 more)

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.13
Nodes (3): PlainClient, Events, Session

### Community 21 - "Этап 11. TLS и защита сервера"
Cohesion: 0.10
Nodes (29): HeartbeatTimeoutException, Условие замены JdkTransport: контрактные тесты, ChatConnectionTest, integrationTest, TuiProcessTest, guiTest, lanSimulation, Цена OkHttp: Kotlin stdlib и Okio (~3 МБ), перенос тонкостей завершающего события и ping, Запасной путь D8: JdkTransport на десктопе, OkHttp на Android, SOCKS на десктопе не поддерживается, C6. TLS и доверие (этап 11), Порядок пробы: HTTPS с RecordingTrust, при ответе открытым текстом — HTTP; ошибка соединения второй попытки не даёт, joint.tls.enabled (true), <data-dir>/tls/joint.p12, server.ssl.*; mDNS TXT tls=1; --print-fingerprint, TrustPolicy: PinnedTrust, RecordingTrust; ProbeResult (+21 more)

### Community 22 - "list"
Cohesion: 0.07
Nodes (6): Delivery, DELIVERED, FAILED, SENDING, CreateChatRequest, ChatKinds

### Community 23 - "AuthService"
Cohesion: 0.07
Nodes (18): Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, PUT /api/users/{name}/role — смена роли пользователя, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, AuthRequest (+10 more)

### Community 24 - ".m"
Cohesion: 0.07
Nodes (12): ConfirmDialog, Dialog, GroupDialog, HelpDialog, PeopleDialog, UserPicker, View, Hint (+4 more)

### Community 25 - "Десктоп: MainView"
Cohesion: 0.14
Nodes (3): MainView, ChatCell, Exit

### Community 26 - "docs/protocol.md"
Cohesion: 0.06
Nodes (42): После реализации раздел переносится в docs/protocol.md на английском, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request (+34 more)

### Community 27 - "WebSocketChannel"
Cohesion: 0.09
Nodes (6): WebSocketChannel, Listener, Channel, ListenerAdapter, Link, Messenger.Listener

### Community 28 - "Roadmap: next stages towards the thesis"
Cohesion: 0.19
Nodes (12): ServerDiscovery, InterfaceReport, Result, ServerDiscoveryTest, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId, joint-tui --discover — что mDNS находит на каждом интерфейсе, Уровень 4. mDNS: ./gradlew :client-core:mdnsTest — реальный multicast; сейчас падает на машине разработчика (+4 more)

### Community 30 - "ServerDiscovery"
Cohesion: 0.14
Nodes (9): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED (+1 more)

### Community 31 - "com.googlecode.lanterna.input.KeyStroke"
Cohesion: 0.14
Nodes (3): LineEditor, LoginView, LineEditorTest

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.08
Nodes (24): ./gradlew buildAndInstall: сборка, все тесты, установка, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect (+16 more)

### Community 33 - "Серверный WebSocket"
Cohesion: 0.15
Nodes (3): ChatWebSocketHandler, ClientConnection, Outgoing

### Community 35 - "Карточка 17.4 Приглашения и заявки (P0, сложность высокая, риск высокий)"
Cohesion: 0.19
Nodes (13): Резервная ветка backup/pre-stage3-2026-11-15 и снимок незакоммиченной работы, buildAndInstall: PASS, guiTest: PASS, брендинг сохранился, lanSimulation: PASS, 10 из 10, joint-server start на 8080: FAIL — порт занят сервером пользователя, joint-server на 18080 с временной базой: PASS, ручной адрес напечатан, Joint stage 3: локальная проверка и передача Opus 5.5, Исправлен запускатель: два --joint.data-dir объединялись через запятую (коммит a827f5d) (+5 more)

### Community 38 - "Этап 12. Профили пользователей, контакты, хвосты групп"
Cohesion: 0.15
Nodes (17): Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Миграция V7 — профили и контакты, Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), C3. Профили и контакты (этап 12, миграция V7), Хвосты групп (12.3): PATCH /api/chats/{id}, DELETE members, PUT owner; событие chat.removed, REST контактов: GET/PUT/DELETE /api/contacts/{username}, REST профилей: PATCH /api/me, GET /api/users/{username}, GET /api/users?q=, DTO UserProfile(username, displayName, about, role, createdAt, contact); UserSummary + displayName; authorName (+9 more)

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "LineEditor"
Cohesion: 0.08
Nodes (24): MigrationTest, guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость) (+16 more)

### Community 41 - "docs/mdns-docker-check.md"
Cohesion: 0.09
Nodes (18): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает, Docker Desktop (Windows/macOS): контейнеры в VM, обнаружение не ожидается; работает ручной адрес с -p, Docker --network host (только Linux): интерфейсы хоста, обнаружение как у JAR (+10 more)

### Community 42 - "org.junit.jupiter.api.Test"
Cohesion: 0.08
Nodes (27): JointTui, Logo, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип (+19 more)

### Community 43 - "ApiError"
Cohesion: 0.08
Nodes (4): ApiError, AuthException, RestErrorHandler, SecurityErrorWriter

### Community 44 - "RolePermissionTest"
Cohesion: 0.10
Nodes (4): TerminalTest, RecordingListener, RolePermissionTest, TestUser

### Community 46 - "TokenService"
Cohesion: 0.06
Nodes (51): Docker/Podman: образ, compose с томом и health check; mDNS только --network host, Git на десктопе отсутствует, JAR готов; мастер и образ — нет, TLS отсутствует, Доска задач отсутствует, Поиск сервера: готово, но mDNS не работает на машине разработчика, Роли и права — готово в этапе 5; нет закрытой регистрации и передачи владения, Где стоит P0 после этапа 6 (+43 more)

### Community 47 - "ServerView"
Cohesion: 0.22
Nodes (3): ServerView, Entry, ServerProblem

### Community 48 - "Override"
Cohesion: 0.08
Nodes (5): ModifiedKeys, Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "README Joint"
Cohesion: 0.09
Nodes (26): StartScreen, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen) (+18 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.09
Nodes (22): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-core: JointApi, ChatConnection v2, Messenger (автопереподключение 1/2/5/10/30 с, состояния доставки), client-jvm: ClientStore (settings.json, session.json rw-------) и Messages (ru/en), Joint stage 4: чаты, личные диалоги, группы (+14 more)

### Community 52 - "CI: сборка"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 53 - "JsonCodec"
Cohesion: 0.09
Nodes (15): Пароли BCrypt; токены 256 бит, хранятся SHA-256 хеши, README Joint, Логотип и значок в branding/ (joint-icon-256.png, joint-logo-512.png), Перед сменой схемы БД копия в <data-dir>/backups/, Таблица документации, Запуск: :server:bootRun, joint-tui (--lang, --plain, --discover), :client-desktop:run, Клавиши TUI: Tab, Enter, Ctrl+N/G/A/P/L, F2 язык, F1, Esc; команды строчного режима, Настройки и сессия клиента в ~/.config/joint (JOINT_CONFIG_DIR) (+7 more)

### Community 54 - "Joint mDNS host check (отчёт о хосте)"
Cohesion: 0.29
Nodes (9): 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN), 3. UDP 5353 держит adb (pid 783833) и ещё сокет без имени (+1 more)

### Community 55 - "Roles"
Cohesion: 0.14
Nodes (7): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, Права досок: гость читает, участник меняет карточки, управляющий группой — доски и колонки, Черновик правил позволял гостю управлять группой; исправлено в Roles.canManageGroup, RolePermissionTest: 4×4×4 комбинаций смены ролей против таблицы 13 разрешённых изменений, Roles, RolesTest

### Community 56 - "Envelope"
Cohesion: 0.07
Nodes (13): Receiver, ChatListener, ChatConnectionTest, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener (+5 more)

### Community 57 - "ProtocolDocTest.java"
Cohesion: 0.08
Nodes (10): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+2 more)

### Community 58 - "Ui"
Cohesion: 0.11
Nodes (4): Background, StartScreen, StringConverter<>, Ui

### Community 59 - "Тестовый WebSocket-сервер"
Cohesion: 0.14
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 61 - "ServerAddress"
Cohesion: 0.10
Nodes (5): AuthClient, ServerAddress, Transport, Первая веха Android: connectedCheck — регистрация через AuthClient, ChatConnection, история, сообщение, JsonCodec, 3. TLS: самоподписанный сертификат, доверие при первом подключении (как SSH)

### Community 62 - "VirtualScreen"
Cohesion: 0.12
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 63 - "Purpose"
Cohesion: 0.25
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.07
Nodes (56): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт», VPN-оверлей (WireGuard, ZeroTier, Tailscale, Headscale): работает уже — адрес VPN в приглашении, Раздел ловушек: Интерфейс, U1: Переименован id элемента — DesktopUiTest падает или перестаёт проверять, U10: Снимки экрана сделаны, но никто не посмотрел, U2: Строка прямо в коде (+48 more)

### Community 65 - "MessageType"
Cohesion: 0.07
Nodes (8): MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED, GoldenFilesTest

### Community 66 - "ChatApiTest"
Cohesion: 0.15
Nodes (16): clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService), P2. Ошибочный ответ WebSocket при входе приводит к ожиданию тайм-аута 10 с, P3. Адрес host: принимается как порт по умолчанию 8080 (+8 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Roadmap: next stages towards the thesis"
Cohesion: 0.10
Nodes (24): Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Проверка TLS: wss://, закрепление отпечатка, второй сертификат отклонён, TUI: доски, мышь, профили нескольких аккаунтов, Модель доски: board → columns → cards; шаблоны scrum/waterfall (+16 more)

### Community 69 - "ScreenClientTest"
Cohesion: 0.14
Nodes (3): ServerAddressTest, ScreenClientTest, Messenger.Listener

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
Cohesion: 0.22
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 76 - ".AccountsView"
Cohesion: 0.15
Nodes (3): Choice, Branding, Брендинг: joint-logo-512.png с прозрачным фоном, пересозданный joint-icon-256.png

### Community 77 - ".accounts"
Cohesion: 0.20
Nodes (3): ClientStoreTest, ConcurrentWriter, TestClock

### Community 78 - "BuildInfo"
Cohesion: 0.13
Nodes (4): DesktopLauncher, BuildInfo, BuildInfoTest, JointServerApplication

### Community 79 - "Этап 6 (выполнен)"
Cohesion: 0.12
Nodes (15): Terminal, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, TUI — полноэкранный клиент в этапе 6, TUI полноэкранный — ScreenClientTest, tmux, TUI строчный режим (--plain, Windows) — TuiProcessTest, Тексты не управляют терминалом — CellsTest, TerminalTest, Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Инструмент заменял \uXXXX на сами символы (U+202E в тесте) (+7 more)

### Community 82 - "LanAddresses"
Cohesion: 0.33
Nodes (3): LanAddresses, LanAddress, Scan

### Community 83 - "TokenService"
Cohesion: 0.07
Nodes (9): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), BearerTokenFilter, TokenService, IssuedToken, DatabaseConfig, SecurityConfig, WebSocketConfig (+1 more)

### Community 84 - "Row"
Cohesion: 0.16
Nodes (3): MessageCell, Row, EarlierMessagesTest

### Community 85 - "C10. Локальный хост: пространство в один щелчок (карточка 17.5)"
Cohesion: 0.17
Nodes (15): Порт занят — следующие девять; константы в ProtocolConstants, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Файрвол: раздел «Другие не видят меня?» с командами ufw/firewalld/nftables и шагами Windows; sudo не вызывается, Перенос пространства на другой компьютер: зашифрованный паролем экспорт каталога данных (P1), POST /api/admin/shutdown — только владелец с обратной петли, C10. Локальный хост: пространство в один щелчок (карточка 17.5), Коды выхода сервера: 0, 2 настройка, 3 уже запущен, 4 нет порта, Класс LocalHost в client-jvm: поиск JAR, та же Java, -Xmx256m, готовность по файлу и serverId, остановка shutdown (+7 more)

### Community 87 - ".updateItem"
Cohesion: 0.16
Nodes (4): PeopleSheet, PersonCell, StringConverter<>, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 90 - "Listener"
Cohesion: 0.12
Nodes (9): Listener, Request, State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT (+1 more)

### Community 91 - ".switchesBetweenSavedAccountsWithoutThePassword"
Cohesion: 0.22
Nodes (5): ServerProcess, TuiProcess, TuiProcessTest, joint.beacon.enabled, joint.beacon.port; ProtocolConstants.BEACON_PORT; ServerProcess выключает маяк, Процессы тестов (ServerProcess, TuiProcess) останавливаются в finally; малая куча -Xmx256m/-Xmx96m

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 95 - "Disconnect"
Cohesion: 0.22
Nodes (3): Disconnect, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.18
Nodes (3): git(), GitOutput, Params

### Community 110 - "LoginView"
Cohesion: 0.33
Nodes (3): LoginView, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 113 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, LOG_IN_AGAIN, QUIT, SWITCH

## Knowledge Gaps
- **141 isolated node(s):** `CHATS`, `HISTORY`, `INPUT`, `CANNOT_LISTEN`, `ERROR` (+136 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 466 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **35 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `ServerAddress` connect `ServerAddress` to `VPN, прокси и маршруты`, `DesktopUiTest`, `AGENTS.md: контекст для агента`, `Серверные тесты и ошибки API`, `ScreenClient`, `ClientStore`, `Messenger`, `ScreenClient.java`, `TUI: построчный клиент`, `list`, `Roadmap: next stages towards the thesis`, `Десктоп: окна и листы`, `com.googlecode.lanterna.input.KeyStroke`, `JointApi`, `docs/mdns-docker-check.md`, `RolePermissionTest`, `.showAccounts`, `ServerView`, `Отчёт этапа 4 и ревью`, `Profile`, `Envelope`, `Тестовый WebSocket-сервер`, `ChatApiTest`, `ScreenClientTest`, `MessengerIntegrationTest`, `.AccountsView`, `.accounts`, `DesktopUiTest.java`, `.switchesBetweenSavedAccountsWithoutThePassword`, `RoleConfigurationTest`, `LoginView`?**
  _High betweenness centrality (0.079) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHATS`, `HISTORY`, `INPUT` to the rest of the system?**
  _141 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.03402835696413678 - nodes in this community are weakly interconnected._
- **Why does `Messenger` connect `Messenger` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `AGENTS.md: контекст для агента`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `Пользователи и история`, `server`, `Messages`, `TUI: построчный клиент`, `list`, `Десктоп: MainView`, `docs/protocol.md`, `WebSocketChannel`, `Серверный WebSocket`, `ProtocolConstants`, `JointApi`, `LineEditor`, `README Joint`, `Отчёт этапа 4 и ревью`, `JsonCodec`, `ServerAddress`, `ScreenClientTest`, `MessengerIntegrationTest`, `.retry`, `.submit`, `Listener`, `Disconnect`, `.command`?**
  _High betweenness centrality (0.064) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.04979570990806946 - nodes in this community are weakly interconnected._
- **Why does `Этапы и карточки задач (docs/plan/stages.md)` connect `Этапы и карточки задач (docs/plan/stages.md)` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `AGENTS.md: контекст для агента`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Этап 12. Профили пользователей, контакты, хвосты групп`, `🗺️ Карта проекта Joint`, `Messenger`, `TokenService`, `server`, `Этап 11. TLS и защита сервера`, `C10. Локальный хост: пространство в один щелчок (карточка 17.5)`?**
  _High betweenness centrality (0.051) - this node is a cross-community bridge._