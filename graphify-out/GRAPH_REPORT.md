# Graph Report - joint  (2026-11-30)

## Corpus Check
- 230 files · ~160,447 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 13 file(s) not represented in the graph (top: .properties 5, (none) 4, .ttf 3)

## Summary
- 3559 nodes · 11794 edges · 145 communities (82 shown, 63 thin omitted)
- Extraction: 85% EXTRACTED · 15% INFERRED · 0% AMBIGUOUS · INFERRED: 1756 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Graph Freshness
- Built from commit: `e176ba41`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- VPN, прокси и маршруты
- Подключение без настройки (D19–D25)
- DesktopUiTest
- client-core
- Доски задач: решения и контракты
- docs/mdns-docker-check.md
- Честное состояние и чаты
- Серверные тесты и ошибки API
- DesktopUiTest.java
- TUI: отрисовка Canvas
- ClientStore
- GoldenFilesTest.java
- JointDesktopApp
- Пользователи и история
- Messenger
- .get
- docs/testing.md
- Подводные камни (docs/plan/pitfalls.md)
- ClientStore.java
- .width
- TUI: построчный клиент
- docs/protocol.md
- AuthService
- Paint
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
- ProtocolConstants
- org.springframework.context.annotation.Bean
- CI: Qodana
- Joint stage 5: роли сервера (владелец, администратор, участник, гость)
- .open
- Joint stage 2: локальная проверка и передача Opus 5.5
- RestErrorHandler
- org.milk13.joint.client.core.ServerAddress
- RecordingListener
- Messages
- ServerAddress
- Override
- Joint stage 6: полноэкранный терминальный клиент
- Отчёт этапа 4 и ревью
- .connect
- CI: сборка
- .directChatsGroupsAndTheSavedSession
- Listener
- Roles
- ChatPermissionTest
- org.junit.jupiter.api.Test
- Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий)
- Connection
- Dialog
- Ui
- VirtualScreen
- org.milk13.joint.protocol.api.ChatSummary
- client-desktop
- .register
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
- DatabaseConfig.java
- ServerView
- MessageType
- BearerTokenFilter.java
- Row
- LanAddresses
- План ВКР v2: автономная система для команд разработчиков
- org.milk13.joint.protocol.api.UserSummary
- ProtocolDocTest
- .submit
- JsonCodec.java
- ModifiedKeys
- Скрипт joint-server.sh
- qodana.yaml
- JsonCodecTest
- Disconnect
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- GitOutput
- Override
- ChatWebSocketHandler
- ChatRepository
- TestClock
- Этап 15. Вложения и Git
- Оформление десктопа (карточка 9.1)
- Motion.java
- ChatApiTest
- SecurityErrorWriter.java
- RolePermissionTest
- User
- GoldenFilesTest
- WebSocketChannel
- Collecting
- ConnectionProblem
- TokenService
- Карточка 7.3. Возможности сервера и общее исключение
- ConnectionLifecycleTest
- Override
- JointException
- TickingClock
- StringConverter<>
- Words

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
3. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
4. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
5. `Messenger` - 97 edges
6. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
7. `Статус Joint после этапа 7` - 85 edges
8. `server` - 82 edges
9. `ClientStore` - 80 edges
10. `MainView` - 80 edges

## Surprising Connections (you probably didn't know these)
- `Лог «mDNS announcement sent» не доказывает приём; фильтр может отбрасывать multicast` --references--> `MdnsAdvertiser`  [INFERRED]
  README.md → server/src/main/java/org/milk13/joint/server/discovery/MdnsAdvertiser.java
