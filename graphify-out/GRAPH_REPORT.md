# Graph Report - joint  (2026-11-19)

## Corpus Check
- 212 files · ~140,947 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 10 file(s) not represented in the graph (top: .properties 5, (none) 4, .css 1)

## Summary
- 3203 nodes · 10661 edges · 113 communities (85 shown, 28 thin omitted)
- Extraction: 86% EXTRACTED · 14% INFERRED · 0% AMBIGUOUS · INFERRED: 1488 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Graph Freshness
- Built from commit: `76aced16`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- VPN, прокси и маршруты
- Подключение без настройки (D19–D25)
- DesktopUiTest
- Правила для агентов
- Доски задач: решения и контракты
- Подводные камни (docs/plan/pitfalls.md)
- Честное состояние и чаты
- Серверные тесты и ошибки API
- ScreenClient
- TUI: отрисовка Canvas
- ClientStore
- ChatSummary
- ChatController.java
- Пользователи и история
- Messenger в client-core
- ChatView
- docs/testing.md
- server
- ScreenClient.java
- Messages
- TUI: построчный клиент
- TokenService
- Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)
- AuthService
- .get
- Десктоп: MainView
- REST: чаты и доставка
- WebSocketChannel
- org.junit.jupiter.api.Test
- Десктоп: окна и листы
- MulticastSelfTest
- TUI: группы
- Установка и быстрый старт Linux
- Серверный WebSocket
- .width
- Отчёт mDNS на хосте
- JointApi
- MdnsAdvertiser
- База данных и соединения
- CI: Qodana
- Отчёт этапа 5: роли
- docs/mdns-docker-check.md
- Отчёт этапа 2: TUI и поиск
- Spring Web контроллеры
- org.junit.jupiter.api.Test
- Отправка и повтор сообщений
- План ВКР v2: автономная система для команд разработчиков
- client-desktop
- TUI: журнал
- Отчёт этапа 6: TUI
- Отчёт этапа 4 и ревью
- VirtualScreen
- CI: сборка
- README: устройство
- Roadmap: next stages towards the thesis
- ServerView
- .open
- MessagesTest.java
- Ui
- Тестовый WebSocket-сервер
- UserService
- .submit
- ServerAddress
- Десктоп: лист пользователя
- Этапы и карточки задач (docs/plan/stages.md)
- ChatListener
- Отчёт этапа 1 и проверка
- application.yml
- P0. MVP (обязательно)
- GoldenFilesTest
- Симуляция LAN
- Схема БД V1
- .decode
- Override
- project-map.py
- 🗺️ Карта проекта Joint
- Branding
- Disconnect
- .messagesAndUsersSurviveRestart
- Десктоп: выбор сервера
- TUI: терминал
- State
- ChatController
- .showMessages
- Медленные клиенты
- list
- PeopleSheet
- DesktopUiTest.java
- BuildInfo
- Words
- AuthClient
- Скрипт joint-server.sh
- Qodana: настройки
- StringConverter<>
- MigrationTest
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- git
- LoginView
- P1. Если останется время
- Запуск: исполняемый JAR (основной) и Docker-образ (дополнительный)

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `Messenger` - 125 edges
3. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
4. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
5. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
6. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
7. `ServerAddress` - 92 edges
8. `Status (после этапа 6)` - 85 edges
9. `server` - 82 edges
10. `client-core` - 75 edges

