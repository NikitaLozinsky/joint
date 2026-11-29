# Карточка 7.3. Возможности сервера и общее исключение

29 ноября 2026. Ветка `feature/7.3-server-features` от карточки 7.2 на `b9ffe15`.
Коммиты `29a678f` (код, тесты и инструкции) и `75ec8a2` (граф проекта).

## Сделано

- `GET /api/server` с версией протокола 3 возвращает `features: []`. Имена возможностей объявлены в `ProtocolConstants.Features`. Старый ответ без поля и ответ с `null` дают пустой список, неизвестные имена принимаются.
- `Messenger.features()` и `supports(String)` читают неизменяемый снимок. Клиент запрашивает общедоступные сведения без токена и обновляет снимок перед переходом в состояние `ONLINE`.
- `AuthException` и `ChatException` наследуют `JointException`. `RestErrorHandler` переводит существующие коды ошибок сервисов в прежние HTTP-статусы. Тела ошибок и сообщения WebSocket сохраняют прежний формат.
- Независимое ревью GPT-6.2-Astra выявило вызовы коллекций, недоступные на Android API 26. Заменил их на совместимые методы `Collections`. Повторная проверка кода закрыла замечание. Семантические узлы графа сохранены (1169).

## Проверки

```bash
export GRADLE_USER_HOME="$HOME/.cache/joint-agent/gradle-home"
args=(--project-cache-dir "$HOME/.cache/joint-agent/project-cache" --max-workers=2 --console=plain)
./gradlew "${args[@]}" build
./gradlew "${args[@]}" :protocol:check :client-core:check :server:test \
  :server:integrationTest --tests '*MessengerIntegrationTest.readsCapabilitiesFromOldAndNewServerResponses' \
  --tests '*ChatApiTest.serverInfoNeedsNoToken'
JOINT_GRADLE_ARGS="--project-cache-dir $HOME/.cache/joint-agent/project-cache --max-workers=2" scripts/iteration-build.sh
```

- Исходная сборка 7.2 — PASS, `BUILD SUCCESSFUL in 2m 56s`.
- Первый точечный прогон — FAIL, компиляция указала на оставшийся аргумент `HttpStatus` в `UserService`. После исправления — PASS, `BUILD SUCCESSFUL in 22s`. Шесть случаев `RestErrorHandlerTest` сверили статусы и тела ошибок, интеграционный тест `Messenger` проверил три варианта списка и запрос без токена.
- Полная сборка итогового коммита — PASS, `BUILD SUCCESSFUL in 4m 51s`. Сервер: 56 интеграционных тестов без пропусков. TUI: восемь интеграционных сценариев без пропусков. Проверка Android API для общих модулей выполнена.
- Установка — PASS, `BUILD SUCCESSFUL in 2s`. Все три команды сообщили **Joint 0.9.3+98.75ec8a2 (2026-11-29)**. Число 0.9.3 уже выше 0.7.3, поэтому по правилу плана вырос номер сборки.
- Отдельный запуск установленного JAR с временным каталогом SQLite и случайным портом на loopback — PASS. `GET /api/server` вернул HTTP 200, `"protocolVersion":3` и `"features":[]`. Первая регистрация вернула 201, повторная — 409 `username_taken`, вход с неверным паролем — 401 `unauthorized`.
- Мутация проверок прав неприменима. Windows, Android на устройстве, отдельные GUI-тесты и физическая LAN — SKIP.

## Демонстрация

Запустить установленный сервер и проверить его сведения по инструкции в `docs/quickstart-linux.md`. Войти в JavaFX-клиенте и в TUI под разными тестовыми аккаунтами, обменяться сообщениями в общем чате. В TUI клавиша F2 переключает язык. Текущий сервер объявляет пустой список возможностей, доски и маршруты VPN/прокси запланированы на отдельные этапы.

Следующая карточка P0 — 7.4, повторная отправка без дублей. Далее остаются общая локализация, доски, Android, TLS, подключение по LAN, развёртывание, Git и приёмка ВКР. Автоматическая досылка 7.4b относится к P1.
