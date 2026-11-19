# Graph Report - joint  (2026-11-19)

## Corpus Check
- 212 files · ~141,383 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 10 file(s) not represented in the graph (top: .properties 5, (none) 4, .css 1)

## Summary
- 3217 nodes · 10683 edges · 103 communities (76 shown, 27 thin omitted)
- Extraction: 86% EXTRACTED · 14% INFERRED · 0% AMBIGUOUS · INFERRED: 1495 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Graph Freshness
- Built from commit: `8c608799`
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
- .logIn
- ChatSummary
- User
- Пользователи и история
- Messenger в client-core
- ChatView
- docs/testing.md
- server
- list
- Messages
- TUI: построчный клиент
- TokenService
- Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)
- AuthService
- com.googlecode.lanterna.input.KeyStroke
- Десктоп: MainView
- REST: чаты и доставка
- WebSocketChannel
- ServerDiscovery
- Десктоп: окна и листы
- MulticastSelfTest
- TUI: группы
- Установка и быстрый старт Linux
- Серверный WebSocket
- .width
- Отчёт mDNS на хосте
- ServerAddress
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
- ClientStore
- TUI: журнал
- Отчёт этапа 6: TUI
- Отчёт этапа 4 и ревью
- .showLogin
- CI: сборка
- README: устройство
- Joint mDNS host check (отчёт о хосте)
- ServerView
- org.junit.jupiter.api.Test
- ConnectionProblem
- Ui
- Тестовый WebSocket-сервер
- Override
- .submit
- Logo
- Десктоп: лист пользователя
- Этапы и карточки задач (docs/plan/stages.md)
- Отчёт этапа 1 и проверка
- application.yml
- Roadmap: next stages towards the thesis
- GoldenFilesTest
- Симуляция LAN
- Схема БД V1
- Focus
- project-map.py
- 🗺️ Карта проекта Joint
- Branding
- Disconnect
- Десктоп: выбор сервера
- TUI: терминал
- State
- .showMessages
- Delivery
- PeopleSheet
- VirtualScreen
- Words
- Скрипт joint-server.sh
- Qodana: настройки
- StringConverter<>
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- GitOutput
- LoginView

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 135 edges
2. `Messenger` - 121 edges
3. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
4. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
5. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
6. `Подключение без настройки (docs/plan/connectivity.md)` - 96 edges
7. `ServerAddress` - 90 edges
8. `Status (после этапа 6)` - 85 edges
9. `server` - 82 edges
10. `client-core` - 75 edges

