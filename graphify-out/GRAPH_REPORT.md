# Graph Report - joint  (2026-11-20)

## Corpus Check
- 215 files · ~145,227 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 10 file(s) not represented in the graph (top: .properties 5, (none) 4, .css 1)

## Summary
- 3259 nodes · 11032 edges · 115 communities (81 shown, 34 thin omitted)
- Extraction: 86% EXTRACTED · 14% INFERRED · 0% AMBIGUOUS · INFERRED: 1549 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Graph Freshness
- Built from commit: `afd0bdfc`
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
- ChatSummary
- ServerInfo
- Пользователи и история
- Messenger
- .get
- docs/testing.md
- server
- ScreenClient.java
- Messages
- TUI: построчный клиент
- TokenService
- Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)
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
- .width
- Карточка 17.4 Приглашения и заявки (P0, сложность высокая, риск высокий)
- JointApi
- MdnsAdvertiser
- SecurityConfig.java
- CI: Qodana
- LineEditor
- docs/mdns-docker-check.md
- org.junit.jupiter.api.Test
- Spring Web контроллеры
- RolePermissionTest
- client-desktop
- TokenService
- ChatMessagePayload
- Override
- README Joint
- Отчёт этапа 4 и ревью
- Disconnect
- CI: сборка
- JsonCodec
- Joint mDNS host check (отчёт о хосте)
- org.junit.jupiter.api.Test
- Envelope
- ClientStore.java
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
- Linux, Windows and Android in one repository
- GoldenFilesTest
- Симуляция LAN
- Схема БД V1
- JsonCodec
- UserService
- project-map.py
- 🗺️ Карта проекта Joint
- Branding
- RecordingListener
- BuildInfo
- Этап 4 (выполнен)
- Десктоп: выбор сервера
- DesktopUiTest.java
- LanAddresses
- RolesTest
- Row
- ChatApiTest
- list
- .updateItem
- Collecting
- ServerProcess
- MigrationTest
- .russianGuestReadsOnlyAndTheScreenFitsItsSize
- Скрипт joint-server.sh
- qodana.yaml
- StringConverter<>
- RoleConfigurationTest
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- GitOutput
- Override
- ProtocolDocTest
- JointServerApplication.java

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `Messenger` - 134 edges
3. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
4. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
5. `ServerAddress` - 114 edges
6. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
7. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
8. `ChatSummary` - 92 edges
9. `Status (после этапа 6)` - 85 edges
10. `server` - 82 edges

## Surprising Connections (you probably didn't know these)
- `Тексты других пользователей очищаются от escape-последовательностей` --references--> `Terminal`  [INFERRED]
  README.md → client-tui/src/main/java/org/milk13/joint/client/tui/Terminal.java
- `Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack` --references--> `Messenger`  [EXTRACTED]
  docs/protocol.md → client-core/src/main/java/org/milk13/joint/client/core/Messenger.java
- `Одно состояние клиента для всех UI (Messenger)` --references--> `Messenger`  [EXTRACTED]
  README.md → client-core/src/main/java/org/milk13/joint/client/core/Messenger.java
- `P3. Адрес host: принимается как порт по умолчанию 8080` --conceptually_related_to--> `ServerAddressTest`  [INFERRED]
  REVIEW_REPORT_2026-11-15.md → client-core/src/test/java/org/milk13/joint/client/core/ServerAddressTest.java
- `guiTest: PASS, брендинг сохранился` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE3_LOCAL_VERIFICATION_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java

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

## Communities (115 total, 34 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.04
Nodes (66): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать, BoardService.change: права → транзакция (изменение + version+1 + активность) → board.changed, ClientStore v2: серверы и аккаунты, Позиции колонок плотные 0..n-1 (+58 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (74): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, Класс Fingerprints в protocol (C9), Порт занят — следующие девять; константы в ProtocolConstants, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Этап 17 своих миграций не добавляет (server-id — файл, заявки в V8), UDP-маяк: запрос-ответ широковещательно и обход подсети; сервер сам не рассылает, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим) (+66 more)