## Surprising Connections (you probably didn't know these)
- `Соглашения REST: JSON UTF-8, null-поля опускаются, неизвестные поля игнорируются, время ISO-8601 UTC` --references--> `JsonCodec`  [EXTRACTED]
  docs/protocol.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Jackson 2.x в protocol` --references--> `JsonCodec`  [EXTRACTED]
  README.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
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

## Communities (113 total, 28 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.03
Nodes (79): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, ClientStore v2: серверы и аккаунты, Позиции колонок плотные 0..n-1 (+71 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (77): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, Класс Fingerprints в protocol (C9), UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, Этап 17 своих миграций не добавляет (server-id — файл, заявки в V8), UDP-маяк: запрос-ответ широковещательно и обход подсети; сервер сам не рассылает, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим), Блокировка каталога данных: второй сервер на тех же данных не стартует (+69 more)

### Community 2 - "DesktopUiTest"
Cohesion: 0.06
Nodes (11): Background, JointDesktopApp, MainView.Exit, DesktopUiTest, Collecting, ServerProcess, ScreenClientTest, TuiProcess (+3 more)

### Community 3 - "Правила для агентов"
Cohesion: 0.04
Nodes (61): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Android-шаблон отдельно в jointandroid; цель — модуль client-android (+53 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.03
Nodes (99): Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, BoardService.change: права → транзакция (изменение + version+1 + активность) → board.changed, BoardStore (планируемый класс client-core), Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Поле ServerInfo.features (boards, profiles, tls, attachments, git, admin), Ссылка joint://j?… и QR-код (ZXing core); подтверждение отпечатка не спрашивается (+91 more)

### Community 5 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.07
Nodes (74): Сценарий: «Создать сеть» → точка Joint-XXXX → QR с сетью, паролем и приглашением; обычный QR Wi-Fi для гостя без приложения, Уровень D: общей сети нет — создать/найти/войти в сеть на Android, Linux, Windows, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код], A3: Модуль Android ломает сборку без SDK (+66 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (64): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Общие модули — только Android API 26 (animal-sniffer), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, TUI полноэкранный — ScreenClientTest, tmux (+56 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.10
Nodes (7): ApiException, JdkTransport, Медленные клиенты: очередь на соединение; отключение 1011 при 500 сообщениях или блокировке записи 20 с, ErrorCodes, RestartPersistenceTest, SlowReceiverTest, SmallSendBuffer

### Community 8 - "ScreenClient"
Cohesion: 0.06
Nodes (7): ConfirmDialog, Dialog, ScreenClient, Toast, View, Hint, Диалоги: личный чат, группа, добавить участника, люди и роли, подтверждение выхода, справка

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.12
Nodes (3): Canvas, Area, Paint

### Community 10 - "ClientStore"
Cohesion: 0.06
Nodes (11): ServerDiscovery, InterfaceReport, Result, ServiceListener, ClientStore, SavedServer, SavedSession, Settings (+3 more)

### Community 11 - "ChatSummary"
Cohesion: 0.08
Nodes (19): AddMemberRequest, ChatSummary, CreateChatRequest, ReadRequest, RoleRequest, ServerInfo, UserSummary, AckPayload (+11 more)

### Community 12 - "ChatController.java"
Cohesion: 0.13
Nodes (3): POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, AuthController, ServerInfoController

### Community 13 - "Пользователи и история"
Cohesion: 0.09
Nodes (7): Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, User, ChatException, ChatRepository, Chat, Member, ChatService

### Community 14 - "Messenger в client-core"
Cohesion: 0.12
Nodes (5): Messenger, History, Listener, Request, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST

### Community 15 - "ChatView"
Cohesion: 0.09
Nodes (8): ChatView, Focus, CHATS, HISTORY, INPUT, Keys, Клавиши: Tab, стрелки, Ctrl+N/G/A/P/L/R/K, F1, F2, Esc, Ограничение: Ctrl-сочетания при русской раскладке зависят от терминала

### Community 16 - "docs/testing.md"
Cohesion: 0.08
Nodes (22): Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, ./gradlew lanSimulation: три машины в netns, независимо от файрвола и Wi-Fi, Heartbeat: WebSocket ping каждые 15 с, нет pong 10 с — соединение мёртвое, Таблица прав: кто что может (отказ — forbidden и ничего не меняется), ChatPermissionTest: эксперимент «доступ без прав» — код ошибки и неизменность БД, Симуляция LAN в своих user/net/PID namespaces — при завершении ядро всё убирает, Требования: util-linux, iproute2, непривилегированные user namespaces (linux-hardened их отключает), scripts/lan-sim.sh: server 10.77.0.1, alice 10.77.0.2, bob 10.77.0.3 на мосту br0 (+14 more)

### Community 17 - "server"
Cohesion: 0.07
Nodes (54): Порт занят — следующие девять; константы в ProtocolConstants, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Контейнер: в сети-мосте маяк не слышен; --network host или приглашение; joint.public-addresses, Файрвол: раздел «Другие не видят меня?» с командами ufw/firewalld/nftables и шагами Windows; sudo не вызывается, Уровень C: пространство в один щелчок — «Найти», «Создать пространство», «У меня приглашение», Перенос пространства на другой компьютер: зашифрованный паролем экспорт каталога данных (P1), POST /api/admin/shutdown — только владелец с обратной петли, C10. Локальный хост: пространство в один щелчок (карточка 17.5) (+46 more)

### Community 19 - "Messages"
Cohesion: 0.10
Nodes (8): Line, Messages, MessagesTest, Bubbles, Row, Segment, BubblesTest, Тексты в messages.properties и messages_ru.properties; MessagesTest сверяет ключи

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.13
Nodes (6): Conversation, PlainClient, Events, Outcome, LOG_IN_AGAIN, QUIT

### Community 21 - "TokenService"
Cohesion: 0.11
Nodes (4): BearerTokenFilter, TokenService, IssuedToken, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 22 - "Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)"
Cohesion: 0.12
Nodes (25): Условие замены JdkTransport: контрактные тесты, ChatConnectionTest, integrationTest, TuiProcessTest, guiTest, lanSimulation, Цена OkHttp: Kotlin stdlib и Okio (~3 МБ), перенос тонкостей завершающего события и ping, Запасной путь D8: JdkTransport на десктопе, OkHttp на Android, SOCKS на десктопе не поддерживается, C6. TLS и доверие (этап 11), Порядок пробы: HTTPS с RecordingTrust, при ответе открытым текстом — HTTP; ошибка соединения второй попытки не даёт, joint.tls.enabled (true), <data-dir>/tls/joint.p12, server.ssl.*; mDNS TXT tls=1; --print-fingerprint, TrustPolicy: PinnedTrust, RecordingTrust; ProbeResult, Раздел ловушек: Сеть, TLS, прокси (+17 more)

### Community 23 - "AuthService"
Cohesion: 0.18
Nodes (3): AuthService, UserRepository, StoredUser

### Community 24 - ".get"
Cohesion: 0.09
Nodes (6): GroupDialog, HelpDialog, PeopleDialog, UserPicker, Клавиши TUI: Tab, ↑/↓, Enter, Ctrl+N, Ctrl+G, Ctrl+A, Ctrl+P, F2 язык, F1 справка, Ctrl+L выход, Esc, Полноэкранный TUI: список чатов слева, чат справа, поле ввода, строка клавиш внизу

### Community 25 - "Десктоп: MainView"
Cohesion: 0.15
Nodes (3): MainView, ChatCell, Exit

### Community 26 - "REST: чаты и доставка"
Cohesion: 0.07
Nodes (34): ChatConnection, После реализации раздел переносится в docs/protocol.md на английском, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request (+26 more)

### Community 27 - "WebSocketChannel"
Cohesion: 0.09
Nodes (6): WebSocketChannel, Listener, Channel, ListenerAdapter, Link, Messenger.Listener

### Community 28 - "org.junit.jupiter.api.Test"
Cohesion: 0.12
Nodes (4): Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, RolePermissionTest: 4×4×4 комбинаций смены ролей против таблицы 13 разрешённых изменений, RolesTest, ChatApiTest

### Community 30 - "MulticastSelfTest"
Cohesion: 0.17
Nodes (8): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED

### Community 31 - "TUI: группы"
Cohesion: 0.13
Nodes (7): LineEditor, HintsTest, LineEditorTest, TerminalTest, ./gradlew build = уровни 1+2+3; то, что запускает CI на Linux и Windows, Уровень 1. Unit: ./gradlew test (~10 с), Модульные тесты CellsTest, LineEditorTest, BubblesTest, HintsTest, TerminalTest: PASS, 13 тестов

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.07
Nodes (27): ./gradlew buildAndInstall: сборка, все тесты, установка, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect (+19 more)

### Community 33 - "Серверный WebSocket"
Cohesion: 0.15
Nodes (4): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, ChatWebSocketHandler, ClientConnection, Outgoing

### Community 34 - ".width"
Cohesion: 0.19
Nodes (5): Cells, Layout, CellsTest, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, Ограничение: ширина некоторых эмодзи различается в терминалах

### Community 35 - "Отчёт mDNS на хосте"
Cohesion: 0.11
Nodes (24): 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN), 3. UDP 5353 держит adb (pid 783833) и ещё сокет без имени (+16 more)

### Community 36 - "JointApi"
Cohesion: 0.16
Nodes (4): JointApi, Transport, HttpResult, Первая веха Android: connectedCheck — регистрация через AuthClient, ChatConnection, история, сообщение, JsonCodec

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.10
Nodes (6): LanAddresses, LanAddress, Scan, Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, LanAddresses, MdnsAdvertiser

### Community 38 - "База данных и соединения"
Cohesion: 0.10
Nodes (6): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), DatabaseConfig, SecurityConfig, WebSocketConfig, Миграция V2__chats.sql: chats, chat_members, копия базы в backups перед миграцией

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "Отчёт этапа 5: роли"
Cohesion: 0.10
Nodes (21): clean build: PASS (67 обычных, 56 интеграционных), guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость), Git: ничего не закоммичено, сервер и данные пользователя не затрагивались (+13 more)

### Community 41 - "docs/mdns-docker-check.md"
Cohesion: 0.08
Nodes (21): ServerDiscoveryTest, Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает (+13 more)

### Community 42 - "Отчёт этапа 2: TUI и поиск"
Cohesion: 0.10
Nodes (26): JointTui, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26) (+18 more)

### Community 43 - "Spring Web контроллеры"
Cohesion: 0.11
Nodes (5): JointException(code, message) (планируется), ApiError, AuthException, RestErrorHandler, SecurityErrorWriter

### Community 44 - "org.junit.jupiter.api.Test"
Cohesion: 0.10
Nodes (6): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatIntegrationTest, ChatPermissionTest, RecordingListener, RolePermissionTest, TestUser

### Community 45 - "Отправка и повтор сообщений"
Cohesion: 0.22
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 46 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.09
Nodes (25): План ВКР v2: автономная система для команд разработчиков, P2. Возможное развитие (только в тексте диплома), Git-функции на Android, Работа без сервера и синхронизация (Rust для ядра), Общие документы, код-ревью в чате, Встроенный терминал, сетевые инструменты, туннели, Вариант A: Kotlin + Jetpack Compose (рекомендуется), Вариант B: Android на Java 17 (XML-разметка) (+17 more)

### Community 47 - "client-desktop"
Cohesion: 0.17
Nodes (26): Строка пространства: имя, замок или «без шифрования», «вы здесь уже были», режим входа, Стартовый экран без аккаунтов: Найти / Создать пространство / У меня приглашение + строка для опытных, Раздел ловушек: Интерфейс, U1: Переименован id элемента — DesktopUiTest падает или перестаёт проверять, U10: Снимки экрана сделаны, но никто не посмотрел, U2: Строка прямо в коде, U3: Изменение интерфейса из чужого потока, U4: Класс стиля совпал со встроенным JavaFX [было: .sheet] (+18 more)

### Community 48 - "TUI: журнал"
Cohesion: 0.14
Nodes (4): Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "Отчёт этапа 6: TUI"
Cohesion: 0.12
Nodes (21): StartScreen, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen), Строка клавиш внизу; в узком окне подсказки убираются (+13 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.10
Nodes (22): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, clean build после изменений: PASS (57 обычных, 44 интеграционных), guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-jvm: ClientStore (settings.json, session.json rw-------) и Messages (ru/en), Joint stage 4: чаты, личные диалоги, группы (+14 more)

### Community 51 - "VirtualScreen"
Cohesion: 0.14
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 52 - "CI: сборка"
Cohesion: 0.09
Nodes (22): name, runs-on, steps, strategy, jobs, build, os, name (+14 more)

### Community 53 - "README: устройство"
Cohesion: 0.09
Nodes (15): Пароли BCrypt; токены 256 бит, хранятся SHA-256 хеши, README Joint, Логотип и значок в branding/ (joint-icon-256.png, joint-logo-512.png), Перед сменой схемы БД копия в <data-dir>/backups/, Таблица документации, Запуск: :server:bootRun, joint-tui (--lang, --plain, --discover), :client-desktop:run, Клавиши TUI: Tab, Enter, Ctrl+N/G/A/P/L, F2 язык, F1, Esc; команды строчного режима, Настройки и сессия клиента в ~/.config/joint (JOINT_CONFIG_DIR) (+7 more)

### Community 54 - "Roadmap: next stages towards the thesis"
Cohesion: 0.11
Nodes (23): Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Проверка TLS: wss://, закрепление отпечатка, второй сертификат отклонён, TUI: доски, мышь, профили нескольких аккаунтов, Модель доски: board → columns → cards; шаблоны scrum/waterfall, Права досок: гость читает, участник меняет карточки, управляющий группой — доски и колонки (+15 more)

### Community 55 - "ServerView"
Cohesion: 0.21
Nodes (4): LoginView, ServerView, Entry, ServerProblem

### Community 57 - "MessagesTest.java"
Cohesion: 0.11
Nodes (10): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+2 more)

### Community 59 - "Тестовый WebSocket-сервер"
Cohesion: 0.16
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 60 - "UserService"
Cohesion: 0.15
Nodes (10): Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), PUT /api/users/{name}/role — смена роли пользователя, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, UserController, UserService, JointProperties (+2 more)

### Community 63 - "Десктоп: лист пользователя"
Cohesion: 0.20
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.07
Nodes (44): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт», E7: Инструмент записи превращает \uXXXX в символ [было] (U+202E в тесте), Привязка к плану ВКР по месяцам: ноябрь–апрель, заморозка функций в апреле, scripts/android-check.sh (планируется), Карточка 14.5 Диагностика ConnectionDiagnostics (P0, сложность средняя, риск низкий), Карточка 14.6 Ручные сценарии сети docs/network-scenarios.md (P0, сложность низкая, риск низкий) (+36 more)

### Community 65 - "ChatListener"
Cohesion: 0.31
Nodes (3): Receiver, ChatListener, JsonCodec

### Community 66 - "Отчёт этапа 1 и проверка"
Cohesion: 0.14
Nodes (17): Этап 1 (выполнен), clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService), P2. Ошибочный ответ WebSocket при входе приводит к ожиданию тайм-аута 10 с (+9 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "P0. MVP (обязательно)"
Cohesion: 0.14
Nodes (20): Git на десктопе отсутствует, JAR готов; мастер и образ — нет, TLS отсутствует, TUI — полноэкранный клиент в этапе 6, Доска задач отсутствует, Поиск сервера: готово, но mDNS не работает на машине разработчика, Роли и права — готово в этапе 5; нет закрытой регистрации и передачи владения, Где стоит P0 после этапа 6 (+12 more)

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.23
Nodes (13): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+5 more)

### Community 72 - ".decode"
Cohesion: 0.14
Nodes (7): MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED

### Community 73 - "Override"
Cohesion: 0.17
Nodes (4): IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 76 - "Branding"
Cohesion: 0.15
Nodes (5): Branding, Logo, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Брендинг: joint-logo-512.png с прозрачным фоном, пересозданный joint-icon-256.png, Терминальный клиент: новые команды /chats /open /dm /group /add /users /older /lang /logout; построчный режим

### Community 77 - "Disconnect"
Cohesion: 0.22
Nodes (3): Disconnect, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 81 - "TUI: терминал"
Cohesion: 0.24
Nodes (3): Terminal, Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 82 - "State"
Cohesion: 0.33
Nodes (6): State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT

### Community 83 - "ChatController"
Cohesion: 0.33
Nodes (8): Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, GET /api/chats — чаты пользователя, самый активный первым, GET /api/chats/{id}/messages (limit, before, after) — история чата, GET /api/me — пользователь токена и его текущая роль (проверка сессии при переподключении), POST /api/chats — открыть личный чат или создать группу, POST /api/chats/{id}/members — добавить участника в группу, POST /api/chats/{id}/read — отметка прочтения (204), не движется назад, ChatController

### Community 84 - ".showMessages"
Cohesion: 0.23
Nodes (3): Messenger.Listener, MessageCell, Row

### Community 86 - "list"
Cohesion: 0.08
Nodes (6): Delivery, DELIVERED, FAILED, SENDING, ChatKinds, Roles

### Community 87 - "PeopleSheet"
Cohesion: 0.29
Nodes (4): PeopleSheet, PersonCell, StringConverter<>, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 89 - "BuildInfo"
Cohesion: 0.13
Nodes (4): DesktopLauncher, BuildInfo, BuildInfoTest, JointServerApplication

### Community 91 - "AuthClient"
Cohesion: 0.14
Nodes (7): AuthClient, Messenger.Listener, POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, AuthRequest, AuthResponse, AuthApiTest

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "Qodana: настройки"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 95 - "MigrationTest"
Cohesion: 0.25
Nodes (5): MigrationTest, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle), MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, Миграция V3__roles.sql: users.role, самый старый аккаунт — владелец, уникальный индекс владельца, Про вашу базу: владельцем станет самый старый аккаунт; передача роли через sqlite3

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 110 - "LoginView"
Cohesion: 0.38
Nodes (3): LoginView, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 111 - "P1. Если останется время"
Cohesion: 0.29
Nodes (7): E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, P1. Если останется время, Уведомления от CI, Сквозное шифрование личных чатов, Комментарии у карточек, права на уровне досок, Поиск по истории, Отправка файлов

## Knowledge Gaps
- **140 isolated node(s):** `LOG_IN_AGAIN`, `QUIT`, `CANNOT_LISTEN`, `ERROR`, `NOT_RECEIVED` (+135 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 432 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **28 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger в client-core` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `DesktopUiTest`, `Правила для агентов`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `ScreenClient`, `ChatSummary`, `Пользователи и история`, `ChatView`, `server`, `ScreenClient.java`, `Messages`, `TUI: построчный клиент`, `.get`, `REST: чаты и доставка`, `JointApi`, `Отчёт этапа 5: роли`, `Отправка и повтор сообщений`, `TUI: журнал`, `Отчёт этапа 6: TUI`, `Отчёт этапа 4 и ревью`, `README: устройство`, `.submit`, `ServerAddress`, `Этапы и карточки задач (docs/plan/stages.md)`, `Disconnect`, `State`, `list`, `AuthClient`?**
  _High betweenness centrality (0.091) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `LOG_IN_AGAIN`, `QUIT`, `CANNOT_LISTEN` to the rest of the system?**
  _140 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.034960193838698514 - nodes in this community are weakly interconnected._
