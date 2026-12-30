# Карточка 13.1 · Сессия Android

**Дата:** 30.12.2026  
**Карточка:** [13.1](../../../tasks/13/13.1.md) · P0 · Ядро  
**Ловушки и контракты:** A3, A7, A8, A10, A11, A13, D7, D9, D13, T7, U2.

## Что сделано

1. **Сейф токенов на Android Keystore (`TokenVault.kt`, A10, T7):**
   - Создан [TokenVault.kt](../../../client-android/src/main/java/org/milk13/joint/android/TokenVault.kt) с прямой реализацией `AndroidKeystoreCipher` (ключ `AES-256-GCM` в `AndroidKeyStore`, `AES/GCM/NoPadding`, случайный IV на каждое шифрование, без устаревшей библиотеки `security-crypto`).
   - Токены изолированы по каноническому ключу сервера `scheme://host:port`; `RestoredSession.toString()` скрывает токен; в `SharedPreferences` сохраняется только Base64-шифртекст.
   - При утрате ключа Keystore или повреждении шифртекста нечитаемые записи безопасно удаляются без падения, возвращается `RestoreResult.KeyLost` и автоматический вход блокируется.

2. **Сессия уровня приложения (`JointApp.kt`, `JointSession.kt`, A7, A8):**
   - Обновлён [JointSession.kt](../../../client-android/src/main/java/org/milk13/joint/android/JointSession.kt): восстановление активной сессии из `TokenVault` при перезапуске процесса, сохранение языка (`system`/`en`/`ru`) и темы (`system`/`light`/`dark`), переключение между сохранёнными серверами с использованием строго токена выбранного сервера, очистка токена текущего сервера при `logout()` и `SIGNED_OUT` (без затрагивания остальных серверов).

3. **Навигация, темы по `docs/design.md`, язык через `Messages` и значок из `branding/`:**
   - В [Color.kt](../../../client-android/src/main/java/org/milk13/joint/android/ui/theme/Color.kt) и [Theme.kt](../../../client-android/src/main/java/org/milk13/joint/android/ui/theme/Theme.kt) перенесена официальная палитра Joint из [docs/design.md](../../design.md): Alabaster Violet (светлая) и Obsidian Lavender (тёмная), режимы `system` / `light` / `dark`.
   - В [MainActivity.kt](../../../client-android/src/main/java/org/milk13/joint/android/MainActivity.kt) добавлены экран настроек (`SettingsScreen` с выбором языка и темы, информацией об аккаунте, сменой сервера и выходом), нижняя навигация (`NavigationBar` при активной сессии), обработка кнопки «Назад», список сохранённых серверов на стартовом экране и логотип из `branding/`.
   - Из `branding/joint-icon-256.png` сформированы `drawable/joint_logo.png`, `drawable/ic_joint_foreground.png` и launcher-иконки `mipmap-mdpi..xxxhdpi/ic_launcher*.png` + адаптивный `ic_launcher.xml` на фоне `#0B0A10`.
   - Добавлены симметричные ключи `settings.theme*` и `settings.language.en/ru` в `client-texts` (`messages.properties` и `messages_ru.properties`, U2).

4. **Тесты:**
   - [TokenVaultTest.kt](../../../client-android/src/test/java/org/milk13/joint/android/TokenVaultTest.kt) и расширенный [JointSessionTest.kt](../../../client-android/src/test/java/org/milk13/joint/android/JointSessionTest.kt) (модульные тесты шифрования, разделения серверов, перезапуска процесса, выхода, утраты ключа и повреждения шифртекста).
   - [AndroidSessionInstrumentedTest.kt](../../../client-android/src/androidTest/java/org/milk13/joint/android/AndroidSessionInstrumentedTest.kt) (реальный `AndroidKeyStore`, удаление ключа из Keystore, пересоздание `MainActivity` при повороте, смена языка/темы и навигация).
   - Обновлён [GoldenCodecInstrumentedTest.kt](../../../client-android/src/androidTest/java/org/milk13/joint/android/GoldenCodecInstrumentedTest.kt) под все DTO протокола, включая 6 новых записей `14.1`.

## Матрица проверок (A13: сборка APK, эмулятор и физический телефон раздельно)

| Уровень проверки | Статус | Команда и результат |
|---|---|---|
| **Сборка APK и unit-тесты** | **PASS** | `ANDROID_HOME="$HOME/Android/Sdk" ./gradlew :checkSources :client-texts:test :client-android:testDebugUnitTest :client-android:assembleDebug :client-android:assembleDebugAndroidTest` (`19s`): APK `client-android/build/outputs/apk/debug/client-android-debug.apk` (`13M`), `:client-android:testDebugUnitTest` **8/8 PASS**, `:checkSources` PASS. |
| **Сборка без Android SDK (A3)** | **PASS** | `env -u ANDROID_HOME ./gradlew :checkSources :client-texts:test` (`790ms`): PASS (модуль Android пропускается без ошибок). |
| **Эмулятор Android (headless KVM)** | **PASS** | `AVD Medium_Phone_API_37.0` (API 37, `-no-window -no-audio -gpu swiftshader_indirect`), `:client-android:connectedDebugAndroidTest` (`1m 14s`): **4/4 PASS** (`GoldenCodecInstrumentedTest`, `MessagesInstrumentedTest`, `AndroidSessionInstrumentedTest` × 2: реальный `AndroidKeyStore`, удаление ключа, смена языка/темы, `recreate()`). |
| **Физический телефон** | **SKIP** | Физический смартфон по USB/Wi-Fi не подключался в рамках данного прогона; проверка на физическом устройстве выполняется владельцем отдельно (A13). |
