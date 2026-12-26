# Graph Report - joint  (2026-12-05)

## Corpus Check
- 182 files · ~127,005 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 10 file(s) not represented in the graph (top: .properties 5, (none) 4, .css 1)

## Summary
- 4476 nodes · 14262 edges · 161 communities (100 shown, 61 thin omitted)
- Extraction: 86% EXTRACTED · 14% INFERRED · 0% AMBIGUOUS · INFERRED: 1981 edges (avg confidence: 0.85)
- Token cost: 112,303 input · 12,623 output

## Community Hubs (Navigation)
- list
- client-android
- client-core
- Messenger
- MulticastSelfTest
- ChatView
- .width
- BeaconSearchTest
- ClientStore
- Listener
- JsonCodec
- GoldenFilesTest.java
- BeaconCodec
- Canvas
- VirtualScreen
- ScreenClient
- Override
- ServerView
- LineEditor
- Dialog
- Joint stage 6: полноэкранный терминальный клиент
- ServerProcess
- org.springframework.context.annotation.Bean
- TokenService
- Этап 6 (выполнен)
- Connection
- .connect()
- .get
- .russianGuestReadsOnlyAndTheScreenFitsItsSize
- JointApi
- BeaconResponder
- BeaconSearch
- ServerDiscovery
- ChatConnection.java
- JdkTransport
- BeaconResponder.java
- ServerAddress
- DiscoverySearch
- .submit
- docs/protocol.md
- ChatListener
- ServerView
- Joint stage 2: локальная проверка и передача Opus 5.5
- ClientConnection
- RecordingListener
- LanAddresses
- Branding
- AuthService
- ChatService
- TickingClock
- ServerAddress
- Ui
- ChatView
- MainView
- MainView.java
- org.milk13.joint.protocol.api.UserSummary
- AuthService
- ChatWebSocketHandler
- DesktopUiTest
- Ui
- Motion.java
- .parse
- org.junit.jupiter.api.Test
- Отчёт 7.4b: досылка после обрыва, историческая итерация 0.17.6+124.3e79e1e
- ProtocolDocTest
- .register
- SlowReceiverTest
- ServerDiscoveryTest
- RecordingListener
- Collecting
- MessengerIntegrationTest
- RestErrorHandler
- ConnectionProblem
- ChatMessagePayload
- Logo
- ProtocolConstants.java
- GitOutput
- javax.jmdns.ServiceEvent
- JointDesktopApp
- Отчёт 9.2: навигация и разбиение десктопа, 0.17.6+126.df38ab2
- project-map.py
- Сетевые сценарии Joint: опыт двух ПК и матрица 17.6
- Прямой LAN и внешний TLS: Arch / Windows 11
- Закреплённые зависимости и проверка разрешения 2 декабря 2026
- joint-server.sh script
- qodana.yaml
- discovery-matrix.sh
- Живая карта проекта: статусы из реестра, план этапов 7–17 и связи решений/контрактов
- mdns-host-check.sh script
- write_launcher()
- uninstall.sh script
- iteration-build.sh script
- Карточка 17.1 — маяк и три ступени поиска
- with
- with
- joint
- users
- lan-sim.sh
- 🗺️ Карта проекта Joint
- Контракты: база, REST, WebSocket (docs/plan/contracts.md)
- Подводные камни (docs/plan/pitfalls.md)
- Этапы и карточки задач (docs/plan/stages.md)
- AGENTS.md: контекст для агента
- Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)
- План работ Joint: как им пользоваться (docs/plan/README.md)
- Подключение без настройки (docs/plan/connectivity.md)
- docs/mdns-docker-check.md
- План ВКР v2: автономная система для команд разработчиков
- Joint stage 4: чаты, личные диалоги, группы
- Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)
- Контраст WCAG ≥4.5:1; JetBrains Mono Regular/SemiBold/Bold, fallback Noto Sans Mono, векторные значки
- Motion: кривая 0.22/1/0.36/1, переходы 200 мс, закрытие150 мс, пульс reconnect и aurora; less выключает, guiTest с less
- Rail64 px и кнопки44×44, RU/EN подсказки/accessible names; снизу при<640 px; people/settings сохранены, navChats возвращает к чату
- Публикация: отдельные master/dev, переносимый README, privacy guard, Graphify и dependency audit; de
- Arch publication dev: build+headless GUI PASS 259 случаев, 0 failures/errors, 7 SKIP; master build+о
- docs/testing.md
- Сетевые сценарии: две физические машины, WFP/CRL и матрица17.6
- Ранний опыт ДО разрешения firewall: Windows unit/headless и SSH PASS, прямой LAN тогда закрыт фильтром
- Сетевые сценарии: две физические машины, WFP/CRL и матрица17.6
- README Joint
- docs/quickstart-linux.md
- Joint stage 5: роли сервера (владелец, администратор, участник, гость)
- Joint: проверка проекта и задание на доработку
- Приёмка Joint 0.17.2: прямой Arch/Windows LAN, внешний TLS и пределы опыта
- Joint stage 3: локальная проверка и передача Opus 5.5
- LAN-стенд Joint 0.17.2 с внешним CA: инструкция, границы и демонстрация

## God Nodes (most connected - your core abstractions)
1. `Подводные камни (docs/plan/pitfalls.md)` - 139 edges
2. `Этапы и карточки задач (docs/plan/stages.md)` - 124 edges
3. `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)` - 116 edges
4. `Messenger` - 115 edges
5. `Контракты: база, REST, WebSocket (docs/plan/contracts.md)` - 106 edges
6. `Живая карта проекта: статусы из реестра, план этапов 7–17 и связи решений/контрактов` - 99 edges
7. `Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)` - 92 edges
8. `Подключение без настройки (docs/plan/connectivity.md)` - 91 edges
9. `server` - 80 edges
10. `DesktopUiTest` - 77 edges

## Surprising Connections (you probably didn't know these)
- `Row` --references--> `Снимки и независимое ревью`  [INFERRED]
  client-desktop/src/main/java/org/milk13/joint/client/desktop/chat/ChatView.java → CARD9_2_DESKTOP_NAVIGATION_2026-12-03.md
- `MainView` --references--> `Панель Chats/People/Settings снизу при <640 px; повторный выбор чата сохраняет черновик, guest без People; boards скрыты/disabled`  [INFERRED]
  client-desktop/src/main/java/org/milk13/joint/client/desktop/shell/MainView.java → docs/quickstart-linux.md
- `MainView` --references--> `Десктоп: Chats/People and roles/Settings; узкая панель снизу, гости без People, доски запланированы`  [INFERRED]
  client-desktop/src/main/java/org/milk13/joint/client/desktop/shell/MainView.java → README.md
