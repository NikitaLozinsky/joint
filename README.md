<a name="top"></a>
<h1 align="center">Joint</h1>
<p align="center">
  Team chat on your own local network, from a desktop window or a terminal.<br>
  Командный чат в вашей локальной сети, на рабочем столе и в терминале.<br><br>
  <i>JavaFX · Spring Boot · SQLite · WebSocket · Kotlin / Compose</i>
</p>

<p align="center">
  <a href="https://github.com/NikitaLozinsky/joint/actions/workflows/build.yml"><img alt="Product build" src="https://img.shields.io/github/actions/workflow/status/NikitaLozinsky/joint/build.yml?branch=master&label=build&style=flat-square"></a>
  <a href="https://github.com/NikitaLozinsky/joint/actions/workflows/build.yml?query=branch%3Adev"><img alt="Development checks" src="https://img.shields.io/github/actions/workflow/status/NikitaLozinsky/joint/build.yml?branch=dev&label=dev%20tests&style=flat-square"></a>
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/badge/license-MIT-3F826B?style=flat-square"></a>
  <a href="https://github.com/NikitaLozinsky/joint/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/NikitaLozinsky/joint?style=flat-square&color=C69A54"></a>
  <a href="https://github.com/NikitaLozinsky/joint/issues"><img alt="Issues" src="https://img.shields.io/github/issues/NikitaLozinsky/joint?style=flat-square&color=C69A54"></a>
</p>
<p align="center">
  <img alt="JDK 21" src="https://img.shields.io/badge/JDK-21-23434c?style=flat-square">
  <img alt="Linux and Windows" src="https://img.shields.io/badge/desktop-Linux%20%2B%20Windows-275343?style=flat-square">
  <img alt="Android preview" src="https://img.shields.io/badge/Android-preview-704827?style=flat-square">
  <img alt="English and Russian" src="https://img.shields.io/badge/UI-EN%20%2F%20RU-57478a?style=flat-square">
</p>
<p align="center">
  <a href="#english">English</a> · <a href="#install">Quick start</a> · <a href="#architecture">Architecture</a>
  &nbsp; | &nbsp;
  <a href="#русский">Русский</a> · <a href="#start-ru">Быстрый старт</a> · <a href="#архитектура">Архитектура</a>
  <br><a href="https://github.com/NikitaLozinsky/joint/tree/dev/tasks">Tasks · Задания</a> &nbsp; | &nbsp; <a href="https://github.com/NikitaLozinsky/joint/tree/dev/docs">Docs · Документация</a>
</p>

<p align="center"><img src="branding/screens/chat.png" width="860" alt="Joint desktop showing two clients exchanging messages in general chat and an unread direct message / Общий чат и непрочитанное личное сообщение"></p>

## English

### Overview

One computer runs Joint. Everyone else connects to it over the LAN. The server keeps accounts, chat history and tasks in a local SQLite database. Once built, it can run without internet access or a cloud account. Clients still need a route to the server.

