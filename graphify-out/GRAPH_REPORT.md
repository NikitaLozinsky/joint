# Graph Report - joint  (2026-11-19)

## Corpus Check
- 210 files · ~140,348 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 10 file(s) not represented in the graph (top: .properties 5, (none) 4, .css 1)

## Summary
- 3202 nodes · 10666 edges · 110 communities (82 shown, 28 thin omitted)
- Extraction: 86% EXTRACTED · 14% INFERRED · 0% AMBIGUOUS · INFERRED: 1488 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Graph Freshness
- Built from commit: `ad36f6ff`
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
- UserSummary
- Задание для Fable 5.2: развитие Joint
- Пользователи и история
- Messenger в client-core
- com.googlecode.lanterna.input.KeyStroke
- docs/testing.md
- DTO и стек сервера
- list
- Messages
- TUI: построчный клиент
- Безопасность: пароли и токены
- JsonCodec
- AuthService
- TUI: ChatView
- Десктоп: MainView
- REST: чаты и доставка
- JVM HTTP/WebSocket
- RolesTest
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
- client-desktop
- TUI: журнал
- Отчёт этапа 6: TUI
- Отчёт этапа 4 и ревью
- VirtualScreen
- CI: сборка
- README: устройство
- Roadmap: next stages towards the thesis
- ServerView
- Тесты ChatConnection
- MessagesTest.java
- Ui
- Тестовый WebSocket-сервер
- UserService
- ChatSummary
- .showLogin
- Десктоп: лист пользователя
- Этапы и карточки задач (docs/plan/stages.md)
- ChatListener
- Отчёт этапа 1 и проверка
- application.yml
- Joint mDNS host check (отчёт о хосте)
- Этап 15. Вложения и Git
- Симуляция LAN
- Схема БД V1
- .decode
- Override
- project-map.py
- 🗺️ Карта проекта Joint
- ConnectionProblem
- PeopleDialog
- Override
- Collecting
- Десктоп: выбор сервера
- TUI: терминал
- State
- LanAddresses
- .showMessages
- Медленные клиенты
- Delivery
- .updateItem
- ServerDiscovery
- BuildInfo
- Words
- ChatWebSocketHandler.java
- Скрипт joint-server.sh
- Qodana: настройки
- StringConverter<>
- TUI: фокус
- Скрипт mdns-host-check
- iteration-build.sh
- install.sh
- uninstall.sh
- git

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
- `guiTest: PASS, брендинг сохранился` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE3_LOCAL_VERIFICATION_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
- `guiTest без дисплея: PASS, 2 сценария, 15 снимков` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE5_ROLES_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
- `DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS` --references--> `DesktopUiTest`  [EXTRACTED]
  STAGE5_ROLES_2026-11-15.md → client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java
- `Соглашения REST: JSON UTF-8, null-поля опускаются, неизвестные поля игнорируются, время ISO-8601 UTC` --references--> `JsonCodec`  [EXTRACTED]
  docs/protocol.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java
- `Jackson 2.x в protocol` --references--> `JsonCodec`  [EXTRACTED]
  README.md → protocol/src/main/java/org/milk13/joint/protocol/JsonCodec.java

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

## Communities (110 total, 28 thin omitted)

### Community 0 - "VPN, прокси и маршруты"
Cohesion: 0.03
Nodes (89): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать (+81 more)

### Community 1 - "Подключение без настройки (D19–D25)"
Cohesion: 0.04
Nodes (74): Порт занят — следующие девять; константы в ProtocolConstants, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», UDP-маяк: запрос-ответ широковещательно и обход подсети; сервер сам не рассылает, Протокол маяка: один UDP-порт, запрос со случайным числом, ответ на адрес отправителя (id, имя, порт TCP, TLS, краткий отпечаток, версия, режим), Блокировка каталога данных: второй сервер на тех же данных не стартует, Подключение без настройки (docs/plan/connectivity.md), Та же машина в роли сервера не примет входящие, пока владелец не разрешит порт — приложение распознаёт и подсказывает, Отчёт mDNS на машине владельца: не получает даже свои многоадресные пакеты; правила nf_tables загружены (+66 more)