- `Открытый долг: полный этап 11 TLS/TOFU/downgrade и ограничение попыток входа` --semantically_similar_to--> `По умолчанию HTTP/WS не шифруется; внешний CA/keystore и Java truststore дают HTTPS/WSS`  [INFERRED] [semantically similar]
  docs/status.md → README.md
- `Транспорт и хранение токена зависят от платформы, словарь общий` --references--> `client-texts`  [INFERRED]
  docs/platforms.md → client-texts/build.gradle.kts

## Import Cycles
- None detected.

## Communities (161 total, 61 thin omitted)

### Community 35 - "client-android"
Cohesion: 0.02
Nodes (86): MainActivity, JointRootScreen(), LanguageToggle(), ServerScreen(), AuthScreen(), ChatScreen(), ConnectionStatusBar(), formatTime() (+78 more)

### Community 14 - "client-core"
Cohesion: 0.01
Nodes (115): Script, HeartbeatTimeoutException, ClientTransportsTest, TransportImplementationsTest, AbstractMap<>, JDK, OKHTTP, Карточки 8.4–8.5 — рабочая проба Android на Samsung A50 (+107 more)

### Community 31 - "Messenger"
Cohesion: 0.09
Nodes (13): MessageRow(), Conversation, History, Messenger, Delivery, Line, Pending, Request (+5 more)

### Community 91 - "MulticastSelfTest"
Cohesion: 0.17
Nodes (8): Check, MulticastSelfTest, Outcome, CANNOT_LISTEN, ERROR, NOT_RECEIVED, RECEIVED, SEND_FAILED

### Community 21 - "ChatView"
Cohesion: 0.07
Nodes (8): Focus, ChatView, ConfirmDialog, Dialog, Keys, CHATS, HISTORY, INPUT

### Community 33 - ".width"
Cohesion: 0.12
Nodes (12): Layout, Cells, Bubbles, Row, Segment, BubblesTest, HintsTest, TerminalTest (+4 more)

### Community 77 - "BeaconSearchTest"
Cohesion: 0.14
Nodes (5): Scan, LanAddresses, LanAddress, BeaconSearchTest, mDNS + broadcast одновременно; sweep после 1,5 с без результата; foundBy mdns/probe/sweep

### Community 32 - "ClientStore"
Cohesion: 0.06
Nodes (22): Settings, ClientStore, AccountsFile, LegacyServer, LegacySession, LegacySettings, Profile, SavedAccount (+14 more)

### Community 124 - "Listener"
Cohesion: 0.17
Nodes (8): State, Listener, CLOSED, CONNECTING, OFFLINE, ONLINE, SIGNED_OUT, Клиент: Messenger — один рабочий поток, снимки и Listener; сначала WebSocket, потом REST

### Community 28 - "JsonCodec"
Cohesion: 0.16
Nodes (11): JsonCodec, TransportImplementation, ChatConnectionTest, IgnoringListener, GoldenCodecInstrumentedTest, IgnoringListener, IgnoringListener, IgnoringListener (+3 more)

### Community 12 - "GoldenFilesTest.java"
Cohesion: 0.06
Nodes (29): Envelope, AuthResponse, ChatMessagePayload, ServerInfo, CreateChatRequest, ChatSummary, ChatUpdatedPayload, UserUpdatedPayload (+21 more)

### Community 87 - "BeaconCodec"
Cohesion: 0.29
Nodes (5): BeaconCodec, Probe, Reply, BeaconCodecTest, Маяк: JOINT1 + UTF-8 JSON, probe ≤512 байт / here ≤1024, nonce 16 hex, порт TCP 27346 по умолчанию

### Community 10 - "Canvas"
Cohesion: 0.10
Nodes (5): Paint, Canvas, Toast, Area, StartScreen

### Community 65 - "VirtualScreen"
Cohesion: 0.12
Nodes (3): VirtualScreen, Position, ScreenClientTest на виртуальном терминале 110×32: PASS после двух исправлений теста

### Community 66 - "ScreenClient"
Cohesion: 0.09
Nodes (3): ScreenClient, View, Words

### Community 16 - "Override"
Cohesion: 0.09
Nodes (5): QuietTerminal, SessionEvents, ModifiedKeys, Handler, OutputStream

### Community 75 - "ServerView"
Cohesion: 0.19
Nodes (4): ServerView, DiscoveryDetails, Entry, ServerProblem

### Community 55 - "LineEditor"
Cohesion: 0.15
Nodes (3): LoginView, LineEditor, LineEditorTest

### Community 9 - "Dialog"
Cohesion: 0.09
Nodes (8): GroupDialog, AccountsView, UserPicker, PeopleDialog, Hint, Демонстрация ролей: People and roles в десктопе → bob guest (read-only) → administrator, Клавиши TUI: Tab, стрелки, Enter, Ctrl+N/G/A/P, F2 язык, F3 аккаунты, F1 справка, Ctrl+L выход, Esc, Полноэкранный TUI: список чатов слева, чат справа, поле ввода, строка клавиш внизу

### Community 62 - "Joint stage 6: полноэкранный терминальный клиент"
Cohesion: 0.09
Nodes (26): HelpDialog, Найдено вручную: эмодзи как ?? (Lanterna 3.1.5 кодирует по одному char) — исправлено, lanSimulation 12/12 и guiTest без дисплея: PASS, Ручная проверка в tmux, два клиента: PASS, TuiProcessTest построчного режима: PASS, 5 сценариев, Коммиты этапа: 0fe485b, d8f84d4, 118fd3d, 2b34e41, d9f64aa, Полноэкранный joint-tui на Lanterna 3.1.5 (слой Screen), Git: feature/chats-and-roles и feature/tui-fullscreen перенесены в master fast-forward, теги stage-5-roles, stage-6-tui (+18 more)

### Community 45 - "ServerProcess"
Cohesion: 0.26
Nodes (3): ServerProcess, TuiProcess, TuiProcessTest

### Community 98 - "org.springframework.context.annotation.Bean"
Cohesion: 0.09
Nodes (12): DatabaseConfig, JointProperties, SecurityConfig, WebSocketConfig, Пароли хранятся как BCrypt-хэши (BCryptPasswordEncoder), Два канала клиента: REST/HTTP (/api/...) и WebSocket (/ws), Первый зарегистрированный — владелец; остальные member или guest при joint.default-role=guest, joint-server start --joint.default-role=guest — новые пользователи гости (только member/guest) (+4 more)