- `Соглашения REST: JSON UTF-8, null-поля опускаются, неизвестные поля игнорируются, время ISO-8601 UTC` --references--> `JsonCodec`  [EXTRACTED]
  docs/protocol.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Jackson 2.x в protocol` --references--> `JsonCodec`  [EXTRACTED]
  README.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java
- `Ограничение: ширина некоторых эмодзи различается в терминалах` --references--> `Cells`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/main/java/org/milk13/joint/client/tui/screen/Cells.java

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

## Communities (145 total, 63 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.03
Nodes (95): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки (+87 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (80): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, Класс Fingerprints в protocol (C9), «Первый зарегистрировавшийся — владелец» только для разработки, с предупреждением, Ссылка joint://j?… и QR-код (ZXing core); подтверждение отпечатка не спрашивается, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим), Блокировка каталога данных: второй сервер на тех же данных не стартует, Подключение без настройки (docs/plan/connectivity.md), Та же машина в роли сервера не примет входящие, пока владелец не разрешит порт — приложение распознаёт и подсказывает (+72 more)

### Community 3 - "client-core"
Cohesion: 0.03
Nodes (65): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Android-шаблон отдельно в jointandroid; цель — модуль client-android (+57 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.04
Nodes (75): Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Порт занят — следующие девять; константы в ProtocolConstants, Режимы регистрации open/invite/closed (позже approval), роль новых, лимиты — в server_settings, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Таблица режимов open / approval / invite / closed × без/с приглашением, Перенос пространства на другой компьютер: зашифрованный паролем экспорт каталога данных (P1), GET /api/admin/addresses, настройка joint.public-addresses, POST /api/admin/shutdown — только владелец с обратной петли (+67 more)

### Community 5 - "docs/mdns-docker-check.md"
Cohesion: 0.08
Nodes (20): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает, Docker Desktop (Windows/macOS): контейнеры в VM, обнаружение не ожидается; работает ручной адрес с -p (+12 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (66): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Общие модули — только Android API 26 (animal-sniffer), Статус Joint после этапа 7, mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, TUI полноэкранный — ScreenClientTest, tmux (+58 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.07
Nodes (10): ApiException, AuthClient, ChatConnection, Transport, JdkTransport, Первая веха Android: connectedCheck — регистрация через AuthClient, ChatConnection, история, сообщение, JsonCodec, AuthApiTest, RestartPersistenceTest (+2 more)

### Community 8 - "DesktopUiTest.java"
Cohesion: 0.06
Nodes (3): HeartbeatTimeoutException, WebSocket heartbeat: клиент 15/10 с, сервер 30/60 с, ClientConnectionTest

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.13
Nodes (3): AccountsView, Canvas, Area

### Community 10 - "ClientStore"
Cohesion: 0.11
Nodes (12): ClientStore, AccountsFile, LegacyServer, LegacySession, LegacySettings, Profile, SavedAccount, SavedServer (+4 more)

### Community 11 - "GoldenFilesTest.java"
Cohesion: 0.10
Nodes (14): ApiError, ChatSummary, CreateChatRequest, ReadRequest, RoleRequest, ServerInfo, UserSummary, ChatKinds (+6 more)

### Community 12 - "JointDesktopApp"
Cohesion: 0.18
Nodes (3): JointDesktopApp, AccountsView.Choice, MainView.Exit

### Community 14 - "Messenger"
Cohesion: 0.12
Nodes (9): Messenger, Conversation, Delivery, DELIVERED, FAILED, SENDING, History, Line (+1 more)

### Community 15 - ".get"
Cohesion: 0.10
Nodes (5): ChatView, Focus, CHATS, HISTORY, INPUT

### Community 16 - "docs/testing.md"
Cohesion: 0.08
Nodes (22): ./gradlew lanSimulation: три машины в netns, независимо от файрвола и Wi-Fi, Опыт для диплома: матрица «условие сети × способ» в пространствах имён (lan-sim.sh), Таблица прав: кто что может (отказ — forbidden и ничего не меняется), ChatPermissionTest: эксперимент «доступ без прав» — код ошибки и неизменность БД, Симуляция LAN в своих user/net/PID namespaces — при завершении ядро всё убирает, Требования: util-linux, iproute2, непривилегированные user namespaces (linux-hardened их отключает), scripts/lan-sim.sh: server 10.77.0.1, alice 10.77.0.2, bob 10.77.0.3 на мосту br0, Уровень 2. Static: animal-sniffer проверяет protocol, client-core и client-texts на Android API 26 (+14 more)

### Community 17 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.06
Nodes (79): Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Текущее устройство модулей (коммит d9f64aa), B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], B2: Версия зависимости «из памяти» не существует, B4: Общий модуль использует API, которого нет на Android 8, B5: Новый тест с сервером попал в test или не запускается, B7: Правка скриптов сборки вносит устаревшие вызовы, DB1: Правка слитой миграции V1–V3 ломает контрольную сумму (+71 more)

### Community 18 - "ClientStore.java"
Cohesion: 0.10
Nodes (3): Неизвестный тип WS считался битым сообщением; теперь UnknownMessageTypeException, ProtocolException, UnknownMessageTypeException

### Community 19 - ".width"
Cohesion: 0.13
Nodes (8): Cells, Layout, CellsTest, HintsTest, TerminalTest, ./gradlew build = уровни 1+2+3; то, что запускает CI на Linux и Windows, Уровень 1. Unit: ./gradlew test (~10 с), Модульные тесты CellsTest, LineEditorTest, BubblesTest, HintsTest, TerminalTest: PASS, 13 тестов

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.11
Nodes (6): PlainClient, Events, Outcome, LOG_IN_AGAIN, QUIT, SWITCH

### Community 21 - "docs/protocol.md"
Cohesion: 0.10
Nodes (29): После реализации раздел переносится в docs/protocol.md на английском, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Код ошибки bad_request (400/405), Код ошибки forbidden (403) (+21 more)

### Community 28 - "ServerDiscovery"
Cohesion: 0.17
Nodes (8): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED

### Community 29 - "Десктоп: окна и листы"
Cohesion: 0.08
Nodes (4): AccountsView, Choice, SettingsSheet, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 30 - "client-core"
Cohesion: 0.08
Nodes (39): ConnectionDiagnostics (планируемый класс client-core), direct: прокси явно выключен; сбой маршрута без перехода на другой, Route (планируемый класс client-core), UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, Целевая картина модулей: client-texts, client-okhttp, client-android, packaging/docker, TrustPolicy (планируемый класс client-core), VPN — это адрес сервера внутри VPN и ручной ввод; mDNS через VPN не ожидается, Создание Wi-Fi — P1; через интернет — VPN-адрес или Tor через socks5; NAT/DHT/libp2p не делаем (+31 more)

### Community 31 - "LineEditor"
Cohesion: 0.08
Nodes (5): GroupDialog, Keys, LineEditor, LoginView, LineEditorTest

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.06
Nodes (29): ./gradlew buildAndInstall: сборка, все тесты, установка, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса (+21 more)

### Community 34 - "UserService"
Cohesion: 0.11
Nodes (9): GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), PUT /api/users/{name}/role — смена роли пользователя, AuthException, UserController, UserRepository, StoredUser, UserService, Настройка joint.default-role (member или guest; иначе сервер не стартует) (+1 more)

### Community 35 - "Joint mDNS host check (отчёт о хосте)"
Cohesion: 0.11
Nodes (23): 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN), 3. UDP 5353 держит adb (pid 783833) и ещё сокет без имени (+15 more)

### Community 37 - "ProtocolConstants"
Cohesion: 0.08
Nodes (9): Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, GET /api/server — имя, версия протокола и возможности, mDNS-сервис _joint._tcp.local. (TXT version, ws; порт 8080), Версионирование: аддитивные изменения сохраняют версию, несовместимые — повышают; версия в TXT mDNS и /api/server, ProtocolConstants, Features, JointProperties, MdnsAdvertiser (+1 more)

### Community 38 - "org.springframework.context.annotation.Bean"
Cohesion: 0.13
Nodes (4): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), SecurityConfig, WebSocketConfig

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "Joint stage 5: роли сервера (владелец, администратор, участник, гость)"
Cohesion: 0.11
Nodes (21): guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость), Git: ничего не закоммичено, сервер и данные пользователя не затрагивались (+13 more)

### Community 41 - ".open"
Cohesion: 0.13
Nodes (8): ChatConnectionTest, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, JsonCodec, AckPayload

### Community 42 - "Joint stage 2: локальная проверка и передача Opus 5.5"
Cohesion: 0.10
Nodes (25): JointTui, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26) (+17 more)

### Community 46 - "Messages"
Cohesion: 0.16
Nodes (5): Messages, Bubbles, Row, Segment, BubblesTest

### Community 47 - "ServerAddress"
Cohesion: 0.11
Nodes (5): ServerAddress, ServerAddressTest, ServerView, Entry, ServerProblem

### Community 48 - "Override"
Cohesion: 0.13
Nodes (4): Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "Joint stage 6: полноэкранный терминальный клиент"
Cohesion: 0.10
Nodes (24): StartScreen, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen) (+16 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.11
Nodes (20): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-core: JointApi, ChatConnection v2, Messenger (автопереподключение 1/2/5/10/30 с, состояния доставки), Joint stage 4: чаты, личные диалоги, группы, Ограничение среды: около 1 ГБ свободной памяти, сторож памяти, Android не собирался (+12 more)

### Community 51 - ".connect"
Cohesion: 0.24
Nodes (3): Медленный клиент: отдельная очередь из 500 кадров, код 4500 при переполнении, StalledClient, Frame

### Community 52 - "CI: сборка"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 53 - ".directChatsGroupsAndTheSavedSession"
Cohesion: 0.23
Nodes (6): ServerProcess, TuiProcess, TuiProcessTest, joint.beacon.enabled, joint.beacon.port; ProtocolConstants.BEACON_PORT; ServerProcess выключает маяк, T5: Дочерние процессы тестов без ограничения памяти, Процессы тестов (ServerProcess, TuiProcess) останавливаются в finally; малая куча -Xmx256m/-Xmx96m

### Community 54 - "Listener"
Cohesion: 0.25
Nodes (3): Listener, Request, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST

### Community 55 - "Roles"
Cohesion: 0.20
Nodes (11): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, Роль admin (администратор): member↔guest, добавление в свои группы, Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, Роль guest (гость): читает общий чат, пишет только в чаты, куда его добавили, Роль member (участник): чаты, пользователи, личные чаты, группы, Роль owner (владелец): первый пользователь, ровно один, Роли сервера: owner, admin, member, guest (одна роль на весь сервер, не на чат), WS user.updated {user}: роль пользователя соединения изменилась (+3 more)

### Community 56 - "ChatPermissionTest"
Cohesion: 0.19
Nodes (4): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatPermissionTest, RoleConfigurationTest, Проверка «тесты прав умеют падать»: 7 из 7 отключённых проверок роли пойманы

### Community 57 - "org.junit.jupiter.api.Test"
Cohesion: 0.12
Nodes (5): MessagesTest, ModifiedKeysTest, RolesTest, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle), Тексты в messages.properties и messages_ru.properties; MessagesTest сверяет ключи

### Community 58 - "Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий)"
Cohesion: 0.25
Nodes (9): Карточка 7.4. Идемпотентность сообщений, C2. Идемпотентность сообщений (этап 7, миграция V4), Повтор в том же чате — не сохранять и не рассылать, вернуть сообщение и ack; в другом чате — bad_request, messages.client_id + уникальный индекс (author_id, client_id), ChatConnection.sendMessage(chatId, text, envelopeId); Messenger шлёт Pending.localId, Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий), Карточка 7.4b Досылка после обрыва (P1, сложность средняя, риск средний), Автоматический повтор после переподключения (7.4b, P1) (+1 more)

### Community 59 - "Connection"
Cohesion: 0.15
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 60 - "Dialog"
Cohesion: 0.06
Nodes (12): ConfirmDialog, Dialog, HelpDialog, PeopleDialog, ScreenClient, UserPicker, View, Hint (+4 more)

### Community 61 - "Ui"
Cohesion: 0.09
Nodes (5): Background, LoginView, StartScreen, Ui, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет

### Community 62 - "VirtualScreen"
Cohesion: 0.12
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 63 - "org.milk13.joint.protocol.api.ChatSummary"
Cohesion: 0.18
Nodes (7): ChatCell, UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - "client-desktop"
Cohesion: 0.18
Nodes (26): Раздел ловушек: Интерфейс, U1: Переименован id элемента — DesktopUiTest падает или перестаёт проверять, U10: Снимки экрана сделаны, но никто не посмотрел, U2: Строка прямо в коде, U3: Изменение интерфейса из чужого потока, U4: Класс стиля совпал со встроенным JavaFX [было: .sheet], U5: Эмодзи в JavaFX квадратами или одноцветно, U6: Перетаскивание нельзя проверить без дисплея (+18 more)

### Community 65 - ".register"
Cohesion: 0.13
Nodes (5): POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, AuthRequest, AuthResponse, MigrationTest

### Community 66 - "Joint: проверка проекта и задание на доработку"
Cohesion: 0.11
Nodes (23): ServerDiscoveryTest, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, Уровень 4. mDNS: ./gradlew :client-core:mdnsTest — реальный multicast; сейчас падает на машине разработчика, clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, ServerDiscoveryTest при JOINT_MDNS_TEST=1: ошибка, два запуска, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён (+15 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.06
Nodes (76): Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт», Контейнер: в сети-мосте маяк не слышен; --network host или приглашение; joint.public-addresses, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код] (+68 more)

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.19
Nodes (14): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+6 more)

### Community 72 - "ServerDiscovery"
Cohesion: 0.15
Nodes (5): ServerDiscovery, InterfaceReport, Result, ServiceListener, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId

### Community 73 - "MessengerIntegrationTest"
Cohesion: 0.22
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.13
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 76 - "javafx.scene.layout.StackPane"
Cohesion: 0.16
Nodes (5): Branding, Logo, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Брендинг: joint-logo-512.png с прозрачным фоном, пересозданный joint-icon-256.png, Терминальный клиент: новые команды /chats /open /dm /group /add /users /older /lang /logout; построчный режим

### Community 78 - "BuildInfo"
Cohesion: 0.12
Nodes (4): DesktopLauncher, BuildInfo, BuildInfoTest, JointServerApplication

### Community 79 - "Terminal"
Cohesion: 0.19
Nodes (4): Terminal, U8: Текст другого пользователя управляет терминалом [было], Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 82 - "MessageType"
Cohesion: 0.17
Nodes (12): PR1: Новый тип сообщения добавлен не везде, Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, WS ack {ref}: auth принят или сохранённое сообщение возвращено инициатору, WS chat.message: клиент chatId,text; сервер добавляет messageId, author, sentAt; text 1–2000, MessageType, ACK, AUTH, CHAT_MESSAGE (+4 more)

### Community 84 - "Row"
Cohesion: 0.28
Nodes (3): MessageCell, Row, EarlierMessagesTest

### Community 85 - "LanAddresses"
Cohesion: 0.21
Nodes (3): LanAddresses, LanAddress, Scan

### Community 86 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.04
Nodes (72): Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Карточка 10.4 Доски в терминале (P1, сложность средняя, риск низкий), Закрытие этапа 7: отчёт STAGE7_FOUNDATION, тег stage-7-foundation, Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, Docker/Podman: образ, compose с томом и health check; mDNS только --network host, E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS (+64 more)

### Community 87 - "org.milk13.joint.protocol.api.UserSummary"
Cohesion: 0.15
Nodes (4): PeopleSheet, PersonCell, StringConverter<>, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 90 - "JsonCodec.java"
Cohesion: 0.09
Nodes (6): Карточка 7.2. Реестр WebSocket-соединений, Демонстрация и границы проверки, Изменения, Карточка 7.2. Реестр WebSocket-соединений, Проверки, ConnectionRegistry

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 94 - "JsonCodecTest"
Cohesion: 0.12
Nodes (4): WS auth {token}: первое сообщение за 10 с; отказ или тайм-аут завершают соединение с 1008, AuthPayload, Envelope, JsonCodecTest

### Community 95 - "Disconnect"
Cohesion: 0.15
Nodes (9): Disconnect, State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с (+1 more)

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.17
Nodes (3): git(), GitOutput, Params

### Community 109 - "Override"
Cohesion: 0.24
Nodes (3): Link, Transport, Messenger.Listener

### Community 111 - "ChatRepository"
Cohesion: 0.17
Nodes (4): ChatRepository, Chat, Member, PostResult

### Community 113 - "Этап 15. Вложения и Git"
Cohesion: 0.20
Nodes (15): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Миграция V9 — вложения, C7. Вложения и Git (этап 15, миграция V9), Имя файла — только для показа; сервер не строит путь; непривязанные старше суток удаляются, meta git-bundle: branch, head, commits, Таблица attachments (kind file|git-bundle, sha256, meta) + messages.attachment_id, Transport получает upload и download с пределом размера (+7 more)

### Community 130 - "ConnectionProblem"
Cohesion: 0.22
Nodes (9): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+1 more)

### Community 132 - "Карточка 7.3. Возможности сервера и общее исключение"
Cohesion: 0.25
Nodes (6): Демонстрация, Карточка 7.3. Возможности сервера и общее исключение, Проверки, Сделано, ServerInfo.features и общий HTTP-обработчик ошибок (7.3), RestErrorHandlerTest

## Knowledge Gaps
- **141 isolated node(s):** `CHATS`, `HISTORY`, `INPUT`, `CANNOT_LISTEN`, `ERROR` (+136 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 503 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **63 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `VPN, прокси и маршруты`, `client-core`, `Карточка 7.3. Возможности сервера и общее исключение`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `DesktopUiTest.java`, `.openDirect`, `.get`, `Подводные камни (docs/plan/pitfalls.md)`, `TUI: построчный клиент`, `docs/protocol.md`, `client-core`, `ClientConnection`, `JointApi`, `ProtocolConstants`, `Joint stage 5: роли сервера (владелец, администратор, участник, гость)`, `ServerAddress`, `Joint stage 6: полноэкранный терминальный клиент`, `Отчёт этапа 4 и ревью`, `Listener`, `Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий)`, `org.milk13.joint.protocol.api.ChatSummary`, `Этапы и карточки задач (docs/plan/stages.md)`, `ScreenClientTest`, `MessengerIntegrationTest`, `MessageType`, `org.milk13.joint.protocol.api.UserSummary`, `.submit`, `Disconnect`?**
  _High betweenness centrality (0.066) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHATS`, `HISTORY`, `INPUT` to the rest of the system?**
  _141 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.02937132858392701 - nodes in this community are weakly interconnected._
- **Why does `ClientStore` connect `ClientStore` to `VPN, прокси и маршруты`, `client-core`, `docs/mdns-docker-check.md`, `Серверные тесты и ошибки API`, `docs/testing.md`, `ClientStore.java`, `TUI: построчный клиент`, `list`, `ScreenClient.java`, `client-core`, `Установка и быстрый старт Linux`, `ClientConnection`, `Messages`, `Отчёт этапа 4 и ревью`, `.directChatsGroupsAndTheSavedSession`, `Dialog`, `Ui`, `client-desktop`, `ScreenClientTest`, `ServerDiscovery`, `Terminal`?**
  _High betweenness centrality (0.046) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.043025921354258506 - nodes in this community are weakly interconnected._
- **Why does `Этапы и карточки задач (docs/plan/stages.md)` connect `Этапы и карточки задач (docs/plan/stages.md)` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `client-desktop`, `client-core`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Этап 15. Вложения и Git`, `План ВКР v2: автономная система для команд разработчиков`, `Карточка 7.4 Идемпотентность сообщений (P0, сложность средняя, риск высокий)`, `client-core`?**
  _High betweenness centrality (0.045) - this node is a cross-community bridge._