### Community 3 - "AGENTS.md: контекст для агента"
Cohesion: 0.03
Nodes (44): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Android-шаблон отдельно в jointandroid; цель — модуль client-android, CLAUDE.md: контекст для агента (+36 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.04
Nodes (80): Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Поле ServerInfo.features (boards, profiles, tls, attachments, git, admin), Ссылка joint://j?… и QR-код (ZXing core); подтверждение отпечатка не спрашивается, Миграция V4 — идемпотентность сообщений, Миграция V5 — доски, Миграция V6 — активность досок, Миграция V7 — профили и контакты (+72 more)

### Community 5 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.10
Nodes (46): Сценарий: «Создать сеть» → точка Joint-XXXX → QR с сетью, паролем и приглашением; обычный QR Wi-Fi для гостя без приложения, Уровень D: общей сети нет — создать/найти/войти в сеть на Android, Linux, Windows, Файрвол: раздел «Другие не видят меня?» с командами ufw/firewalld/nftables и шагами Windows; sudo не вызывается, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код] (+38 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.07
Nodes (55): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Общие модули — только Android API 26 (animal-sniffer), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, TUI полноэкранный — ScreenClientTest, tmux, TUI строчный режим (--plain, Windows) — TuiProcessTest (+47 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.09
Nodes (7): JdkTransport, Медленные клиенты: очередь на соединение; отключение 1011 при 500 сообщениях или блокировке записи 20 с, ErrorCodes, AuthApiTest, RestartPersistenceTest, SlowReceiverTest, SmallSendBuffer

### Community 8 - "ScreenClient"
Cohesion: 0.07
Nodes (7): LoginView, ScreenClient, Toast, ServerView, Entry, ServerProblem, View

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.11
Nodes (3): Canvas, Area, Paint

### Community 10 - "ClientStore"
Cohesion: 0.10
Nodes (5): ClientStore, SavedServer, SavedSession, Settings, ClientStoreTest

### Community 11 - "ChatSummary"
Cohesion: 0.14
Nodes (9): CreateChatRequest, ReadRequest, RoleRequest, UserSummary, AuthPayload, ChatUpdatedPayload, UserUpdatedPayload, Протокол версии 2: виды чатов general/direct/group, chat.updated, chatId, коды forbidden/not_found (+1 more)

### Community 12 - "ServerInfo"
Cohesion: 0.15
Nodes (3): GET /api/server — имя и версия протокола сервера, ServerInfo, ServerInfoController

### Community 13 - "Пользователи и история"
Cohesion: 0.08
Nodes (11): Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, Отметка прочтения не движется назад и не дальше новейшего сообщения, ChatSummary, User, ChatException, ChatRepository (+3 more)

### Community 14 - "Messenger"
Cohesion: 0.05
Nodes (19): Disconnect, Messenger, Events, History, Listener, Pending, Request, State (+11 more)

### Community 15 - ".get"
Cohesion: 0.08
Nodes (7): Conversation, ChatView, Focus, CHATS, HISTORY, INPUT, Keys

### Community 16 - "docs/testing.md"
Cohesion: 0.10
Nodes (17): Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Симуляция LAN в своих user/net/PID namespaces — при завершении ядро всё убирает, Требования: util-linux, iproute2, непривилегированные user namespaces (linux-hardened их отключает), scripts/lan-sim.sh: server 10.77.0.1, alice 10.77.0.2, bob 10.77.0.3 на мосту br0, Уровень 6. UI: ./gradlew :client-desktop:guiTest — JavaFX без дисплея (Monocle), -Pjoint.gui.display для окон; скриншоты, Уровень 7. Установка: ./gradlew buildAndInstall + шаги quickstart-linux.md (вручную), Измерения нагрузки и задержки доставки для ВКР не автоматизированы, mDNS на машине разработчика падает (mdnsTest, --discover); улики собирают scripts/mdns-host-check.sh и самотест multicast (+9 more)

### Community 17 - "server"
Cohesion: 0.06
Nodes (83): B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], B2: Версия зависимости «из памяти» не существует, B3: repositoriesMode = FAIL_ON_PROJECT_REPOS [код], B5: Новый тест с сервером попал в test или не запускается, B6: Конфликт каталогов версий Android-шаблона и проекта (junit 4.13.2 и 6.0.3) [код], B7: Правка скриптов сборки вносит устаревшие вызовы, DB1: Правка слитой миграции V1–V3 ломает контрольную сумму, DB2: ALTER TABLE в SQLite не добавляет внешние ключи; NOT NULL требует DEFAULT (+75 more)

### Community 19 - "Messages"
Cohesion: 0.13
Nodes (3): Messages, MessagesTest, Тексты в messages.properties и messages_ru.properties; MessagesTest сверяет ключи

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.09
Nodes (8): PlainClient, Events, Outcome, LOG_IN_AGAIN, QUIT, Session, Terminal, Строчный режим печатал escape-последовательности; исправлено Terminal.safe()

### Community 21 - "TokenService"
Cohesion: 0.07
Nodes (7): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, SecurityConfig, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 22 - "Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)"
Cohesion: 0.09
Nodes (37): BoardStore (планируемый класс client-core), ConnectionDiagnostics (планируемый класс client-core), Условие замены JdkTransport: контрактные тесты, ChatConnectionTest, integrationTest, TuiProcessTest, guiTest, lanSimulation, Цена OkHttp: Kotlin stdlib и Okio (~3 МБ), перенос тонкостей завершающего события и ping, Запасной путь D8: JdkTransport на десктопе, OkHttp на Android, SOCKS на десктопе не поддерживается, Route (планируемый класс client-core), UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, Целевая картина модулей: client-texts, client-okhttp, client-android, packaging/docker (+29 more)

### Community 23 - "AuthService"
Cohesion: 0.12
Nodes (7): POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, AuthRequest, AuthController, AuthService, UserRepository, StoredUser

### Community 24 - ".m"
Cohesion: 0.07
Nodes (10): ConfirmDialog, Dialog, GroupDialog, HelpDialog, PeopleDialog, UserPicker, Hint, Клавиши TUI: Tab, ↑/↓, Enter, Ctrl+N, Ctrl+G, Ctrl+A, Ctrl+P, F2 язык, F1 справка, Ctrl+L выход, Esc (+2 more)

### Community 26 - "docs/protocol.md"
Cohesion: 0.09
Nodes (27): После реализации раздел переносится в docs/protocol.md на английском, Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), Код ошибки bad_request (400/405), Код ошибки forbidden (403), Формат ошибки {code, message}: клиент ветвится по code и показывает свой локализованный текст, Код ошибки internal_error (500) (+19 more)

