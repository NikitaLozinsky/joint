# Joint stage 3: локальная проверка и передача результатов

Дата: 2026-11-15. Машина: Arch Linux, JDK 21.0.13, Gradle Wrapper 9.6.0, X11/bspwm. Это **текущее состояние** после импорта `$HOME/Downloads/joint/joint-handoff-stage3.zip`. Отчёты `docs/reports/REVIEW_REPORT_2026-11-15.md` и `docs/reports/stages/STAGE2_LOCAL_VERIFICATION_2026-11-15.md` описывают более ранние состояния.

## Импорт и Git

- `unzip -t` прошёл; 228 записей, опасных путей и символьных ссылок нет. Архив распакован в `/tmp/joint-stage3-archive.evzvKe/`. Каталог `joint/` внутри архива — эталон cloud-сборки без локальных правок; в рабочий проект применена серия `joint-stage3.patch`.
- До импорта создана ветка `backup/pre-stage3-2026-11-15` на `dc8da14`; снимок незакоммиченной работы лежит в `/tmp/joint-stage3-preflight.3aFj3r/` (два Git-патча, tar локальных файлов, контрольные суммы Qodana).
- Локальное исправление TUI и брендинг сохранены в отдельных коммитах `e8df1dc` и `0fb5f96`. Шесть коммитов stage 3 применены через `git am --3way`: `7621c72`, `e42c9de`, `43ad14d`, `933aba1`, `e60d925`, `a66fe6a`. Единственный конфликт — строка пути к значку в `docs/quickstart-linux.md`; сохранён актуальный PNG-путь, остальная документация stage 3 применена.
- Во время проверки обнаружена ошибка запуска с `--joint.data-dir`: запускатель добавлял путь по умолчанию вторым одноимённым аргументом, и Spring объединял их через запятую. Исправлено отдельным коммитом `a827f5d`; также удалено обещание, что любой адрес интерфейса доступен другому устройству. Проверено фактическим запуском с отдельной SQLite-базой.
- Текущий HEAD: `a827f5d`. Файлы Qodana снова **staged**, три отчёта и `docs/network/mdns-history.md` — **untracked**. SHA-256 обоих файлов Qodana совпадает со снимком до импорта. Push не выполнялся. Предупреждение `git diff --check HEAD` о пробелах в `qodana.yaml:50` относится к сохранённому пользовательскому файлу; коммиты stage 3 проверку `git diff --check 0fb5f96 HEAD` проходят.

## Проверки

| Команда | Результат |
|---|---|
| `./gradlew clean build --warning-mode all --console=plain` | **PASS**, 32 с, 50 задач выполнены и 1 up-to-date. По JUnit XML: 44 обычных теста, из них 42 прошли и 2 пропущены по условиям; 15 интеграционных прошли. Предупреждений `this-escape` и Gradle deprecation нет. JVM вывела отдельное предупреждение о class sharing при тесте сервера. |
| `./gradlew lanSimulation --console=plain` | **PASS**, 1 мин 15 с, `All 10 checks passed.` |
| `DISPLAY=:0 XAUTHORITY=/run/user/1000/gdm/Xauthority ./gradlew :client-desktop:guiTest --console=plain` | **PASS**, 18 с, 1 GUI-тест. Брендинг GUI сохранился. |
| `./gradlew :client-core:mdnsTest --console=plain` | **FAIL**, 22 с, 1 тест/1 failure, ожидаемый локальный сбой; полный текст ниже. |
| `scripts/mdns-host-check.sh` | Сам скрипт **PASS**, exit 0; его команда `joint-tui --discover` внутри отчёта завершилась exit 1. Файл: `docs/network/mdns-history.md`. |
| `./gradlew buildAndInstall --console=plain` | **PASS** после импорта и повторно после исправления запускателя; установленная копия обновлена, PNG-значок и логотип сохранены. |
| `joint-server start` на 8080 | **FAIL**: порт занят уже запущенным пользователем Joint-сервером (PID 3356533). Его не останавливали. |
| `joint-server start --server.port=18080 --joint.data-dir=<временный каталог>`, затем `status`, HTTP и `stop` | **PASS** после исправления: сервер запустился, лог показал ровно временную SQLite-базу, HTTP ответил 403, `stop` остановил тестовый процесс. Запускатель сообщил, что mDNS-клиент на этом компьютере сервер не нашёл, и напечатал ручной адрес `localhost:18080`. Временная база удалена. Сервер пользователя на 8080 остался работающим. |

### Полный текст диагностического отказа `mdnsTest`

Из `client-core/build/test-results/mdnsTest/TEST-org.milk13.joint.client.core.ServerDiscoveryTest.xml`:

```text
'Test Server ec2aab37' advertised on [veth_host 198.51.100.1, wlan0 192.0.2.10], but not discovered within PT15S.
Servers found: none
  searched veth_host (198.51.100.1): 0 seen, 0 resolved
  searched wlan0 (192.0.2.10): 0 seen, 0 resolved
  skipped  docker0: down
  skipped  amn0: point-to-point (VPN?)
  skipped  lo: loopback
Multicast self-test (this computer sends a packet to itself on each interface):
  veth_host 224.0.0.251:5353: sent, but NOT received within 1500 ms
  veth_host 239.255.77.77:45353: sent, but NOT received within 1500 ms
  wlan0 224.0.0.251:5353: sent, but NOT received within 1500 ms
  wlan0 239.255.77.77:45353: sent, but NOT received within 1500 ms
  => This computer does not receive its own multicast packets, on any interface and port.
  => This happens on this computer, before the Wi-Fi or the router is involved: incoming
  => multicast is dropped here, typically by packet filter rules (also rules loaded by VPN
  => or container software without a firewall service).
Without discovery, connect with the server's address, e.g. localhost:8080 on the
server's own computer.
Expecting value to be true but was false
```

**Что установлено наблюдением:** JmDNS объявил сервер, но клиент увидел 0 объявлений; самопроверка отправила пакет на каждом из двух интерфейсов и не получила его обратно как на 5353, так и на контрольном 45353. Это указывает на локальный сбой при передаче или приёме multicast, не доказывая конкретное правило или программу. Занятый `adb` порт 5353 не объясняет сам по себе отказ контрольного порта.

**Дополнительные факты из host-report:** `adb` держит UDP 5353; обычный маршрут к `224.0.0.251` выбирает интерфейс `amn0` (VPN), а маршруты с явным `oif` есть для `wlan0` и `veth_host`; модули `nf_tables` загружены, Docker active, службы `ufw/firewalld/nftables/iptables` inactive. Правила пакетов не читались с root-правами, `adb` не останавливался, системные настройки не менялись. Список причин остаётся открытым.

## Что владельцу проверить

1. Joint уже установлен. Перезапустить ранее открытые GUI и TUI, чтобы увидеть новую сборку; при запуске TUI появляется ASCII-логотип.
2. Текущий сервер на 8080 (PID 3356533, запущен с `--joint.mdns-enabled=false`) начал работать **до** установки stage 3, поэтому ещё исполняет старый код. Сейчас можно подключаться вручную по `localhost:8080`. После завершения чата остановить его тем же способом, которым он был запущен, и запустить установленный `joint-server start`; тогда сервер перейдёт на stage 3, а `joint-server status` сможет его отслеживать. Пока старый процесс работает, повторный запуск на 8080 закономерно не пройдёт.
3. При желании разбирать mDNS дальше: открыть `docs/network/mdns-history.md` и решить, разрешить ли только чтение правил через `sudo nft list ruleset` / `sudo iptables-save`, захват пакетов `tcpdump`, либо временное сравнение с остановленным `adb`. Эти действия не выполнялись.

Android-клиента пока нет. Windows 11, Android-эмулятор, две физические машины и удалённый CI-run здесь не проверялись. TLS/E2EE, задачи и CRDT остаются будущей работой.

## Задание на следующий этап

```text
Ты работаешь в .. Сначала прочитай docs/reports/stages/STAGE3_LOCAL_VERIFICATION_2026-11-15.md и docs/network/mdns-history.md, затем актуальные файлы. Stage 3 из joint-handoff-stage3.zip уже импортирован: локальные правки TUI/брендинга сохранены отдельными коммитами, затем применены 6 твоих коммитов. Текущий HEAD a827f5d включает ещё один локальный фикс: joint-server.sh больше не объединяет два --joint.data-dir и не обещает доступность любого IP другим устройствам. Qodana-файлы staged и должны остаться нетронутыми; три отчёта untracked, не включай их в коммиты без просьбы владельца. Не делай push.

Проверки: clean build с --warning-mode all прошёл (42 обычных теста + 15 интеграционных, 2 пропущены), lanSimulation 10/10, guiTest 1/1, buildAndInstall прошёл. mdnsTest на хосте провалился: 0 seen/0 resolved и самопроверка не получила multicast на wlan0/veth_host ни на 5353, ни на 45353. Host-report показывает adb на 5353, дефолтный multicast-маршрут через amn0, загруженный nf_tables и активный Docker, но конкретная причина не доказана. При работающем тестовом сервере запускатель корректно написал, что клиент не нашёл его по mDNS, и дал адрес localhost:18080. Основной пользовательский сервер на 8080 оставлен работать; он был запущен до обновления и требует последующего перезапуска для перехода на код stage 3.

Продолжай диагностику по воспроизводимым сетевым наблюдениям. Не называй виновным firewall, VPN, Docker или adb без подтверждения. Не меняй системные правила/службы и не останавливай adb без согласования с владельцем. Если нужны sudo nft/iptables/tcpdump, сначала представь точные команды и цель. Сохраняй PNG/JPEG брендинга, ASCII-логотип TUI, исправление /reconnect и staged Qodana. Любые новые исправления делай отдельными понятными коммитами с проверкой.

В конце дай владельцу короткое резюме, точные команды/результаты тестов, оставшиеся ограничения и то, что ему нужно открыть или проверить. Windows, Android и две физические машины ещё не проверялись.
```