### Community 72 - "TokenService"
Cohesion: 0.08
Nodes (5): BearerTokenFilter, SecurityErrorWriter, TokenService, IssuedToken, POST /api/auth/logout — отзыв токена (204), закрытие WebSocket с кодом 1008

### Community 111 - "Этап 6 (выполнен)"
Cohesion: 0.13
Nodes (11): Terminal, Основа плана: master @ d9f64aa (тег stage-6-tui), сборка проверена 17.11.2026, TUI полноэкранный — ScreenClientTest, tmux, TUI строчный режим (--plain, Windows) — TuiProcessTest, Тексты не управляют терминалом — CellsTest, TerminalTest, Строчный режим печатал escape-последовательности; исправлено Terminal.safe(), Инструмент заменял \uXXXX на сами символы (U+202E в тесте), Эмодзи как ??: Lanterna разбивала суррогатные пары; пишем целые строки UTF-8 (+3 more)

### Community 70 - ".connect()"
Cohesion: 0.18
Nodes (4): Connection, StalledClient, Frame, ConnectionLifecycleTest

### Community 36 - ".get"
Cohesion: 0.07
Nodes (7): Messages, PlainClient, Events, MessagesTest, Events, JointSession, Тексты в messages.properties и messages_ru.properties; MessagesTest сверяет ключи

### Community 48 - ".russianGuestReadsOnlyAndTheScreenFitsItsSize"
Cohesion: 0.12
Nodes (4): BuildInfo, DesktopLauncher, JointServerApplication, BuildInfoTest

### Community 34 - "JointApi"
Cohesion: 0.10
Nodes (5): JointApi, HttpResult, DiscoverySample, java.net.ProxySelector, ChatListener

### Community 83 - "BeaconResponder"
Cohesion: 0.09
Nodes (11): BeaconResponder, RateLimit, MdnsAdvertiser, ServerIdentity, TlsAdvertisement, BeaconResponderTest, Карточка 17.1 реализована: UDP-маяк, UUID, broadcast/sweep, слияние mDNS и порт 27346, Реализованный UDP-маяк: 27346, server-id, строгая валидация и отсутствие доверия к найденному адресу (+3 more)

### Community 80 - "BeaconSearch"
Cohesion: 0.27
Nodes (4): BeaconSearch, Request, Sender, Клиент маяка: временные порты, ступень 2 broadcast ×3, ступень 3 обход частных подсетей ≤512

### Community 51 - "ServerDiscovery"
Cohesion: 0.18
Nodes (6): ServerDiscovery, Accumulator, InterfaceReport, Result, DiscoveredServer, record DiscoveredServer(..., foundBy: mdns/probe/sweep); слияние по serverId

### Community 11 - "ChatConnection.java"
Cohesion: 0.07
Nodes (4): OkHttpTransport, LocalTransport, TransportContractTest, ProtocolException

### Community 59 - "JdkTransport"
Cohesion: 0.05
Nodes (14): Channel, JdkTransport, Channel, ListenerAdapter, WebSocketChannel, Listener, Link, Clock (+6 more)

### Community 18 - "BeaconResponder.java"
Cohesion: 0.06
Nodes (4): DefaultPort, DefaultPortTest, SmallSendBuffer, TlsAdvertisementTest

### Community 108 - "ServerAddress"
Cohesion: 0.11
Nodes (5): Transport, AuthClient, ServerAddress, ServerAddressTest, Первая Android-веха: физический API 30 golden JSON и общий чат USB PASS; emulator connectedCheck не запускался

### Community 50 - "DiscoverySearch"
Cohesion: 0.07
Nodes (19): ControlledDiscovery, Call, DiscoverySearch, ScreenClientTest, Messenger.Listener, Исправление оснастки, Как повторить, Карточка 8.3 — сборка шаблона и подготовка физического Android (+11 more)

### Community 27 - "docs/protocol.md"
Cohesion: 0.06
Nodes (40): ChatConnection, Roles, ErrorCodes, UnknownMessageTypeException, client-core: JointApi.setRole, Messenger.role(), onRoleChanged; пропуск неизвестных типов сообщений, Неизвестный тип WS считался битым сообщением; теперь UnknownMessageTypeException, Обрыв замечается, автопереподключение с досылкой, Правила добавления участника: владелец группы или участник-админ сервера; general/direct — bad_request; повтор ничего не меняет (+32 more)

### Community 79 - "ServerView"
Cohesion: 0.14
Nodes (5): ServerView, Entry, LoginView, Десктоп: localhost:27346 → Connect → регистрация → #general; первый пользователь — владелец, JavaFX-клиент переписан: выбор сервера, вход, список чатов, пузыри, новые окна, joint.css, тёмная тема

### Community 61 - "Joint stage 2: локальная проверка и передача Opus 5.5"
Cohesion: 0.12
Nodes (22): JointTui, Построчный режим joint-tui --plain (автоматически в pipe, скрипте, TERM=dumb, Windows), Этап 2 (выполнен), Результаты в песочнице (eth0 192.0.2.2 + <interface>): JAR и lanSimulation работают, bridge на eth0 — ничего, host network — найден, Резервная ветка backup/pre-stage2-2026-11-15, Проверка clean build: PASS (42 + 15 интеграционных, animal-sniffer API 26), Проверка client-desktop guiTest: PASS (1 JavaFX UI-тест, скриншоты), Установленный joint-server start/status/stop: PASS (+14 more)

### Community 22 - "ClientConnection"
Cohesion: 0.12
Nodes (4): ClientConnection, Outgoing, ClientConnectionTest, Сервер: ChatService под synchronized сохраняет и раскладывает по очередям; ClientConnection — очередь 500 и свой поток

### Community 94 - "AuthService"
Cohesion: 0.15
Nodes (4): AuthService, UserRepository, StoredUser, Правила имени (3–32 символа, A-Z a-z цифры . _ -, уникально без учёта регистра) и пароля (8+ символов, ≤72 байт UTF-8)

### Community 25 - "ChatService"
Cohesion: 0.10
Nodes (7): ChatRepository, Chat, Member, ChatService, PostResult, ChatException, Пагинация истории: limit 1–200 (50), before — назад (новейшие), after — догон без пропусков

### Community 5 - "ServerAddress"
Cohesion: 0.08
Nodes (4): TransportTestSupport, BeaconIntegrationTest, ExternalTlsIntegrationTest, ExternalTlsIntegrationTest: HTTPS/WSS/UTF-8, discovery TLS, неизвестный сертификат и неверный SAN

