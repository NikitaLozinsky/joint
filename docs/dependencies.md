# Зависимости и проверка разрешения

Сверка 2 декабря 2026. Runtime-версии не менялись при подготовке публикации: версия
приложения остаётся 0.17.6, переход на другой транспорт или крупные версии библиотек
относится к отдельным карточкам. Источник прямых версий — `gradle/libs.versions.toml`,
Gradle wrapper — `gradle/wrapper/gradle-wrapper.properties`.

| Компонент | Закреплённая версия |
|---|---|
| Gradle wrapper | 9.6.0 |
| Spring Boot BOM/plugin | 4.1.2 |
| Jackson clients | 2.21.7; annotations 2.21 |
| JmDNS | 3.6.5 |
| SLF4J | 2.0.20 |
| JavaFX LTS | 21.0.13 |
| Lanterna | 3.1.5 |
| JUnit / AssertJ (dev) | 6.0.3 / 3.27.7 |

Отчёты `dependencies --configuration runtimeClasspath` для сервера, desktop, TUI,
client-core и protocol завершились PASS. Все версии
каталога закреплены; серверные транзитивные версии управляются Spring Boot BOM.
Публичный сервер зависимости не требует внешнего облачного аккаунта во время работы.

По 69 разрешённым Maven coordinates сервера и клиентов (без строк dependency constraints)
выполнен запрос к [OSV API](https://google.github.io/osv.dev/api/):
совпадающих опубликованных advisory в ответе — 0. Это проверка базы на дату
запроса, не гарантия отсутствия неизвестных уязвимостей; достижимость новых advisory
проверяется отдельно перед изменением версии. Полные ответы и build logs хранятся локально.

В master остаются только runtime/build зависимости. Тестовые JUnit, AssertJ, Monocle и
оснастка находятся в dev. Изменение производственных исходников между ветками не допускается.