### Community 27 - "WebSocketChannel"
Cohesion: 0.10
Nodes (5): Listener, Channel, ListenerAdapter, Link, Messenger.Listener

### Community 28 - "Roadmap: next stages towards the thesis"
Cohesion: 0.19
Nodes (13): ServerDiscovery, InterfaceReport, Result, ServerDiscoveryTest, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId, joint-tui --discover — что mDNS находит на каждом интерфейсе, Уровень 4. mDNS: ./gradlew :client-core:mdnsTest — реальный multicast; сейчас падает на машине разработчика (+5 more)

### Community 30 - "ServerDiscovery"
Cohesion: 0.17
Nodes (8): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED

### Community 31 - "com.googlecode.lanterna.input.KeyStroke"
Cohesion: 0.12
Nodes (7): LineEditor, HintsTest, LineEditorTest, TerminalTest, ./gradlew build = уровни 1+2+3; то, что запускает CI на Linux и Windows, Уровень 1. Unit: ./gradlew test (~10 с), Модульные тесты CellsTest, LineEditorTest, BubblesTest, HintsTest, TerminalTest: PASS, 13 тестов

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.08
Nodes (25): ./gradlew buildAndInstall: сборка, все тесты, установка, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect (+17 more)

### Community 33 - "Серверный WebSocket"
Cohesion: 0.13
Nodes (4): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, ChatWebSocketHandler, ClientConnection, Outgoing

### Community 34 - ".width"
Cohesion: 0.14
Nodes (7): Bubbles, Row, Segment, Cells, Layout, BubblesTest, CellsTest

### Community 35 - "Карточка 17.4 Приглашения и заявки (P0, сложность высокая, риск высокий)"
Cohesion: 0.19
Nodes (13): Резервная ветка backup/pre-stage3-2026-11-15 и снимок незакоммиченной работы, buildAndInstall: PASS, guiTest: PASS, брендинг сохранился, lanSimulation: PASS, 10 из 10, joint-server start на 8080: FAIL — порт занят сервером пользователя, joint-server на 18080 с временной базой: PASS, ручной адрес напечатан, Joint stage 3: локальная проверка и передача Opus 5.5, Исправлен запускатель: два --joint.data-dir объединялись через запятую (коммит a827f5d) (+5 more)

### Community 38 - "SecurityConfig.java"
Cohesion: 0.11
Nodes (3): Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), DatabaseConfig, WebSocketConfig

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "LineEditor"
Cohesion: 0.10
Nodes (20): clean build: PASS (67 обычных, 56 интеграционных), guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость), Git: ничего не закоммичено, сервер и данные пользователя не затрагивались (+12 more)

### Community 41 - "docs/mdns-docker-check.md"
Cohesion: 0.09
Nodes (18): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает, Docker Desktop (Windows/macOS): контейнеры в VM, обнаружение не ожидается; работает ручной адрес с -p, Docker --network host (только Linux): интерфейсы хоста, обнаружение как у JAR (+10 more)

### Community 42 - "org.junit.jupiter.api.Test"
Cohesion: 0.10
Nodes (26): JointTui, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26) (+18 more)

