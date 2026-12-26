# Карточка 8.2 — переход клиентов на OkHttp

Ветка `feature/8-2-okhttp-clients`, база `4acc5bb`. Коммит `c6645ce` переводит
клиентов и тесты на OkHttp. Коммит `6520295` включает модуль в продуктовый экспорт.
[Карточка](../../../tasks/08/8.2.md) · [Этап 8](../stages/STAGE8_ANDROID_SPIKE_2026-12-21.md) ·
[Модули](../../platforms.md) · [Проверки](../../testing.md).

## Реализация

После [сравнения по D8](CARD8_1_OKHTTP_TRANSPORT_2026-12-05.md) фабрика ClientTransports
создаёт отдельный OkHttpTransport для каждого приложения. JointDesktopApp, PlainClient
и ScreenClient сохраняют его при смене аккаунта и закрывают при выходе, включая сбой
запуска. В тестах за закрытие отвечает TransportTestSupport. JdkTransport, перечисление
реализаций и переключатель Gradle, дочерних JVM и LAN удалены. Скрипт DiscoverySample
остаётся отдельным диагностическим инструментом. Android уже использовал этот модуль.

TransportContractTest переехал из testFixtures в test. Сохранены все 14 проверок OkHttp,
включая четыре кода закрытия, и 7 проверок ChatConnectionTest. Убраны 12 + 7 повторов
для удалённой реализации. ClientTransportsTest проверяет независимые экземпляры.
ScreenClientStartupTest воспроизводит отказ входа в полноэкранный режим. Теперь ошибка
не оставляет перенаправленный stderr, фоновый поиск и незакрытый транспорт.

Клиент отправляет ping раз в 15 секунд. За пропущенным pong следит OkHttp при следующем
интервале. Обычно тихий обрыв определяется за 15–30 секунд. Формат сообщений, проверка
сертификата, серверные лимиты, права и схема данных в карточке не менялись.

## Воспроизведение

Из корня без local.properties, с локальным кэшем зависимостей и JDK 21.

```bash
export GRADLE_USER_HOME="$HOME/.cache/joint-agent/gradle-home"
export JOINT_GRADLE_ARGS="--project-cache-dir $HOME/.cache/joint-agent/project-cache --max-workers=2 --offline"
unset ANDROID_HOME ANDROID_SDK_ROOT
./gradlew $JOINT_GRADLE_ARGS build --console=plain
./gradlew $JOINT_GRADLE_ARGS :client-jvm:test :client-tui:test :client-desktop:compileJava :server:compileTestJava
./gradlew $JOINT_GRADLE_ARGS build :client-desktop:guiTest lanSimulation --console=plain
ANDROID_HOME="$HOME/Android/Sdk" ./gradlew $JOINT_GRADLE_ARGS '-Dorg.gradle.jvmargs=-Xmx1536m -XX:MaxMetaspaceSize=768m' build
scripts/iteration-build.sh
```

## Проверки

- База до изменений — PASS, `BUILD SUCCESSFUL in 4m 38s`, 59 задач.
- На исходном коде с новым тестом запуска — ожидаемый FAIL, `1 test completed, 1 failed`.
  Проверка восстановления stderr выявила ошибку. После исправления целевой прогон —
  PASS, `BUILD SUCCESSFUL in 27s`, 25 задач. Отдельная мутация прав не применима.
- Продуктовый экспорт исходников из `c6645ce` сначала пропустил client-okhttp и оставил
  testFixturesImplementation без плагина. После правки экспортировано 162 файла.
  В отдельной копии `:client-tui:installDist :client-desktop:installDist :server:bootJar`
  — PASS, `BUILD SUCCESSFUL in 41s`, 27 задач выполнены. Обе команды версии вывели
  `Joint 0.17.6`. Проверены оба каталога lib с client-okhttp и okhttp-jvm 5.5.1.
- Приёмка без SDK — PASS, `BUILD SUCCESSFUL in 7m 53s`, 34 задачи выполнены,
  28 актуальны. XML для test, integrationTest и guiTest содержит 285 случаев,
  278 выполнены, 0 ошибок, 7 SKIP (шесть GUI в обычном build и реальный mDNS).
  Отдельно guiTest 10/10, серверная интеграция 65/65, TUI 11/11. Проверены снимки
  чата, смены языка и темы, потери связи и переподключения.
- LAN в Linux namespaces — PASS, `All 14 checks passed.` Поиск, резервные методы,
  сообщения, рестарт без повторов истории, «выдернутый кабель», автоматическое
  восстановление и ручной reconnect.
- С Android SDK — PASS, `BUILD SUCCESSFUL in 2m 22s`, 33 задачи выполнены,
  121 актуальна. Android JVM 5/5, lint 0 ошибок и 14 предупреждений. Сборщик также
  предупредил о версии XML SDK и устаревших возможностях Gradle. В debug APK
  и неподписанном release APK проверен build-info версии 0.17.6, сборка 140.
- Установка — PASS, `BUILD SUCCESSFUL in 2s` для build (58 из 59 задач актуальны)
  и `BUILD SUCCESSFUL in 2s` для установки. JavaFX, TUI и сервер показали
  `Joint 0.17.6+140.6520295.dirty (2026-12-21)`. Сервер владельца не запускался.
- Независимая проверка кода Astra 6.2 по диффу и журналам не выявила блокирующих
  замечаний. Проверяющий не запускал Gradle повторно. Самопроверка фильтра
  публикации прошла. Слияния, тега и push нет.

## Границы

Номер 0.17.6 сохранён по правилу старшей версии в Git. Метка dirty означает, что
в сборке участвовали также исходные локальные изменения, включая 11.5 и 12.7.
Они не входят в коммиты 8.2. После установки восстановлено локальное значение
0.12.7 из незакоммиченного изменения build.gradle.kts. Следующая сборка из этой
рабочей копии унаследует именно его.

SKIP — Windows, видимое окно, реальные два ПК, телефон и эмулятор. LAN проверялась
в изолированных сетевых пространствах имён. Этап TLS ещё открыт. Следующий шаг —
11.1 для разблокировки 11.2. [Демонстрация](../stages/STAGE8_ANDROID_SPIKE_2026-12-21.md).

## Граф и очередь

До обновления было 5082 узла, из них 1805 семантических. После удаления старого
транспорта, переноса теста и добавления отчётов осталось 5073 узла,
включая 1807 семантических. Сохранены все прежние семантические узлы. Карточка
связана с отчётом, реализацией и тестами. В очереди 19 из 74 карточек выполнены.