### Community 64 - "Ui"
Cohesion: 0.12
Nodes (4): Ui, StartScreen, Background, StringConverter<>

### Community 30 - "ChatView"
Cohesion: 0.10
Nodes (5): ChatView, MessageCell, Row, EarlierMessagesTest, 9.2: DesktopUiTest проверяет rail/bottom <640 px, скрытые boards, RU/EN accessible labels, сохранение draft и guest; Monocle и loopback

### Community 23 - "MainView"
Cohesion: 0.10
Nodes (9): UserSheet, Purpose, UserCell, MainView, ChatCell, Exit, ADD_MEMBER, NEW_CHAT (+1 more)

### Community 20 - "MainView.java"
Cohesion: 0.08
Nodes (5): PeopleSheet, AccountsView, SettingsSheet, ClientTransports, shell/MainView — жизненный цикл; chat/ChatView и UserSheet; people/PeopleSheet; settings/SettingsSheet; общие визуальные утилиты в корне

### Community 8 - "AuthService"
Cohesion: 0.07
Nodes (21): ConnectionRegistry, ChatController, UserService, UserController, ServerInfoController, AuthController, User, Демонстрация и границы проверки (+13 more)

### Community 26 - "DesktopUiTest"
Cohesion: 0.17
Nodes (3): JointDesktopApp, DesktopUiTest, Найденные дефекты и проверка отказов

### Community 29 - "org.junit.jupiter.api.Test"
Cohesion: 0.11
Nodes (3): ModifiedKeysTest, RolesTest, ChatApiTest

### Community 42 - "Отчёт 7.4b: досылка после обрыва, историческая итерация 0.17.6+124.3e79e1e"
Cohesion: 0.10
Nodes (30): MessengerTest, Версия и границы, Демонстрация и следующие шаги, Карточка 7.4b — досылка после обрыва, Независимое ревью, Проверки, 7.4b — Выполнена: досылка после обрыва, очередь в памяти, Повтор после потерянного ack возвращает исходное сообщение (7.4) (+22 more)

### Community 97 - ".register"
Cohesion: 0.17
Nodes (4): MigrationTest, AuthApiTest, MigrationTest: сохранение аккаунтов, чатов и сообщений при миграции схем 1–3, Новые тесты: ChatApiTest, ChatPermissionTest, MigrationTest, MessengerIntegrationTest, ClientStoreTest, MessagesTest; guiTest без дисплея (Monocle)

### Community 119 - "SlowReceiverTest"
Cohesion: 0.16
Nodes (7): SlowReceiverTest, RestartPersistenceTest, RoleConfigurationTest, Проверки, Проверка «тесты прав умеют падать»: 7 из 7 отключённых проверок роли пойманы, Уровень 3. Integration: ./gradlew integrationTest — реальный сервер, процессы и виртуальный TUI (несколько минут), Медленный клиент: отдельная очередь из 500 кадров, код 4500 при переполнении

### Community 88 - "ServerDiscoveryTest"
Cohesion: 0.38
Nodes (5): ServerDiscoveryTest, Уровень4 mdnsTest проверяет same-host multicast; двуххостовый WFP диагноз подтверждён отдельно, ./gradlew :client-core:mdnsTest: реклама фейкового сервера и поиск на всех интерфейсах, ServerDiscoveryTest при JOINT_MDNS_TEST=1: ошибка, два запуска, mdnsTest: PASS внутри сетевого пространства имён агента; на хосте не запускался

### Community 43 - "RecordingListener"
Cohesion: 0.15
Nodes (3): ChatIntegrationTest, ChatPermissionTest, RecordingListener

### Community 52 - "MessengerIntegrationTest"
Cohesion: 0.19
Nodes (3): MessengerIntegrationTest, FlakyNetwork, Messenger.Listener

### Community 71 - "RestErrorHandler"
Cohesion: 0.10
Nodes (9): RestErrorHandlerTest, RestErrorHandler, AuthException, JointException, Демонстрация, Карточка 7.3. Возможности сервера и общее исключение, Проверки, Сделано (+1 more)

### Community 114 - "ConnectionProblem"
Cohesion: 0.22
Nodes (9): ConnectionProblem, CLOSED, CONNECTION_LOST, NO_ANSWER, REJECTED, SERVER_ERROR, SERVER_STOPPED, UNREACHABLE (+1 more)

### Community 113 - "ChatMessagePayload"
Cohesion: 0.18
Nodes (3): Disconnect, Переподключение: тот же токен, список чатов заново, messages?after= до неполной страницы; задержки 1,2,5,10, затем 30 с, Проверка потери связи: joint-server stop → «нет связи», красная строка с Ctrl+R; после start переподключение за полминуты без дублей

### Community 95 - "Logo"
Cohesion: 0.33
Nodes (3): Logo, Брендинг GUI и TUI: joint-icon.png, joint-logo.jpg, PNG 256, ASCII-логотип, Терминальный клиент: новые команды /chats /open /dm /group /add /users /older /lang /logout; построчный режим

### Community 104 - "GitOutput"
Cohesion: 0.18
Nodes (3): GitOutput, Params, git()

### Community 46 - "Отчёт 9.2: навигация и разбиение десктопа, 0.17.6+126.df38ab2"
Cohesion: 0.08
Nodes (24): Границы и демонстрация, Графы, ссылки и инструкция агентам, Карточка 9.2 — навигация и разбиение десктопа, Проверки, Сделано, Снимки и независимое ревью, Установлены три программы 0.17.6+126.df38ab2; документы и граф коммитятся отдельно от runtime, Итого build + отдельный GUI: 262 случая, 0 failures/errors, 7 SKIP; отдельный guiTest 10/10 без SKIP (+16 more)

### Community 41 - "project-map.py"
Cohesion: 0.07
Nodes (24): check(), issues(), self_test(), export(), gradle_product(), product_file(), card_info(), card_table() (+16 more)

### Community 115 - "Сетевые сценарии Joint: опыт двух ПК и матрица 17.6"
Cohesion: 0.22
Nodes (9): Диагноз mDNS, Диагноз Schannel, Изоляция и доказательства, Матрица в изолированных network namespaces, Очистка и откат, Повторить, Сборки и границы приёмки, Сетевые сценарии Joint: опыт двух ПК и матрица 17.6 (+1 more)

### Community 118 - "Прямой LAN и внешний TLS: Arch / Windows 11"
Cohesion: 0.25
Nodes (6): LAN-стенд с внешним CA, Артефакты и завершение, Изоляция и изменения, Нежелательное изменение при исходной проверке, Проверки, Прямой LAN и внешний TLS: Arch / Windows 11

