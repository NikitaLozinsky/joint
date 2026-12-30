# Карточка 10.5 — Сводка задач, 30 декабря 2026

Рабочее дерево на базе ветки `feature/10-2-board-store` (коммит-база `1e6357c`, без коммита/push и без изменения сторонних файлов).
[Карточка](../../../tasks/10/10.5.md) · [Контракт C4.4 и C4.7](../../plan/contracts.md#c44-rest) · [Проверки](../../testing.md).

## Сделано

- **Новый экран сводки задач `BoardSummaryView`** ([BoardSummaryView.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/boards/BoardSummaryView.java)):
  - Загружает назначения текущего пользователя через `Messenger.boards().assignedCards()` (`GET /api/cards?assignee=me`, C4.4) с защитой от устаревших ответов (`loadGeneration`) и дополнительной фильтрацией по текущему списку доступных досок `BoardStore.list()`.
  - Выводит блок **«Мои задачи»** (`#myTasksBox`) со строками `#myTask-<cardId>`, доской, колонкой, статусом (`Done`/`Готово` или `In work`/`В работе`) и переходом на доску по клику.
  - Выводит блок **«Прогресс по доскам»** (`#boardProgressBox`) и общий счётчик `#summaryTotals` с построчными счётчиками `#summaryBoardCount-<boardId>` и полосой прогресса (`ProgressBar`).
  - Автоматически обновляется при `onBoardsChanged()`, `onBoardChanged(boardId)`, `onChatsChanged()` (исключение из чата) и смене состояния соединения; поддерживает `StateView` для пусто/загрузки/офлайна/ошибки.
- **Интеграция в `BoardsView` и `MainView`**:
  - В [BoardsView.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/boards/BoardsView.java) добавлена кнопка `#boardSummaryButton` с активной подсветкой `.joint-nav-active` и поддержкой узкого окна `< 640 px` (`#summaryBack`).
  - В [MainView.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/shell/MainView.java) сохраняется открытая сводка (`showingBoardSummary`) при смене языка и темы.
  - В [joint.css](../../../client-desktop/src/main/resources/org/milk13/joint/client/desktop/joint.css) добавлены стили `.joint-summary-*` и `.joint-progress-bar` (U4).
  - В [messages.properties](../../../client-texts/src/main/resources/org/milk13/joint/client/texts/messages.properties) и [messages_ru.properties](../../../client-texts/src/main/resources/org/milk13/joint/client/texts/messages_ru.properties) добавлены 12 пар ключей `board.summary.*` (U2).
- **Автотест** ([DesktopUiTest.java](../../../client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java)):
  - `taskSummaryShowsAssignedCardsProgressHandlesReassignmentAndGroupRemoval`: проверяет отображение задач `bob` с двух досок (`General Board`, `Team Sprint`), исключение чужих задач (`alice`), обновление счётчиков и статуса при переносе в `Done`, исчезновение задачи при смене исполнителя, исчезновение доски и задачи после исключения из группы (`12.3`), светлую/тёмную темы, RU/EN, узкое окно 420 px и переход на доску по клику.

## Осмотр снимков (U10)

Просмотрены все 3 новых снимка в `client-desktop/build/reports/gui-screenshots/`:
- `10-5-summary-light-en.png`: светлая тема, подсвеченная кнопка `Task summary` со скруглением 10 px, общий счётчик `2 boards · 0 of 3 cards done`, блок `MY TASKS` с двумя карточками `bob` и пилюлями `In work`, блок `PROGRESS BY BOARD` с двумя досками и полосами прогресса.
- `10-5-summary-dark-ru.png`: тёмная тема и русский язык, `Досок: 2 · выполнено 1 из 3 карточек`, заполнена лавандовая полоса прогресса у `General Board` (`Готово 1 из 1`), переназначенная карточка исчезла из `МОИ ЗАДАЧИ`, контраст и отступы чистые.
- `10-5-summary-narrow-ru.png`: узкое окно 420×520, видны кнопка «Назад», заголовок, кнопка «Обновить», карточка и обе доски с прогрессом, нижняя панель навигации без обрезаний.

## Проверки

- `./gradlew :client-texts:test :client-desktop:guiTest --tests '*taskSummaryShowsAssignedCardsProgressHandlesReassignmentAndGroupRemoval' checkSources --console=plain` → **PASS** (`BUILD SUCCESSFUL in 9s`).
- `./gradlew build :client-desktop:guiTest --console=plain` → **PASS** (`BUILD SUCCESSFUL in 4m 35s`, 61 задача, все модули, `animalsnifferMain`, `checkSources`, 16/16 GUI-сценариев, 0 failures/errors).
- `python3 scripts/roadmap.py --write && python3 scripts/roadmap.py` → **PASS** (33/88 карточек, 125/330 подзадач; открыта `10.6`).

## Мутационная проверка

Серверная фильтрация `GET /api/cards?assignee=me` по текущему членству проверялась в `10.1` и `12.3`; в `10.5` клиентский код дополнительно фильтрует кэш по `BoardStore.list()` при получении `chat.removed`.

## Не проверено

- Windows 11 (входит в `16.4`), физический дисплей (проверено в JavaFX Monocle без `DISPLAY`), переустановка (`scripts/iteration-build.sh`).
