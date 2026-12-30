# Карточка 13.2 · Вход и доверие на Android

**Дата:** 30.12.2026  
**Карточка:** [13.2](../../../tasks/13/13.2.md) · P0 · Ядро  
**Ловушки и контракты:** A3, A7, A8, A10, A13, C6, C9.1, D13, T7, U2.

## Что сделано

1. **Хранилище доверия серверов C6 (`ServerTrustStore.kt`):**
   - Создан [ServerTrustStore.kt](../../../client-android/src/main/java/org/milk13/joint/android/ServerTrustStore.kt): поиск сохранённых записей по каноническому `host:port` независимо от схемы (чтобы ввод `host:port` или `http://` не обходил привязанный HTTPS-сервер), разрешение отпечатка `fingerprintFor(URI)` для `OkHttpTransport.withPins` (HTTPS и WSS), `confirmFingerprint`, `rememberHttp` (с запретом понижения TLS → HTTP), `evaluate` (анонимная проба C6 без секретов) и `accept` (с запретом подтверждения `DOWNGRADE`).
   - Отслеживается флаг `expired` и дата окончания сертификата `expiredDateUtc` (`ProbeResult.certNotAfter`).

2. **Многоаккаунтный сейф токенов и интеграция C6 в сессию (`TokenVault.kt`, `JointSession.kt`):**
   - Обновлён [TokenVault.kt](../../../client-android/src/main/java/org/milk13/joint/android/TokenVault.kt): ключи аккаунтов вида `scheme://host:port|username`, строгая изоляция нескольких аккаунтов как между серверами, так и на одном сервере; выход (`removeAccount`) удаляет только текущий аккаунт.
   - Обновлён [JointSession.kt](../../../client-android/src/main/java/org/milk13/joint/android/JointSession.kt): весь REST/WebSocket-транспорт переведён на `OkHttpTransport.withPins`, добавлено состояние `Screen.TRUST`, проверка C6 выполняется до передачи пароля или токена как при новом подключении (`connectToServer`), так и при переключении на сохранённый аккаунт (`resumeSavedSession`). При отказе (`cancelPendingTrust`) прежний отпечаток и профили не изменяются. Добавлен переход `addAccountOnCurrentServer()` для добавления/входа под вторым аккаунтом на текущем доверенном сервере.

3. **Интерфейс доверия и входа на Jetpack Compose (`MainActivity.kt`):**
   - В [MainActivity.kt](../../../client-android/src/main/java/org/milk13/joint/android/MainActivity.kt) добавлен экран `TrustScreen`: краткий отпечаток C9.1 (`Fingerprints.display`), показ прежнего и нового отпечатков при `CERTIFICATE_CHANGED`, красное предупреждение с датой окончания сертификата при `expired`, блокирующий экран `DOWNGRADE` без кнопки подтверждения, обработка кнопки «Назад».
   - В `ChatScreen` добавлена постоянная плашка `unencryptedBadge` для HTTP-режима, в `SettingsScreen` — отображение сохранённого отпечатка (`settingsFingerprint`) и кнопка добавления аккаунта (`addAccountButton`), в `AuthScreen` — поддержка режимов регистрации (`invite` с полем кода приглашения и `closed`).

4. **Исправление кроссплатформенной пробы на Android Conscrypt (`OkHttpTransport.java`):**
   - В реальном прогоне на Android API 37 обнаружено, что при ответе plain HTTP-сервера Tomcat (`HTTP/1.1 400`) на TLS `ClientHello` стек Conscrypt/BoringSSL выбрасывает `SSLException("Unable to parse TLS packet header")` (или `WRONG_VERSION_NUMBER` в цепочке причин). В [OkHttpTransport.java](../../../client-okhttp/src/main/java/org/milk13/joint/client/okhttp/OkHttpTransport.java) `plaintextResponse(...)` расширен обходом цепочки `getCause()` и распознаванием этих сообщений Conscrypt при неизменной защите: если сертификат уже был получен (`recording.fingerprint() != null`), переход на HTTP невозможен.

5. **Тесты:**
   - Модульные тесты: [ServerTrustStoreTest.kt](../../../client-android/src/test/java/org/milk13/joint/android/ServerTrustStoreTest.kt) (все состояния C6, совпадение по `host:port`, запрет downgrade, отказ с сохранением прежнего отпечатка, истёкший сертификат, проверка отсутствия отправки токена до подтверждения) и расширенный [TokenVaultTest.kt](../../../client-android/src/test/java/org/milk13/joint/android/TokenVaultTest.kt) (несколько аккаунтов на одном сервере).
   - Инструментальный тест на эмуляторе: [AndroidTrustInstrumentedTest.kt](../../../client-android/src/androidTest/java/org/milk13/joint/android/AndroidTrustInstrumentedTest.kt) против трёх реальных процессов `joint-server.jar` через `adb reverse` (TLS A, TLS B с другим сертификатом, HTTP C): первый TLS + C9.1 + регистрация, второй аккаунт на том же сервере и переключение обратно без повторного запроса доверия, смена сертификата + отказ с сохранением `pinA`, блокировка `DOWNGRADE` без кнопки подтверждения, истёкший сертификат с датой `2025-01-15`, HTTP-режим с постоянной плашкой `unencryptedBadge`.

## Матрица проверок (A13: сборка APK, эмулятор и физический телефон раздельно)

| Уровень проверки | Статус | Команда и результат |
|---|---|---|
| **Сборка APK и unit-тесты Android** | **PASS** | `ANDROID_HOME="$HOME/Android/Sdk" ./gradlew :checkSources :client-android:testDebugUnitTest :client-android:assembleDebug :client-android:assembleDebugAndroidTest`: `:checkSources` PASS, `:client-android:testDebugUnitTest` **11/11 PASS** (`JointSessionTest` 3, `ServerAddressValidationTest` 3, `ServerTrustStoreTest` 2, `TokenVaultTest` 3). |
| **Эмулятор Android (headless KVM) + 3 реальных сервера** | **PASS** | `AVD Medium_Phone_API_37.0` (API 37) + 3 экземпляра `joint-server.jar` (TLS A, TLS B, HTTP C через `adb reverse`), `:client-android:connectedDebugAndroidTest` (`29s`): **6/6 PASS** (`AndroidSessionInstrumentedTest` 2, `AndroidTrustInstrumentedTest` 2, `GoldenCodecInstrumentedTest` 1, `MessagesInstrumentedTest` 1). |
| **Гигиена `Logcat` (T7)** | **PASS** | После прогона `adb logcat -d` проверен на маркерные пароли (`joint-secret-alpha-132`, `joint-secret-beta-132`, `joint-secret-http-132`), `Authorization: Bearer` и ключи Keystore: **0 совпадений** на **17 911 строк**. |
| **JVM TLS / подмена без Android SDK (A3)** | **PASS** | `env -u ANDROID_HOME -u ANDROID_SDK_ROOT ./gradlew :checkSources :client-okhttp:test :server:integrationTest --tests "*PinnedTls*" --tests "*Spoofing*"` (`12s`): PASS. |
| **Физический телефон** | **SKIP** | Физический смартфон по USB/Wi-Fi в этом прогоне не подключался; приёмка на физическом устройстве выполняется владельцем отдельно (A13). |
