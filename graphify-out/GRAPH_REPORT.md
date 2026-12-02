# Graph Report - joint  (2026-12-02)

## Corpus Check
- 264 files · ~179,418 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 13 file(s) not represented in the graph (top: .properties 5, (none) 4, .ttf 3)

## Summary
- 4004 nodes · 12879 edges · 153 communities (96 shown, 57 thin omitted)
- Extraction: 86% EXTRACTED · 14% INFERRED · 0% AMBIGUOUS · INFERRED: 1857 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Подключение без настройки (docs/plan/connectivity.md)
- План ВКР v2: автономная система для команд разработчиков
- ServerAddress
- Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)
- Контракты: база, REST, WebSocket (docs/plan/contracts.md)
- Этапы и карточки задач (docs/plan/stages.md)
- com.googlecode.lanterna.input.KeyStroke
- Canvas
- ScreenClientTest
- .get()
- Подводные камни (docs/plan/pitfalls.md)
- client-core
- Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)
- list
- PlainClient
- GoldenFilesTest.java
- ChatService
- RecordingListener
- server
- ClientConnection
- CLAUDE.md: контекст для агента
- docs/testing.md
- DesktopUiTest
- MainView.java
- JsonCodec
- .width()
- docs/protocol.md
- ClientStore
- java.net.URI
- ScreenClient
- TokenService
- project-map.py
- MainView
- org.milk13.joint.client.core.ServerAddress
- org.junit.jupiter.api.Test
- JointApi
- BeaconResponder
- Сетевые сценарии: две физические машины, WFP/CRL и матрица17.6
- ioexception
- Ui
- AuthService
- RestErrorHandler
- README Joint
- ChatConnection.java
- Joint stage 6: полноэкранный терминальный клиент
- Motion.java
- WebSocketConfig
- План работ Joint: как им пользоваться (docs/plan/README.md)
- UserService
- ServerDiscovery
- MessengerIntegrationTest
- Messenger
- org.springframework.stereotype.Component
- with
- ProtocolDocTest.java
- docs/quickstart-linux.md
- Публичная сводка dev: подтверждённая версия 0.17.6, результаты и открытые зависимости
- Override
- MessageType
- Joint stage 5: роли сервера (владелец, администратор, участник, гость)
- DiscoverySearch
- VirtualScreen
- Приёмка Joint 0.17.2: прямой Arch/Windows LAN, внешний TLS и пределы опыта
- with
- Joint: проверка проекта и задание на доработку
- Joint stage 4: чаты, личные диалоги, группы
- Row
- DesktopUiTest.java
- Connection
- Roles
- BeaconSearchTest
- ServerView
- JointDesktopApp.java
- Joint stage 2: локальная проверка и передача Opus 5.5
- .connect()
- Disconnect
- joint
- users
- MulticastSelfTest
- .parse()
- BeaconCodec
- BeaconSearch
- Branding
- 🗺️ Карта проекта Joint
- lan-sim.sh
- .submit()
- ServerView
- javafx.scene.layout.StackPane
- .UserSheet()
- Сетевые сценарии Joint: опыт двух ПК и матрица 17.6
- Ранний опыт ДО разрешения firewall: Windows unit/headless и SSH PASS, прямой LAN тогда закрыт фильтр
- LAN-стенд Joint 0.17.2 с внешним CA: инструкция, границы и демонстрация
- Joint stage 3: локальная проверка и передача Opus 5.5
- Pending
- Collecting
- GitOutput
- ConnectionRegistry
- .connect()
- ModifiedKeys
- ConnectionProblem
- Listener
- .AccountsView()
- Settings
- Прямой LAN и внешний TLS: Arch / Windows 11
- RoleConfigurationTest
- javax.jmdns.ServiceEvent
- Override
- AccountsView
- TestClock
- Закреплённые зависимости и проверка разрешения 2 декабря 2026
- joint-server.sh script
- qodana.yaml
- discovery-matrix.sh
- Карточка 17.1 — маяк и три ступени поиска
- Публичные ветки и приватность
- StringConverter<>
- Focus
- mdns-host-check.sh script
- .write()
- Оформление десктопа (карточка 9.1)
- FAIL изоляции: UI-тест создал carol у владельца; тест исправлен, отдельная очистка записи подтвержде
- write_launcher()
- Зависимости и проверка разрешения
- uninstall.sh script
- iteration-build.sh script
- Публикация: отдельные master/dev, переносимый README, privacy guard, Graphify и dependency audit; de
- Arch publication dev: build+headless GUI PASS 259 случаев, 0 failures/errors, 7 SKIP; master build+о

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 137 edges
2. `Этапы и карточки задач (docs/plan/stages.md)` - 121 edges
3. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 115 edges
4. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 105 edges
5. `Messenger` - 96 edges
6. `Подключение без настройки (docs/plan/connectivity.md)` - 91 edges
7. `Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)` - 90 edges
8. `MainView` - 80 edges
9. `server` - 80 edges
10. `ClientStore` - 79 edges

## Surprising Connections (you probably didn't know these)
- `TUI поиск: стрелки/Enter, Tab адрес; F5 повтор, F6 глубокий поиск, F7 диагностика, F8 запрет обхода` --references--> `ClientStore`  [INFERRED]
  docs/quickstart-linux.md → client-jvm/src/main/java/org/milk13/joint/client/jvm/ClientStore.java
- `Транспорт и хранение токена зависят от платформы, словарь общий` --references--> `client-texts`  [INFERRED]
  docs/platforms.md → client-texts/build.gradle.kts
- `По умолчанию HTTP/WS не шифруется; внешний CA/keystore и Java truststore дают HTTPS/WSS` --semantically_similar_to--> `Открытый долг: полный этап 11 TLS/TOFU/downgrade и ограничение попыток входа`  [INFERRED] [semantically similar]
  README.md → docs/status.md