## Surprising Connections (you probably didn't know these)
- `guiTest: PASS, брендинг сохранился` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE3_LOCAL_VERIFICATION_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
- `guiTest без дисплея: PASS, 2 сценария, 15 снимков` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE5_ROLES_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
- `DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE5_ROLES_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
- `Однократный FAIL TuiProcessTest.twoClientsChatAndReconnectAfterServerRestart при 65 МБ свободной памяти` --references--> `TuiProcessTest`  [EXTRACTED]
  STAGE4_CHATS_2026-11-15.md → client-tui/src/test/java/org/milk13/joint/client/tui/TuiProcessTest.java
- `TuiProcessTest построчного режима: PASS, 5 сценариев` --references--> `TuiProcessTest`  [EXTRACTED]
  STAGE6_TUI_2026-11-15.md → client-tui/src/test/java/org/milk13/joint/client/tui/TuiProcessTest.java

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

## Communities (103 total, 27 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.03
Nodes (91): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать (+83 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (104): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, Класс Fingerprints в protocol (C9), Миграция V8 — настройки, журнал, приглашения, заявки, Порт занят — следующие девять; константы в ProtocolConstants, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», UDP-маяк: запрос-ответ широковещательно и обход подсети; сервер сам не рассылает, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим), Блокировка каталога данных: второй сервер на тех же данных не стартует (+96 more)

### Community 2 - "DesktopUiTest"
Cohesion: 0.16
Nodes (3): JointDesktopApp, DesktopUiTest, Collecting

### Community 3 - "Правила для агентов"
Cohesion: 0.03
Nodes (86): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Android-шаблон отдельно в jointandroid; цель — модуль client-android (+78 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.04
Nodes (79): Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, Позиции колонок плотные 0..n-1, Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Ссылка joint://j?… и QR-код (ZXing core); подтверждение отпечатка не спрашивается, Миграция V6 — активность досок, position — целое с шагом 1024, середина между соседями, перенумерация колонки, Режимы регистрации open/invite/closed (позже approval), роль новых, лимиты — в server_settings, GET /api/admin/addresses, настройка joint.public-addresses (+71 more)

### Community 5 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.09
Nodes (58): A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A11: ResourceBundle на Android читает .properties не как UTF-8 [знание], A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код], A3: Модуль Android ломает сборку без SDK, A4: 2 files found with path 'META-INF/…' при сборке APK (+50 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (64): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет, TUI полноэкранный — ScreenClientTest, tmux, TUI строчный режим (--plain, Windows) — TuiProcessTest (+56 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.10
Nodes (4): ApiException, JdkTransport, ChatKinds, SlowReceiverTest

### Community 8 - "ScreenClient"
Cohesion: 0.07
Nodes (6): HelpDialog, ScreenClient, UserPicker, View, Клавиши TUI: Tab, ↑/↓, Enter, Ctrl+N, Ctrl+G, Ctrl+A, Ctrl+P, F2 язык, F1 справка, Ctrl+L выход, Esc, Полноэкранный TUI: список чатов слева, чат справа, поле ввода, строка клавиш внизу

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.12
Nodes (4): Canvas, Area, Paint, Toast

### Community 10 - ".logIn"
Cohesion: 0.22
Nodes (3): SavedServer, SavedSession, ClientStoreTest

### Community 11 - "ChatSummary"
Cohesion: 0.11
Nodes (12): AddMemberRequest, ChatSummary, CreateChatRequest, ReadRequest, RoleRequest, ServerInfo, UserSummary, ChatUpdatedPayload (+4 more)

### Community 12 - "User"
Cohesion: 0.07
Nodes (16): Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, GET /api/chats — чаты пользователя, самый активный первым, GET /api/chats/{id}/messages (limit, before, after) — история чата, GET /api/me — пользователь токена и его текущая роль (проверка сессии при переподключении), GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, POST /api/chats — открыть личный чат или создать группу, POST /api/chats/{id}/members — добавить участника в группу (+8 more)

### Community 13 - "Пользователи и история"
Cohesion: 0.10
Nodes (9): Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, Отметка прочтения не движется назад и не дальше новейшего сообщения, ChatException, ChatRepository, Chat, Member (+1 more)

### Community 14 - "Messenger в client-core"
Cohesion: 0.09
Nodes (8): Messenger, History, Listener, Pending, Request, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 16 - "docs/testing.md"
Cohesion: 0.10
Nodes (18): Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Таблица прав: кто что может (отказ — forbidden и ничего не меняется), ChatPermissionTest: эксперимент «доступ без прав» — код ошибки и неизменность БД, Симуляция LAN в своих user/net/PID namespaces — при завершении ядро всё убирает, Требования: util-linux, iproute2, непривилегированные user namespaces (linux-hardened их отключает), scripts/lan-sim.sh: server 10.77.0.1, alice 10.77.0.2, bob 10.77.0.3 на мосту br0, Уровень 6. UI: ./gradlew :client-desktop:guiTest — JavaFX без дисплея (Monocle), -Pjoint.gui.display для окон; скриншоты, Измерения нагрузки и задержки доставки для ВКР не автоматизированы (+10 more)

### Community 17 - "server"
Cohesion: 0.09
Nodes (48): B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], DB1: Правка слитой миграции V1–V3 ломает контрольную сумму, DB2: ALTER TABLE в SQLite не добавляет внешние ключи; NOT NULL требует DEFAULT, DB3: Все транзакции — BEGIN IMMEDIATE [код: DatabaseConfig], DB4: «Проверил, потом вставил» двумя запросами — гонка, DB5: Тест миграции строит старую базу копированием файла, DB6: COLLATE NOCASE и LIKE без учёта регистра только для латиницы [знание], DB7: Времена (+40 more)

### Community 19 - "Messages"
Cohesion: 0.09
Nodes (7): Messages, MessagesTest, Bubbles, Row, Segment, BubblesTest, Тексты в messages.properties и messages_ru.properties; MessagesTest сверяет ключи

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.12
Nodes (8): Conversation, Line, PlainClient, Events, Outcome, LOG_IN_AGAIN, QUIT, Session

### Community 21 - "TokenService"
Cohesion: 0.07
Nodes (7): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, SecurityConfig, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 22 - "Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)"
Cohesion: 0.13
Nodes (28): HeartbeatTimeoutException, UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, VPN-оверлей (WireGuard, ZeroTier, Tailscale, Headscale): работает уже — адрес VPN в приглашении, C6. TLS и доверие (этап 11), Порядок пробы: HTTPS с RecordingTrust, при ответе открытым текстом — HTTP; ошибка соединения второй попытки не даёт, joint.tls.enabled (true), <data-dir>/tls/joint.p12, server.ssl.*; mDNS TXT tls=1; --print-fingerprint, Раздел ловушек: Сеть, TLS, прокси, L23: Интерфейсы VPN «точка-точка» пропускаются LanAddresses [код]; в Tailscale нет широковещания (+20 more)

### Community 23 - "AuthService"
Cohesion: 0.11
Nodes (10): Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, AuthService, UserRepository, StoredUser, JointProperties (+2 more)

### Community 24 - "com.googlecode.lanterna.input.KeyStroke"
Cohesion: 0.12
Nodes (5): Dialog, Keys, PeopleDialog, Клавиши: Tab, стрелки, Ctrl+N/G/A/P/L/R/K, F1, F2, Esc, Ограничение: Ctrl-сочетания при русской раскладке зависят от терминала

### Community 26 - "REST: чаты и доставка"
Cohesion: 0.07
Nodes (32): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, После реализации раздел переносится в docs/protocol.md на английском, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, Код ошибки bad_request (400/405), Код ошибки forbidden (403), Формат ошибки {code, message}: клиент ветвится по code и показывает свой локализованный текст (+24 more)

### Community 27 - "WebSocketChannel"
Cohesion: 0.10
Nodes (5): Listener, Channel, ListenerAdapter, Link, Messenger.Listener

### Community 28 - "ServerDiscovery"
Cohesion: 0.17
Nodes (9): ServerDiscovery, InterfaceReport, Result, ServerDiscoveryTest, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId, Уровень 4. mDNS: ./gradlew :client-core:mdnsTest — реальный multicast; сейчас падает на машине разработчика, ServerDiscoveryTest при JOINT_MDNS_TEST=1: ошибка, два запуска (+1 more)

### Community 30 - "MulticastSelfTest"
Cohesion: 0.17
Nodes (8): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED

### Community 31 - "TUI: группы"
Cohesion: 0.14
Nodes (3): GroupDialog, LineEditor, LineEditorTest

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.08
Nodes (24): ./gradlew buildAndInstall: сборка, все тесты, установка, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect, Вывод «mDNS check» и детали в ~/.local/state/joint/discovery-check.txt; ручные адреса localhost:8080 и LAN-IP (+16 more)

### Community 33 - "Серверный WebSocket"
Cohesion: 0.14
Nodes (3): ChatWebSocketHandler, ClientConnection, Outgoing

### Community 34 - ".width"
Cohesion: 0.14
Nodes (8): Cells, Layout, CellsTest, HintsTest, TerminalTest, ./gradlew build = уровни 1+2+3; то, что запускает CI на Linux и Windows, Уровень 1. Unit: ./gradlew test (~10 с), Модульные тесты CellsTest, LineEditorTest, BubblesTest, HintsTest, TerminalTest: PASS, 13 тестов

### Community 35 - "Отчёт mDNS на хосте"
Cohesion: 0.17
Nodes (15): Резервная ветка backup/pre-stage3-2026-11-15 и снимок незакоммиченной работы, buildAndInstall: PASS, guiTest: PASS, брендинг сохранился, lanSimulation: PASS, 10 из 10, client-core mdnsTest: FAIL (ожидаемый локальный сбой), joint-server start на 8080: FAIL — порт занят сервером пользователя, joint-server на 18080 с временной базой: PASS, ручной адрес напечатан, Joint stage 3: локальная проверка и передача Opus 5.5 (+7 more)

### Community 36 - "ServerAddress"
Cohesion: 0.06
Nodes (14): AuthClient, JointApi, ServerAddress, Transport, HttpResult, POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/register — регистрация (201), возвращает токен, Протокол Joint, версия 3 (+6 more)

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.10
Nodes (6): LanAddresses, LanAddress, Scan, Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, LanAddresses, MdnsAdvertiser

### Community 38 - "База данных и соединения"
Cohesion: 0.08
Nodes (5): Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), DatabaseConfig, WebSocketConfig, SmallSendBuffer, Миграция V2__chats.sql: chats, chat_members, копия базы в backups перед миграцией

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "Отчёт этапа 5: роли"
Cohesion: 0.08
Nodes (25): MigrationTest, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle), clean build: PASS (67 обычных, 56 интеграционных), guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений (+17 more)

### Community 41 - "docs/mdns-docker-check.md"
Cohesion: 0.09
Nodes (20): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает, Docker Desktop (Windows/macOS): контейнеры в VM, обнаружение не ожидается; работает ручной адрес с -p (+12 more)

### Community 42 - "Отчёт этапа 2: TUI и поиск"
Cohesion: 0.11
Nodes (24): JointTui, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26), Проверка client-desktop guiTest: PASS (1 JavaFX UI-тест, скриншоты) (+16 more)

### Community 43 - "Spring Web контроллеры"
Cohesion: 0.18
Nodes (3): ApiError, AuthException, RestErrorHandler

### Community 44 - "org.junit.jupiter.api.Test"
Cohesion: 0.09
Nodes (8): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatApiTest, ChatIntegrationTest, ChatPermissionTest, RecordingListener, RolePermissionTest, TestUser, Проверка «тесты прав умеют падать»: 7 из 7 отключённых проверок роли пойманы

### Community 45 - "Отправка и повтор сообщений"
Cohesion: 0.21
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 46 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.07
Nodes (33): Docker/Podman: образ, compose с томом и health check; mDNS только --network host, План ВКР v2: автономная система для команд разработчиков, Запуск: исполняемый JAR (основной) и Docker-образ (дополнительный), P1. Если останется время, Уведомления от CI, Комментарии у карточек, права на уровне досок, Поиск по истории, Отправка файлов (+25 more)

### Community 47 - "ClientStore"
Cohesion: 0.17
Nodes (4): ClientStore, Settings, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080

### Community 48 - "TUI: журнал"
Cohesion: 0.12
Nodes (4): Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "Отчёт этапа 6: TUI"
Cohesion: 0.08
Nodes (26): ConfirmDialog, StartScreen, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Диалоги: личный чат, группа, добавить участника, люди и роли, подтверждение выхода, справка (+18 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.09
Nodes (22): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, clean build после изменений: PASS (57 обычных, 44 интеграционных), guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-core: JointApi, ChatConnection v2, Messenger (автопереподключение 1/2/5/10/30 с, состояния доставки), client-jvm: ClientStore (settings.json, session.json rw-------) и Messages (ru/en) (+14 more)

### Community 52 - "CI: сборка"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 53 - "README: устройство"
Cohesion: 0.07
Nodes (16): Неизвестный тип WS считался битым сообщением; теперь UnknownMessageTypeException, UnknownMessageTypeException, Пароли BCrypt; токены 256 бит, хранятся SHA-256 хеши, README Joint, Логотип и значок в branding/ (joint-icon-256.png, joint-logo-512.png), Перед сменой схемы БД копия в <data-dir>/backups/, Таблица документации, Запуск: :server:bootRun, joint-tui (--lang, --plain, --discover), :client-desktop:run (+8 more)

### Community 54 - "Joint mDNS host check (отчёт о хосте)"
Cohesion: 0.28
Nodes (9): 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080, 5. Фильтр пакетов: загружены nf_tables (683), nft_compat, nft_reject_inet, nf_conntrack; ufw/firewalld/nftables/iptables inactive, docker active, 4. Маршрутизация: правило iif veth_host lookup 200; маршрут к 224.0.0.251 по умолчанию через amn0 (VPN), 3. UDP 5353 держит adb (pid 783833) и ещё сокет без имени (+1 more)

### Community 55 - "ServerView"
Cohesion: 0.25
Nodes (4): LoginView, ServerView, Entry, ServerProblem

### Community 56 - "org.junit.jupiter.api.Test"
Cohesion: 0.05
Nodes (26): ChatConnection, Receiver, ChatListener, ChatConnectionTest, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener (+18 more)

### Community 57 - "ConnectionProblem"
Cohesion: 0.22
Nodes (9): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+1 more)

### Community 58 - "Ui"
Cohesion: 0.11
Nodes (3): Background, StartScreen, Ui

### Community 59 - "Тестовый WebSocket-сервер"
Cohesion: 0.10
Nodes (5): FakeWebSocketServer, Connection, Script, Медленные клиенты: очередь на соединение; отключение 1011 при 500 сообщениях или блокировке записи 20 с, StalledClient

### Community 62 - "Logo"
Cohesion: 0.29
Nodes (3): Logo, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Терминальный клиент: новые команды /chats /open /dm /group /add /users /older /lang /logout; построчный режим

### Community 63 - "Десктоп: лист пользователя"
Cohesion: 0.21
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.05
Nodes (53): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Миграция V9 — вложения, Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт», C7. Вложения и Git (этап 15, миграция V9), Имя файла — только для показа; сервер не строит путь; непривязанные старше суток удаляются, meta git-bundle: branch, head, commits (+45 more)

### Community 66 - "Отчёт этапа 1 и проверка"
Cohesion: 0.11
Nodes (17): ServerAddressTest, clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService), P2. Ошибочный ответ WebSocket при входе приводит к ожиданию тайм-аута 10 с (+9 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Roadmap: next stages towards the thesis"
Cohesion: 0.08
Nodes (42): Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Git на десктопе отсутствует, JAR готов; мастер и образ — нет, TLS отсутствует (+34 more)

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.23
Nodes (13): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+5 more)

### Community 72 - "Focus"
Cohesion: 0.50
Nodes (4): Focus, CHATS, HISTORY, INPUT

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 81 - "TUI: терминал"
Cohesion: 0.18
Nodes (4): Terminal, Тексты не управляют терминалом — CellsTest, TerminalTest, Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 82 - "State"
Cohesion: 0.33
Nodes (6): State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT

### Community 84 - ".showMessages"
Cohesion: 0.16
Nodes (4): ChatCell, Messenger.Listener, MessageCell, Row

### Community 86 - "Delivery"
Cohesion: 0.50
Nodes (4): Delivery, DELIVERED, FAILED, SENDING

### Community 87 - "PeopleSheet"
Cohesion: 0.27
Nodes (4): PeopleSheet, PersonCell, StringConverter<>, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 89 - "VirtualScreen"
Cohesion: 0.05
Nodes (14): DesktopLauncher, ServerProcess, ScreenClientTest, Messenger.Listener, VirtualScreen, Position, TuiProcess, TuiProcessTest (+6 more)

### Community 92 - "Скрипт joint-server.sh"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 93 - "Qodana: настройки"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 96 - "Скрипт mdns-host-check"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 106 - "GitOutput"
Cohesion: 0.17
Nodes (3): git(), GitOutput, Params

## Knowledge Gaps
- **140 isolated node(s):** `HOME`, `CHATS`, `HISTORY`, `INPUT`, `LOG_IN_AGAIN` (+135 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 442 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **27 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger в client-core` to `VPN, прокси и маршруты`, `Правила для агентов`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `ScreenClient`, `ChatSummary`, `Пользователи и история`, `ChatView`, `server`, `list`, `TUI: построчный клиент`, `Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)`, `Десктоп: MainView`, `REST: чаты и доставка`, `ServerAddress`, `Отчёт этапа 5: роли`, `Spring Web контроллеры`, `Отправка и повтор сообщений`, `TUI: журнал`, `Отчёт этапа 6: TUI`, `Отчёт этапа 4 и ревью`, `README: устройство`, `org.junit.jupiter.api.Test`, `.submit`, `.openDirect`, `Disconnect`, `State`, `Delivery`?**
  _High betweenness centrality (0.092) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `HOME`, `CHATS`, `HISTORY` to the rest of the system?**
  _140 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.030246219222597175 - nodes in this community are weakly interconnected._
- **Why does `Этапы и карточки задач (docs/plan/stages.md)` connect `Этапы и карточки задач (docs/plan/stages.md)` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `Правила для агентов`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `🗺️ Карта проекта Joint`, `План ВКР v2: автономная система для команд разработчиков`, `server`, `Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)`?**
  _High betweenness centrality (0.050) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.036135957066189626 - nodes in this community are weakly interconnected._
- **Why does `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` connect `VPN, прокси и маршруты` to `Этапы и карточки задач (docs/plan/stages.md)`, `Подключение без настройки (D19–D25)`, `Установка и быстрый старт Linux`, `Правила для агентов`, `Доски задач: решения и контракты`, `🗺️ Карта проекта Joint`, `Messenger в client-core`, `server`, `Карточка 8.1 Модуль client-okhttp и контракт транспорта (P0, сложность высокая, риск высокий)`, `REST: чаты и доставка`?**
  _High betweenness centrality (0.047) - this node is a cross-community bridge._