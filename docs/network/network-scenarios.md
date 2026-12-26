# Сетевые сценарии Joint: опыт двух ПК и матрица 17.6

2 декабря 2026. Публичная обезличенная сводка опыта; ветка
`feature/17-6-dual-host-matrix`. Физические проверки и симуляция разделены.
Общая исходная точка Arch/Windows — `ab95cb63f2b011d3b887fa3dc1b6022ba82259c1`.
Приложения физического стенда: `Joint 0.17.2+117.ab95cb6`;
исправление оснастки Windows — `2d036a8`, матрица — `ad0aed4`, версия `0.17.6` — `3be1ec8`.
Изменений архитектурных D* и контрактов C* нет. Слияния и push нет; проверка вторым
чатом той же модели не заменяет требуемое ревью другой моделью перед слиянием.

## Изоляция и доказательства

Физические машины — Arch Wi-Fi и Windows Ethernet в одной LAN; VPN оставлен включённым.
SSH служил только управлению, HTTPS/WSS/UDP шли напрямую. Тестовые серверы использовали
свободные отдельные TCP/UDP-порты, собственные данные, клиентские профили и неизменяемые JAR.
Перед регистрацией сверяли реальный `/api/server` и ожидаемый serverId.

Адреса TEST-NET и условные идентификаторы в этом документе — обезличенные примеры, а не
фактические параметры устройств. Для нового опыта нужно заново определить интерфейсы,
маршруты, свободные порты и serverId. Параметры передавать через аргументы/окружение или
локальные файлы вне Git. Не коммитить их в сценарий, JSON-статус или граф.

Публичная сводка сохраняет методы и результаты. Оригинальные транскрипты, сертификаты,
профили, UUID, пакетные захваты и проверки SHA остаются у оператора вне репозитория.
Закрытый ключ CA оставался у подписывающей стороны; второй сервер создавал свой ключ и CSR.
Глобальные хранилища доверия не менялись. Основной сервер не перезапускался и не использовался
для новых регистраций/сообщений.

## Физический путь: уровень × направление

В направлении поиска первым назван клиент, вторым — сервер. «Двусторонний чат» означает
реальную доставку между процессами TUI/JavaFX, не только успешный HTTP GET.

| Уровень | Направление | Результат | Доказательство в каталоге run |
|---|---|---|---|
| SSH и файл SHA-256 | Arch → Windows | PASS | `run.json.bundle`, проверен hash полного bundle |
| SSH и файл SHA-256 | Windows → Arch → Windows | PASS | `windows-control-proof.txt`, `run.json.control_proof`, совпадающий SHA-256 |
| Маршрут/интерфейс | Arch → Windows | PASS | `route.txt`, физический Wi-Fi, исходный адрес проверен |
| Маршрут/интерфейс | Windows → Arch | PASS | Windows bootstrap/route, Ethernet, исходный адрес проверен |
| ICMP | Arch → Windows | FAIL | `icmp-arch-to-windows.txt`: 2 запроса, 0 ответов; TCP этим не опровергается |
| TCP и HTTPS `/api/server` | Arch → Windows | PASS | `arch-to-windows-https.json`, ожидаемый serverId |
| TCP и HTTPS `/api/server` | Windows → Arch | PASS | `schannel-api.json`, JVM/OpenSSL logs Windows |
| Адресный beacon | Arch → Windows | PASS | `arch-to-windows-probe.log`, UDP37347 |
| Адресный beacon | Windows → Arch | PASS | Windows probe27446, 4035 мс |
| Broadcast до узкого правила | Arch → Windows | FAIL | `arch-reverse-discovery.json`, Windows WFP filter `<DEFENDER_FILTER_ID>` QueryUser |
| Broadcast после узкого временного правила | Arch → Windows | PASS | `arch-reverse-discovery-final.json`: probe279мс; `reverse-broadcast-isolated-final.json` 3/3 |
| Broadcast отдельно | Windows → Arch | PASS | Windows broadcast27446: expected id, `[probe]` |
| Forced sweep | Arch → Windows | PASS | `arch-reverse-discovery.json`, 1737 мс |
| Forced sweep | Windows → Arch | PASS | Windows forced sweep27446, 506 запросов Ethernet |
| mDNS исходно | оба направления | FAIL | пакетов Windows нет на физическом интерфейсе Arch; Windows WFP drop до Ethernet |
| mDNS после узкого временного исключения | Windows → Arch | PASS | свежий реальный TUI: expected HTTPS stand `[mdns]` |
| mDNS после узкого временного исключения | Arch → Windows | PASS | `arch-reverse-discovery-after-wfp.json`: 734 мс; пакеты Windows в capture Arch |
| CA, SAN, TLS | Arch → Windows | PASS | curl/OpenSSL/JVM, отдельный truststore |
| CA, SAN, TLS | Windows → Arch | PASS | Schannel exit0, JVM и строгий OpenSSL+CRL |
| Неизвестный CA / неверный SAN | Windows → Arch | PASS (отказ) | Windows `tls-negative-exits.json`, оба exit60 |
| WSS общий/ЛС/группа/UTF-8 | оба клиента, Arch-сервер | PASS | `primary-check-result.json`, TUI и видимый JavaFX |
| WSS общий/ЛС/группа/UTF-8 | оба клиента, Windows-сервер | PASS | `reverse-check-result.json` |
| Ручной reconnect | оба стенда | PASS | те же result-файлы; последующая доставка |
| Автоматический reconnect после рестарта сервера | оба стенда | PASS | те же result-файлы, неизменные serverId/ключ/БД |
| Сессия и история после рестарта клиентов | оба стенда | PASS | те же result-файлы, `repeat-result-*.json` |
| Независимый повтор одним координатором | оба стенда | PASS | `repeat-physical.log`, реальные локальный/SSH Windows TUI |
| Приглашения, TLS TOFU, следование адресу | оба направления | SKIP | карточки 17.4/11.2/17.3 ещё не реализованы |

