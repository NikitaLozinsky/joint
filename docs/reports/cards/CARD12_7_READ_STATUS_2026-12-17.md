# Карточка 12.7 — Статус чтения

> Локальная проверка. Реализация пока не включена в dev.

Ветка feature/12-7-read-status, база 4acc5bb. Без коммита, в рабочей копии остаются
изменения 11.5. Исходники 0.12.7, установленная версия 0.17.6 сохранена.

[Карточка](../../../tasks/12/12.7.md) · [Протокол](../../protocol.md#2-rest)

ChatRepository обновляет отметку только вперёд и до последнего сообщения включительно.
ChatService через ConnectionRegistry рассылает chat.updated только сеансам читателя
после изменения в SQLite. Messenger учитывает более свежую отметку при неизменном
последнем сообщении. При переподключении используется обычная загрузка списка чатов.
Состав DTO и схема базы сохранены.

## Проверки

```bash
GRADLE_USER_HOME="$HOME/.cache/joint-agent/gradle-home" ./gradlew --offline \
  --project-cache-dir "$HOME/.cache/joint-agent/project-cache" --max-workers=2 \
  :server:test --tests '*ReadStatusTest' --tests '*ServerLimitsTest' --tests '*RestErrorHandlerTest' \
  :client-texts:test :client-core:test --tests '*MessengerTest' :protocol:test
```

PASS — BUILD SUCCESSFUL in 18s. 97 проверок по XML, включая UP-TO-DATE,
0 ошибок и пропусков. ReadStatusTest проверяет временную SQLite с миграциями,
два сеанса читателя, отсутствие рассылки автору, отказ постороннему, повторные
и старые отметки. MessengerTest проверяет позднее событие и OFFLINE → ONLINE
с обновлением счётчика на имитации транспорта.

Мутация рассылки всем участникам и приём старой отметки вызвали ожидаемые
падения ReadStatusTest и MessengerTest. После восстановления оба теста прошли.

SKIP по условиям задания — запуск приложений, реальные соединения, Windows,
Android и полная сборка с установкой. Перед слиянием требуется независимое ревью.

Граф обновлён с 5060 до 5082 узлов, семантических с 1804 до 1805. Связи добавлены вручную.