### Community 121 - "Закреплённые зависимости и проверка разрешения 2 декабря 2026"
Cohesion: 0.29
Nodes (6): Зависимости и проверка разрешения, JUnit, AssertJ, Monocle и test fixtures находятся только в dev; runtime-код между ветками одинаков, 69 уникальных разрешённых Maven coordinates всех runtime: OSV querybatch без совпадающих advisory; constraints исключены, runtimeClasspath server/desktop/TUI/client-core/protocol PASS; серверные транзитивные версии управляются Spring Boot BOM, Runtime-версии не менялись; версия приложения 0.17.6, прямые версии в Gradle catalog и wrapper, Закреплённые зависимости и проверка разрешения 2 декабря 2026

### Community 125 - "joint-server.sh script"
Cohesion: 0.60
Nodes (5): check_discovery(), prepare_server_args(), print_addresses(), running_pid(), joint-server.sh script

### Community 126 - "qodana.yaml"
Cohesion: 0.33
Nodes (5): linter, profile, name, projectJDK, version

### Community 127 - "discovery-matrix.sh"
Cohesion: 0.53
Nodes (4): machine(), run(), discovery-matrix.sh script, wait_for()

### Community 13 - "Живая карта проекта: статусы из реестра, план этапов 7–17 и связи решений/контрактов"
Cohesion: 0.04
Nodes (80): Реестр выполнения карточек, Обновление графа после каждого задания, 10.1 — Ждёт 9.4: сервер и протокол досок; 9.2 готова, 17.1 — Выполнена: поиск и опыт, 17.2 — Выполнена: поиск и опыт, 17.6 — Частично: 60 измерений доступных методов PASS, приглашения SKIP до 17.4, 8.3 — FAIL исходной конфигурации: core1.19.1 требует compileSdk37 вместо36.1; minSdk33 исключает Android11, 9.1 — Выполнена: тема и оформление (+72 more)

### Community 130 - "mdns-host-check.sh script"
Cohesion: 0.83
Nodes (3): run(), section(), mdns-host-check.sh script

### Community 128 - "Карточка 17.1 — маяк и три ступени поиска"
Cohesion: 0.19
Nodes (9): Карточка 17.1 — маяк и три ступени поиска, Независимое ревью, Отступления и ограничения, Проверки, Сделано, Границы и демонстрация, Проверки, Сделано (+1 more)

### Community 58 - "with"
Cohesion: 0.07
Nodes (27): QODANA_TOKEN, jobs, qodana, name, on, pull_request, push, workflow_dispatch (+19 more)

### Community 68 - "with"
Cohesion: 0.08
Nodes (23): name, runs-on, steps, strategy, jobs, build, os, name (+15 more)

### Community 84 - "joint"
Cohesion: 0.11
Nodes (17): name, default-property-inclusion, joint, data-dir, default-role, mdns-enabled, server-name, javax.jmdns (+9 more)

### Community 85 - "users"
Cohesion: 0.19
Nodes (14): auth_tokens, idx_auth_tokens_user, idx_messages_room, messages, rooms, users, chat_members, chats (+6 more)

### Community 90 - "lan-sim.sh"
Cohesion: 0.25
Nodes (13): fail(), JAVA_TOOL_OPTIONS, new_machine(), ok(), run_on(), lan-sim.sh script, start_client(), start_on() (+5 more)

### Community 92 - "🗺️ Карта проекта Joint"
Cohesion: 0.13
Nodes (15): 🧩 Архитектура: модули сейчас и цель, 📚 Документы: что читать и в каком порядке, 🛣️ Дорога: этапы 7–17, 🛡️ Инварианты, 🕸️ Как спросить граф, 🧱 Какие модули трогает каждый этап, 📅 Календарь, 🗺️ Карта проекта Joint (+7 more)

### Community 6 - "Контракты: база, REST, WebSocket (docs/plan/contracts.md)"
Cohesion: 0.04
Nodes (88): 17.4 — Ждёт 14.1 и 11: приглашения и заявки не реализованы, «Первый зарегистрировавшийся — владелец» только для разработки, с предупреждением, Карточка 14.1 Настройки в базе, режимы регистрации, приглашения, журнал (P0, сложность высокая, риск высокий), Карточка 14.2 Мастер первого запуска (P0, сложность средняя, риск средний), Карточка 17.4 Приглашения и заявки (P0, сложность высокая, риск высокий), Карточка 17.4b Второе устройство по QR (P1, сложность средняя, риск высокий), Мастер первого запуска в JAR (терминал, EN/RU), Кто может регистрироваться: закрытая/по приглашению; владелец из мастера (+80 more)

### Community 3 - "Подводные камни (docs/plan/pitfalls.md)"
Cohesion: 0.06
Nodes (78): 7.1 — Выполнена, Карточка 12.1 Сервер и client-core: профили, контакты, поиск (P1, сложность средняя, риск средний), Текущее устройство: Gradle multi-project, общий Java 17, граница Transport, Текущее устройство модулей (коммит d9f64aa), T4: Тест читает настоящую сессию из ~/.config/joint, T7: Токен или пароль в журнале, toString, снимке, Границы модулей и платформы, client-jvm (+70 more)

### Community 2 - "Этапы и карточки задач (docs/plan/stages.md)"
Cohesion: 0.05
Nodes (74): 7.2 — Выполнена, 7.3 — Выполнена, 7.4 — Выполнена, 7.6 — Выполнена, Миграция V9 — вложения, Этап 17 выполняется частями: поиск после фундамента, адрес после TLS, приглашения с этапом 14, Карточка 14.3 Контейнер packaging/docker (P0, сложность низкая, риск средний), Карточка 14.5 Диагностика ConnectionDiagnostics (P0, сложность средняя, риск низкий) (+66 more)

### Community 4 - "AGENTS.md: контекст для агента"
Cohesion: 0.04
Nodes (36): 7.5 — Выполнена, Чтение .properties как UTF-8 через Properties.load(Reader), без ResourceBundle.Control, Карточка 7.5 Модуль client-texts (P0, сложность низкая, риск низкий), L25: Среда Java из jpackage/jlink урезана и не запускает сервер, A11: ResourceBundle на Android читает .properties не как UTF-8 [знание], Карточка 16.5 Установщики jpackage (P1), client-android в общей сборке при SDK: minSdk 26, общий чат на A50/API 30 через USB; оригинальный шаблон сохранён, Публичные master: продукт, сборка/установка и README; dev также тесты, документация, карточки, граф и инструменты (+28 more)