### Community 43 - "Spring Web контроллеры"
Cohesion: 0.18
Nodes (3): ApiError, AuthException, RestErrorHandler

### Community 44 - "RolePermissionTest"
Cohesion: 0.16
Nodes (3): ChatPermissionTest, RolePermissionTest, TestUser

### Community 45 - "client-desktop"
Cohesion: 0.10
Nodes (50): Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, Текущее устройство модулей (коммит d9f64aa), Стартовый экран без аккаунтов: Найти / Создать пространство / У меня приглашение + строка для опытных, TUI: /invite рисует QR, /requests, /approve N, /reject N, Раздел ловушек: Интерфейс, L14: Windows: вопрос файрвола, «Общедоступная» сеть, Process.destroy() жёсткий (+42 more)

### Community 46 - "TokenService"
Cohesion: 0.07
Nodes (34): Docker/Podman: образ, compose с томом и health check; mDNS только --network host, План ВКР v2: автономная система для команд разработчиков, Запуск: исполняемый JAR (основной) и Docker-образ (дополнительный), P1. Если останется время, Уведомления от CI, Комментарии у карточек, права на уровне досок, Поиск по истории, Отправка файлов (+26 more)

### Community 47 - "ChatMessagePayload"
Cohesion: 0.11
Nodes (8): Receiver, ChatListener, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, ChatMessagePayload, ErrorPayload

### Community 48 - "Override"
Cohesion: 0.10
Nodes (5): ModifiedKeys, Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "README Joint"
Cohesion: 0.10
Nodes (25): StartScreen, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen) (+17 more)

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
Cohesion: 0.28
Nodes (9): 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN), 3. UDP 5353 держит adb (pid 783833) и ещё сокет без имени (+1 more)

### Community 56 - "Envelope"
Cohesion: 0.19
Nodes (5): ChatConnectionTest, IgnoringListener, AckPayload, Envelope, JsonCodecTest

### Community 57 - "ClientStore.java"
Cohesion: 0.07
Nodes (11): ApiException, ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED (+3 more)

### Community 58 - "Ui"
Cohesion: 0.10
Nodes (7): Background, LoginView, ChatCell, StartScreen, Ui, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 59 - "Тестовый WebSocket-сервер"
Cohesion: 0.10
Nodes (4): FakeWebSocketServer, Connection, Script, StalledClient

### Community 61 - "ServerAddress"
Cohesion: 0.15
Nodes (5): AuthClient, ServerAddress, Transport, WebSocketChannel, 3. TLS: самоподписанный сертификат, доверие при первом подключении (как SSH)

### Community 62 - "VirtualScreen"
Cohesion: 0.12
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 63 - "Purpose"
Cohesion: 0.25
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.05
Nodes (62): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, «Первый зарегистрировавшийся — владелец» только для разработки, с предупреждением, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Миграция V9 — вложения, Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт», Контейнер: в сети-мосте маяк не слышен; --network host или приглашение; joint.public-addresses (+54 more)

### Community 65 - "MessageType"
Cohesion: 0.10
Nodes (8): MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED, Payload

### Community 66 - "ChatApiTest"
Cohesion: 0.16
Nodes (15): clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService), P2. Ошибочный ответ WebSocket при входе приводит к ожиданию тайм-аута 10 с, P3. Адрес host: принимается как порт по умолчанию 8080 (+7 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Linux, Windows and Android in one repository"
Cohesion: 0.07
Nodes (41): CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Git на десктопе отсутствует, JAR готов; мастер и образ — нет, TLS отсутствует, TUI — полноэкранный клиент в этапе 6 (+33 more)

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.23
Nodes (13): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+5 more)

### Community 72 - "JsonCodec"
Cohesion: 0.12
Nodes (14): ChatConnection, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, Протокол Joint, версия 3, Соглашения REST: JSON UTF-8, null-поля опускаются, неизвестные поля игнорируются, время ISO-8601 UTC, WS ack {ref}: auth принят или сообщение сохранено, WS auth {token}: первое сообщение; ack или error unauthorized + закрытие 1008, WS chat.message: клиент chatId,text; сервер добавляет messageId, author, sentAt; text 1–2000 (+6 more)

### Community 73 - "UserService"
Cohesion: 0.11
Nodes (13): Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), Таблица прав: кто что может (отказ — forbidden и ничего не меняется), PUT /api/users/{name}/role — смена роли пользователя, Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), ChatPermissionTest: эксперимент «доступ без прав» — код ошибки и неизменность БД, RolePermissionTest: 4×4×4 комбинаций смены ролей против таблицы 13 разрешённых изменений (+5 more)

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 76 - "Branding"
Cohesion: 0.16
Nodes (5): Branding, Logo, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Брендинг: joint-logo-512.png с прозрачным фоном, пересозданный joint-icon-256.png, Терминальный клиент: новые команды /chats /open /dm /group /add /users /older /lang /logout; построчный режим

