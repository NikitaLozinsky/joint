# Карточка 10.3 — Доски в десктопе, 30 декабря 2026

Рабочее дерево на базе ветки `feature/10-2-board-store` (коммит-база `1e6357c`, без коммита/push и без изменения сторонних файлов).
[Карточка](../../../tasks/10/10.3.md) · [Контракт C4](../../plan/contracts.md#c4-доски-этап-10-миграция-v5) · [Проверки](../../testing.md).

## Сделано

- **Пакет `org.milk13.joint.client.desktop.boards`**:
  - [BoardsView.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/boards/BoardsView.java): список досок слева с фильтром по чату (`#boardChatFilter`), кнопкой создания (`#newBoard`) и счётчиками `done/total`; справа — шапка доски (`#boardTitle`, `#boardProgress`, `#boardsBack` в узком окне, `#boardReadOnly` для гостя, `#addColumn`/`#renameBoard`/`#deleteBoard` для управляющих), горизонтально прокручиваемые колонки (`#boardColumnsScroll`) со счётчиками и меню колонки (`columnMenu-<id>`: изменить, сдвинуть влево/вправо, удалить), карточки с описанием, исполнителем, drag-and-drop переносом (`joint-card:<id>`) и меню карточки (`cardMenu-<id>`: изменить, в колонку…, выше, ниже, удалить). Отрисовка строится целиком из свежего неизменяемого снимка `BoardStore` без локального кэша позиций.
  - [BoardSheet.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/boards/BoardSheet.java): создание и переименование доски с выбором управляемого чата и шаблона (`kanban`, `scrum`, `waterfall`, `empty`); локализованные названия колонок шаблона берутся из ресурсов (`board.template.col.*`) и передаются в `CreateBoardRequest.columns()`.
  - [ColumnSheet.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/boards/ColumnSheet.java): создание и редактирование колонки (название и признак `done`).
  - [CardSheet.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/boards/CardSheet.java): создание, редактирование и удаление карточки (заголовок, описание, исполнитель из участников чата); для гостя открывается в режиме только чтения без кнопок сохранения/удаления.
- **Навигация и интеграция**:
  - [MainView.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/shell/MainView.java): включена кнопка `#navBoards` при наличии `Features.BOARDS`, добавлено переключение разделов `CHATS` / `BOARDS` с подсветкой `.joint-nav-active`, подписка на `onBoardsChanged` / `onBoardChanged`, сохранение открытой доски при смене языка и адаптивный узкий режим `< 640 px`.
  - [joint.css](../../../client-desktop/src/main/resources/org/milk13/joint/client/desktop/joint.css): стили колонок, карточек, подсветки drag-and-drop и меню с префиксом `.joint-` и токенами `-joint-*` (U4).
  - [messages.properties](../../../client-texts/src/main/resources/org/milk13/joint/client/texts/messages.properties) и [messages_ru.properties](../../../client-texts/src/main/resources/org/milk13/joint/client/texts/messages_ru.properties): 66 пар ключей `board.*` на EN и RU (U2).
  - [McpClient.java](../../../client-desktop/src/test/java/org/milk13/joint/client/desktop/McpClient.java) и [scripts/test-joint-mcp.py](../../../scripts/test-joint-mcp.py): поддержка `BoardSummary` в дереве MCP и проверка переключения `#navBoards` ↔ `#navChats`.
- **Автотест и снимки** ([DesktopUiTest.java](../../../client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java)):
  - `boardsCreateCardsMoveViaMenuReceiveRemoteEditsRespectGuestAndSurviveRestart`: два пользователя (`alice` в JavaFX, `bob` через `JointApi`), создание доски, карточки с исполнителями, перенос через меню (`cardMoveUp`, `cardMoveCol`), живое получение удалённой правки и переноса от `bob` без устаревших позиций, тёмная тема + RU, узкое окно 420×520, перезапуск клиента и режим только чтения для гостя.

## Осмотр снимков (U10)

Все 4 снимка в `client-desktop/build/reports/gui-screenshots/` просмотрены визуально:

- `10-3-board-light.png`: светлая тема, подсвеченная иконка «Доски» слева, список досок с фильтром `All chats`, градиентная кнопка `+ New board`, карточка `Sprint 1` (`0/2`); справа — шапка с `0 of 2 done` и кнопками управления, три колонки `To do`, `In progress`, `Done` в ряд с горизонтальной прокруткой, карточки `Design API` (описание + аватар `bob`) и `Write tests` (аватар `alice`), меню `...` и кнопки `+ Add card`.
- `10-3-board-dark-ru.png`: тёмная тема «Obsidian Lavender» и русский язык — «Доски», «+ Новая доска», «Все чаты», «Готово 1 из 2», «+ Добавить колонку», «Переименовать», «Удалить доску», «Карточек нет», «+ Добавить карточку»; карточка `Write tests` в `In progress`, `Design API v2` в `Done`; контрастность и отступы чистые.
- `10-3-board-narrow-ru.png`: узкое окно 420×520 в тёмной теме — навигация внизу с активной иконкой досок, стрелка «Назад» в шапке, три кнопки управления аккуратно перенесены через `FlowPane` без обрезаний, колонки прокручиваются по горизонтали.
- `10-3-board-guest-readonly.png`: окно гостя — показан чип `Read-only mode (guest)`, отсутствуют все кнопки создания/редактирования и меню колонок/карточек, карточки и колонки полностью читаемы.

## Проверки

- `./gradlew build :client-desktop:guiTest :client-desktop:prepareAllMcp --console=plain` → **PASS** (`BUILD SUCCESSFUL in 4m 58s`, 63 задачи, 15/15 GUI-сценариев, 0 ошибок, `animalsnifferMain` и `checkSources` PASS).
- `uv run --no-project --with mcp==1.30.0 python scripts/test-joint-mcp.py` → **PASS** (включая переключение `#navBoards` ↔ `#navChats`).
- `uv run --no-project --with mcp==1.30.0 python scripts/test-joint-client-mcp.py` → **PASS**.
- `python3 scripts/check-publication.py --self-test` → **PASS**.
- `python3 scripts/roadmap.py --write && python3 scripts/roadmap.py` → **PASS** (26/88 карточек, 98/330 подзадач).
- Graphify + `docs/MAP.md`: узлов `6016 → 6116`, семантических `1898 → 1898` (0 висячих рёбер), `graphify explain docs_plan_stages_card_10_3` подтвердил связи `10.3 → отчёт → BoardsView / BoardSheet / ColumnSheet / CardSheet / DesktopUiTest`.

## Мутационная проверка

Серверная проверка прав досок проверялась в 10.1 (`BoardPermissionTest`); в 10.3 интерфейс только скрывает недоступные роли действия, а права по-прежнему решает сервер (I1).

## Отступления от карточки и контракта

Нет. Контракт C4 и стабильные ID элементов (D17) соблюдены.

## Не проверено

- Windows 11 (входит в 16.4), физический дисплей и ручное перетаскивание мышью на реальном экране (перетаскивание подключено через стандартный JavaFX Dragboard, альтернатива через меню проверена в Monocle `guiTest` по U6), переустановка (`scripts/iteration-build.sh`).

## Замечено, но не сделано

- Сводка задач текущего пользователя («Мои задачи», `GET /api/cards?assignee=me`) относится к отдельной карточке 10.5.

## Следующий шаг

Для открытия **[10.5 Сводка задач](../../../tasks/10/10.5.md)** осталась **[12.3 Управление группой](../../../tasks/12/12.3.md)**; также на главном критическом пути доступны **[11.3 Интерфейс доверия](../../../tasks/11/11.3.md)** и **[14.1 Настройки и первый владелец](../../../tasks/14/14.1.md)**.