### Community 0 - "Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)"
Cohesion: 0.04
Nodes (59): 8.1 — реализована, D8 PASS; независимое ревью пройдено, default JDK до 8.2, Инварианты I1–I11: серверные права, идемпотентность, платформенная независимость, безопасная сеть, SDK-free build и RU/EN, D8: транспорт принимает SocketFactory и разрешение имён (Android Wi-Fi без интернета, L10), D12: для socks5 имя узла передаётся прокси неразрешённым (.onion), Поправки к прежним решениям (17.11.2026): D8, D11, D12, D13, D14, Сообщения несут author, сервер добавляет authorName; аватар — цвет и инициалы; контакты, Ответ маяка — подсказка, не доверие: доверие даёт только отпечаток, Клиентское правило: version ≤ известной — игнор, +1 — применить, иначе перечитать (+51 more)

### Community 39 - "План работ Joint: как им пользоваться (docs/plan/README.md)"
Cohesion: 0.11
Nodes (26): Источники: владелец → contracts/architecture → карточка → прежние документы; фактическое состояние по коду и отчётам, Калибровка моделей на карточке 7.1 в отдельных ветках, Форма отчёта по карточке (сделано, проверки PASS/FAIL/SKIP, мутационная проверка, отступления, не проверено), Чистота: нет посторонних файлов, секретов в журналах, процессов, Логика в client-core, интерфейс тонкий, Проверка: пути, поля, коды ошибок, лимиты буквально как в contracts.md, Отчёт честен: каждое PASS подтверждено выводом, Миграция новая, с тестом обновления старой базы; применённые не тронуты (+18 more)

### Community 1 - "Подключение без настройки (docs/plan/connectivity.md)"
Cohesion: 0.04
Nodes (77): Физический mDNS PASS с временными WFP исключениями; reverse broadcast восстановлен временным Defender permit, Один сервер на каталог данных (блокировка файла); в интерфейсе — «пространство», Этап 17 своих миграций не добавляет (server-id — файл, заявки в V8), L3: Несколько сокетов на одном UDP-порту: личный пакет получает один [знание], Карточка 17.10 Перенос пространства (P1, сложность средняя, риск высокий), Карточка 17.5 Пространство в один щелчок (P0, сложность высокая, риск высокий), InviteLink (планируется), LocalHost и LocalHostTest (планируется) (+69 more)

### Community 19 - "docs/mdns-docker-check.md"
Cohesion: 0.08
Nodes (20): WebSocket heartbeat: клиент 15/10 с, сервер 30/60 с, Уровень 5. Симуляция LAN: ./gradlew lanSimulation — 3 машины в netns, без root (~85 с), Исторический same-host mdnsTest не повторён везде; физический Windows WFP drop локализован и устранён временным исключением, Запасной путь 1: ручной адрес host[:port] (реализован), Блокирует multicast: файрвол — разрешить UDP 5353 и TCP 27346 (Windows private network, firewalld, ufw), Блокирует: разные подсети/VLAN — multicast не маршрутизируется, Блокирует: VPN на одной из машин может перехватывать трафик, Блокирует: изоляция клиентов Wi-Fi (гостевые и университетские сети) — помогает только ручной адрес (+12 more)

### Community 7 - "План ВКР v2: автономная система для команд разработчиков"
Cohesion: 0.04
Nodes (74): U8: Текст другого пользователя управляет терминалом [было], Карточка 10.4 Доски в терминале (P1, сложность средняя, риск низкий), client-tui, Модули: protocol, server, client-core, client-desktop, client-tui, client-android, Планируемая проверка этапа 11: WSS с pinning, подмена сертификата отклоняется, Android assemble/unit/golden API 30/общий чат USB PASS; API 26 emulator и direct LAN не подтверждены, 6. Замеры для ВКР: развёртывание, клиенты, задержка, память, права, подмена сертификата, Эксперименты: развёртывание, число клиентов, задержка, память, права, подмена TLS (+66 more)

### Community 47 - "Joint stage 4: чаты, личные диалоги, группы"
Cohesion: 0.07
Nodes (33): Виды чатов: general (все, ровно один), direct (ровно двое, один на пару), group (создатель-владелец + добавленные), Тестовые процессы без лимита heap; -Xmx96m / -Xmx256m, Логотип JPEG был белым квадратом; joint-logo-512.png с прозрачностью, TUI объявлял свой же новый чат как «New chat», Класс стиля sheet давал тень всем строкам списков, Устаревший счётчик участников общего чата; сервер шлёт chat.updated, Список по активности, непрочитанные, история страницами, Общий чат, личные чаты, группы — ChatApiTest, ChatIntegrationTest (+25 more)

### Community 15 - "Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)"
Cohesion: 0.09
Nodes (42): Общие модули — только Android API 26 (animal-sniffer), mDNS PASS в namespace-матрице и физическом Arch/Windows с временными WFP исключениями, Наблюдение: <interface> — хостовый конец namespace агента, не часть Joint, Выход отзывает токен и закрывает WebSocket, Гости читают общий чат, не пишут, не видят пользователей, Черновик правил позволял гостю управлять группой; исправлено в Roles.canManageGroup, Ошибка теста: кнопка в скрытом контейнере считалась видимой, JavaFX с class path: предупреждение «Unsupported JavaFX configuration» (+34 more)

### Community 40 - "docs/testing.md"
Cohesion: 0.10
Nodes (20): Таблица прав: кто что может (отказ — forbidden и ничего не меняется), Полный поиск 6–8 с; --probe адрес[:порт] использует UDP-порт маяка; VPN/public/CGNAT sweep исключён, ChatPermissionTest: эксперимент «доступ без прав» — код ошибки и неизменность БД, Симуляция LAN в своих user/net/PID namespaces — при завершении ядро всё убирает, Требования: util-linux, iproute2, непривилегированные user namespaces (linux-hardened их отключает), scripts/lan-sim.sh: server 10.77.0.1, alice 10.77.0.2, bob 10.77.0.3 на мосту br0, Уровень 6. UI: ./gradlew :client-desktop:guiTest — JavaFX без дисплея (Monocle), -Pjoint.gui.display для окон; скриншоты, Измерения нагрузки и задержки доставки для ВКР не автоматизированы (+12 more)