- `BeaconCodec` --references--> `L6: Имя сервера из маяка и mDNS — чужой текст`  [INFERRED]
  protocol/src/main/java/org/milk13/joint/protocol/BeaconCodec.java → docs/plan/pitfalls.md
- `VirtualScreen использует изолированный discovery и не выбирает настоящий LAN-сервер` --references--> `VirtualScreen`  [EXTRACTED]
  docs/testing.md → client-tui/src/test/java/org/milk13/joint/client/tui/screen/VirtualScreen.java

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Фактическая проверка общим управляемым поиском двух интерфейсов** — card17_2_discovery_ui_2026_12_01_implementation, card17_2_discovery_ui_2026_12_01_verification, client_core_src_main_java_org_milk13_joint_client_core_discoverysearch_discoverysearch, client_jvm_src_testfixtures_java_org_milk13_joint_client_jvm_controlleddiscovery_controlleddiscovery, client_desktop_src_test_java_org_milk13_joint_client_desktop_desktopuitest_desktopuitest, client_tui_src_test_java_org_milk13_joint_client_tui_screen_screenclienttest_screenclienttest [EXTRACTED 1.00]
- **Цепочка P0 подключения без настройки: маяк → следование → приглашения → пространство в один щелчок** — docs_plan_stages_card_17_1, docs_plan_stages_card_17_3, docs_plan_stages_card_17_4, docs_plan_stages_card_17_5, docs_plan_stages_card_11_2, docs_plan_stages_card_14_1 [EXTRACTED 1.00]
- **Типы WebSocket-сообщений в общем конверте** — docs_protocol_envelope, docs_protocol_ws_auth, docs_protocol_ws_chat_message, docs_protocol_ws_chat_updated, docs_protocol_ws_user_updated, docs_protocol_ws_ack, docs_protocol_ws_error [EXTRACTED 1.00]
- **Путь Android: шаблон, общий код, риски, первая веха** — docs_platforms_android_шаблон, docs_platforms_android_из_общего, docs_platforms_риск_records_jackson, docs_platforms_первая_веха_android, module_client_android [INFERRED 0.85]
- **Путь Android: сборка шаблона → модуль в общей сборке → один экран → полный клиент** — docs_plan_stages_card_8_1, docs_plan_stages_card_8_3, docs_plan_stages_card_8_4, docs_plan_stages_card_8_5, docs_plan_stages_stage_13, docs_plan_stages_card_17_7 [INFERRED 0.85]
- **Проверки «тесты прав умеют падать»** — stage4_chats_2026_11_15_check_permission_mutation, stage5_roles_2026_11_15_check_role_mutation, server_src_test_java_org_milk13_joint_server_chatpermissiontest_chatpermissiontest, server_src_test_java_org_milk13_joint_server_rolepermissiontest_rolepermissiontest [INFERRED 0.85]
- **Граница общего кода с Android** — agents_граница_общего_кода, readme_android_api26, docs_platforms_правило_общий_код, client_core_src_main_java_org_milk13_joint_client_core_transport_transport_transport [INFERRED 0.85]
- **Цепочка доверия: отпечаток TLS, краткий отпечаток, приглашение, следование за адресом** — docs_plan_architecture_d11, docs_plan_architecture_d21, docs_plan_architecture_d22, docs_plan_contracts_c9_1, docs_plan_contracts_c9_3, docs_plan_contracts_trust_state_table [INFERRED 0.85]

## Communities (153 total, 57 thin omitted)

### Community 0 - "Подключение без настройки (docs/plan/connectivity.md)"
Cohesion: 0.03
Nodes (123): Физический mDNS PASS с временными WFP исключениями; reverse broadcast восстановлен временным Defender permit, Внешний CA/CRL не закрывает11;8.1 не реализована,17.3 ждёт11.2;матрица17.6 выполнена,приглашенияSKIP, Отчёт карточки 17.1: UDP-маяк, порт 27346, проверки и ограничения, Демо Linux: start → joint → Найти → отдельный joint-tui → общий/личный чат и язык, Физический mDNS PASS с временными WFP исключениями; reverse broadcast восстановлен временным Defender permit, Внешний CA/CRL не закрывает11;8.1 не реализована,17.3 ждёт11.2;матрица17.6 выполнена,приглашенияSKIP, Этап 11 открыт: нет автосертификата/joint.tls.enabled/print-fingerprint, TOFU/pinning, trust UI и downgrade-защиты, Private-subnet unicast sweep реализован в 17.1: старт через 1,5 с, ≤512 targets/interface, два прохода (+115 more)

### Community 1 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.04
Nodes (89): Вложения потоком в <data-dir>/blobs/<sha256>, сообщение ссылается attachmentId, «Первый зарегистрировавшийся — владелец» только для разработки, с предупреждением, Git-ветка как вложение git-bundle (JGit), fetch в joint/<отправитель>/<ветка>, Миграция V9 — вложения, Контейнер: в сети-мосте маяк не слышен; --network host или приглашение; joint.public-addresses, L16: Сервер в контейнере с сетью-мостом не слышит маяк, Привязка к плану ВКР по месяцам: ноябрь–апрель, заморозка функций в апреле, Карточка 14.3 Контейнер packaging/docker (P0, сложность низкая, риск средний) (+81 more)

### Community 2 - "ServerAddress"
Cohesion: 0.07
Nodes (11): AuthClient, ServerAddress, ExternalTlsIntegrationTest: HTTPS/WSS/UTF-8, discovery TLS, неизвестный сертификат и неверный SAN, ProtocolConstants, Features, AuthApiTest, BeaconIntegrationTest, ExternalTlsIntegrationTest (+3 more)

### Community 3 - "Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)"
Cohesion: 0.04
Nodes (57): D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Уведомления без облака: необязательный сервис переднего плана, Токен шифруется ключом Android Keystore (AES-GCM), пароль не хранится, Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать (+49 more)

