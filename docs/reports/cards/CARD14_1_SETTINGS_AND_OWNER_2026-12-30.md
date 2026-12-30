# Карточка 14.1 · Настройки и первый владелец

**Дата:** 30.12.2026  
**Карточка:** [14.1](../../../tasks/14/14.1.md) · P0 · Ядро  
**Контракты и решения:** C5, C9.2, D14, DB3–DB9, PR3–PR4, S6, T7, U1–U10.

## Что сделано

1. **Протокол и совместимость (`protocol`):**
   - Добавлен код ошибки `ErrorCodes.REGISTRATION_CLOSED = "registration_closed"`.
   - В `ProtocolConstants` добавлены пути `/api/admin/settings`, `/api/admin/invites`, `/api/admin/audit`, `/api/server/owner`, константы `RegistrationModes` (`open`, `approval`, `invite`, `closed`), `SettingKeys` и лимиты.
   - Аддитивно расширены `AuthRequest` (необязательное поле `invite`, скрывается в `toString()`) и `ServerInfo` (необязательное поле `registration`).
   - Добавлены 6 новых DTO (`ServerSettings`, `UpdateServerSettingsRequest`, `CreateInviteRequest`, `InviteResponse`, `AuditEntry`, `TransferOwnerRequest`) с `@JsonProperty` и скрытием секретов в `toString()`.
   - Обновлены эталонные JSON-сэмплы `protocol/src/test/resources/golden/*`, `GoldenFilesTest` и таблица маршрутов в [docs/protocol.md](../../protocol.md).

2. **Миграция V8 и серверное хранилище (`server`):**
   - Добавлена миграция [V8__server_settings_audit_invites.sql](../../../server/src/main/resources/db/migration/V8__server_settings_audit_invites.sql) с таблицами `server_settings`, `audit_log`, `invites` и `join_requests` (C9.2, задел для `17.4`), с явными политиками внешних ключей (`ON DELETE SET NULL`/`CASCADE`).
   - Реализованы [ServerSettingsRepository.java](../../../server/src/main/java/org/milk13/joint/server/admin/ServerSettingsRepository.java), [AuditRepository.java](../../../server/src/main/java/org/milk13/joint/server/admin/AuditRepository.java), [InviteRepository.java](../../../server/src/main/java/org/milk13/joint/server/admin/InviteRepository.java) (80-битный Crockford Base32 код, хранение только SHA-256, атомарное списание использования).
   - Реализован [ServerSettingsService.java](../../../server/src/main/java/org/milk13/joint/server/admin/ServerSettingsService.java) с приоритетом источников D14: параметры, явно заданные в CLI/окружении/внешних файлах, сильнее БД и помечаются как `locked` (запрет перезаписи через API, 403).
   - Реализован [OwnerBootstrap.java](../../../server/src/main/java/org/milk13/joint/server/admin/OwnerBootstrap.java): создаёт владельца из `JOINT_OWNER_USERNAME` + `JOINT_OWNER_PASSWORD` или `JOINT_OWNER_PASSWORD_FILE` **до старта сетевого коннектора Tomcat** (в конструкторе бина при инициализации контекста). Некорректная/частичная конфигурация прерывает запуск без открытия сети и без открытой регистрации; повторный запуск на существующей БД идемпотентен и не перезаписывает владельца.
   - Реализованы [AdminService.java](../../../server/src/main/java/org/milk13/joint/server/admin/AdminService.java) и [AdminController.java](../../../server/src/main/java/org/milk13/joint/server/admin/AdminController.java): настройки, генерация приглашений, журнал аудита с пагинацией `before`/`limit`, атомарная передача владения `PUT /api/server/owner` с проверкой пароля (понижение себя до `admin` → повышение цели до `owner` в одной транзакции + `UserUpdatedPayload` обоим клиентам).
   - В [AuthService.java](../../../server/src/main/java/org/milk13/joint/server/auth/AuthService.java) поддержаны режимы `open`, `invite`, `closed` и атомарное списание приглашения в `BEGIN IMMEDIATE` транзакции; в [UserService.java](../../../server/src/main/java/org/milk13/joint/server/auth/UserService.java) добавлена запись `role.changed` в `audit_log`; в `ServerInfoController` и `BeaconResponder` подключены живые `serverName`, `registration` и флаг `Features.ADMIN`.

3. **Клиент и JavaFX-раздел администратора (`client-core`, `client-texts`, `client-desktop`):**
   - Расширены `AuthClient` (`register(..., invite)`), `JointApi` и `Messenger` (5 новых методов администрирования).
   - Добавлены 35 симметричных RU/EN ключей `admin.*`, `login.invite*`, `error.registration_closed` в `messages.properties` и `messages_ru.properties`.
   - Создан [AdminSheet.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/admin/AdminSheet.java), подключена кнопка `#admin` в [MainView.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/shell/MainView.java) (видна только `owner`/`admin` при `Features.ADMIN`, автообновление и закрытие при понижении роли), в [LoginView.java](../../../client-desktop/src/main/java/org/milk13/joint/client/desktop/LoginView.java) добавлена поддержка режимов `invite` (`#inviteCode`) и `closed` (`#registrationNote`, скрытие `#register`).
   - Обновлены `McpClient.java` и `McpTools.java`.

## Проверки (PASS)

- **Полная сборка и тесты:**
  - `:checkSources`, `:protocol:animalsnifferMain`, `:client-core:animalsnifferMain`, `:client-texts:test` — **PASS**.
  - `:protocol:test` — **123/123 PASS** (включая все golden JSON).
  - `:server:test` — **20/20 PASS**; `:server:integrationTest` — **87/87 PASS**, включая:
    - [AdminSettingsAndBootstrapTest.java](../../../server/src/test/java/org/milk13/joint/server/admin/AdminSettingsAndBootstrapTest.java): bootstrap владельца из `password-file` до сети, гонка 8 одновременных регистраций (ни один внешний пользователь не стал `owner`), повтор запуска без файла пароля и с другим env-именем, прерывание старта на 8 ошибочных конфигурациях, гонка 8 регистраций на пустой БД в dev-режиме (ровно 1 `owner`), гонка 6 регистраций по одноразовому приглашению (ровно 1 успех), D14-блокировка `default-role`, режимы `open`/`invite`/`closed`, RBAC (`anon`/`member`/`admin`/`owner`), передача владения и проверка отсутствия паролей/токенов/кодов в `audit_log` (T7).
    - [MigrationTest.java](../../../server/src/test/java/org/milk13/joint/server/MigrationTest.java): миграция V5 → V8 с резервной копией `joint-schema-v5-*.db`, сохранением досок и проверкой `pragma_foreign_key_check = 0`.
    - `RoleConfigurationTest`, `ProtocolDocTest`, `ChatApiTest` — **PASS**.
  - `:client-tui:integrationTest` — **13/13 PASS**.
  - `:client-desktop:guiTest` — **18/18 PASS** (включая `DesktopUiTest#adminSheetManagesSettingsInvitesAuditAndOwnershipTransfer`), визуально проверены все 3 снимка (`14-1-admin-owner-en.png`, `14-1-admin-narrow-ru.png`, `14-1-admin-demoted-readonly.png`).
  - MCP smoke-тесты `scripts/test-joint-mcp.py` и `scripts/test-joint-client-mcp.py` — **PASS**.

## Ограничения

- **SKIP** — режим заявок `approval` и эндпоинты `join-requests` (таблица `join_requests` создана миграцией V8 по контракту C9.2; реализация режима относится к карточке `17.4`).
- **SKIP** — консольный мастер первого запуска (`14.2`), контейнер (`14.3`), физический дисплей и Windows 11.