### Community 37 - "Сетевые сценарии: две физические машины, WFP/CRL и матрица17.6"
Cohesion: 0.06
Nodes (35): Windows stop: nonmutating exclusive-openDB/WAL/SHM до5с после process exit, Матрица 17.6: 6 условий × 10 поисков, positive/negative PASS; явный URL отдельно, приглашения SKIP до 17.4, 2d036a8: testfixture stop ждёт exclusive-openDB/WAL/SHM до5с;новая immediate rename/delete регрессия, Оба CLEANUP_DONE: собственные процессы, временные nft/WFP/Defender-разрешения и захваты удалены, SSH/SCP в обе стороны и проверка SHA-256 переданного файла PASS, Прямой физический Arch Wi-Fi ↔ Windows Ethernet при включённом VPN; SSH только управление, ICMP Arch→Windows FAIL2/0 отдельно от рабочих TCP/HTTPS/WSS/UDP, Контрольные хеши подтвердили сохранение основного JAR и firewall-конфига (+27 more)

### Community 93 - "Ранний опыт ДО разрешения firewall: Windows unit/headless и SSH PASS, прямой LAN тогда закрыт фильтром"
Cohesion: 0.19
Nodes (12): Windows TUI — строчный, WSL — полный экран; реальный Windows/Arch direct LAN HTTPS/WSS, UTF-8 и история PASS, Windows11: оба installDist/unit/headless GUI PASS; полный build/integrationTest и CI ещё не проверены, Физический Windows/Arch: real TUI/JavaFX HTTPS/WSS чаты/UTF8/история/reconnect PASS; mDNS и reverse broadcast с временными разрешениями, Windows11Home26100/JDK21.0.4: полный build+headlessGUI2d036a8 PASS259/9SKIP;3be1ec8 версия+регрессия PASS, Артефакты локальны; тестовые процессы остановлены, сервер владельца сохранён; 17.6 остаётся открыта, QA: 17-2-several-live.png содержит пустой список при прошедших проверках элементов, Реальные plain TUI Windows/Arch через SSH: общий/личный/групповой чат, UTF-8 и сессия/история PASS, Один Arch-координатор через SSH/SCP запускает Windows unit.cmd/gui.cmd и читает результаты (+4 more)

### Community 133 - "Сетевые сценарии: две физические машины, WFP/CRL и матрица17.6"
Cohesion: 0.67
Nodes (3): Итерация0.17.6 установлена подотдельными XDG roots,работающий сервер не перезаписан, Arch iteration-build --gui PASS259/7SKIP;0.17.6+120.3be1ec8 установлена в отдельных XDG roots, Базаab95cb6;фикс2d036a8;матрицаad0aed4;версия3be1ec8;отдельнаяустановка0.17.6+120.3be1ec8

### Community 38 - "README Joint"
Cohesion: 0.06
Nodes (23): Точка входа после перерыва: проверенная сводка, доказательства и открытые зависимости, Публичный README: серверные роли; первый аккаунт владелец, новые аккаунты участники [stable alias: readme_bcrypt_токены], Обнаружение: mDNS, UDP broadcast и ограниченный private-subnet sweep; ручной адрес доступен, Поиск mDNS/broadcast/ограниченный private-subnet sweep; ручной адрес доступен, Опциональный внешний TLS: server.ssl.*, Java truststore, проверка CA/SAN; по умолчанию HTTP/WS, mDNS, broadcast и ограниченный sweep с ручным вводом фактического адреса, Публикационная граница: master содержит приложение, сборку, упакованную графику и README, Отдельный профиль тестового клиента; данные сервера отделены от файлов приложения [stable alias: readme_бэкап_перед_миграцией] (+15 more)

### Community 56 - "docs/quickstart-linux.md"
Cohesion: 0.08
Nodes (24): Discovery check и отчёт discovery-check.txt: ручные адреса localhost:27346 и LAN-IP, Проблема: нет сервера в списке — ручной адрес; --discover и scripts/mdns-host-check.sh, ./gradlew buildAndInstall: сборка, все тесты, установка, Язык системы, настройки: язык, тёмная тема, переключение аккаунта и выход; закрытие окна сохраняет сессию, Пути установки: ~/.local/share/joint/app, ~/.local/bin (joint, joint-tui, joint-server), меню, иконка, server-data, server.log (уважает XDG_*), Требование: JDK 21 (sudo pacman -S jdk21-openjdk) — единственный шаг с root; Joint ставится только для пользователя, Второй пользователь: JOINT_CONFIG_DIR=$HOME/.config/joint-bob joint-tui localhost:27346, joint-server run или пункт меню Joint Server (local) — сервер в своём окне (+16 more)

### Community 57 - "Joint stage 5: роли сервера (владелец, администратор, участник, гость)"
Cohesion: 0.11
Nodes (22): guiTest без дисплея: PASS, 2 сценария, 15 снимков, lanSimulation: PASS, 12 из 12, MigrationTest: схемы 1 и 2 обновляются до 3 — PASS, RolePermissionTest.whoMayGiveWhichRole: 64 сочетания, разрешены ровно 13 — PASS, JavaFX: роль под именем, окно «Люди и роли», у гостя скрыты кнопки и отключён ввод в общем чате, DesktopUiTest: FAIL из-за ошибки теста (кнопка в скрытом контейнере), затем PASS, Git: ничего не закоммичено, сервер и данные пользователя не затрагивались, Ограничение: нельзя выйти из группы, удалить участника, переименовать группу (+14 more)

### Community 63 - "Joint: проверка проекта и задание на доработку"
Cohesion: 0.14
Nodes (17): Этап 1 (выполнен), clean build: успешно, 30 задач, пять модулей, test javadoc: успешно, много предупреждений о недостающих описаниях, Запуск серверного JAR: регистрация 201, вход 200, client-tui installDist и запуск TUI: успешно, неверный адрес отклонён, P2. Медленный получатель может задерживать всю комнату (один монитор в ChatService), P2. Ошибочный ответ WebSocket при входе приводит к ожиданию тайм-аута 10 с, P3. Адрес host: принимается как порт по умолчанию 8080 (+9 more)

### Community 67 - "Приёмка Joint 0.17.2: прямой Arch/Windows LAN, внешний TLS и пределы опыта"
Cohesion: 0.08
Nodes (26): Физический Windows/Arch LAN: HTTPS/WSS, кириллица, история, JavaFX и reconnect PASS; mDNS FAIL, broadcast PASS, Внешний CA уже поддержан; автоматические сертификаты, pinning/downgrade и UI остаются этапом 11, Внешний TLS и discovery metadata поддерживаются; полный этап 11 остаётся открыт, VirtualScreen использует изолированный discovery и не выбирает настоящий LAN-сервер, Обычный UDP broadcast probe автоматически находит оба сервера, включая HTTPS-стенд; около 6.8с, FAIL изоляции: UI-тест создал carol у владельца; тест исправлен, отдельная очистка записи подтверждена, По итогам опыта: стенд27446/клиенты остановлены; owner27346 и Amnezia сохранены; часть peer-правил постоянная, Arch передал код98104de bundle; Windows прочитал патч без правок и не сообщил блокирующих замечаний; master/push нет (+18 more)