### Community 4 - "Контракты: база, REST, WebSocket (docs/plan/contracts.md)"
Cohesion: 0.04
Nodes (78): Значение из командной строки/окружения сильнее базы, «задано конфигурацией», Ссылка joint://j?… и QR-код (ZXing core); подтверждение отпечатка не спрашивается, Миграция V5 — доски, Миграция V6 — активность досок, Режимы регистрации open/invite/closed (позже approval), роль новых, лимиты — в server_settings, Таблица режимов open / approval / invite / closed × без/с приглашением, GET /api/admin/addresses, настройка joint.public-addresses, BoardPatch(boardId, chatId, version, actor, summary, deleted, resync, columns, cards, removed…) (+70 more)

### Community 5 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.06
Nodes (75): Сборка: ./gradlew :server:bootJar :client-tui:installDist → joint-server-0.1.0-SNAPSHOT.jar и joint-tui, Права доски: гость читает, участник — карточки, управляющий группой — доски и колонки, Текущее устройство модулей (коммит d9f64aa), Найти людей, чаты, группы: раздел «Люди», открытые группы с «Вступить», ссылка в группу (P1), Распознать закрытый порт: маяк ответил, TCP нет → «на сервере закрыт порт», TUI: /invite рисует QR, /requests, /approve N, /reject N, Раздел ловушек: Интерфейс, U1: Переименован id элемента — DesktopUiTest падает или перестаёт проверять (+67 more)

### Community 6 - "com.googlecode.lanterna.input.KeyStroke"
Cohesion: 0.05
Nodes (13): Dialog, GroupDialog, Keys, LineEditor, LoginView, PeopleDialog, UserPicker, LineEditorTest (+5 more)

### Community 7 - "Canvas"
Cohesion: 0.10
Nodes (3): Canvas, Area, Paint

### Community 8 - "ScreenClientTest"
Cohesion: 0.07
Nodes (13): DesktopLauncher, ServerProcess, TickingClock, ScreenClientTest, Messenger.Listener, TuiProcess, TuiProcessTest, joint.beacon.enabled, joint.beacon.port; ProtocolConstants.BEACON_PORT; ServerProcess выключает маяк (+5 more)

### Community 9 - ".get()"
Cohesion: 0.07
Nodes (5): Messages, MessagesTest, ChatView, Hint, Тексты в messages.properties и messages_ru.properties; MessagesTest сверяет ключи

### Community 10 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.08
Nodes (66): Уровень D: общей сети нет — создать/найти/войти в сеть на Android, Linux, Windows, A1: Неизвестно, собирается ли шаблон Android на этой машине, A10: Хранение токена устаревшей библиотекой или открытым текстом, A12: SLF4J без привязки пишет предупреждение, A13: Проверено только на эмуляторе, а заявлено «работает на Android», A2: AGP 9 сам включает Kotlin, плагина kotlin-android нет [код], A3: Модуль Android ломает сборку без SDK, A4: 2 files found with path 'META-INF/…' при сборке APK (+58 more)

### Community 11 - "client-core"
Cohesion: 0.06
Nodes (59): Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, HeartbeatTimeoutException, Transport, WebSocketChannel, JdkTransport, Внешний CA не завершает этап 11: нет TOFU/pinning, downgrade protection и автоматического выпуска, BoardStore (планируемый класс client-core) (+51 more)

### Community 12 - "Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)"
Cohesion: 0.07
Nodes (60): Этапы1–7,17.1–17.2 и доступная матрица17.6 подтверждены; полный этап11 и8.1 открыты, Этапы1–7,17.1–17.2 и доступная матрица17.6 подтверждены; полный этап11 и8.1 открыты, Общие модули — только Android API 26 (animal-sniffer), Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026), mDNS PASS в namespace-матрице и физическом Arch/Windows с временными WFP исключениями, TUI полноэкранный — ScreenClientTest, tmux, TUI строчный режим (--plain, Windows) — TuiProcessTest, Наблюдение: <interface> — хостовый конец namespace агента, не часть Joint (+52 more)

### Community 15 - "PlainClient"
Cohesion: 0.08
Nodes (8): PlainClient, Events, Outcome, LOG_IN_AGAIN, QUIT, SWITCH, Terminal, Words

### Community 16 - "GoldenFilesTest.java"
Cohesion: 0.08
Nodes (18): POST /api/auth/login — вход, возвращает новый токен, ApiError, AuthRequest, AuthResponse, ChatSummary, CreateChatRequest, ReadRequest, RoleRequest (+10 more)

### Community 17 - "ChatService"
Cohesion: 0.08
Nodes (11): Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет, Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Правила POST /api/chats: существующий личный чат возвращается; чат с собой — bad_request; группа 1–64 символа; гость не создаёт, Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков, Отметка прочтения не движется назад и не дальше новейшего сообщения, ChatException, ChatRepository, Chat (+3 more)

### Community 18 - "RecordingListener"
Cohesion: 0.12
Nodes (5): ChatIntegrationTest, ChatPermissionTest, RecordingListener, RolePermissionTest, TestUser

### Community 19 - "server"
Cohesion: 0.08
Nodes (53): Карточка 7.4. Идемпотентность сообщений, B1: Spring Boot 4.1 разбит на модули — другие пакеты [код], DB1: Правка слитой миграции V1–V3 ломает контрольную сумму, DB2: ALTER TABLE в SQLite не добавляет внешние ключи; NOT NULL требует DEFAULT, DB3: Все транзакции — BEGIN IMMEDIATE [код: DatabaseConfig], DB4: «Проверил, потом вставил» двумя запросами — гонка, DB5: Тест миграции строит старую базу копированием файла, DB6: COLLATE NOCASE и LIKE без учёта регистра только для латиницы [знание] (+45 more)

### Community 20 - "ClientConnection"
Cohesion: 0.08
Nodes (4): ChatWebSocketHandler, ClientConnection, Outgoing, ClientConnectionTest