> [!WARNING]
> Default HTTP/WS still sends credentials and messages in clear text until TLS becomes the default (`11.6`). Use test accounts on an isolated network. The server can [generate its own certificate](https://github.com/NikitaLozinsky/joint/blob/dev/docs/quickstart-linux.md#server-certificate) or load an external PKCS12 store, and desktop, terminal and Android clients verify certificate fingerprints before sending passwords or tokens.

### Features

| Area | What you can do |
|---|---|
| Desktop and terminal | Switch accounts, read history, open direct chats, create and manage groups (rename, remove members, leave, transfer ownership), and switch between English and Russian. |
| TLS and trust | Verify short certificate fingerprints before signing in across JavaFX, TUI and Android; block HTTPS → HTTP downgrades; warn on certificate changes or expiry without leaking tokens; show a permanent unencrypted badge in HTTP test mode. |
| Discovery | Find servers via mDNS, UDP broadcast or a bounded subnet scan, follow server address moves verified by server UUID and TLS fingerprint, or enter an address manually. |
| Access and admin | Bootstrap the first owner before network access, manage server settings and roles (with CLI/env lock precedence), switch registration modes (`open`, `invite`, `closed`), issue one-time invite codes, transfer ownership, and inspect the audit log. |
| Task boards | Create Kanban, Scrum, Waterfall or empty boards, edit columns and cards in the JavaFX desktop client, track personal tasks in the task summary view, and synchronize changes across clients. |
| Reconnection | Catch up on missed messages and board versions. A running client retries offline sends younger than ten minutes. Closing it discards pending sends. |
| Android preview | Verify TLS certificate fingerprints, keep per-account session tokens encrypted in Android Keystore (AES-256-GCM), switch accounts and servers, pick light/dark theme and language, and use general chat. |

<details>
<summary>Screenshots · group chat in dark mode, roles and narrow layout</summary>

![Russian group chat in dark mode](branding/screens/dark.png)

<p align="center">
  <img width="64%" src="branding/screens/roles.png" alt="Managing roles">
  <img width="29%" src="branding/screens/narrow.png" alt="Chat with bottom navigation">
</p>

</details>

<a name="install"></a>
### Installation and usage

Use **JDK 21**. Run commands from the repository root. The first build downloads dependencies. Android SDK is optional. Choose your shell and keep the server running in the first terminal.

<details open>
<summary>Linux · Bash</summary>

```bash
./gradlew build :client-desktop:installDist :client-tui:installDist
java -jar server/build/libs/joint-server.jar
```

In a second terminal, start the desktop client.

```bash
client-desktop/build/install/joint-desktop/bin/joint-desktop
```

In a third terminal, start the text client.

```bash
client-tui/build/install/joint-tui/bin/joint-tui --plain http://127.0.0.1:27346
```

</details>

<details>
<summary>Windows · PowerShell</summary>

```powershell
.\gradlew.bat build :client-desktop:installDist :client-tui:installDist
java -jar server/build/libs/joint-server.jar
```

Run each client in its own terminal.

```powershell
.\client-desktop\build\install\joint-desktop\bin\joint-desktop.bat
```

```powershell
.\client-tui\build\install\joint-tui\bin\joint-tui.bat --plain http://127.0.0.1:27346
```

</details>

#### Try it with two accounts

1. On a fresh server, enter `127.0.0.1:27346` in the desktop client and register `alice`. Register `bob` in the terminal. On another computer, use the server's LAN address instead of loopback.
2. Send `Build ready` in general chat. Confirm it appears in both clients.
3. In the plain terminal, enter `/dm alice` and send a reply. The desktop shows a separate conversation. Try `/chats`, `/lang ru`, `/lang en` and `/quit`.

### Architecture

```mermaid
flowchart TD
  FX[JavaFX]:::ui --> Core[Messenger + BoardStore]:::core
  T[Terminal]:::ui --> Core
  A[Android Compose]:::ui --> Core
  Core --> H[OkHttp]:::core
  H -->|REST + WebSocket| S[Spring Boot]:::server
  S -->|JDBC| DB[(SQLite)]:::db
  classDef ui fill:#23434c,stroke:#73b1c4,color:#fff
  classDef core fill:#44396c,stroke:#bca5ff,color:#fff
  classDef server fill:#704827,stroke:#deb175,color:#fff
  classDef db fill:#275343,stroke:#84bf9e,color:#fff
```

A board belongs to a group or general chat. Each write increments the board version. The REST response and the WebSocket event carry the same patch. Clients ignore duplicates and reload an open board after a version gap.

### Build and verification

Use `master` to run the product. Switch to `dev` for the tests, architecture and [roadmap](https://github.com/NikitaLozinsky/joint/blob/dev/docs/roadmap.md). Run the full build and headless JavaFX checks on Linux from `dev`.

```bash
./gradlew build :client-desktop:guiTest
./gradlew :server:integrationTest --tests '*MessengerIntegrationTest.boardsCatchUpAfterNetworkLoss'
```

<details>
<summary>Linux user install and Android debug build</summary>

Install under the current user. Stop the demo JAR before starting another server on the same port.

```bash
./gradlew :packaging-linux:buildAndInstall
joint-server start
```

Launch `joint` or `joint-tui`. To build the Android preview, set `ANDROID_HOME` to an SDK with platform 37 and connect a debug device.

```bash
./gradlew :client-android:assembleDebug
adb install -r client-android/build/outputs/apk/debug/client-android-debug.apk
```

Android session storage, themes, multi-account switching and TLS trust checks are verified on a headless API 37 emulator against live TLS/HTTP servers. Phone-to-PC messaging was tested over USB forwarding; direct Wi-Fi and physical-device TLS checks remain unverified.

</details>

[Protocol](https://github.com/NikitaLozinsky/joint/blob/dev/docs/protocol.md#task-boards) · [Tests](https://github.com/NikitaLozinsky/joint/blob/dev/docs/testing.md) · [Linux guide](https://github.com/NikitaLozinsky/joint/blob/dev/docs/quickstart-linux.md) · [History](https://github.com/NikitaLozinsky/joint/commits/master/) · [Back to top](#top) · [Русский](#русский)

## Русский

### Обзор

Один компьютер запускает Joint, остальные подключаются к нему по локальной сети. Сервер хранит учётные записи, историю и задачи в локальной базе SQLite. После сборки ему не нужны интернет и облачный аккаунт. Клиентам нужна связь с сервером.

> [!WARNING]
> По умолчанию HTTP/WS всё ещё передаёт учётные данные и сообщения без шифрования до включения TLS по умолчанию (`11.6`). Используйте тестовые аккаунты в изолированной сети. Сервер умеет [выпускать собственный сертификат](https://github.com/NikitaLozinsky/joint/blob/dev/docs/quickstart-linux.md#server-certificate) или загружать внешний PKCS12, а клиенты для рабочего стола, терминала и Android проверяют отпечаток сертификата до передачи пароля и токена.

### Возможности

| Раздел | Что можно делать |
|---|---|
| Рабочий стол и терминал | Переключать аккаунты, читать историю, писать лично, создавать группы и управлять ими (переименование, исключение, выход, передача владения), выбирать русский или английский язык. |
| TLS и доверие | Проверять краткий отпечаток сертификата до входа в JavaFX, TUI и Android; блокировать понижение HTTPS → HTTP; предупреждать о смене или истечении сертификата без отправки токена; показывать постоянную пометку в HTTP-режиме. |
| Поиск | Находить сервер через mDNS, UDP broadcast или ограниченный опрос подсети, автоматически следовать за сменой адреса по UUID и отпечатку TLS, либо вводить адрес вручную. |
| Права и администрирование | Создавать первого владельца до открытия сетевого порта, управлять настройками сервера и ролями (с приоритетом CLI/env), переключать режимы регистрации (`open`, `invite`, `closed`), выпускать одноразовые приглашения, передавать владение и просматривать журнал аудита. |
| Доски задач | Создавать пустые доски или шаблоны Kanban, Scrum, Waterfall, работать с колонками и карточками в клиенте JavaFX, отслеживать свои задачи в сводке и синхронизировать изменения между клиентами. |
| Восстановление связи | Получать пропущенные сообщения и версии досок. Клиент повторяет отправку сообщений, не доставленных из-за обрыва менее десяти минут назад. При закрытии очередь теряется. |
| Android, ранняя версия | Проверять отпечаток TLS, хранить токены по аккаунтам в Android Keystore (AES-256-GCM), переключать аккаунты и серверы, выбирать тему и язык, общаться в общем чате. |

<details>
<summary>Скриншоты · группа в тёмной теме, роли и узкое окно</summary>

![Групповой чат в тёмной теме](branding/screens/dark.png)

<p align="center">
  <img width="64%" src="branding/screens/roles.png" alt="Управление ролями">
  <img width="29%" src="branding/screens/narrow.png" alt="Чат с навигацией внизу">
</p>

</details>

<a name="start-ru"></a>
### Установка и использование

Нужен **JDK 21**. Выполняйте команды из корня репозитория. Первая сборка скачивает зависимости. Android SDK необязателен. Выберите оболочку и оставьте сервер работать в первом терминале.

<details open>
<summary>Linux · Bash</summary>

```bash
./gradlew build :client-desktop:installDist :client-tui:installDist
java -jar server/build/libs/joint-server.jar
```

Во втором терминале запустите графический клиент.

```bash
client-desktop/build/install/joint-desktop/bin/joint-desktop
```

В третьем терминале запустите текстовый клиент.

```bash
client-tui/build/install/joint-tui/bin/joint-tui --plain http://127.0.0.1:27346
```

</details>

<details>
<summary>Windows · PowerShell</summary>

```powershell
.\gradlew.bat build :client-desktop:installDist :client-tui:installDist
java -jar server/build/libs/joint-server.jar
```

Каждый клиент запустите в отдельном терминале.

```powershell
.\client-desktop\build\install\joint-desktop\bin\joint-desktop.bat
```

```powershell
.\client-tui\build\install\joint-tui\bin\joint-tui.bat --plain http://127.0.0.1:27346
```

</details>

#### Проверка с двумя аккаунтами

1. На новом сервере введите `127.0.0.1:27346` в графическом клиенте и зарегистрируйте `alice`. В терминале зарегистрируйте `bob`. С другого компьютера укажите LAN-адрес сервера вместо адреса обратной петли.
2. Отправьте в общий чат `Сборка готова`. Убедитесь, что сообщение появилось у обоих пользователей.
3. В текстовом клиенте введите `/dm alice` и отправьте ответ. На рабочем столе появится отдельный диалог. Попробуйте `/chats`, `/lang ru`, `/lang en` и `/quit`.

### Архитектура

```mermaid
flowchart TD
  FX[JavaFX]:::ui --> Core[Messenger + BoardStore]:::core
  T[Терминал]:::ui --> Core
  A[Android Compose]:::ui --> Core
  Core --> H[OkHttp]:::core
  H -->|REST + WebSocket| S[Spring Boot]:::server
  S -->|JDBC| DB[(SQLite)]:::db
  classDef ui fill:#23434c,stroke:#73b1c4,color:#fff
  classDef core fill:#44396c,stroke:#bca5ff,color:#fff
  classDef server fill:#704827,stroke:#deb175,color:#fff
  classDef db fill:#275343,stroke:#84bf9e,color:#fff
```

Доска принадлежит группе или общему чату. Каждое изменение увеличивает версию доски. Ответ REST и событие WebSocket содержат одинаковые изменения. Клиенты игнорируют повторы и при пропуске версии заново загружают открытую доску.

### Сборка и проверка

В `master` находится приложение. В `dev` доступны тесты, архитектура и [дорожная карта](https://github.com/NikitaLozinsky/joint/blob/dev/docs/roadmap.md). Для полной сборки и проверки JavaFX без дисплея выполните в Linux на ветке `dev` следующие команды.

```bash
./gradlew build :client-desktop:guiTest
./gradlew :server:integrationTest --tests '*MessengerIntegrationTest.boardsCatchUpAfterNetworkLoss'
```

<details>
<summary>Установка в Linux и отладочная сборка Android</summary>

Установка для текущего пользователя. Перед запуском второго сервера на том же порту завершите демонстрационный JAR.

```bash
./gradlew :packaging-linux:buildAndInstall
joint-server start
```

Запустите `joint` или `joint-tui`. Для Android укажите в `ANDROID_HOME` путь к SDK с платформой 37 и подключите устройство с отладкой.

```bash
./gradlew :client-android:assembleDebug
adb install -r client-android/build/outputs/apk/debug/client-android-debug.apk
```

Хранилище сессий, темы, смена аккаунтов и проверки доверия TLS на Android подтверждены на эмуляторе API 37 против реальных TLS/HTTP-серверов. Переписка с ПК проверена через USB-туннель; прямое подключение по Wi-Fi и проверка TLS на физическом телефоне пока не выполнялись.

</details>

[Протокол](https://github.com/NikitaLozinsky/joint/blob/dev/docs/protocol.md#task-boards) · [Тесты](https://github.com/NikitaLozinsky/joint/blob/dev/docs/testing.md) · [Инструкция для Linux](https://github.com/NikitaLozinsky/joint/blob/dev/docs/quickstart-linux.md) · [История](https://github.com/NikitaLozinsky/joint/commits/master/) · [Наверх](#top) · [English](#english)
