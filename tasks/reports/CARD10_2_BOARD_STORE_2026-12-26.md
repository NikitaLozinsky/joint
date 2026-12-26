# 10.2 · Синхронизация досок

Ветка feature/10-2-board-store, реализация 14a533f поверх 10.1.
[Карточка](../../docs/plan/stages.md#этап-10-доски-задач) · [Проверка на двух клиентах](../../docs/testing.md#board-synchronization-102).

JointApi поддерживает все 14 маршрутов. Messenger после открытия WebSocket проверяет
возможность boards и обновляет список, после переподключения также перечитывает открытые
доски. BoardStore на рабочем потоке применяет BoardPatch для ответов и событий одинаково,
отдаёт неизменяемые снимки, уведомляет onBoardsChanged и onBoardChanged.
Недоступная доска удаляется из кэша. Закрытие сессии скрывает данные и исключает
публикацию позднего ответа.

## Проверки на Linux

- MessengerIntegrationTest.boardsCatchUpAfterNetworkLoss — PASS. Два Messenger и настоящий
  сервер на loopback. FlakyNetwork обрывает связь второго клиента. После возврата доска,
  заголовок, карточка, описание и doneCount совпали с GET. Удаление пришло обоим.
- `./gradlew :client-core:check :server:integrationTest --tests '*MessengerIntegrationTest*'`
  — BUILD SUCCESSFUL in 22s, все 11 интеграционных сценариев прошли.
- BoardStoreTest — 6 PASS. Дополнительная проверка 403 → запоздалое событие сначала
  воспроизвела возврат сводки. Исправлено удалением досок чата и блокировкой событий
  до подтверждения доступа. Проверены также 401, 404, закрытие во время GET, смена
  состава чатов, повторы версий, пропуск, resync, сортировка и удаление.
- Новых серверных проверок прав нет. Мутационные проверки описаны в [10.1](CARD10_1_BOARDS_2026-12-26.md).

Windows, физический Android, две отдельные машины и видимое окно не проверялись.
Событие исключения из группы запланировано в 12.3. Для JavaFX дальше нужны 9.4 и 10.3.
Перед слиянием нужно независимое ревью.

Отдельная проверка исходников 14a533f из git archive без локальных правок и SDK —
BUILD SUCCESSFUL in 1m 20s. 174 XML-случая, 0 ошибок, 1 SKIP (физический mDNS).

```bash
./gradlew --offline --max-workers=2 :protocol:check :client-texts:check :client-core:check \
  :server:integrationTest --tests '*Board*' --tests '*MessengerIntegrationTest*' \
  --tests '*MigrationTest' --tests '*RestartPersistenceTest' --tests '*ProtocolDocTest'
```

`scripts/iteration-build.sh --gui` — BUILD SUCCESSFUL in 5m 59s, установка 1s.
329 XML-случаев, 0 failures/errors, 7 SKIP, отдельный guiTest 10/10. Установлены
десктоп, TUI и сервер Joint 0.17.6+146.14a533f.dirty (2026-12-26). Сохранён номер
HEAD 0.17.6 на время сборки, чужое локальное значение 0.12.7 возвращено после неё.
Самопроверка по плану пройдена. Пользовательский сервер не перезапускался.
Graphify 5467 → 5559 узлов, semantic 1863 → 1865. Ссылки до отчётов проверены
через graphify explain. Висячих рёбер, отсутствующих путей и потерь semantic нет.