### Community 21 - "CLAUDE.md: контекст для агента"
Cohesion: 0.05
Nodes (26): Android-шаблон отдельно в jointandroid; цель — модуль client-android, AGENTS.md: контекст для агента, Брендинг: joint-icon.png, joint-logo.jpg; ASCII-логотип TUI переработать, В конце — инструкция и сценарий демонстрации, оставшиеся пункты ВКР, Цель: мессенджер + доски + Git для команд в LAN без интернета и облака, Карточка 7.5. Общий модуль локализации, Android-шаблон отдельно в jointandroid; цель — модуль client-android, CLAUDE.md: контекст для агента (+18 more)

### Community 22 - "docs/testing.md"
Cohesion: 0.05
Nodes (38): Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 27346 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес, Таблица причин: исходящий фильтр (SEND FAILED), входящий фильтр, правило только для 5353, эксклюзивный UDP 5353, общий 5353 (adb) — работает, Статус на Arch-машине разработчика: 0 seen на <interface> и <interface>, lanSimulation проходит, причина не определена; пока — ручной адрес, Docker bridge -p 27346:27346: анонс 192.0.2.2, другие машины ничего не находят; ручной адрес хоста работает, Docker Desktop (Windows/macOS): контейнеры в VM, обнаружение не ожидается; работает ручной адрес с -p (+30 more)

### Community 24 - "MainView.java"
Cohesion: 0.09
Nodes (3): AccountsView, PeopleSheet, PersonCell

### Community 25 - "JsonCodec"
Cohesion: 0.09
Nodes (12): Receiver, ChatListener, ChatConnectionTest, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener, IgnoringListener (+4 more)

### Community 26 - ".width()"
Cohesion: 0.09
Nodes (12): Bubbles, Row, Segment, Cells, Layout, BubblesTest, CellsTest, HintsTest (+4 more)

### Community 27 - "docs/protocol.md"
Cohesion: 0.07
Nodes (32): ChatConnection, Заголовок Authorization: Bearer <токен> для всех эндпоинтов, кроме первых трёх, ChatSummary: id, kind, title, peer, owner, members, memberCount, lastMessage, unreadCount, lastReadMessageId, Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8), Конверт WebSocket: type, id (UUID), timestamp, payload; неверный — error bad_request, Код ошибки bad_request (400/405), Код ошибки forbidden (403), Формат ошибки {code, message}: клиент ветвится по code и показывает свой локализованный текст (+24 more)

### Community 28 - "ClientStore"
Cohesion: 0.10
Nodes (8): ClientStore, AccountsFile, LegacyServer, LegacySession, LegacySettings, SavedAccount, SavedServer, ServersFile

### Community 29 - "java.net.URI"
Cohesion: 0.08
Nodes (6): Listener, Channel, ListenerAdapter, Link, Transport, Messenger.Listener

### Community 31 - "ScreenClient"
Cohesion: 0.08
Nodes (7): JointTui, HelpDialog, ScreenClient, Toast, View, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Исправлен ложный [disconnected] при /reconnect в TUI (PrintingListener на каждое соединение)

### Community 32 - "TokenService"
Cohesion: 0.08
Nodes (6): POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008, BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, REST с Bearer: /api/server, /api/me, /api/users, /api/chats…, /api/auth/logout

### Community 33 - "project-map.py"
Cohesion: 0.08
Nodes (19): master содержит продукт; dev добавляет тесты, инструменты, документацию и граф, Публичные master/dev: состав, приватность деревьев и история, Graphify: повторное извлечение изменённых документов, относительные source paths, исключение сырого host dump, Проверка Git snapshot сообщает только путь и категорию; дополнительный private-values JSON хранится вне Git, master — runnable product; dev — полный набор разработки и проверки, check(), issues(), self_test() (+11 more)

### Community 34 - "MainView"
Cohesion: 0.13
Nodes (3): MainView, Exit, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате

### Community 35 - "org.milk13.joint.client.core.ServerAddress"
Cohesion: 0.15
Nodes (3): Profile, ClientStoreTest, Session

### Community 36 - "org.junit.jupiter.api.Test"
Cohesion: 0.10
Nodes (7): ModifiedKeysTest, Роли после обновления: старейший аккаунт — владелец, остальные — участники, Уровень 3. Integration: ./gradlew integrationTest — реальный сервер, процессы и виртуальный TUI (несколько минут), MigrationTest: сохранение аккаунтов, чатов и сообщений при миграции схем 1–3, ChatApiTest, MigrationTest, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle)

### Community 37 - "JointApi"
Cohesion: 0.12
Nodes (4): JointApi, HttpResult, DiscoverySample, java.net.ProxySelector

### Community 38 - "BeaconResponder"
Cohesion: 0.10
Nodes (10): Discovery сообщает HTTPS и C9.1 отпечаток сертификата: mDNS tls=1/fp, принимает legacy true, Проверка в обычной сети: сервер на A, joint-tui --discover на B, сверка avahi/dns-sd, смена ОС, Реализованный UDP-маяк: 27346, server-id, строгая валидация и отсутствие доверия к найденному адресу, Карточка 17.1 реализована: UDP-маяк, UUID, broadcast/sweep, слияние mDNS и порт 27346, BeaconResponder, RateLimit, MdnsAdvertiser, ServerIdentity (+2 more)

### Community 39 - "Сетевые сценарии: две физические машины, WFP/CRL и матрица17.6"
Cohesion: 0.06
Nodes (39): Arch iteration-build --gui PASS259/7SKIP;0.17.6+120.3be1ec8 установлена в отдельных XDG roots, Оба CLEANUP_DONE: собственные процессы, временные nft/WFP/Defender-разрешения и захваты удалены, SSH/SCP в обе стороны и проверка SHA-256 переданного файла PASS, Прямой физический Arch Wi-Fi ↔ Windows Ethernet при включённом VPN; SSH только управление, Сетевые сценарии: две физические машины, WFP/CRL и матрица17.6, 2d036a8: testfixture stop ждёт exclusive-openDB/WAL/SHM до5с;новая immediate rename/delete регрессия, ICMP Arch→Windows FAIL2/0 отдельно от рабочих TCP/HTTPS/WSS/UDP, Контрольные хеши подтвердили сохранение основного JAR и firewall-конфига (+31 more)