После остановки Arch-стенда JavaFX сохранял историю, показывал красный offline и обратный
отсчёт, запрещал ввод/отправку. Затем без нажатия reconnect стал online и доставил
`WINDOWS_GUI_AFTER_RECONNECT_<run_id>`. Новый Arch TUI прочитал его из истории.
Видимый JavaFX также обменялся ЛС и сообщениями группы с Arch TUI.

## Диагноз mDNS

Первый синхронный захват `physical-mdns.jsonl`: исходящие `_joint._tcp.local` PTR с
Arch:5353 → 224.0.0.251:5353, TTL255; входящих пакетов Windows нет. JmDNS действительно вступил
в multicast-группу на физических Wi-Fi/Ethernet, выбран правильный физический IPv4. Отдельный
контрольный сокет Windows с привязкой Ethernet воспроизвёл отсутствие отправки.

Windows all-stack pktmon показал Tx Inspection drop в TCPIP, `DropLocation 0xE0004170`,
до Realtek. WFP trace сопоставил его фильтру `<WFP_FILTER_ID>`, `Block Internet`, слой
`ALE_AUTH_CONNECT_V4`, подслой `Amnezia-SplitTunnel-Sublayer`. Это наблюдение фильтра, а не вывод по наличию VPN.

Windows-агент добавил четыре временных динамических permit: для java.exe/javaw.exe,
Ethernet, исходящих Windows → 224.0.0.251 UDP5353 и входящих Arch:5353 → 224.0.0.251:5353.
Исходные block-фильтры оставлены. После этого появились пакеты Windows на Wi-Fi Arch и ответы Arch;
оба реальных клиента нашли чужой сервер по mDNS. Так локализована и проверена причина
этого физического FAIL. Изменять JmDNS или обвинять роутер не понадобилось.
Исключения относятся к этому опыту и откатываются; постоянная настройка VPN не реализована
в Joint. Без исключений прежняя политика Windows снова может блокировать mDNS.

Reverse broadcast исследован отдельно. Парные адресные/широковещательные запросы
с теми же serverId и nonce показали unicast3/3 и broadcast0/3. На физическом Wi-Fi видна отправка
Arch → LAN broadcast:37347; Windows увидел приём и WFP filter `<DEFENDER_FILTER_ID>` `QueryUser`, Defender inbound default
block. Прежнее разрешение Java ограничено адресом Windows и не охватывает LAN broadcast.

Один временный Defender permit только для Java21/Ethernet/Private, peer Arch,
UDP37347, LAN/limited broadcast устранил этот отдельный FAIL. Реальный поиск после него
получил probe за279мс, mDNS633мс, sweep1709мс. Три отдельные broadcast-пробы со своим
serverId/nonce получили ответы3/3. Первый смешанный контроль с одновременным поиском
сохранён отдельно (2/3 broadcast); итоговое подтверждение выполнялось без этого наложения.

## Диагноз Schannel

Внешний диагностический CA подписал листья с SAN фактического IP, EKU serverAuth,
SKI/AKI и корректными сроками (notBefore с запасом сутки). Основной лист содержит CDP с согласованным локальным CRL endpoint, отдающий подписанный действующий DER CRL. Обычный
Windows curl/Schannel с `--cacert`, без флагов обхода, получил exit0 и HTTPS200.