### Community 82 - "Joint stage 3: локальная проверка и передача Opus 5.5"
Cohesion: 0.18
Nodes (15): Этап 3 (выполнен), Резервная ветка backup/pre-stage3-2026-11-15 и снимок незакоммиченной работы, buildAndInstall: PASS, guiTest: PASS, брендинг сохранился, lanSimulation: PASS, 10 из 10, client-core mdnsTest: FAIL (ожидаемый локальный сбой), joint-server start на 8080: FAIL — порт занят сервером пользователя, joint-server на 18080 с временной базой: PASS, ручной адрес напечатан (+7 more)

### Community 89 - "LAN-стенд Joint 0.17.2 с внешним CA: инструкция, границы и демонстрация"
Cohesion: 0.15
Nodes (12): Дополнительный HTTPS/WSS-стенд с администраторским сертификатом и отдельным truststore, Сертификаты: SAN физического IP,serverAuth,SKI/AKI;CA-ключ наArch,каждый сервер хранит свой ключ и передаёт толькоCSR, Клиенты используют отдельный Java truststore и JOINT_CONFIG_DIR без глобального импорта CA, LAN-стенд Joint 0.17.2 с внешним CA: инструкция, границы и демонстрация, Администратор задаёт PKCS12, цепочку, пароль и key-alias через server.ssl.*, Тестовый сервер запускается из неизменяемого JAR, остановка ожидает WebSocket/mDNS cleanup, Firewall ограничен физическим интерфейсом, адресом peer и портами; WAN/VPN не открывается, Для Schannel проверен CDP сдоступной CRL;безCDP контрольный exit60,проверки не отключать (+4 more)

## Knowledge Gaps
- **276 isolated node(s):** `ACK`, `AUTH`, `CHAT_MESSAGE`, `CHAT_UPDATED`, `ERROR` (+271 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 809 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **61 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Messenger` connect `Messenger` to `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)`, `Этапы и карточки задач (docs/plan/stages.md)`, `Подводные камни (docs/plan/pitfalls.md)`, `Dialog`, `ChatConnection.java`, `Живая карта проекта: статусы из реестра, план этапов 7–17 и связи решений/контрактов`, `client-core`, `list`, `MainView`, `ScreenClient.java`, `ChatService`, `docs/protocol.md`, `ClientStore`, `JointApi`, `client-android`, `.get`, `Отчёт 7.4b: досылка после обрыва, историческая итерация 0.17.6+124.3e79e1e`, `Отчёт 9.2: навигация и разбиение десктопа, 0.17.6+126.df38ab2`, `Joint stage 4: чаты, личные диалоги, группы`, `MessengerIntegrationTest`, `Joint stage 6: полноэкранный терминальный клиент`, `ScreenClient`, `RestErrorHandler`, `.openDirect`, `.submit`, `ServerAddress`, `ChatMessagePayload`, `Listener`?**
  _High betweenness centrality (0.077) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `Подводные камни (docs/plan/pitfalls.md)` (e.g. with `Ручная проверка в tmux, два клиента: PASS` and `Отдельный GRADLE_USER_HOME агента: кэш хоста заблокирован другим процессом Gradle`) actually correct?**
  _`Подводные камни (docs/plan/pitfalls.md)` has 4 INFERRED edges - model-reasoned connections that need verification._
- **What connects `ACK`, `AUTH`, `CHAT_MESSAGE` to the rest of the system?**
  _276 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `list` be split into smaller, more focused modules?**
  _Cohesion score 0.07486338797814207 - nodes in this community are weakly interconnected._
- **Why does `Живая карта проекта: статусы из реестра, план этапов 7–17 и связи решений/контрактов` connect `Живая карта проекта: статусы из реестра, план этапов 7–17 и связи решений/контрактов` to `Архитектура Joint: что есть, к чему идём, принятые решения (docs/plan/architecture.md)`, `Подключение без настройки (docs/plan/connectivity.md)`, `Этапы и карточки задач (docs/plan/stages.md)`, `client-android`, `Подводные камни (docs/plan/pitfalls.md)`, `AGENTS.md: контекст для агента`, `README Joint`, `План ВКР v2: автономная система для команд разработчиков`, `План работ Joint: как им пользоваться (docs/plan/README.md)`, `Контракты: база, REST, WebSocket (docs/plan/contracts.md)`, `docs/testing.md`, `Отчёт 7.4b: досылка после обрыва, историческая итерация 0.17.6+124.3e79e1e`, `Отчёт 9.2: навигация и разбиение десктопа, 0.17.6+126.df38ab2`, `Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)`, `client-core`, `docs/quickstart-linux.md`, `docs/protocol.md`, `🗺️ Карта проекта Joint`?**
  _High betweenness centrality (0.071) - this node is a cross-community bridge._
- **Should `client-android` be split into smaller, more focused modules?**
  _Cohesion score 0.02199528672427337 - nodes in this community are weakly interconnected._
- **Why does `Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)` connect `Статус Joint: фундамент, поиск и опыт17.6 (декабрь2026)` to `Подключение без настройки (docs/plan/connectivity.md)`, `Этапы и карточки задач (docs/plan/stages.md)`, `Подводные камни (docs/plan/pitfalls.md)`, `AGENTS.md: контекст для агента`, `План ВКР v2: автономная система для команд разработчиков`, `Живая карта проекта: статусы из реестра, план этапов 7–17 и связи решений/контрактов`, `client-core`, `docs/mdns-docker-check.md`, `docs/protocol.md`, `Сетевые сценарии: две физические машины, WFP/CRL и матрица17.6`, `docs/testing.md`, `Отчёт 7.4b: досылка после обрыва, историческая итерация 0.17.6+124.3e79e1e`, `Joint stage 4: чаты, личные диалоги, группы`, `Joint stage 5: роли сервера (владелец, администратор, участник, гость)`, `Joint stage 2: локальная проверка и передача Opus 5.5`, `Joint: проверка проекта и задание на доработку`, `Joint stage 3: локальная проверка и передача Opus 5.5`, `BeaconResponder`, `ServerDiscoveryTest`, `Ранний опыт ДО разрешения firewall: Windows unit/headless и SSH PASS, прямой LAN тогда закрыт фильтром`, `Этап 6 (выполнен)`?**
  _High betweenness centrality (0.048) - this node is a cross-community bridge._