### Community 41 - "Ui"
Cohesion: 0.09
Nodes (8): Background, LoginView, SettingsSheet, StartScreen, Ui, Десктоп: localhost:27346 → Connect → регистрация → #general; первый пользователь — владелец, Язык системы, настройки: язык, тёмная тема, переключение аккаунта и выход; закрытие окна сохраняет сессию, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 42 - "AuthService"
Cohesion: 0.13
Nodes (3): POST /api/auth/register — регистрация (201), возвращает токен, AuthController, AuthService

### Community 43 - "RestErrorHandler"
Cohesion: 0.11
Nodes (9): Карточка 7.3. Возможности сервера и общее исключение, Демонстрация, Карточка 7.3. Возможности сервера и общее исключение, Проверки, Сделано, ServerInfo.features и общий HTTP-обработчик ошибок (7.3), RestErrorHandler, JointException (+1 more)

### Community 44 - "README Joint"
Cohesion: 0.06
Nodes (23): Точка входа после перерыва: проверенная сводка, доказательства и открытые зависимости, Публичный README: серверные роли; первый аккаунт владелец, новые аккаунты участники [stable alias: readme_bcrypt_токены], Обнаружение после 17.1: mDNS, UDP broadcast и ограниченный unicast; --probe 127.0.0.1, Поиск mDNS/broadcast/ограниченный private-subnet sweep; ручной адрес доступен, README Joint, Опциональный внешний TLS: server.ssl.*, Java truststore, проверка CA/SAN; по умолчанию HTTP/WS, mDNS, broadcast и ограниченный sweep с ручным вводом фактического адреса, Логотип и значок в branding/ (joint-icon-256.png, joint-logo-512.png) (+15 more)

### Community 46 - "Joint stage 6: полноэкранный терминальный клиент"
Cohesion: 0.08
Nodes (28): ConfirmDialog, StartScreen, Стартовый экран без аккаунтов: Найти / Создать пространство / У меня приглашение + строка для опытных, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, clean build: PASS (80 обычных, 58 интеграционных), lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев (+20 more)

### Community 48 - "WebSocketConfig"
Cohesion: 0.09
Nodes (12): Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest), RoleConfigurationTest: --joint.default-role=guest, роли переживают рестарт, неверное значение — сервер не стартует, DatabaseConfig, JointProperties, SecurityConfig (+4 more)

### Community 49 - "План работ Joint: как им пользоваться (docs/plan/README.md)"
Cohesion: 0.12
Nodes (28): Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, Калибровка моделей на карточке 7.1 в отдельных ветках, Форма отчёта по карточке (сделано, проверки PASS/FAIL/SKIP, мутационная проверка, отступления, не проверено), Чистота: нет посторонних файлов, секретов в журналах, процессов, Логика в client-core, интерфейс тонкий, Проверка: пути, поля, коды ошибок, лимиты буквально как в contracts.md, Отчёт честен: каждое PASS подтверждено выводом, Порядок и блокировки: транзакция, потом раздача; нет ввода-вывода под блокировкой (I4, S1) (+20 more)

### Community 50 - "UserService"
Cohesion: 0.11
Nodes (9): GET /api/users?q= — другие пользователи с ролями (до 200, не для гостей), Таблица прав: кто что может (отказ — forbidden и ничего не меняется), PUT /api/users/{name}/role — смена роли пользователя, AuthException, User, UserController, UserRepository, StoredUser (+1 more)

### Community 51 - "ServerDiscovery"
Cohesion: 0.15
Nodes (7): DiscoveredServer, ServerDiscovery, Accumulator, InterfaceReport, Result, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId, mDNS + broadcast одновременно; sweep после 1,5 с без результата; foundBy mdns/probe/sweep

### Community 52 - "MessengerIntegrationTest"
Cohesion: 0.23
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 53 - "Messenger"
Cohesion: 0.13
Nodes (4): Messenger, Сценарий обмена: login → WebSocket → auth/ack → GET /api/chats → история → chat.message → ack, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 54 - "org.springframework.stereotype.Component"
Cohesion: 0.10
Nodes (3): DefaultPort, DefaultPortTest, SmallSendBuffer

### Community 55 - "with"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 57 - "docs/quickstart-linux.md"
Cohesion: 0.08
Nodes (23): ./gradlew buildAndInstall: сборка, все тесты, установка, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:27346, joint-server run или пункт меню Joint Server (local) — сервер в своём окне, joint-server start / status: готовность (~15 с), проверка локального обнаружения и адреса, Команды строкового режима: /dm, /group, /add, /role, /whoami, /lang, /reconnect, Discovery check и отчёт discovery-check.txt: ручные адреса localhost:27346 и LAN-IP (+15 more)