### Community 77 - "RecordingListener"
Cohesion: 0.14
Nodes (3): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatIntegrationTest, RecordingListener

### Community 78 - "BuildInfo"
Cohesion: 0.19
Nodes (3): DesktopLauncher, BuildInfo, BuildInfoTest

### Community 79 - "Этап 4 (выполнен)"
Cohesion: 0.15
Nodes (13): Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Личные и групповые чаты, история — готово в этапе 4, Тестовые процессы без лимита heap; -Xmx96m / -Xmx256m, Логотип JPEG был белым квадратом; joint-logo-512.png с прозрачностью, TUI объявлял свой же новый чат как «New chat», Класс стиля sheet давал тень всем строкам списков, Устаревший счётчик участников общего чата; сервер шлёт chat.updated, Список по активности, непрочитанные, история страницами (+5 more)

### Community 82 - "LanAddresses"
Cohesion: 0.21
Nodes (5): LanAddresses, LanAddress, Scan, LanAddresses существует дважды (server и client-core), LanAddresses

### Community 84 - "Row"
Cohesion: 0.28
Nodes (3): MessageCell, Row, EarlierMessagesTest

### Community 86 - "list"
Cohesion: 0.07
Nodes (9): Delivery, DELIVERED, FAILED, SENDING, Line, Words, ChatKinds, ProtocolConstants (+1 more)

### Community 87 - ".updateItem"
Cohesion: 0.15
Nodes (4): PeopleSheet, PersonCell, StringConverter<>, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 89 - "ServerProcess"
Cohesion: 0.26
Nodes (4): ServerProcess, TuiProcess, TuiProcessTest, Процессы тестов (ServerProcess, TuiProcess) останавливаются в finally; малая куча -Xmx256m/-Xmx96m

### Community 90 - "MigrationTest"
Cohesion: 0.22
Nodes (6): MigrationTest, Миграция V2__chats.sql: chats, chat_members, копия базы в backups перед миграцией, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle), MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, Миграция V3__roles.sql: users.role, самый старый аккаунт — владелец, уникальный индекс владельца, Про вашу базу: владельцем станет самый старый аккаунт; передача роли через sqlite3

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 95 - "RoleConfigurationTest"
Cohesion: 0.33
Nodes (3): RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, RoleConfigurationTest, Проверка «тесты прав умеют падать»: 7 из 7 отключённых проверок роли пойманы

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.18
Nodes (3): git(), GitOutput, Params

## Knowledge Gaps
- **140 isolated node(s):** `CLOSED`, `SERVER_STOPPED`, `CONNECTION_LOST`, `NO_ANSWER`, `REJECTED` (+135 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 450 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **34 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `VPN, прокси и маршруты`, `AGENTS.md: контекст для агента`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `ScreenClient`, `Пользователи и история`, `.get`, `server`, `ScreenClient.java`, `TUI: построчный клиент`, `Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)`, `.m`, `Десктоп: MainView`, `docs/protocol.md`, `Десктоп: окна и листы`, `Серверный WebSocket`, `JointApi`, `LineEditor`, `Override`, `README Joint`, `Отчёт этапа 4 и ревью`, `JsonCodec`, `ServerAddress`, `Purpose`, `Этапы и карточки задач (docs/plan/stages.md)`, `JsonCodec`, `DesktopUiTest.java`, `list`, `.russianGuestReadsOnlyAndTheScreenFitsItsSize`?**
  _High betweenness centrality (0.101) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CLOSED`, `SERVER_STOPPED`, `CONNECTION_LOST` to the rest of the system?**
  _140 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.039912280701754385 - nodes in this community are weakly interconnected._
- **Why does `Этапы и карточки задач (docs/plan/stages.md)` connect `Этапы и карточки задач (docs/plan/stages.md)` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `AGENTS.md: контекст для агента`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `🗺️ Карта проекта Joint`, `client-desktop`, `TokenService`, `server`, `Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)`?**
  _High betweenness centrality (0.057) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.04078947368421053 - nodes in this community are weakly interconnected._
- **Why does `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` connect `Доски задач: решения и контракты` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `Этапы и карточки задач (docs/plan/stages.md)`, `AGENTS.md: контекст для агента`, `🗺️ Карта проекта Joint`, `Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)`, `docs/protocol.md`, `Roadmap: next stages towards the thesis`?**
  _High betweenness centrality (0.052) - this node is a cross-community bridge._