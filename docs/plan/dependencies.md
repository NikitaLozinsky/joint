# Зависимости и проверка разрешения

Версии по [каталогу Gradle](../../gradle/libs.versions.toml), [wrapper](../../gradle/wrapper/gradle-wrapper.properties) и [модулю Android](../../client-android/build.gradle.kts) на 27.12.2026. Сборка использует JDK 21, общий код компилируется для Java 17.

| Компонент | Закреплённая версия |
|---|---|
| Gradle wrapper | 9.6.0 |
| Spring Boot BOM/plugin | 4.1.2 |
| Jackson clients | 2.21.7; annotations 2.21 |
| OkHttp | 5.5.1 |
| Android Gradle Plugin / Compose plugin | 9.1.1 / 2.0.21 |
| Android min / target / compile SDK | 26 / 36 / 37 |
| Bouncy Castle bcpkix-jdk18on (только сервер) | 1.87 |
| JmDNS | 3.6.5 |
| SLF4J | 2.0.20 |
| JavaFX LTS | 21.0.13 |
| Lanterna | 3.1.5 |
| JUnit / AssertJ (dev) | 6.0.3 / 3.27.7 |

## Историческая проверка 2 декабря 2026

Результаты относятся к составу до перехода на OkHttp и интеграции Android.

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