### Community 58 - "Публичная сводка dev: подтверждённая версия 0.17.6, результаты и открытые зависимости"
Cohesion: 0.08
Nodes (26): Исторический промежуточный AGENT_SYNC: актуальная сводка находится в docs/agent-state.md, Исторический Arch status из промежуточного AGENT_SYNC не является текущим состоянием, Исторический файл межплатформенной синхронизации: перед работой проверять текущее окружение, Исторический Windows status из промежуточного AGENT_SYNC не является текущим состоянием, Сначала docs/agent-state.md; затем план ВКР, README, docs/* и свежий STAGE-отчёт, Сначала docs/agent-state.md; затем план ВКР, README, docs/* и свежий STAGE-отчёт, Следование за адресом 17.3 ждёт политики доверия 11.2, Arch build+headless GUI+отдельная установка PASS:259 случаев,0 failures/errors,7 SKIP (+18 more)

### Community 59 - "Override"
Cohesion: 0.13
Nodes (4): Handler, OutputStream, QuietTerminal, SessionEvents

### Community 60 - "MessageType"
Cohesion: 0.12
Nodes (9): MessageType, ACK, AUTH, CHAT_MESSAGE, CHAT_UPDATED, ERROR, USER_UPDATED, Payload (+1 more)

### Community 61 - "Joint stage 5: роли сервера (владелец, администратор, участник, гость)"
Cohesion: 0.11
Nodes (21): guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Joint stage 5: роли сервера (владелец, администратор, участник, гость), Git: ничего не закоммичено, сервер и данные пользователя не затрагивались, Ограничение: нельзя выйти из группы, удалить участника, переименовать группу (+13 more)

### Community 62 - "DiscoverySearch"
Cohesion: 0.12
Nodes (9): Реализация 43e20c6; версия 61b0af9; установлены Joint 0.17.2+112.61b0af9, Отчёт карточки 17.2: экран «Найти» JavaFX и TUI завершён, 17.2: потоковые результаты, метаданные, выбор, помощь через 3 с, отмена и общий выключатель обхода, Независимое ревью gpt-6.1-sol: блокирующих замечаний нет; Graphify сохранён без потери прежних semantic ID, DiscoverySearch, Entry, ControlledDiscovery, Call (+1 more)

### Community 63 - "VirtualScreen"
Cohesion: 0.13
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 64 - "Приёмка Joint 0.17.2: прямой Arch/Windows LAN, внешний TLS и пределы опыта"
Cohesion: 0.08
Nodes (25): Физический Windows/Arch LAN: HTTPS/WSS, кириллица, история, JavaFX и reconnect PASS; mDNS FAIL, broadcast PASS, Внешний CA уже поддержан; автоматические сертификаты, pinning/downgrade и UI остаются этапом 11, Внешний TLS и discovery metadata поддерживаются; полный этап 11 остаётся открыт, Обычный UDP broadcast probe автоматически находит оба сервера, включая HTTPS-стенд; около 6.8с, По итогам опыта: стенд27446/клиенты остановлены; owner27346 и Amnezia сохранены; часть peer-правил постоянная, Arch передал код98104de bundle; Windows прочитал патч без правок и не сообщил блокирующих замечаний; master/push нет, Приёмка Joint 0.17.2: прямой Arch/Windows LAN, внешний TLS и пределы опыта, TLS-опыт: три дополнительных временных nftables-правила; peer-правила прежней сессии сохранены в /etc/nftables.conf (+17 more)

### Community 65 - "with"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 66 - "Joint: проверка проекта и задание на доработку"
Cohesion: 0.11
Nodes (23): ServerDiscoveryTest, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, Уровень4 mdnsTest проверяет same-host multicast; двуххостовый WFP диагноз подтверждён отдельно, clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, ServerDiscoveryTest при JOINT_MDNS_TEST=1: ошибка, два запуска, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён (+15 more)

### Community 67 - "Joint stage 4: чаты, личные диалоги, группы"
Cohesion: 0.10
Nodes (21): P1. Транспорт передаёт пароль и сообщения открытым текстом, ChatService проверяет членство в каждой операции; рассылка только участникам, guiTest без дисплея: PASS, 12 снимков, lanSimulation: PASS, 12 из 12, Проверка «тесты прав умеют падать»: без requireMember падают ChatPermissionTest и MessengerIntegrationTest, client-jvm: ClientStore (settings.json, session.json rw-------) и Messages (ru/en), Joint stage 4: чаты, личные диалоги, группы, Ограничение среды: около 1 ГБ свободной памяти, сторож памяти, Android не собирался (+13 more)

### Community 68 - "Row"
Cohesion: 0.14
Nodes (3): MessageCell, Row, EarlierMessagesTest

### Community 70 - "Connection"
Cohesion: 0.14
Nodes (3): FakeWebSocketServer, Connection, Script

### Community 71 - "Roles"
Cohesion: 0.17
Nodes (10): Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток, Роль admin (администратор): member↔guest, добавление в свои группы, Правила смены роли: владелец даёт admin/member/guest; админ только member↔guest; свою роль и роль owner никто не меняет, Роль guest (гость): читает общий чат, пишет только в чаты, куда его добавили, Роль member (участник): чаты, пользователи, личные чаты, группы, Роль owner (владелец): первый пользователь, ровно один, Роли сервера: owner, admin, member, guest (одна роль на весь сервер, не на чат), RolePermissionTest: 4×4×4 комбинаций смены ролей против таблицы 13 разрешённых изменений (+2 more)

### Community 72 - "BeaconSearchTest"
Cohesion: 0.13
Nodes (8): Фактические PASS: ScreenClientTest 5, discovery GUI 2, полная сборка/GUI/установка; 0 failures/errors, LanAddresses, LanAddress, Scan, BeaconSearchTest, 17.2: DesktopUiTest и ScreenClientTest подменяют DiscoverySearch общей ControlledDiscovery, 17.2: JavaFX 420 px, TUI 44×12; PNG 17-2-* и текстовые экраны, 17.2: выключатель обхода сохраняется; BeaconSearchTest оставляет broadcast без адресных запросов

### Community 73 - "ServerView"
Cohesion: 0.20
Nodes (4): ServerView, DiscoveryDetails, Entry, ServerProblem

### Community 75 - "Joint stage 2: локальная проверка и передача Opus 5.5"
Cohesion: 0.14
Nodes (20): Результаты в песочнице (eth0 192.0.2.2 + <interface>): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, Этап 2 (выполнен), Резервная ветка backup/pre-stage2-2026-11-15, Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26), Проверка client-desktop guiTest: PASS (1 JavaFX UI-тест, скриншоты), Установленный joint-server start/status/stop: PASS, Проверка lanSimulation: PASS, 10 из 10 (три виртуальных узла), Ручной обмен двух пользователей в TUI: PASS по сообщению владельца (+12 more)

### Community 76 - ".connect()"
Cohesion: 0.19
Nodes (4): Медленный клиент: отдельная очередь из 500 кадров, код 4500 при переполнении, ConnectionLifecycleTest, StalledClient, Frame

### Community 77 - "Disconnect"
Cohesion: 0.15
Nodes (7): Disconnect, State, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT

### Community 78 - "joint"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 79 - "users"
Cohesion: 0.19
Nodes (14): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+6 more)

### Community 80 - "MulticastSelfTest"
Cohesion: 0.15
Nodes (9): MulticastSelfTest, Check, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED (+1 more)

### Community 82 - "BeaconCodec"
Cohesion: 0.29
Nodes (4): BeaconCodec, Probe, Reply, BeaconCodecTest

### Community 83 - "BeaconSearch"
Cohesion: 0.38
Nodes (3): BeaconSearch, Request, Sender

### Community 84 - "Branding"
Cohesion: 0.16
Nodes (5): Branding, Logo, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Брендинг: joint-logo-512.png с прозрачным фоном, пересозданный joint-icon-256.png, Терминальный клиент: новые команды /chats /open /dm /group /add /users /older /lang /logout; построчный режим

### Community 85 - "🗺️ Карта проекта Joint"
Cohesion: 0.12
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 86 - "lan-sim.sh"
Cohesion: 0.25
Nodes (13): fail(), JAVA_TOOL_OPTIONS, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 90 - ".UserSheet()"
Cohesion: 0.25
Nodes (6): UserSheet, Purpose, ADD_MEMBER, NEW_CHAT, NEW_GROUP, UserCell

### Community 91 - "Сетевые сценарии Joint: опыт двух ПК и матрица 17.6"
Cohesion: 0.13
Nodes (13): Диагноз mDNS, Диагноз Schannel, Изоляция и доказательства, Матрица в изолированных network namespaces, Очистка и откат, Повторить, Сборки и границы приёмки, Сетевые сценарии Joint: опыт двух ПК и матрица 17.6 (+5 more)

### Community 92 - "Ранний опыт ДО разрешения firewall: Windows unit/headless и SSH PASS, прямой LAN тогда закрыт фильтр"
Cohesion: 0.19
Nodes (12): Windows TUI — строчный, WSL — полный экран; реальный Windows/Arch direct LAN HTTPS/WSS, UTF-8 и история PASS, Windows11: оба installDist/unit/headless GUI PASS; полный build/integrationTest и CI ещё не проверены, Физический Windows/Arch: real TUI/JavaFX HTTPS/WSS чаты/UTF8/история/reconnect PASS; mDNS и reverse broadcast с временными разрешениями, Windows11Home26100/JDK21.0.4: полный build+headlessGUI2d036a8 PASS259/9SKIP;3be1ec8 версия+регрессия PASS, Артефакты локальны; тестовые процессы остановлены, сервер владельца сохранён; 17.6 остаётся открыта, Ранний опыт ДО разрешения firewall: Windows unit/headless и SSH PASS, прямой LAN тогда закрыт фильтром, QA: 17-2-several-live.png содержит пустой список при прошедших проверках элементов, Реальные plain TUI Windows/Arch через SSH: общий/личный/групповой чат, UTF-8 и сессия/история PASS (+4 more)

### Community 93 - "LAN-стенд Joint 0.17.2 с внешним CA: инструкция, границы и демонстрация"
Cohesion: 0.14
Nodes (13): Сертификаты: SAN физического IP,serverAuth,SKI/AKI;CA-ключ наArch,каждый сервер хранит свой ключ и передаёт толькоCSR, Клиенты используют отдельный Java truststore и JOINT_CONFIG_DIR без глобального импорта CA, LAN-стенд Joint 0.17.2 с внешним CA: инструкция, границы и демонстрация, Администратор задаёт PKCS12, цепочку, пароль и key-alias через server.ssl.*, Тестовый сервер запускается из неизменяемого JAR, остановка ожидает WebSocket/mDNS cleanup, Firewall ограничен физическим интерфейсом, адресом peer и портами; WAN/VPN не открывается, Для Schannel проверен CDP сдоступной CRL;безCDP контрольный exit60,проверки не отключать, Два сервера делят UDP27346 для broadcast; unicast получает один, UDP27446 изолирует пробу (+5 more)

### Community 94 - "Joint stage 3: локальная проверка и передача Opus 5.5"
Cohesion: 0.19
Nodes (13): Резервная ветка backup/pre-stage3-2026-11-15 и снимок незакоммиченной работы, buildAndInstall: PASS, guiTest: PASS, брендинг сохранился, lanSimulation: PASS, 10 из 10, joint-server start на 8080: FAIL — порт занят сервером пользователя, joint-server на 18080 с временной базой: PASS, ручной адрес напечатан, Joint stage 3: локальная проверка и передача Opus 5.5, Исправлен запускатель: два --joint.data-dir объединялись через запятую (коммит a827f5d) (+5 more)

### Community 95 - "Pending"
Cohesion: 0.18
Nodes (7): Conversation, Delivery, DELIVERED, FAILED, SENDING, Line, Pending

### Community 97 - "GitOutput"
Cohesion: 0.18
Nodes (3): git(), GitOutput, Params

### Community 98 - "ConnectionRegistry"
Cohesion: 0.20
Nodes (6): Карточка 7.2. Реестр WebSocket-соединений, Демонстрация и границы проверки, Изменения, Карточка 7.2. Реестр WebSocket-соединений, Проверки, ConnectionRegistry

### Community 101 - "ConnectionProblem"
Cohesion: 0.22
Nodes (9): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+1 more)

### Community 102 - "Listener"
Cohesion: 0.22
Nodes (3): Listener, Request, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST

### Community 106 - "Прямой LAN и внешний TLS: Arch / Windows 11"
Cohesion: 0.25
Nodes (6): LAN-стенд с внешним CA, Артефакты и завершение, Изоляция и изменения, Нежелательное изменение при исходной проверке, Проверки, Прямой LAN и внешний TLS: Arch / Windows 11

### Community 112 - "Закреплённые зависимости и проверка разрешения 2 декабря 2026"
Cohesion: 0.33
Nodes (5): JUnit, AssertJ, Monocle и test fixtures находятся только в dev; runtime-код между ветками одинаков, Закреплённые зависимости и проверка разрешения 2 декабря 2026, 69 уникальных разрешённых Maven coordinates всех runtime: OSV querybatch без совпадающих advisory; constraints исключены, runtimeClasspath server/desktop/TUI/client-core/protocol PASS; серверные транзитивные версии управляются Spring Boot BOM, Runtime-версии не менялись; версия приложения 0.17.6, прямые версии в Gradle catalog и wrapper

### Community 113 - "joint-server.sh script"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 114 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 115 - "discovery-matrix.sh"
Cohesion: 0.53
Nodes (4): machine(), run(), discovery-matrix.sh script, wait_for()

### Community 116 - "Карточка 17.1 — маяк и три ступени поиска"
Cohesion: 0.40
Nodes (5): Карточка 17.1 — маяк и три ступени поиска, Независимое ревью, Отступления и ограничения, Проверки, Сделано

### Community 117 - "Публичные ветки и приватность"
Cohesion: 0.40
Nodes (4): История, Проверка приватности, Публичные ветки и приватность, Состав

### Community 119 - "Focus"
Cohesion: 0.50
Nodes (4): Focus, CHATS, HISTORY, INPUT

### Community 120 - "mdns-host-check.sh script"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 123 - "FAIL изоляции: UI-тест создал carol у владельца; тест исправлен, отдельная очистка записи подтвержде"
Cohesion: 0.67
Nodes (3): VirtualScreen использует изолированный discovery и не выбирает настоящий LAN-сервер, FAIL изоляции: UI-тест создал carol у владельца; тест исправлен, отдельная очистка записи подтверждена, Аудит2декабря: test-user-cleanup.json подтверждает удаление тестовой id3 после резервной копии

## Knowledge Gaps
- **240 isolated node(s):** `DELIVERED`, `FAILED`, `SENDING`, `CLOSED`, `CONNECTION_LOST` (+235 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 666 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **57 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `Подключение без настройки (docs/plan/connectivity.md)`, `ServerAddress`, `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)`, `Контракты: база, REST, WebSocket (docs/plan/contracts.md)`, `Этапы и карточки задач (docs/plan/stages.md)`, `ScreenClientTest`, `.get()`, `Подводные камни (docs/plan/pitfalls.md)`, `client-core`, `Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)`, `ChatService`, `server`, `docs/protocol.md`, `Messenger.java`, `ScreenClient`, `MainView`, `JointApi`, `RestErrorHandler`, `Joint stage 6: полноэкранный терминальный клиент`, `MessengerIntegrationTest`, `Joint stage 4: чаты, личные диалоги, группы`, `Disconnect`, `.submit()`, `Pending`, `.connect()`, `Listener`?**
  _High betweenness centrality (0.071) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Состояние: git status, базовая проверка ./gradlew build; чужие изменения не трогать (E8)` and `Проверка: команды «Приёмка», мутационная проверка прав (S4), снимки интерфейса (U10)`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `DELIVERED`, `FAILED`, `SENDING` to the rest of the system?**
  _240 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Подключение без настройки (docs/plan/connectivity.md)` be split into smaller, more focused modules?**
  _Cohesion score 0.026392961876832845 - nodes in this community are weakly interconnected._
- **Why does `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` connect `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` to `Подключение без настройки (docs/plan/connectivity.md)`, `План ВКР v2: автономная система для команд разработчиков`, `Контракты: база, REST, WebSocket (docs/plan/contracts.md)`, `Этапы и карточки задач (docs/plan/stages.md)`, `Listener`, `Roles`, `client-core`, `План работ Joint: как им пользоваться (docs/plan/README.md)`, `server`, `🗺️ Карта проекта Joint`, `CLAUDE.md: контекст для агента`, `docs/quickstart-linux.md`?**
  _High betweenness centrality (0.049) - this node is a cross-community bridge._
- **Should `План ВКР v2: автономная система для команд разработчиков` be split into smaller, more focused modules?**
  _Cohesion score 0.03564356435643564 - nodes in this community are weakly interconnected._
- **Why does `AGENTS.md: контекст для агента` connect `CLAUDE.md: контекст для агента` to `Подключение без настройки (docs/plan/connectivity.md)`, `План ВКР v2: автономная система для команд разработчиков`, `Приёмка Joint 0.17.2: прямой Arch/Windows LAN, внешний TLS и пределы опыта`, `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)`, `Контракты: база, REST, WebSocket (docs/plan/contracts.md)`, `Этапы и карточки задач (docs/plan/stages.md)`, `Сетевые сценарии: две физические машины, WFP/CRL и матрица17.6`, `Подводные камни (docs/plan/pitfalls.md)`, `client-core`, `Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)`, `Joint stage 2: локальная проверка и передача Opus 5.5`, `README Joint`, `План работ Joint: как им пользоваться (docs/plan/README.md)`, `server`, `docs/testing.md`, `docs/quickstart-linux.md`, `Публичная сводка dev: подтверждённая версия 0.17.6, результаты и открытые зависимости`, `docs/protocol.md`?**
  _High betweenness centrality (0.043) - this node is a cross-community bridge._

Publication semantic refresh: the extraction agent read changed public sources; no external LLM/API calls.
Provider token cost: 0. Host-agent token usage is not exposed and is not measured here.
All baseline node IDs and canonical plan IDs are retained; legacy host-detail IDs are public summary pointers.
Local host dumps, profiles, certificate material and raw packet logs are excluded from semantic inputs.
