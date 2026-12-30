# Карточка 9.4 — Состояния экранов, 30 декабря 2026

Рабочее дерево на базе ветки `feature/10-2-board-store` (коммит-база `1e6357c`, без коммита/push и без изменения сторонних файлов).
[Карточка](../../../tasks/09/9.4.md) · [Оформление](../../design.md) · [Проверки](../../testing.md).

## Сделано

- **Общий компонент состояний `StateView`** ([StateView.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/StateView.java)) и векторные иконки `ICON_LOADING`, `ICON_OFFLINE`, `ICON_ERROR` в [Ui.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/Ui.java):
  - Четыре визуально различимых режима: `EMPTY`, `LOADING` (с пульсацией, отключаемой при `lessMotion`, и авто-остановкой при удалении из сцены), `OFFLINE` и `ERROR`, с поддержкой опциональной кнопки действия («Подключиться сейчас» / «Повторить»).
  - Статический помощник `StateView.showInline` для inline-статусов (`#serverError`, `#loginError`, `#accountsMessage`, `#peopleError`, `#sheetError`), скрывающий пустой блок и разделяющий загрузку, уведомление, ошибку и потерю связи.
- **Стили и токены** ([joint.css](../../../client-desktop/src/main/resources/org/milk13/joint/client/desktop/joint.css)):
  - Именованные цвета `-joint-good-soft` и `-joint-bad-soft` для светлой и тёмной тем, классы с префиксом `.joint-state*`, `.joint-banner-offline`, `.joint-banner-connecting`, `.joint-inline-state`, `.joint-pill`, `.joint-pill-ready`, `.joint-pill-warn`, `.joint-account-row` (U4).
- **Тексты на двух языках** ([messages.properties](../../../client-texts/src/main/resources/org/milk13/joint/client/texts/messages.properties) и [messages_ru.properties](../../../client-texts/src/main/resources/org/milk13/joint/client/texts/messages_ru.properties)):
  - Добавлены ключи заголовков состояний (`state.title.*`), кнопки повтора (`state.action.retry`), текстов офлайна и ошибок для списка чатов, сообщений, людей, пользователей и нового стиля экрана аккаунтов (`accounts.list`, `accounts.ready`).
- **Все экраны десктопа**:
  - `ServerView`: `StateView` для загрузки/пустого поиска/ошибки/офлайна и inline-статусы для `#serverError`.
  - `LoginView`: inline-статусы для ожидания, уведомления о завершении сессии, ошибки входа и сетевого обрыва.
  - `AccountsView`: обновлён в новом стиле — подпись секции, карточки строк с рамкой и пилюлями статуса (`Saved` / `Сохранён` и `password needed` / `нужен пароль`), `StateView` для пустого списка, inline `.notice` для `#accountsMessage`; сохранено полное отображение всех кнопок на 420 px.
  - `MainView`: `StateView` (`chatListPlaceholder`) обновляется при смене состояния соединения — при `OFFLINE` явно показывает потерю связи и кнопку `retryChatList` вместо «загрузка»; пробрасывает `onProblem` в `ChatView`.
  - `ChatView`: `StateView` (`messagesPlaceholder`) разделяет пустой чат, загрузку, потерю связи и ошибку загрузки; баннер разрыва (`joint-banner-offline`) получил иконку и `setMinWidth(Region.USE_PREF_SIZE)` для кнопки `reconnect`.
  - `PeopleSheet` и `UserSheet`: при обрыве связи или ошибке больше не очищают список в «пусто», а показывают `OFFLINE` или `ERROR` с кнопкой повтора (`retryPeople`, `retryUsers`).
- **Автотест и снимки** ([DesktopUiTest.java](../../../client-desktop/src/test/java/org/milk13/joint/client/desktop/DesktopUiTest.java)):
  - Добавлен тест `screenStatesCoverEmptyLoadingErrorOfflineAndAccountsInBothLanguages`, снимающий 10 новых PNG в `client-desktop/build/reports/gui-screenshots/9-4-{en,ru}-{loading,accounts,error,empty,offline}.png`.

## Осмотр снимков (U10)

Все 10 новых снимков и `24-saved-accounts-420-ru.png` просмотрены визуально:

- `9-4-en-loading.png`, `9-4-ru-loading.png`: светлый лавандовый медальон с иконкой обновления, заголовок `Loading` / `Загрузка` и описание поиска по локальной сети; элементы выровнены по центру карточки.
- `9-4-en-accounts.png`, `9-4-ru-accounts.png`, `24-saved-accounts-420-ru.png`: первичный осмотр выявил перекрытие текста в `.joint-pill-*` и иконки в `.joint-state-badge` из-за двухслойного фона без непрозрачного слоя `-joint-surface` — исправлено и переснято. На итоговых снимках пилюли `password needed` / `нужен пароль` и `Saved` / `Сохранён` контрастны и читаемы; на 420 px все четыре кнопки (`Войти`, `Убрать`, `Другой аккаунт`, `Другой сервер`) и пилюли помещаются целиком.
- `9-4-en-error.png`, `9-4-ru-error.png`: красная inline-плашка ошибки `Wrong user name or password` / `Неверное имя пользователя или пароль` чётко отделена от нижней подсказки тестового режима.
- `9-4-en-empty.png`, `9-4-ru-empty.png`: пустой `#general` показывает медальон с иконкой чата, заголовок `Nothing here yet` / `Пока пусто` и приглашение написать первое сообщение.
- `9-4-en-offline.png`, `9-4-ru-offline.png`: первичный осмотр выявил обрезку кнопки `reconnect` (`Reonne...` / `Подключи...`) — исправлено через `setMinWidth(Region.USE_PREF_SIZE)` и переснято. На итоговых снимках видны красный медальон с перечёркнутым Wi-Fi, заголовок `No connection` / `Нет соединения`, кнопка `Try again` / `Повторить` внутри `PeopleSheet` и полная кнопка `Reconnect now` / `Подключиться сейчас` в баннере разрыва связи.

## Проверки

- `./gradlew :client-texts:test :client-desktop:test :client-desktop:guiTest :client-desktop:prepareAllMcp checkSources --console=plain` → **PASS** (`BUILD SUCCESSFUL in 1m 33s`, 14/14 GUI-сценариев, 0 failures/errors, `MessagesTest` и `checkSources` PASS).
- `uv run --no-project --with mcp==1.30.0 python scripts/test-joint-mcp.py` → **PASS**.
- `uv run --no-project --with mcp==1.30.0 python scripts/test-joint-client-mcp.py` → **PASS**.
- `./gradlew build --console=plain` → **PASS** (`BUILD SUCCESSFUL in 3m 58s`, 60 задач, включая `animalsnifferMain`, `checkSources`, `client-texts`, `client-core`, `client-jvm`, `client-tui`, `client-desktop`, `protocol`, `server`).
- `python3 scripts/roadmap.py --write && python3 scripts/roadmap.py` → **PASS** (25/88 карточек, 94/330 подзадач; этап 9 закрыт 5/5, открыта карточка 10.3).
- Graphify + `docs/MAP.md`: узлов `5696 → 6016`, семантических `1898 → 1898` (0 висячих рёбер), `graphify explain docs_plan_stages_card_9_4` подтвердил связи `9.4 → отчёт → StateView / AccountsView / DesktopUiTest`.

## Мутационная проверка

Права сервера и API Joint в карточке 9.4 не менялись, мутационная проверка прав не применима.

## Отступления от карточки и контракта

Нет. Существующие идентификаторы элементов (`DesktopUiTest`, D17) сохранены.

## Не проверено

- Windows 11 (входит в 16.4), физический дисплей (проверено в JavaFX Monocle без `DISPLAY`/`WAYLAND_DISPLAY`), установка и сборка итерации (`scripts/iteration-build.sh` не запускался без отдельной просьбы о переустановке/поднятии версии в общем рабочем дереве).

## Замечено, но не сделано

- Параллельно в этой же сессии исправлена гонка отмены `notifications/cancelled` в тестовом MCP (`McpServer.onToolStart()` до запуска worker-потока).

## Следующий шаг

Этап 9 закрыт (5/5). Открыта карточка **[10.3 Доски в десктопе](../../../tasks/10/10.3.md)** (P0); на параллельной ветви критического пути доступны **[11.3 Интерфейс доверия](../../../tasks/11/11.3.md)** и **[12.3 Управление группой](../../../tasks/12/12.3.md)**.