### Community 3 - "Правила для агентов"
Cohesion: 0.04
Nodes (72): AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, Порядок чтения: план ВКР, README, docs/*, свежий STAGE-отчёт, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, CLAUDE.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать (+64 more)

### Community 4 - "Доски задач: решения и контракты"
Cohesion: 0.05
Nodes (71): Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Миграция V8 — настройки, журнал, приглашения, заявки, Режимы регистрации open/invite/closed (позже approval), роль новых, лимиты — в server_settings, Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Таблица режимов open / approval / invite / closed × без/с приглашением, GET /api/admin/addresses, настройка joint.public-addresses, BoardPatch(boardId, chatId, version, actor, summary, deleted, resync, columns, cards, removed…), Запросы досок: CreateBoard/UpdateBoard/CreateColumn/UpdateColumn/MoveColumn/CreateCard/UpdateCard/MoveCard (+63 more)

### Community 5 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.09
Nodes (55): Уровень D: общей сети нет — создать/найти/войти в сеть на Android, Linux, Windows, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A11: ResourceBundle на Android читает .properties не как UTF-8 [знание], A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код], A3: Модуль Android ломает сборку без SDK (+47 more)

### Community 6 - "Честное состояние и чаты"
Cohesion: 0.06
Nodes (68): Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Честное состояние: этапы 1–6 есть; нет Android, TLS, досок, контактов, Git, мастера, VPN, Результаты в песочнице (eth0 192.0.2.2 + docker0): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Общие модули — только Android API 26 (animal-sniffer), Status (после этапа 6), mDNS между машинами в симуляции LAN S1; на машине разработчика — нет (+60 more)

### Community 7 - "Серверные тесты и ошибки API"
Cohesion: 0.08
Nodes (7): ApiException, JdkTransport, ChatMessagePayload, ErrorPayload, ProtocolConstants, SlowReceiverTest, SmallSendBuffer

### Community 8 - "ScreenClient"
Cohesion: 0.07
Nodes (8): ConfirmDialog, Dialog, HelpDialog, ScreenClient, View, Hint, Диалоги: личный чат, группа, добавить участника, люди и роли, подтверждение выхода, справка, Строка клавиш внизу; в узком окне подсказки убираются

### Community 9 - "TUI: отрисовка Canvas"
Cohesion: 0.11
Nodes (5): Canvas, Area, Paint, Toast, StartScreen

### Community 10 - "ClientStore"
Cohesion: 0.10
Nodes (5): ClientStore, SavedServer, SavedSession, Settings, ClientStoreTest

### Community 11 - "UserSummary"
Cohesion: 0.08
Nodes (17): GET /api/me — пользователь токена и его текущая роль (проверка сессии при переподключении), POST /api/auth/login — вход, возвращает новый токен, POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, POST /api/auth/register — регистрация (201), возвращает токен, AddMemberRequest, AuthRequest, AuthResponse, CreateChatRequest (+9 more)

### Community 12 - "Задание для Fable 5.2: развитие Joint"
Cohesion: 0.07
Nodes (38): Android-шаблон отдельно в jointandroid; цель — модуль client-android, Android-шаблон отдельно в jointandroid; цель — модуль client-android, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, Миграция V6 — активность досок, C4. Доски (этап 10, миграция V5), C4.5 Событие WebSocket board.changed (BoardChangedPayload); >200 карточек → resync, C4.6 Правило применения патча на клиенте (BoardStore), C4.7 Активность и сводка: board_activity, GET /api/boards/{id}/activity, /api/activity (+30 more)

### Community 13 - "Пользователи и история"
Cohesion: 0.10
Nodes (6): Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Отметка прочтения не движется назад и не дальше новейшего сообщения, User, ChatException, ChatService

### Community 14 - "Messenger в client-core"
Cohesion: 0.08
Nodes (10): Disconnect, Messenger, Events, History, Listener, Pending, Request, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST (+2 more)

### Community 15 - "com.googlecode.lanterna.input.KeyStroke"
Cohesion: 0.12
Nodes (7): GroupDialog, Keys, UserPicker, Клавиши TUI: Tab, ↑/↓, Enter, Ctrl+N, Ctrl+G, Ctrl+A, Ctrl+P, F2 язык, F1 справка, Ctrl+L выход, Esc, Полноэкранный TUI: список чатов слева, чат справа, поле ввода, строка клавиш внизу, Клавиши: Tab, стрелки, Ctrl+N/G/A/P/L/R/K, F1, F2, Esc, Ограничение: Ctrl-сочетания при русской раскладке зависят от терминала

### Community 16 - "docs/testing.md"
Cohesion: 0.09
Nodes (18): Опыт для диплома: матрица «условие сети × способ» в пространствах имён (lan-sim.sh), Таблица прав: кто что может (отказ — forbidden и ничего не меняется), ChatPermissionTest: эксперимент «доступ без прав» — код ошибки и неизменность БД, Симуляция LAN в своих user/net/PID namespaces — при завершении ядро всё убирает, Требования: util-linux, iproute2, непривилегированные user namespaces (linux-hardened их отключает), scripts/lan-sim.sh: server 10.77.0.1, alice 10.77.0.2, bob 10.77.0.3 на мосту br0, Уровень 6. UI: ./gradlew :client-desktop:guiTest — JavaFX без дисплея (Monocle), -Pjoint.gui.display для окон; скриншоты, Уровень 7. Установка: ./gradlew buildAndInstall + шаги quickstart-linux.md (вручную) (+10 more)

### Community 17 - "DTO и стек сервера"
Cohesion: 0.10
Nodes (43): Сервер: Java 21, Spring Boot 4.1.2, SQLite (WAL, BEGIN IMMEDIATE), Flyway V1–V3, B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], DB1: Правка слитой миграции V1–V3 ломает контрольную сумму, DB2: ALTER TABLE в SQLite не добавляет внешние ключи; NOT NULL требует DEFAULT, DB3: Все транзакции — BEGIN IMMEDIATE [код: DatabaseConfig], DB4: «Проверил, потом вставил» двумя запросами — гонка, DB5: Тест миграции строит старую базу копированием файла, DB6: COLLATE NOCASE и LIKE без учёта регистра только для латиницы [знание] (+35 more)

### Community 18 - "list"
Cohesion: 0.03
Nodes (3): ChatKinds, ProtocolException, Roles

### Community 19 - "Messages"
Cohesion: 0.11
Nodes (8): Line, Messages, MessagesTest, Bubbles, Row, Segment, BubblesTest, Тексты в messages.properties и messages_ru.properties; MessagesTest сверяет ключи

### Community 20 - "TUI: построчный клиент"
Cohesion: 0.11
Nodes (7): Conversation, PlainClient, Events, Outcome, LOG_IN_AGAIN, QUIT, Session

### Community 21 - "Безопасность: пароли и токены"
Cohesion: 0.07
Nodes (6): Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, SecurityConfig

### Community 22 - "JsonCodec"
Cohesion: 0.08
Nodes (13): ChatConnection, WebSocketChannel, Listener, Первая веха Android: connectedCheck — регистрация через AuthClient, ChatConnection, история, сообщение, JsonCodec, Heartbeat: WebSocket ping каждые 15 с, нет pong 10 с — соединение мёртвое, Протокол Joint, версия 3, WS chat.message: клиент chatId,text; сервер добавляет messageId, author, sentAt; text 1–2000, Неизвестный тип WS считался битым сообщением; теперь UnknownMessageTypeException (+5 more)

### Community 23 - "AuthService"
Cohesion: 0.14
Nodes (4): Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), AuthService, UserRepository, StoredUser

### Community 25 - "Десктоп: MainView"
Cohesion: 0.11
Nodes (5): MainView, ChatCell, Exit, PeopleSheet, PersonCell

### Community 26 - "REST: чаты и доставка"
Cohesion: 0.09
Nodes (33): После реализации раздел переносится в docs/protocol.md на английском, Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, Код ошибки bad_request (400/405), Код ошибки forbidden (403), Формат ошибки {code, message}: клиент ветвится по code и показывает свой локализованный текст (+25 more)

### Community 28 - "RolesTest"
Cohesion: 0.21
Nodes (3): Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, RolePermissionTest: 4×4×4 комбинаций смены ролей против таблицы 13 разрешённых изменений, RolesTest

### Community 30 - "MulticastSelfTest"
Cohesion: 0.17
Nodes (8): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED

### Community 31 - "TUI: группы"
Cohesion: 0.14
Nodes (3): LineEditor, LoginView, LineEditorTest

### Community 32 - "Установка и быстрый старт Linux"
Cohesion: 0.08
Nodes (24): ./gradlew buildAndInstall: сборка, все тесты, установка, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь на той же машине: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:8080, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: ждёт готовности (~15 с), затем проверяет mDNS-обнаружение и печатает адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect, Вывод «mDNS check» и детали в ~/.local/state/joint/discovery-check.txt; ручные адреса localhost:8080 и LAN-IP (+16 more)

### Community 33 - "Серверный WebSocket"
Cohesion: 0.17
Nodes (3): ChatWebSocketHandler, ClientConnection, Outgoing

### Community 34 - ".width"
Cohesion: 0.17
Nodes (8): Cells, Layout, CellsTest, HintsTest, TerminalTest, ./gradlew build = уровни 1+2+3; то, что запускает CI на Linux и Windows, Уровень 1. Unit: ./gradlew test (~10 с), Модульные тесты CellsTest, LineEditorTest, BubblesTest, HintsTest, TerminalTest: PASS, 13 тестов

### Community 35 - "Отчёт mDNS на хосте"
Cohesion: 0.17
Nodes (17): Этап 3 (выполнен), P1. Обнаружение mDNS не проходит в текущей среде, Резервная ветка backup/pre-stage3-2026-11-15 и снимок незакоммиченной работы, buildAndInstall: PASS, guiTest: PASS, брендинг сохранился, lanSimulation: PASS, 10 из 10, client-core mdnsTest: FAIL (ожидаемый локальный сбой), joint-server start на 8080: FAIL — порт занят сервером пользователя (+9 more)

### Community 36 - "ServerAddress"
Cohesion: 0.08
Nodes (10): AuthClient, JointApi, ServerAddress, Transport, HttpResult, 3. TLS: самоподписанный сертификат, доверие при первом подключении (как SSH), AuthApiTest, MigrationTest (+2 more)

### Community 37 - "MdnsAdvertiser"
Cohesion: 0.12
Nodes (8): Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, JointProperties, MdnsAdvertiser, Настройка joint.default-role (member или guest; иначе сервер не стартует), Сервер: UserService, UserController, AuthService (первый — владелец, joint.default-role), ограничения ChatService для гостя

### Community 38 - "База данных и соединения"
Cohesion: 0.10
Nodes (4): Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), DatabaseConfig, WebSocketConfig, Миграция V2__chats.sql: chats, chat_members, копия базы в backups перед миграцией

### Community 39 - "CI: Qodana"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 40 - "Отчёт этапа 5: роли"
Cohesion: 0.10
Nodes (23): clean build: PASS (67 обычных, 56 интеграционных), guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость) (+15 more)

### Community 41 - "docs/mdns-docker-check.md"
Cohesion: 0.09
Nodes (20): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 8080 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на veth_host и wlan0, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 8080:8080: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает, Docker Desktop (Windows/macOS): контейнеры в VM, обнаружение не ожидается; работает ручной адрес с -p (+12 more)

### Community 42 - "Отчёт этапа 2: TUI и поиск"
Cohesion: 0.10
Nodes (21): Logo, Резервная ветка backup/pre-stage2-2026-11-15, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Проверка buildAndInstall: PASS (joint, joint-tui, joint-server, .desktop), Проверка client-desktop guiTest: PASS (1 JavaFX UI-тест, скриншоты), Установленный joint-server start/status/stop: PASS, Ручной обмен двух пользователей в TUI: PASS по сообщению владельца, Проверка uninstallJoint и переустановки: PASS, SQLite сохранена (+13 more)

### Community 43 - "Spring Web контроллеры"
Cohesion: 0.20
Nodes (3): ApiError, AuthException, RestErrorHandler

### Community 44 - "org.junit.jupiter.api.Test"
Cohesion: 0.07
Nodes (9): Уровень 3. Integration: ./gradlew integrationTest — реальный сервер с клиентами (~75 с), ChatApiTest, ChatIntegrationTest, ChatPermissionTest, RecordingListener, RestartPersistenceTest, RoleConfigurationTest, RolePermissionTest (+1 more)

### Community 45 - "Отправка и повтор сообщений"
Cohesion: 0.13
Nodes (5): Карточка 7.4b Досылка после обрыва (P1, сложность средняя, риск средний), MessengerIntegrationTest, FlakyNetwork, Messenger.Listener, Messenger.Listener

### Community 46 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.06
Nodes (53): Docker/Podman: образ, compose с томом и health check; mDNS только --network host, Git на десктопе отсутствует, JAR готов; мастер и образ — нет, TLS отсутствует, TUI — полноэкранный клиент в этапе 6, Доска задач отсутствует, Поиск сервера: готово, но mDNS не работает на машине разработчика, Роли и права — готово в этапе 5; нет закрытой регистрации и передачи владения (+45 more)

### Community 47 - "client-desktop"
Cohesion: 0.23
Nodes (21): Раздел ловушек: Интерфейс, U1: Переименован id элемента — DesktopUiTest падает или перестаёт проверять, U10: Снимки экрана сделаны, но никто не посмотрел, U2: Строка прямо в коде, U3: Изменение интерфейса из чужого потока, U4: Класс стиля совпал со встроенным JavaFX [было: .sheet], U5: Эмодзи в JavaFX квадратами или одноцветно, U6: Перетаскивание нельзя проверить без дисплея (+13 more)

### Community 48 - "TUI: журнал"
Cohesion: 0.12
Nodes (4): Handler, OutputStream, QuietTerminal, SessionEvents

### Community 49 - "Отчёт этапа 6: TUI"
Cohesion: 0.11
Nodes (22): Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Joint stage 6: полноэкранный терминальный клиент, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen), Git: feature/chats-and-roles и feature/tui-fullscreen перенесены в master fast-forward, теги stage-5-roles, stage-6-tui (+14 more)

### Community 50 - "Отчёт этапа 4 и ревью"
Cohesion: 0.10
Nodes (21): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-jvm: ClientStore (settings.json, session.json rw-------) и Messages (ru/en), Joint stage 4: чаты, личные диалоги, группы, Ограничение среды: около 1 ГБ свободной памяти, сторож памяти, Android не собирался (+13 more)

### Community 51 - "VirtualScreen"
Cohesion: 0.05
Nodes (12): ServerAddressTest, ServerProcess, ScreenClientTest, Messenger.Listener, VirtualScreen, Position, TuiProcess, TuiProcessTest (+4 more)

### Community 52 - "CI: сборка"
Cohesion: 0.09
Nodes (22): name, runs-on, steps, strategy, jobs, build, os, name (+14 more)

### Community 53 - "README: устройство"
Cohesion: 0.09
Nodes (14): Пароли BCrypt; токены 256 бит, хранятся SHA-256 хеши, README Joint, Логотип и значок в branding/ (joint-icon-256.png, joint-logo-512.png), Перед сменой схемы БД копия в <data-dir>/backups/, Таблица документации, Запуск: :server:bootRun, joint-tui (--lang, --plain, --discover), :client-desktop:run, Настройки и сессия клиента в ~/.config/joint (JOINT_CONFIG_DIR), Настройки сервера: server.port, joint.server-name, data-dir, mdns-enabled, default-role (+6 more)

### Community 54 - "Roadmap: next stages towards the thesis"
Cohesion: 0.10
Nodes (26): Проверка Android: assembleDebug, connectedCheck к 10.0.2.2, декодирование всех сообщений, CRDT для доски при редактировании без сервера, Roadmap: next stages towards the thesis, E2EE личных чатов (X25519 + AES-GCM), сначала модель угроз; не путать с TLS, Установщики с вшитой средой (jpackage); PostgreSQL только при измеренной нужде, Проверка TLS: wss://, закрепление отпечатка, второй сертификат отклонён, TUI: доски, мышь, профили нескольких аккаунтов, Модель доски: board → columns → cards; шаблоны scrum/waterfall (+18 more)

### Community 55 - "ServerView"
Cohesion: 0.30
Nodes (3): ServerView, Entry, ServerProblem

### Community 56 - "Тесты ChatConnection"
Cohesion: 0.19
Nodes (5): ChatConnectionTest, IgnoringListener, AckPayload, Envelope, JsonCodecTest

### Community 58 - "Ui"
Cohesion: 0.08
Nodes (7): Background, Branding, LoginView, StartScreen, Ui, Десктоп-клиент: адрес localhost:8080 → Connect, регистрация (первый — владелец), #general, Enter отправляет, Брендинг: joint-logo-512.png с прозрачным фоном, пересозданный joint-icon-256.png

### Community 59 - "Тестовый WebSocket-сервер"
Cohesion: 0.14
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 60 - "UserService"
Cohesion: 0.24
Nodes (4): GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), PUT /api/users/{name}/role — смена роли пользователя, UserController, UserService

### Community 61 - "ChatSummary"
Cohesion: 0.17
Nodes (5): Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, ChatSummary, ChatRepository, Chat, Member

### Community 63 - "Десктоп: лист пользователя"
Cohesion: 0.25
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 64 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.07
Nodes (58): mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, mDNS на хосте владельца не работает: входящие рассылки отбрасывает фильтр пакетов, «Первый зарегистрировавшийся — владелец» только для разработки, с предупреждением, UUID в <data-dir>/server-id, отдаётся в ServerInfo.serverId и ответе маяка, Этап 17 своих миграций не добавляет (server-id — файл, заявки в V8), Своё второе устройство: QR на две минуты, вход тем же пользователем без пароля (P1), VPN-оверлей (WireGuard, ZeroTier, Tailscale, Headscale): работает уже — адрес VPN в приглашении, C6. TLS и доверие (этап 11) (+50 more)

### Community 66 - "Отчёт этапа 1 и проверка"
Cohesion: 0.16
Nodes (15): clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, Joint: проверка проекта и задание на доработку, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService), P2. Ошибочный ответ WebSocket при входе приводит к ожиданию тайм-аута 10 с, P3. Адрес host: принимается как порт по умолчанию 8080 (+7 more)

### Community 67 - "application.yml"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 68 - "Joint mDNS host check (отчёт о хосте)"
Cohesion: 0.18
Nodes (13): JointTui, joint-tui --discover: поиск 3 с, отчёт по интерфейсам (seen, resolved, ошибки), код 0 при находке, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), 1. Клиент Joint на этом компьютере: joint-tui --discover — Servers found: none (exit 1), Joint mDNS host check (отчёт о хосте), Группа 224.0.0.251 подписана на wlan0, veth_host, amn0 (ip maddress, /proc/net/igmp), 2. Интерфейсы: wlan0 192.0.2.10, veth_host 198.51.100.1, amn0 (VPN) 203.0.113.2, docker0 down, Без обнаружения подключаться по адресу, например localhost:8080 (+5 more)

### Community 69 - "Этап 15. Вложения и Git"
Cohesion: 0.18
Nodes (16): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, C7. Вложения и Git (этап 15, миграция V9), Имя файла — только для показа; сервер не строит путь; непривязанные старше суток удаляются, meta git-bundle: branch, head, commits, Таблица attachments (kind file|git-bundle, sha256, meta) + messages.attachment_id, Transport получает upload и download с пределом размера, Привязка к плану ВКР по месяцам: ноябрь–апрель, заморозка функций в апреле (+8 more)

### Community 70 - "Симуляция LAN"
Cohesion: 0.25
Nodes (13): fail(), HOME, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 71 - "Схема БД V1"
Cohesion: 0.23
Nodes (13): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+5 more)

### Community 72 - ".decode"
Cohesion: 0.08
Nodes (8): MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED, Payload

### Community 73 - "Override"
Cohesion: 0.17
Nodes (4): IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener

### Community 74 - "project-map.py"
Cohesion: 0.21
Nodes (8): card_info(), card_table(), cut(), decisions_diagram(), num(), q(), short(), stage_diagram()

### Community 75 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 76 - "ConnectionProblem"
Cohesion: 0.22
Nodes (9): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+1 more)

### Community 80 - "Десктоп: выбор сервера"
Cohesion: 0.26
Nodes (5): ServerView, Entry, SettingsSheet, Язык по системе, настройки: язык, тёмная тема, выход; закрытие окна сохраняет сессию, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 81 - "TUI: терминал"
Cohesion: 0.21
Nodes (4): Terminal, U8: Текст другого пользователя управляет терминалом [было], Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Тексты других пользователей очищаются от escape-последовательностей

### Community 82 - "State"
Cohesion: 0.33
Nodes (6): State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT

### Community 83 - "LanAddresses"
Cohesion: 0.17
Nodes (5): LanAddresses, LanAddress, Scan, LanAddresses существует дважды (server и client-core), LanAddresses

### Community 84 - ".showMessages"
Cohesion: 0.23
Nodes (3): Messenger.Listener, MessageCell, Row

### Community 86 - "Delivery"
Cohesion: 0.50
Nodes (4): Delivery, DELIVERED, FAILED, SENDING

### Community 88 - "ServerDiscovery"
Cohesion: 0.21
Nodes (10): ServerDiscovery, InterfaceReport, Result, ServerDiscoveryTest, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId, joint-tui --discover — что mDNS находит на каждом интерфейсе, Уровень 4. mDNS: ./gradlew :client-core:mdnsTest — реальный multicast; сейчас падает на машине разработчика (+2 more)

### Community 89 - "BuildInfo"
Cohesion: 0.11
Nodes (6): DesktopLauncher, BuildInfo, BuildInfoTest, JointServerApplication, ServerInfoController, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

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
- **140 isolated node(s):** `CHATS`, `HISTORY`, `INPUT`, `HOME`, `CLOSED` (+135 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 433 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **28 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger в client-core` to `VPN, прокси и маршруты`, `Правила для агентов`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Честное состояние и чаты`, `Серверные тесты и ошибки API`, `ScreenClient`, `Задание для Fable 5.2: развитие Joint`, `Пользователи и история`, `DTO и стек сервера`, `list`, `Messages`, `TUI: построчный клиент`, `JsonCodec`, `TUI: ChatView`, `Десктоп: MainView`, `REST: чаты и доставка`, `JVM HTTP/WebSocket`, `ServerAddress`, `База данных и соединения`, `Отправка и повтор сообщений`, `TUI: журнал`, `Отчёт этапа 6: TUI`, `Отчёт этапа 4 и ревью`, `VirtualScreen`, `README: устройство`, `ChatSummary`, `Этапы и карточки задач (docs/plan/stages.md)`, `State`, `Delivery`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHATS`, `HISTORY`, `INPUT` to the rest of the system?**
  _140 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `VPN, прокси и маршруты` be split into smaller, more focused modules?**
  _Cohesion score 0.03136507936507937 - nodes in this community are weakly interconnected._
- **Why does `ServerAddress` connect `ServerAddress` to `VPN, прокси и маршруты`, `DesktopUiTest`, `Серверные тесты и ошибки API`, `ScreenClient`, `ClientStore`, `Messenger в client-core`, `list`, `Messages`, `TUI: построчный клиент`, `TUI: ChatView`, `Десктоп: окна и листы`, `docs/mdns-docker-check.md`, `org.junit.jupiter.api.Test`, `Отправка и повтор сообщений`, `client-desktop`, `Отчёт этапа 4 и ревью`, `VirtualScreen`, `Тесты ChatConnection`, `Ui`, `Тестовый WebSocket-сервер`, `Отчёт этапа 1 и проверка`, `Десктоп: выбор сервера`, `ServerDiscovery`?**
  _High betweenness centrality (0.068) - this node is a cross-community bridge._
- **Should `Подключение без настройки (D19–D25)` be split into smaller, more focused modules?**
  _Cohesion score 0.043697094486387554 - nodes in this community are weakly interconnected._
- **Why does `Этапы и карточки задач (docs/plan/stages.md)` connect `Этапы и карточки задач (docs/plan/stages.md)` to `VPN, прокси и маршруты`, `Подключение без настройки (D19–D25)`, `Правила для агентов`, `Доски задач: решения и контракты`, `Подводные камни (docs/plan/pitfalls.md)`, `Этап 15. Вложения и Git`, `🗺️ Карта проекта Joint`, `Задание для Fable 5.2: развитие Joint`, `Отправка и повтор сообщений`, `План ВКР v2: автономная система для команд разработчиков`, `client-desktop`, `DTO и стек сервера`?**
  _High betweenness centrality (0.058) - this node is a cross-community bridge._