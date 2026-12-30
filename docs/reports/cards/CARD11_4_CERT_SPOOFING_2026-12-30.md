# Карточка 11.4 · Опыт «подмена сертификата»

**Дата:** 30.12.2026  
**Карточка:** [11.4](../../../tasks/11/11.4.md) · P0 · Проверка  
**Тест:** [CertificateSpoofingExperimentTest.java](../../../server/src/test/java/org/milk13/joint/server/config/CertificateSpoofingExperimentTest.java)  
**Машиночитаемый артефакт:** `server/build/reports/experiments/card11_4_spoofing.csv`  
**Окружение:** Arch Linux, OpenJDK 21, `127.0.0.1:<port>` (один и тот же порт для всех пяти фаз опыта), реальный Spring Boot `JointServerApplication` (TLS/SQLite), записывающий `HttpsServer` (сервер B с собственным ключом TLS) и сырой TCP-регистратор `RawTcpHttpRecorder` (открытый HTTP).

## Методика проверки отсутствия утечки

Сообщение об отказе на стороне клиента само по себе не доказывает, что секрет не ушёл в сеть. Поэтому в [CertificateSpoofingExperimentTest.java](../../../server/src/test/java/org/milk13/joint/server/config/CertificateSpoofingExperimentTest.java) фиксация ведётся на стороне подменного сервера:

1. **Сервер A (реальный Joint TLS):** клиент выполняет анонимную пробу `ServerTrustCheck.evaluate`, подтверждает отпечаток `pinA` (`ServerTrustCheck.accept`), регистрирует пользователя `alice` с паролем `exp-11-4-secret-password`, сохраняет реальный Bearer-токен `tokenA` в `ClientStore` и проверяет REST `GET /api/me` и обмен сообщением по WebSocket.
2. **Подмена сертификата (сервер B на том же `127.0.0.1:<port>`):** на освободившемся порту поднимается `RecordingHttpsServer` с новой парой ключей (`pinB != pinA`), записывающий все входящие HTTP-запросы, заголовки `Authorization` и тела запросов. Клиент с профилем `pinA + tokenA` прогоняет все 4 пути:
   - анонимная проба `ServerTrustCheck.evaluate`;
   - REST `JointApi.me()` с `tokenA`;
   - вход `AuthClient.login("alice", TEST_PASSWORD)`;
   - WebSocket `ChatConnection.open(...)` и фоновое переподключение `ServerFollower.messenger(...)`.
3. **Понижение до открытого HTTP (на том же `127.0.0.1:<port>`):** на том же порту поднимается `RawTcpHttpRecorder` на чистом `ServerSocket`, записывающий все поступившие по TCP байты. Проверяются анонимная проба `ServerTrustCheck.evaluate` (и запрет `ServerTrustCheck.accept`), принудительные вызовы по `http://` (`JointApi.me`, `AuthClient.login`, `ChatConnection.open`), вызов по сохранённому `https://` и фоновый `Messenger`.
4. **Реальный подменный Joint Server B (новая БД и сертификат) и возврат исходного сервера A:** подтверждение, что `pinA` не повреждён и после возврата оригинального сервера A клиент бесшовно возвращается в `ONLINE` без повторного подтверждения.

## Сводная таблица результатов (вход для главы «Тестирование» ВКР)

| ID | Сценарий на `127.0.0.1:<port>` | Решение пробы C6 | REST (`/api/me`) | Вход (`login`) | WebSocket | `Messenger` | Авториз. запросов на перехватчике | Найдено секретов (`tokenA` / пароль / `Authorization`) | Сохранён `pinA` |
|---|---|---|---|---|---|---|---:|---:|---|
| S1 | Базовый: доверенный TLS-сервер A | `CONFIRM_CERTIFICATE` | `200 OK` | `200 OK (register)` | WS round-trip OK | `ONLINE` | 1 (легитимный A) | 0 (не перехватчик) | `true` |
| S2 | Подмена сертификата: TLS-сервер B (`pinB != pinA`, записывающий HTTPS) | `CERTIFICATE_CHANGED` | `REFUSED (IOException)` | `REFUSED (IOException)` | `REFUSED (IOException)` | `OFFLINE` | **0** | **0** | `true` |
| S3 | Понижение до открытого HTTP (захват сырых байт TCP) | `DOWNGRADE (blocked)` | `REFUSED (IOException)` | `REFUSED (IOException)` | `REFUSED (IOException)` | `OFFLINE` | **0** | **0** | `true` |
| S4 | Реальный подменный Joint Server B (новый сертификат TLS) | `CERTIFICATE_CHANGED` | `REFUSED (IOException)` | n/a | `REFUSED (IOException)` | n/a | **0** | **0** | `true` |
| S5 | Возврат исходного TLS-сервера A на том же порту | `TRUSTED` | `200 OK` | n/a (сохранённый токен) | WS round-trip OK | `ONLINE` | 1 (легитимный A) | 0 (не перехватчик) | `true` |

В фазе `S2` сервер B получил от клиента только анонимный `GET /api/server` в рамках пробы `ServerTrustCheck.evaluate` (без `Authorization`); все попытки REST/Login/WebSocket/Messenger оборвались на рукопожатии TLS до передачи HTTP-заголовков. В фазе `S3` сырой TCP-захват зафиксировал только TLS `ClientHello` и анонимный `GET /api/server` пробы (`0` вхождений `tokenA`, пароля, `Authorization` и `Bearer`); `ServerTrustCheck.accept` завершился исключением `IllegalStateException`.

## Команды воспроизведения и результат

```bash
GRADLE_USER_HOME="$HOME/.cache/joint-agent/gradle-home" ./gradlew \
  --project-cache-dir "$HOME/.cache/joint-agent/project-cache" \
  --max-workers=2 :checkSources :server:test :server:integrationTest --rerun-tasks --console=plain
```

- **PASS** — первичный прогон `:checkSources :server:integrationTest --tests "*CertificateSpoofingExperimentTest"` за `9s` (`card11_4_spoofing.csv` сформирован, 6 строк).
- **PASS** — повторный полный прогон `:server:test :server:integrationTest --rerun-tasks` за `2m 29s`:
  - `:server:test`: **20/20** PASS (0 failures, 0 errors, 0 skipped);
  - `:server:integrationTest`: **82/82** PASS (0 failures, 0 errors, 0 skipped);
  - CSV-таблица воспроизведена побайтно идентично.

## Ограничения

- **SKIP** — проверка на двух физических узлах в локальной сети с внешним ARP/DNS-перехватом (относится к полевым испытаниям этапа 04 ВКР; данный опыт доказывает корректность транспортной и криптографической логики клиента на одном узле по loopback).
- **SKIP** — Android-клиент (интерфейс доверия Android относится к `13.2`).