- **Why does `ServerAddress` connect `ServerAddress` to `VPN, прокси и маршруты`, `DesktopUiTest`, `Правила для агентов`, `Серверные тесты и ошибки API`, `ScreenClient`, `ClientStore`, `Messenger в client-core`, `ScreenClient.java`, `TUI: построчный клиент`, `Десктоп: окна и листы`, `JointApi`, `docs/mdns-docker-check.md`, `org.junit.jupiter.api.Test`, `Отправка и повтор сообщений`, `Отчёт этапа 4 и ревью`, `.open`, `Тестовый WebSocket-сервер`, `Отчёт этапа 1 и проверка`, `.messagesAndUsersSurviveRestart`, `Десктоп: выбор сервера`, `list`, `DesktopUiTest.java`, `AuthClient`?**
  _High betweenness centrality (0.057) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.042465471036899606 - nodes in this community are weakly interconnected._
- **Why does `ScreenClient` connect `ScreenClient` to `Серверные тесты и ошибки API`, `TUI: отрисовка Canvas`, `ClientStore`, `Messenger в client-core`, `ChatView`, `TUI: журнал`, `client-desktop`, `ScreenClient.java`, `Messages`, `VirtualScreen`, `docs/testing.md`, `Отчёт этапа 6: TUI`, `ServerView`, `.get`?**
  _High betweenness centrality (0.050) - this node is a cross-community bridge._