Контрольный лист на TCP27448 имеет те же CA, ключ, SAN/EKU и сроки, но не содержит CDP:
тот же Schannel отвергает его с exit60, `revocation status is unknown`
(`schannel-no-cdp.txt`). Поэтому исходная причина установлена сравнением, а не обходом
проверок. JVM/OpenSSL отдельно проходят проверку CA/SAN; OpenSSL с явным CRL — строгую
проверку отзыва. Schannel [проверяет CRL](https://curl.se/docs/sslcerts.html);
отсутствие доступных сведений об отзыве нельзя приравнять к неверному SAN.

CA/сертификаты действуют 30 дней; текущая CRL — семь дней. Повтор после истечения CRL
требует её перевыпуска. Это внешний PKI-стенд, полный этап 11 не закрыт.

## Матрица в изолированных network namespaces

`ad0aed4`: `scripts/discovery-matrix.sh` и `scripts/DiscoverySample.java` используют
реальный `ServerDiscovery` с progress callback. Все способы запущены одновременно;
`thorough=true` принудительно выполняет sweep даже после успешного mDNS/probe.
Время — первое появление ожидаемого serverId именно по ожидаемому IP, а не конец поиска.
В ячейках: найдено/10; медиана и min–max среди успешных результатов.

| Условие | mDNS | Broadcast probe | Sweep | Приглашение | Явный адрес |
|---|---|---|---|---|---|
| Чистая сеть | 10/10; 0.696 с (0.626–6.025) | 10/10; 0.274 с (0.248–0.295) | 10/10; 1.577 с (1.565–1.586) | SKIP | 10/10 PASS |
| Multicast отброшен | 0/10; не найден | 10/10; 0.288 с (0.257–0.333) | 10/10; 1.581 с (1.574–1.600) | SKIP | 10/10 PASS |
| Строгий входящий фильтр клиента | 0/10; не найден | 0/10; не найден | 10/10; 1.600 с (1.572–1.669) | SKIP | 10/10 PASS |
| Broadcast отброшен | 10/10; 0.724 с (0.581–1.200) | 0/10; не найден | 10/10; 1.607 с (1.561–1.710) | SKIP | 10/10 PASS |
| Соседняя подсеть через маршрутизатор | 0/10; не найден | 0/10; не найден | 0/10; не найден | SKIP | 10/10 PASS |
| Сервер сменил адрес без перезапуска | 0/10; не найден | 10/10; 0.186 с (0.180–0.230) | 10/10; 1.560 с (1.557–1.576) | SKIP | 10/10 PASS |

Все 60 проверок явного HTTP-адреса вернули тот же serverId. Отрицательные результаты
поиска в соседней подсети ожидаемы: mDNS/broadcast маршрутизатор не переносит, sweep
ограничен своей подсетью, beacon не отвечает чужим подсетям (C8). После смены .1 на .9
без рестарта JmDNS остаётся привязан к старому адресу; broadcast/sweep находят новый.
Автоматическое следование уже подключённого клиента за адресом здесь **не проверено**
и относится к 17.3/11.2. Приглашения — SKIP во всех 60 строках, до реализации 17.4.

Полный прогон: `matrix-final/matrix.jsonl`, 60 строк, проверки ожидаемых положительных
и отрицательных путей PASS. Первый прогон `matrix/` остановлен после 50 измерений из-за
повторного удаления уже исчезнувшего маршрута в сценарии. Сценарий исправлен, полный
прогон выполнен заново; первый не смешивается с итоговым. Правила фильтрации находились
только в namespace клиента. User/net/PID namespaces и их процессы удаляются при выходе.
Настоящий Wi-Fi, гостевая сеть и AP isolation этой симуляцией не проверяются.

## Повторить

Матрица не использует адресов реальных устройств: её синтетические сети существуют только
в user/network/PID namespaces. Из dev с новым каталогом результатов:

```bash
env GRADLE_USER_HOME="$HOME/.cache/joint-agent/gradle-home" ./gradlew \
  --project-cache-dir "$HOME/.cache/joint-agent/project-cache" --max-workers=2 \
  :server:bootJar :client-tui:installDist --console=plain
scripts/discovery-matrix.sh "$HOME/.cache/joint-agent/matrix-new-run"
```

Для физического опыта подготовить два отдельных сервера и PKI по [TLS-инструкции](lan-tls-stand.md).
Согласовать реальные адреса, интерфейсы и порты вне Git. До регистрации проверить serverId;
при несовпадении прекратить проверку. Обычный TUI выполняет адресный probe по параметру:

```bash
client-tui/build/install/joint-tui/bin/joint-tui --probe "$PEER_ADDRESS:$PEER_BEACON_PORT"
client-tui/build/install/joint-tui/bin/joint-tui --discover
```

Изолированный клиент использует собственный каталог профиля и truststore:

```bash
env JOINT_CONFIG_DIR="$TEST_PROFILE_DIR" \
  JAVA_OPTS="-Djavax.net.ssl.trustStore=$TEST_TRUSTSTORE -Djavax.net.ssl.trustStorePassword=$TEST_TRUSTSTORE_PASSWORD -Djavax.net.ssl.trustStoreType=PKCS12" \
  client-tui/build/install/joint-tui/bin/joint-tui --plain --lang ru "$TEST_SERVER_URL"
```

Демонстрация: общий чат → `/dm USER` → `/group TITLE USER`; обмен UTF-8 в обе стороны,
`/reconnect`, `/lang en` и `/lang ru`. Перезапустить только тестовый сервер с прежними
данными/сертификатом, проверить автоматическое восстановление; затем перезапустить клиент
и проверить сессию/историю. Видимый JavaFX проверяется отдельно от headless GUI.
В выполненном опыте один координатор запускал оба реальных TUI через SSH; одноразовые
сценарии с параметрами машин намеренно не публикуются. Доски/Android/VPN-профили отсутствуют.

## Очистка и откат

Оба участника согласовали READY_TO_STOP и завершили CLEANUP_DONE. Тестовые процессы,
временные nft/WFP/Defender-разрешения и захваты удалены; основные процессы, VPN, SSH и
доступ в интернет сохранены. Изолированный Gradle daemon остановлен. Контрольные хеши
подтвердили сохранение основного JAR и firewall-конфига.

Не копировать PID, handles и UUID из чужого отчёта: получить их из текущей конфигурации,
проверить владельца/командную строку/комментарий правила, затем удалить только собственное.
Для nft сохранить ruleset до/после, проверить добавляемый файл и откатить точный handle:

```bash
sudo nft -a list ruleset
sudo nft -c -f "$TEST_RULES_FILE"
sudo nft -f "$TEST_RULES_FILE"
sudo nft delete rule inet filter input handle "$OWN_RULE_HANDLE"
```

Динамические WFP-разрешения исчезают при закрытии собственного helper/engine; исходные
блокирующие фильтры VPN не удаляются. Временное Defender-правило удаляется по собственному
уникальному имени, полученному при создании:

```powershell
Remove-NetFirewallRule -Name $OwnTestRuleName
```

Ни flush ruleset, ни отключения firewall/KillSwitch, ни слепого перезапуска сетевых служб
не было. Сырые сетевые конфигурации, captures и состояние конкретного хоста не публикуются.
Публичный граф содержит только обезличенные факты; локальные логи не являются его входом.

## Сборки и границы приёмки

- Arch baseline `build`: PASS 4m13; XML: 258 случаев, 0 failures/errors, 7 SKIP.
- Arch headless JavaFX: PASS 55 с.
- Windows исходный `ab95cb6 build`: FAIL, пять ошибок TempDir SQLite после завершения
  процесса. `server:build` и headless JavaFX отдельно PASS.
- Диагностика: 5/5 `ServerStopProbe` воспроизвели 27–34 мс удержания DB после exit;
  `ServerReleaseProbe` подтвердил возможность проверять готовность без изменений файлов.
- Фикс `2d036a8`: bounded exclusive-open DB/WAL/SHM только в JVM test fixtures;
  новый тест rename/delete после stop. Linux TUI integration PASS 1m28.
- Windows `2d036a8 build :client-desktop:guiTest --continue`: PASS 6m04; XML 259 случаев,
  0 failures/errors, 9 SKIP (250 выполнены). Исходный FAIL сохранён отдельно.
- Финальный `3be1ec8` на Windows: отдельный clone, installDist + новая stop-регрессия
  PASS 38 с, версия `0.17.6+120.3be1ec8`. Разница с полным прогоном — только версия и
  Linux-матрица; повтор всего набора для этой разницы не выполнялся.
- Arch `scripts/iteration-build.sh --gui` с отдельными XDG roots: PASS 2m30 + установка 2с;
  XML 259 случаев, 0 failures/errors, 7 SKIP. Установлены desktop/tui/server
  `Joint 0.17.6+120.3be1ec8` под `~/.local/*/joint-iterations/network-acceptance-run/`.
  Обычные `~/.local/bin/joint*` и JAR активного основного сервера не заменены; SHA-256 JAR
  до/после совпал (`cd06808e…ad159bd3`).

VPN-off, отключённый интернет, Android/телефон, другие сети и ревью другой моделью — SKIP.
Внешний CA+CRL, даже с успешным Schannel, не реализует автоматический выпуск сертификата,
TOFU/pinning, интерфейс доверия и защиту от downgrade. Сервер по умолчанию HTTP/WS.
