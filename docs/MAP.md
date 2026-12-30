# 🗺️ Карта проекта Joint

> Живая карта плана работ, решений и документов — для человека. Собрана из графа знаний
> `graphify-out/graph.json` (6248 узлов, 21057 связей) скриптом `scripts/project-map.py`.
> Схемы — Mermaid: их рисуют GitHub, GitLab, IntelliJ IDEA (Markdown-плагин), VS Code, Obsidian.
> После каждого задания: [обновить код и документы графа](graph-maintenance.md), затем `python3 scripts/project-map.py`.

**Текущее выполнение:** [все карточки](roadmap.md), [доказательства](card-status.md), [состояние и границы проверок](agent-state.md).
Ниже — весь план этапов 7–18: **карточек — 88**, включая уже выполненные
(🔴 P0: 55, 🟡 P1: 33) · 25 решений D · 11 контрактов C · 11 инвариантов I · 112 ловушек.

<details>
<summary><b>🎨 Легенда цветов и фигур</b></summary>

```mermaid
flowchart LR
    S[["Этап"]]:::stage --> K0("Карточка P0"):::p0
    S --> K1("Карточка P1"):::p1
    K0 --> C[/"Контракт C"/]:::contract
    K0 -.-> D{{"Решение D"}}:::decision
    K0 ==> V[("Миграция V")]:::migration
    K0 <-.-> X("Карточка другого этапа"):::todo
    M["Модуль"]:::module
    F["Документ"]:::doc
    OK["Сделано"]:::done
    W["Проблема"]:::warn
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

Сплошная стрелка — «следует контракту», пунктир — «опирается на решение», двойная — «добавляет
миграцию», двусторонний пунктир — «связана с карточкой другого этапа».
</details>

## 📑 Оглавление

1. [Документы: что читать и в каком порядке](#-документы-что-читать-и-в-каком-порядке)
2. [Что уже сделано: этапы 1–6](#-что-уже-сделано-этапы-16)
3. [Архитектура: модули сейчас и цель](#-архитектура-модули-сейчас-и-цель)
4. [Дорога: этапы 7–18](#-дорога-этапы-718)
5. [Календарь](#-календарь)
6. [Решения → контракты → миграции](#-решения--контракты--миграции)
7. [Этапы и карточки подробно](#-этапы-и-карточки-подробно)
8. [Какие модули трогает каждый этап](#-какие-модули-трогает-каждый-этап)
9. [Подключение без настройки](#-подключение-без-настройки)
10. [Инварианты](#-инварианты)
11. [Ловушки](#-ловушки)
12. [Что резать при нехватке времени](#-что-резать-при-нехватке-времени)
13. [Как спросить граф](#-как-спросить-граф)

## 📚 Документы: что читать и в каком порядке

```mermaid
flowchart TD
    OWNER(["👤 Указание владельца"]):::warn
    PLAN["План ВКР v2<br/><i>приоритеты P0 / P1 / P2</i>"]:::doc
    AG["AGENTS.md<br/>.agents/rules<br/><i>правила для агентов</i>"]:::doc
    README["README.md<br/><i>устройство и запуск</i>"]:::doc
    PR["docs/plan/README.md<br/><i>порядок работы, отчёт, модели</i>"]:::doc
    ARCH["architecture.md<br/><i>инварианты I1–I11, решения D1–D25</i>"]:::doc
    CON["contracts.md<br/><i>база, DTO, REST, события C0–C10</i>"]:::doc
    ST["tasks/<br/><i>карточки и подзадачи</i>"]:::doc
    PIT["pitfalls.md<br/><i>112 ловушек по номерам</i>"]:::doc
    CONN["connectivity.md<br/><i>подключение без настройки</i>"]:::doc
    OLD["status · roadmap · platforms<br/>protocol · testing · quickstart"]:::doc
    REP["docs/reports · docs/network<br/>проверки и ревью"]:::done
    GRAPH[("🕸️ graphify-out/graph.json")]:::module

    OWNER ==>|сильнее всего| CON & ARCH
    AG --> PLAN --> README --> PR
    PR --> ST
    ST -->|«Контракт»| CON
    ST -->|«Читать»| ARCH
    ST -->|«Ловушки»| PIT
    ST -->|этап 17, 17.7, 14.2, 14.5| CONN
    CON -.->|сильнее| ST -.->|сильнее| OLD
    REP -->|фактическое состояние| OLD
    GRAPH -. индекс всего .- PR
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Порядок | Файл | Что в нём | Когда открывать |
|:-:|---|---|---|
| 1 | [План ВКР](thesis/plan.md) | цель, приоритеты P0/P1/P2, сроки | один раз, для общей картины |
| 2 | [`README.md`](../README.md) | устройство, запуск, модули | один раз |
| 3 | [`docs/status.md`](status.md) · [`roadmap.md`](roadmap.md) · [`platforms.md`](platforms.md) | что работает, чего нет, платформы | перед планированием |
| 4 | [`docs/plan/README.md`](plan/README.md) | как работать по карточкам, форма отчёта | **всегда первым** |
| 5 | [tasks/](../tasks/README.md) · [этапы](plan/stages.md) | своя карточка целиком | перед задачей |
| 6 | [`architecture.md`](plan/architecture.md) · [`contracts.md`](plan/contracts.md) | решения D и контракты C из карточки | перед задачей |
| 7 | [`pitfalls.md`](plan/pitfalls.md) | ловушки из карточки + «Среда», «Тесты и процесс» | перед задачей |
| 8 | [`protocol.md`](protocol.md) · [`testing.md`](testing.md) · [`quickstart-linux.md`](quickstart-linux.md) | API, проверки, установка | по ходу |

> **Старшинство при противоречии:** владелец → `contracts.md` и `architecture.md` → карточка →
> прежние документы. Код сильнее документа: при расхождении — остановиться и сообщить.

## ✅ Что уже сделано: этапы 1–6

```mermaid
timeline
    title Joint до плана (master @ d9f64aa, тег stage-6-tui)
    Этап 1 : протокол, сервер Spring Boot + SQLite
           : JavaFX-клиент, общий чат
    Этап 2 : терминальный клиент
           : поиск сервера по mDNS
    Этап 3 : установка в $HOME для Linux
           : joint-server, install.sh
    Этап 4 : личные чаты и группы
           : история, непрочитанные, доставка
    Этап 5 : роли владелец / админ / участник / гость
           : проверка прав на сервере
    Этап 6 : полноэкранный TUI
           : диалоги, два языка
```

```mermaid
flowchart LR
    subgraph YES["✅ Есть и проверено тестами"]
        direction TB
        a1["Регистрация, вход, сессия"]:::done
        a2["Общий чат, личные, группы"]:::done
        a3["Роли и права на сервере"]:::done
        a4["Досылка в памяти до 10 минут"]:::done
        a5["RU / EN во всех клиентах"]:::done
        a6["JavaFX + полноэкранный TUI"]:::done
        a7["API досок и синхронизация BoardStore"]:::done
        a8["Выпуск сертификата и проверка отпечатка на ПК"]:::done
    end
    subgraph NO["⬜ Ещё нет"]
        direction TB
        b1["Полный Android-клиент"]:::todo
        b2["Диалог доверия и TLS по умолчанию"]:::todo
        b3["Интерфейс досок"]:::todo
        b4["Контакты и профили"]:::todo
        b5["Git и вложения"]:::todo
        b6["Мастер запуска, Docker"]:::todo
        b7["VPN / прокси"]:::todo
    end
    subgraph RISK["⚠️ Проблема"]
        r1["Поиск зависит от фильтров<br/>и изоляции сети"]:::warn
    end
    YES ~~~ NO ~~~ RISK
    style YES fill:#eef9ec,stroke:#40a02b
    style NO fill:#f7f7f9,stroke:#9ca0b0
    style RISK fill:#fdecef,stroke:#d20f39
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

## 🧩 Архитектура: модули сейчас и цель

```mermaid
flowchart BT
    subgraph SHARED["Общий код · Java 17 · Android API 26"]
        protocol["protocol<br/><i>DTO, типы сообщений</i>"]:::done
        core["client-core<br/><i>Messenger, JointApi<br/>BoardStore, Transport</i>"]:::done
        texts["client-texts<br/><i>общий словарь RU/EN</i>"]:::done
        okhttp["client-okhttp<br/><i>транспорт для всех клиентов</i>"]:::done
    end
    server["server<br/><i>Spring Boot + SQLite/Flyway<br/>чаты, доски, TLS по настройке</i>"]:::done
    jvm["client-jvm<br/><i>ClientTransports, ClientStore</i>"]:::done
    desk["client-desktop<br/><i>JavaFX</i>"]:::done
    tui["client-tui<br/><i>терминал</i>"]:::done
    android["client-android<br/><i>Kotlin / Compose</i>"]:::done
    pkgl["packaging/linux"]:::done
    pkgd["packaging/docker"]:::todo

    server --> protocol
    core --> protocol
    texts --> core
    okhttp --> core
    jvm --> core & texts & okhttp
    desk --> jvm
    tui --> jvm
    android --> core & texts & okhttp
    pkgl --> server
    pkgd --> server
    style SHARED fill:#f5f0ff,stroke:#8839ef
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

🟩 — модуль есть, ⬜ пунктир — план. Android пока поддерживает общий чат.
[Сверка с ВКР](plan/alignment.md) · [Задания](../tasks/README.md) · [Отчёты](reports/README.md)
`./gradlew build` обязан проходить **без Android SDK** (инвариант I9).

## 🛣️ Дорога: этапы 7–18

[Очередь и точные зависимости](roadmap.md). Независимые направления можно вести параллельно.
Стрелки ниже показывают ключевые результаты. Связи Graphify в таблицах включают и ссылки между карточками.

```mermaid
flowchart TD
    A[8.2 OkHttp] --> C[11.2 Доверие]
    B[11.1 Сертификат] --> C
    U[13.1 Сессия] --> D
    C --> D[13.2 Вход Android] --> E[11.6 TLS]
    R[11.5 Лимиты] --> E
    C --> T[11.3 Диалог] --> S[11.4 Подмена] --> E
    E --> F[17.4 Приглашения]
    G[14.1 Владелец] --> F
    G --> H[17.12 Сервер] --> I[17.13 Процесс]
    F --> J[17.5 Пространство]
    I --> J
    K[10.1 API досок] --> L[10.2 BoardStore] --> M[10.3 Доски ПК]
    N[9.4 Экраны] --> M
    L --> Q[12.3 Группы] --> O
    M --> O[10.5 Сводка] --> P[13.4 Доски Android]
```

## 📅 Календарь

Пересмотр раз в две недели. Заморозка функций за 4–6 недель до защиты.

## 🔗 Решения → контракты → миграции

Как решения из `architecture.md` раскрываются в контрактах `contracts.md` и миграциях базы
(по общим карточкам). Номер миграции закрепляется при слиянии в `master`; слитую не переименовывают.

```mermaid
flowchart LR
    subgraph DEC["Решения · architecture.md"]
        D1{{"D1 · Возможности сервера (featu…"}}:::decision
        D4{{"D4 · Доска: version и патч Boar…"}}:::decision
        D5{{"D5 · Порядок карточек: якорь be…"}}:::decision
        D6{{"D6 · Доска принадлежит чату (гр…"}}:::decision
        D7{{"D7 · DTO: простые типы, явные @…"}}:::decision
        D8{{"D8 · Один транспорт на OkHttp (…"}}:::decision
        D11{{"D11 · TLS: свой сертификат EC P…"}}:::decision
        D12{{"D12 · Маршрут к серверу: direct…"}}:::decision
        D14{{"D14 · Настройки сервера: что в…"}}:::decision
        D15{{"D15 · Вложения и Git: blobs по…"}}:::decision
        D16{{"D16 · Имя пользователя (usernam…"}}:::decision
        D19{{"D19 · Поиск сервера: три ступен…"}}:::decision
        D20{{"D20 · Порт по умолчанию 27346 (…"}}:::decision
        D21{{"D21 · Идентификатор сервера (se…"}}:::decision
        D22{{"D22 · Краткий отпечаток (100 би…"}}:::decision
        D23{{"D23 · Регистрация по заявке (ap…"}}:::decision
        D24{{"D24 · Пространство в один щелчо…"}}:::decision
    end
    subgraph CON["Контракты · contracts.md"]
        C2[/"C2 · Идемпотентность сообщений"/]:::contract
        C3[/"C3 · Профили и контакты"/]:::contract
        C4[/"C4 · Доски"/]:::contract
        C5[/"C5 · Настройки сервера,<br/>регистрация, владелец"/]:::contract
        C6[/"C6 · TLS и доверие"/]:::contract
        C7[/"C7 · Вложения и Git"/]:::contract
        C8[/"C8 · Маяк: поиск сервера по UDP"/]:::contract
        C9[/"C9 · Приглашения, заявки, второе<br/>устройство"/]:::contract
        C10[/"C10 · Локальный хост:<br/>пространство в один щелчок"/]:::contract
    end
    subgraph MIG["Миграции БД"]
        V4[("V4")]:::migration
        V5[("V5")]:::migration
        V7[("V7")]:::migration
        V8[("V8")]:::migration
        V9[("V9")]:::migration
    end
    D1 --> C3
    D4 --> C4
    D5 --> C4
    D6 --> C3
    D6 --> C4
    D7 --> C3
    D8 --> C8
    D8 --> C9
    D11 --> C6
    D12 --> C5
    D14 --> C5
    D14 --> C10
    D15 --> C7
    D16 --> C3
    D19 --> C8
    D20 --> C8
    D21 --> C6
    D21 --> C7
    D21 --> C8
    D22 --> C9
    D23 --> C9
    D24 --> C10
    C2 ==> V4
    C3 ==> V7
    C4 ==> V5
    C5 ==> V8
    C7 ==> V9
    style DEC fill:#eef9ec,stroke:#40a02b
    style CON fill:#eaf1fe,stroke:#1e66f5
    style MIG fill:#fff1e6,stroke:#fe640b
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

<details>
<summary><b>Все 25 решений</b></summary>

| | Решение |
|---|---|
| **D1** | Возможности сервера (features) вместо роста версии протокола |
| **D2** | Реестр соединений ConnectionRegistry отдельно от чатов |
| **D3** | Идемпотентность сообщений по Envelope.id (messages.client_id) |
| **D4** | Доска: version и патч BoardPatch, одна точка изменения BoardService.change |
| **D5** | Порядок карточек: якорь beforeCardId в запросе, позиции с шагом 1024 |
| **D6** | Доска принадлежит чату (группе или общему), не личному |
| **D7** | DTO: простые типы, явные @JsonProperty, образцы JSON golden |
| **D8** | Один транспорт на OkHttp (client-okhttp) для всех клиентов, с условием |
| **D9** | Общий словарь интерфейса client-texts для трёх клиентов |
| **D10** | Профиль сервера на клиенте: адрес, схема, отпечаток, маршрут; ClientStore v2 |
| **D11** | TLS: свой сертификат EC P-256 и доверие при первом подключении (TOFU) |
| **D12** | Маршрут к серверу: direct, system, http, socks5 |
| **D13** | Android: тонкий модуль client-android (Kotlin, Compose) |
| **D14** | Настройки сервера: что в файле (старт), что в базе (server_settings) |
| **D15** | Вложения и Git: blobs по sha256, Git-ветка как git-bundle |
| **D16** | Имя пользователя (username) и отображаемое имя (displayName) |
| **D17** | Интерфейс: каркас навигации и идентификаторы элементов как контракт |
| **D18** | Что сознательно не делаем в P0 |
| **D19** | Поиск сервера: три ступени (mDNS, UDP-маяк, обход подсети) |
| **D20** | Порт по умолчанию 27346 (TCP и UDP-маяк) |
| **D21** | Идентификатор сервера (server-id) и следование за адресом |
| **D22** | Краткий отпечаток (100 бит, Crockford base32) и приглашение joint:// |
| **D23** | Регистрация по заявке (approval) |
| **D24** | Пространство в один щелчок: сервер отдельным процессом |
| **D25** | Границы: без общей сети, через интернет, без серверов |

</details>

## 🃏 Этапы и карточки подробно

У каждого этапа — схема (карточки и их контракты, решения, миграции, связи с другими этапами) и таблица. Разверните нужный этап.

<details>
<summary><b>Этап 7. Страховочная сетка и фундамент</b> — карточек: 7 (🔴 6 · 🟡 1)</summary>

```mermaid
flowchart LR
    S7[["Этап 7. Страховочная сетка и фундамент"]]:::stage
    K7_1("7.1 · Автоматические проверки"):::done
    S7 --> K7_1
    K7_1 -.-> D7
    K7_2("7.2 · Реестр соединений"):::done
    S7 --> K7_2
    K7_2 -.-> D2
    K7_3("7.3 · Возможности сервера и общее исключение"):::done
    S7 --> K7_3
    K7_3 --> C0
    K7_3 --> C1
    K7_4("7.4 · Идемпотентность сообщений"):::done
    S7 --> K7_4
    K7_4 --> C2
    K7_4 ==> V4
    K7_4b("7.4b · Досылка после обрыва"):::done
    S7 --> K7_4b
    K7_5("7.5 · Модуль `client-texts`"):::done
    S7 --> K7_5
    K7_5 -.-> D9
    K7_6("7.6 · Профили: серверы и аккаунты"):::done
    S7 --> K7_6
    K7_6 -.-> D10
    C0[/"C0 · Общие правила"/]:::contract
    C1[/"C1 · Возможности сервера"/]:::contract
    C2[/"C2 · Идемпотентность сообщений"/]:::contract
    D2{{"D2 · Реестр соединений<br/>ConnectionRegistry отдельно от чатов"}}:::decision
    D7{{"D7 · DTO: простые типы, явные<br/>@JsonProperty, образцы JSON golden"}}:::decision
    D9{{"D9 · Общий словарь интерфейса<br/>client-texts для трёх клиентов"}}:::decision
    D10{{"D10 · Профиль сервера на клиенте:<br/>адрес, схема, отпечаток, маршрут;…"}}:::decision
    V4[("V4")]:::migration
    K7_2 <-.-> X12_4
    K7_2 <-.-> X12_6
    K7_2 <-.-> X12_7
    K7_3 <-.-> X11_5
    K7_4 <-.-> X10_1
    K7_6 <-.-> X8_1
    K7_6 <-.-> X9_1
    K7_6 <-.-> X12_1
    K7_6 <-.-> X17_1
    X8_1("8.1 (этап 8)"):::todo
    X9_1("9.1 (этап 9)"):::todo
    X10_1("10.1 (этап 10)"):::todo
    X11_5("11.5 (этап 11)"):::todo
    X12_1("12.1 (этап 12)"):::todo
    X12_4("12.4 (этап 12)"):::todo
    X12_6("12.6 (этап 12)"):::todo
    X12_7("12.7 (этап 12)"):::todo
    X17_1("17.1 (этап 17)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**7.1** Автоматические проверки](../tasks/07/7.1.md) | Выполнена | 🔴 P0 · сложность низкая, риск низкий | — | D7 | `protocol`, `server` | 7.2, 7.5 |
| [**7.2** Реестр соединений](../tasks/07/7.2.md) | Выполнена | 🔴 P0 · сложность средняя, риск высокий (параллельность) | — | D2 | `server` | 7.1, 7.3, 12.4, 12.6, 12.7 |
| [**7.3** Возможности сервера и общее исключение](../tasks/07/7.3.md) | Выполнена | 🔴 P0 · сложность низкая, риск низкий | C0, C1 | — | `client-core`, `protocol`, `server` | 7.2, 7.4, 7.6, 11.5 |
| [**7.4** Идемпотентность сообщений](../tasks/07/7.4.md) | Выполнена | 🔴 P0 · сложность средняя, риск высокий | C2 · V4 | — | `client-core`, `server` | 7.3, 7.4b, 10.1 |
| [**7.4b** Досылка после обрыва](../tasks/07/7.4b.md) | Выполнена | 🟡 P1 · сложность средняя, риск средний | — | — | `client-core` | 7.4 |
| [**7.5** Модуль `client-texts`](../tasks/07/7.5.md) | Выполнена | 🔴 P0 · сложность низкая, риск низкий | — | D9 | `client-desktop`, `client-texts`, `client-tui` | 7.1, 7.6 |
| [**7.6** Профили: серверы и аккаунты](../tasks/07/7.6.md) | Выполнена | 🔴 P0 · сложность средняя, риск средний | — | D10 | `client-core`, `client-desktop`, `client-jvm`, `client-tui` | 7.3, 7.5, 8.1, 9.1, 12.1, 17.1 |

</details>

<details>
<summary><b>Этап 8. Android: проверка пути</b> — карточек: 5 (🔴 5)</summary>

```mermaid
flowchart LR
    S8[["Этап 8. Android: проверка пути"]]:::stage
    K8_1("8.1 · Модуль `client-okhttp` и контракт транспорта"):::done
    S8 --> K8_1
    K8_1 -.-> D8
    K8_2("8.2 · Переход клиентов на OkHttp"):::done
    S8 --> K8_2
    K8_2 -.-> D8
    K8_3("8.3 · Диагностика сборки исходного Android-шаблона"):::done
    S8 --> K8_3
    K8_4("8.4 · Модуль `client-android` в общей сборке"):::done
    S8 --> K8_4
    K8_4 -.-> D7
    K8_4 -.-> D13
    K8_5("8.5 · Один экран: адрес → вход → общий чат"):::done
    S8 --> K8_5
    D7{{"D7 · DTO: простые типы, явные<br/>@JsonProperty, образцы JSON golden"}}:::decision
    D8{{"D8 · Один транспорт на OkHttp<br/>(client-okhttp) для всех клиентов, с…"}}:::decision
    D13{{"D13 · Android: тонкий модуль<br/>client-android (Kotlin, Compose)"}}:::decision
    K8_1 <-.-> X7_6
    K8_1 <-.-> X11_1
    K8_2 <-.-> X11_2
    K8_5 <-.-> X13_1
    X7_6("7.6 (этап 7)"):::todo
    X11_1("11.1 (этап 11)"):::todo
    X11_2("11.2 (этап 11)"):::todo
    X13_1("13.1 (этап 13)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**8.1** Модуль `client-okhttp` и контракт транспорта](../tasks/08/8.1.md) | Выполнена | 🔴 P0 · сложность высокая, риск высокий | — | D8 | `client-core`, `client-okhttp` | 7.6, 8.2, 8.4, 11.1 |
| [**8.2** Переход клиентов на OkHttp](../tasks/08/8.2.md) | Выполнена | 🔴 P0 · сложность средняя, риск средний | — | D8 | `client-desktop`, `client-jvm`, `client-okhttp`, `client-tui` | 8.1, 11.2 |
| [**8.3** Диагностика сборки исходного Android-шаблона](../tasks/08/8.3.md) | Выполнена | 🔴 P0 · сложность низкая, риск средний | — | — | `client-android` | 8.4 |
| [**8.4** Модуль `client-android` в общей сборке](../tasks/08/8.4.md) | Выполнена | 🔴 P0 · сложность высокая, риск высокий | — | D7, D13 | `client-android`, `client-core`, `client-okhttp`, `client-texts` | 8.1, 8.3, 8.5 |
| [**8.5** Один экран: адрес → вход → общий чат](../tasks/08/8.5.md) | Выполнена | 🔴 P0 · сложность средняя, риск средний | — | — | `client-android` | 8.4, 13.1 |

</details>

<details>
<summary><b>Этап 9. Оформление десктопа и каркас навигации</b> — карточек: 5 (🔴 4 · 🟡 1)</summary>

```mermaid
flowchart LR
    S9[["Этап 9. Оформление десктопа и каркас навигации"]]:::stage
    K9_1("9.1 · Цвета, шрифты, значки"):::done
    S9 --> K9_1
    K9_2("9.2 · Каркас и разбиение `MainView`"):::done
    S9 --> K9_2
    K9_2 -.-> D17
    K9_3("9.3 · Переходы и индикатор соединения"):::done
    S9 --> K9_3
    K9_4("9.4 · Состояния экранов"):::done
    S9 --> K9_4
    K9_5("9.5 · MCP для управления тестовым клиентом Joint"):::done
    S9 --> K9_5
    D17{{"D17 · Интерфейс: каркас навигации<br/>и идентификаторы элементов как ко…"}}:::decision
    K9_1 <-.-> X7_6
    K9_2 <-.-> X12_2
    K9_2 <-.-> X12_8
    K9_2 <-.-> X14_1
    K9_2 <-.-> X15_2
    K9_4 <-.-> X10_3
    K9_4 <-.-> X18_4
    K9_5 <-.-> X16_4
    X7_6("7.6 (этап 7)"):::todo
    X10_3("10.3 (этап 10)"):::todo
    X12_2("12.2 (этап 12)"):::todo
    X12_8("12.8 (этап 12)"):::todo
    X14_1("14.1 (этап 14)"):::todo
    X15_2("15.2 (этап 15)"):::todo
    X16_4("16.4 (этап 16)"):::todo
    X18_4("18.4 (этап 18)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**9.1** Цвета, шрифты, значки](../tasks/09/9.1.md) | Выполнена | 🔴 P0 · сложность средняя, риск низкий | — | — | `client-desktop` | 7.6, 9.2, 9.3 |
| [**9.2** Каркас и разбиение `MainView`](../tasks/09/9.2.md) | Выполнена | 🔴 P0 · сложность средняя, риск средний | — | D17 | `client-desktop` | 9.1, 9.4, 9.5, 12.2, 12.8, 14.1, 15.2 |
| [**9.3** Переходы и индикатор соединения](../tasks/09/9.3.md) | Выполнена | 🟡 P1 · сложность низкая, риск низкий | — | — | `client-desktop` | 9.1 |
| [**9.4** Состояния экранов](../tasks/09/9.4.md) | Выполнена | 🔴 P0 · сложность низкая, риск низкий | — | — | `client-desktop` | 9.2, 10.3, 18.4 |
| [**9.5** MCP для управления тестовым клиентом Joint](../tasks/09/9.5.md) | Выполнена | 🔴 P0 · сложность высокая, риск высокий | — | — | `client-desktop`, `client-jvm`, `server` | 9.2, 16.4 |

</details>

<details>
<summary><b>Этап 10. Доски задач</b> — карточек: 6 (🔴 4 · 🟡 2)</summary>

```mermaid
flowchart LR
    S10[["Этап 10. Доски задач"]]:::stage
    K10_1("10.1 · Сервер и протокол"):::done
    S10 --> K10_1
    K10_1 --> C4
    K10_1 -.-> D4
    K10_1 -.-> D5
    K10_1 -.-> D6
    K10_1 ==> V5
    K10_2("10.2 · `BoardStore` в `client-core`"):::done
    S10 --> K10_2
    K10_2 --> C4
    K10_2 --> C4_6
    K10_3("10.3 · Доски в десктопе"):::done
    S10 --> K10_3
    K10_3 --> C4
    K10_4("10.4 · Доски в терминале"):::p1
    S10 --> K10_4
    K10_4 --> C4
    K10_5("10.5 · Сводка задач"):::p0
    S10 --> K10_5
    K10_5 --> C4_4
    K10_5 --> C4_7
    K10_6("10.6 · История изменений доски"):::p1
    S10 --> K10_6
    K10_6 --> C4_7
    K10_6 ==> V6
    C4[/"C4 · Доски"/]:::contract
    C4_4[/"C4.4 · REST досок, колонок и<br/>карточек (права: читать / карточки / у…"/]:::contract
    C4_6[/"C4.6 · Правило применения патча<br/>на клиенте (BoardStore)"/]:::contract
    C4_7[/"C4.7 · Активность и сводка:<br/>board_activity, GET /api/boards/{id}/ac…"/]:::contract
    D4{{"D4 · Доска: version и патч<br/>BoardPatch, одна точка изменения BoardSe…"}}:::decision
    D5{{"D5 · Порядок карточек: якорь<br/>beforeCardId в запросе, позиции с шаго…"}}:::decision
    D6{{"D6 · Доска принадлежит чату<br/>(группе или общему), не личному"}}:::decision
    V5[("V5")]:::migration
    V6[("V6")]:::migration
    K10_1 <-.-> X7_4
    K10_2 <-.-> X12_3
    K10_3 <-.-> X9_4
    K10_3 <-.-> X16_1
    K10_5 <-.-> X12_3
    K10_5 <-.-> X13_4
    K10_5 <-.-> X16_4
    X7_4("7.4 (этап 7)"):::todo
    X9_4("9.4 (этап 9)"):::todo
    X12_3("12.3 (этап 12)"):::todo
    X13_4("13.4 (этап 13)"):::todo
    X16_1("16.1 (этап 16)"):::todo
    X16_4("16.4 (этап 16)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**10.1** Сервер и протокол](../tasks/10/10.1.md) | Выполнена | 🔴 P0 · сложность высокая, риск высокий | C4 · V5 | D4, D5, D6 | `protocol`, `server` | 7.4, 10.2 |
| [**10.2** `BoardStore` в `client-core`](../tasks/10/10.2.md) | Выполнена | 🔴 P0 · сложность высокая, риск средний | C4, C4.6 | — | `client-core` | 10.1, 10.3, 10.4, 12.3 |
| [**10.3** Доски в десктопе](../tasks/10/10.3.md) | Выполнена | 🔴 P0 · сложность средняя, риск средний | C4 | — | `client-desktop` | 9.4, 10.2, 10.5, 16.1 |
| [**10.4** Доски в терминале](../tasks/10/10.4.md) | Ожидает работы | 🟡 P1 · сложность средняя, риск низкий | C4 | — | `client-tui` | 10.2 |
| [**10.5** Сводка задач](../tasks/10/10.5.md) | Ожидает работы | 🔴 P0 · сложность средняя, риск низкий | C4.4, C4.7 | — | `client-desktop` | 10.3, 10.6, 12.3, 13.4, 16.4 |
| [**10.6** История изменений доски](../tasks/10/10.6.md) | Ожидает зависимостей | 🟡 P1 · сложность средняя, риск средний | C4.7 · V6 | — | `client-core`, `client-desktop`, `server` | 10.5 |

</details>

<details>
<summary><b>Этап 11. TLS и защита сервера</b> — карточек: 10 (🔴 6 · 🟡 4)</summary>

```mermaid
flowchart LR
    S11[["Этап 11. TLS и защита сервера"]]:::stage
    K11_1("11.1 · Сервер: сертификат и HTTPS"):::done
    S11 --> K11_1
    K11_1 --> C6
    K11_1 --> C9_1
    K11_1 -.-> D11
    K11_2("11.2 · Клиент: политика доверия и проба"):::done
    S11 --> K11_2
    K11_2 --> C6
    K11_2 -.-> D11
    K11_3("11.3 · Интерфейс доверия"):::p0
    S11 --> K11_3
    K11_3 --> C6
    K11_4("11.4 · Опыт «подмена сертификата»"):::p0
    S11 --> K11_4
    K11_4 --> C6
    K11_5("11.5 · Защита сервера"):::done
    S11 --> K11_5
    K11_5 --> C7
    K11_6("11.6 · Включение TLS по умолчанию"):::p0
    S11 --> K11_6
    K11_6 --> C6
    K11_6 -.-> D11
    K11_7("11.7 · Пароль и отзыв сессий"):::p1
    S11 --> K11_7
    K11_7 -.-> D2
    K11_8("11.8 · Требования организации к управлению ключами"):::p1
    S11 --> K11_8
    K11_8 --> C6
    K11_8 -.-> D11
    K11_9("11.9 · Пилот подключения корпоративного хранилища ключей"):::p1
    S11 --> K11_9
    K11_9 --> C6
    K11_9 -.-> D11
    K11_10("11.10 · Корпоративный вход и отзыв доступа"):::p1
    S11 --> K11_10
    C6[/"C6 · TLS и доверие"/]:::contract
    C7[/"C7 · Вложения и Git"/]:::contract
    C9_1[/"C9.1 · Краткий отпечаток<br/>(Fingerprints): 100 бит, Crockford, 4 груп…"/]:::contract
    D2{{"D2 · Реестр соединений<br/>ConnectionRegistry отдельно от чатов"}}:::decision
    D11{{"D11 · TLS: свой сертификат EC<br/>P-256 и доверие при первом подключени…"}}:::decision
    K11_1 <-.-> X8_1
    K11_1 <-.-> X14_1
    K11_2 <-.-> X8_2
    K11_2 <-.-> X13_2
    K11_2 <-.-> X17_3
    K11_2 <-.-> X17_13
    K11_3 <-.-> X14_4
    K11_5 <-.-> X7_3
    K11_5 <-.-> X14_1
    K11_5 <-.-> X15_1
    K11_6 <-.-> X13_2
    K11_6 <-.-> X13_8
    K11_6 <-.-> X15_1
    K11_6 <-.-> X16_1
    K11_6 <-.-> X17_4
    K11_7 <-.-> X18_2
    X7_3("7.3 (этап 7)"):::todo
    X8_1("8.1 (этап 8)"):::todo
    X8_2("8.2 (этап 8)"):::todo
    X13_2("13.2 (этап 13)"):::todo
    X13_8("13.8 (этап 13)"):::todo
    X14_1("14.1 (этап 14)"):::todo
    X14_4("14.4 (этап 14)"):::todo
    X15_1("15.1 (этап 15)"):::todo
    X16_1("16.1 (этап 16)"):::todo
    X17_3("17.3 (этап 17)"):::todo
    X17_4("17.4 (этап 17)"):::todo
    X17_13("17.13 (этап 17)"):::todo
    X18_2("18.2 (этап 18)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**11.1** Сервер: сертификат и HTTPS](../tasks/11/11.1.md) | Выполнена | 🔴 P0 · сложность высокая, риск высокий | C6, C9.1 | D11 | `server` | 8.1, 11.2, 14.1 |
| [**11.2** Клиент: политика доверия и проба](../tasks/11/11.2.md) | Выполнена | 🔴 P0 · сложность высокая, риск высокий | C6 | D11 | `client-core` | 8.2, 11.1, 11.3, 13.2, 17.3, 17.13 |
| [**11.3** Интерфейс доверия](../tasks/11/11.3.md) | Ожидает работы | 🔴 P0 · сложность средняя, риск средний | C6 | — | `client-desktop`, `client-tui` | 11.2, 11.4, 14.4 |
| [**11.4** Опыт «подмена сертификата»](../tasks/11/11.4.md) | Ожидает зависимостей | 🔴 P0 · сложность низкая, риск низкий | C6 | — | `client-core` | 11.3, 11.6 |
| [**11.5** Защита сервера](../tasks/11/11.5.md) | Выполнена | 🔴 P0 · сложность средняя, риск средний | C7 | — | `server` | 7.3, 11.6, 14.1, 15.1 |
| [**11.6** Включение TLS по умолчанию](../tasks/11/11.6.md) | Ожидает зависимостей | 🔴 P0 · сложность средняя, риск высокий | C6 | D11 | `client-android`, `client-desktop`, `client-tui`, `server` | 11.4, 11.5, 11.7, 11.9, 13.2, 13.8, 15.1, 16.1, 17.4 |
| [**11.7** Пароль и отзыв сессий](../tasks/11/11.7.md) | Ожидает зависимостей | 🟡 P1 · сложность средняя, риск высокий | — | D2 | `client-core`, `server` | 11.6, 11.10, 18.2 |
| [**11.8** Требования организации к управлению ключами](../tasks/11/11.8.md) | Ожидает работы | 🟡 P1 · сложность высокая, риск высокий | C6 | D11 | `client-core`, `server` | 11.9 |
| [**11.9** Пилот подключения корпоративного хранилища ключей](../tasks/11/11.9.md) | Ожидает зависимостей | 🟡 P1 · сложность высокая, риск высокий | C6 | D11 | `client-core`, `client-okhttp`, `server` | 11.6, 11.8 |
| [**11.10** Корпоративный вход и отзыв доступа](../tasks/11/11.10.md) | Ожидает работы | 🟡 P1 · сложность высокая, риск высокий | — | — | `client-core`, `server` | 11.7 |

</details>

<details>
<summary><b>Этап 12. Профили пользователей, контакты, хвосты групп</b> — карточек: 8 (🔴 1 · 🟡 7)</summary>

```mermaid
flowchart LR
    S12[["Этап 12. Профили пользователей, контакты, хвосты групп"]]:::stage
    K12_1("12.1 · Профили и контакты в API"):::p1
    S12 --> K12_1
    K12_1 --> C3
    K12_1 -.-> D16
    K12_1 ==> V7
    K12_2("12.2 · Профили на ПК"):::p1
    S12 --> K12_2
    K12_2 --> C3
    K12_3("12.3 · Управление группой"):::done
    S12 --> K12_3
    K12_3 --> C3
    K12_3 --> C4_4
    K12_3 --> C4_6
    K12_3 -.-> D1
    K12_3 -.-> D6
    K12_3 -.-> D7
    K12_4("12.4 · Присутствие"):::p1
    S12 --> K12_4
    K12_5("12.5 · Открытые группы"):::p1
    S12 --> K12_5
    K12_5 --> C3
    K12_6("12.6 · Индикатор набора"):::p1
    S12 --> K12_6
    K12_7("12.7 · Статус чтения"):::done
    S12 --> K12_7
    K12_8("12.8 · Уведомления на ПК"):::p1
    S12 --> K12_8
    C3[/"C3 · Профили и контакты"/]:::contract
    C4_4[/"C4.4 · REST досок, колонок и<br/>карточек (права: читать / карточки / у…"/]:::contract
    C4_6[/"C4.6 · Правило применения патча<br/>на клиенте (BoardStore)"/]:::contract
    D1{{"D1 · Возможности сервера<br/>(features) вместо роста версии протокола"}}:::decision
    D6{{"D6 · Доска принадлежит чату<br/>(группе или общему), не личному"}}:::decision
    D7{{"D7 · DTO: простые типы, явные<br/>@JsonProperty, образцы JSON golden"}}:::decision
    D16{{"D16 · Имя пользователя (username)<br/>и отображаемое имя (displayName)"}}:::decision
    V7[("V7")]:::migration
    K12_1 <-.-> X7_6
    K12_2 <-.-> X9_2
    K12_2 <-.-> X13_5
    K12_3 <-.-> X10_2
    K12_3 <-.-> X10_5
    K12_3 <-.-> X13_3
    K12_3 <-.-> X15_1
    K12_3 <-.-> X16_3
    K12_4 <-.-> X7_2
    K12_6 <-.-> X7_2
    K12_7 <-.-> X7_2
    K12_8 <-.-> X9_2
    X7_2("7.2 (этап 7)"):::todo
    X7_6("7.6 (этап 7)"):::todo
    X9_2("9.2 (этап 9)"):::todo
    X10_2("10.2 (этап 10)"):::todo
    X10_5("10.5 (этап 10)"):::todo
    X13_3("13.3 (этап 13)"):::todo
    X13_5("13.5 (этап 13)"):::todo
    X15_1("15.1 (этап 15)"):::todo
    X16_3("16.3 (этап 16)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**12.1** Профили и контакты в API](../tasks/12/12.1.md) | Ожидает работы | 🟡 P1 · сложность средняя, риск средний | C3 · V7 | D16 | `client-core`, `server` | 7.6, 12.2 |
| [**12.2** Профили на ПК](../tasks/12/12.2.md) | Ожидает зависимостей | 🟡 P1 · сложность низкая, риск низкий | C3 | — | `client-desktop`, `client-tui` | 9.2, 12.1, 13.5 |
| [**12.3** Управление группой](../tasks/12/12.3.md) | Выполнена | 🔴 P0 · сложность средняя, риск высокий | C3, C4.4, C4.6 | D1, D6, D7 | `client-core`, `client-desktop`, `client-texts`, `client-tui`, `protocol`, `server` | 10.2, 10.5, 12.5, 13.3, 15.1, 16.3 |
| [**12.4** Присутствие](../tasks/12/12.4.md) | Ожидает работы | 🟡 P1 · — | — | — | `client-core`, `server` | 7.2 |
| [**12.5** Открытые группы](../tasks/12/12.5.md) | Ожидает работы | 🟡 P1 · — | C3 | — | `client-core`, `server` | 12.3 |
| [**12.6** Индикатор набора](../tasks/12/12.6.md) | Ожидает работы | 🟡 P1 · — | — | — | `client-core`, `server` | 7.2 |
| [**12.7** Статус чтения](../tasks/12/12.7.md) | Выполнена | 🟡 P1 · — | — | — | `client-core`, `server` | 7.2 |
| [**12.8** Уведомления на ПК](../tasks/12/12.8.md) | Ожидает работы | 🟡 P1 · — | — | — | `client-desktop` | 9.2 |

</details>

<details>
<summary><b>Этап 13. Android-клиент полностью</b> — карточек: 7 (🔴 6 · 🟡 1)</summary>

```mermaid
flowchart LR
    S13[["Этап 13. Android-клиент полностью"]]:::stage
    K13_1("13.1 · Сессия Android"):::p0
    S13 --> K13_1
    K13_2("13.2 · Вход и доверие на Android"):::p0
    S13 --> K13_2
    K13_2 --> C6
    K13_3("13.3 · Чаты и группы на Android"):::p0
    S13 --> K13_3
    K13_4("13.4 · Доски на Android"):::p0
    S13 --> K13_4
    K13_4 --> C4
    K13_5("13.5 · Профили и настройки на Android"):::p1
    S13 --> K13_5
    K13_6("13.6 · Уведомления Android"):::p0
    S13 --> K13_6
    K13_8("13.8 · Приёмка Android"):::p0
    S13 --> K13_8
    K13_8 -.-> D13
    C4[/"C4 · Доски"/]:::contract
    C6[/"C6 · TLS и доверие"/]:::contract
    D13{{"D13 · Android: тонкий модуль<br/>client-android (Kotlin, Compose)"}}:::decision
    K13_1 <-.-> X8_5
    K13_2 <-.-> X11_2
    K13_2 <-.-> X11_6
    K13_2 <-.-> X14_4
    K13_2 <-.-> X17_7
    K13_3 <-.-> X12_3
    K13_3 <-.-> X15_3
    K13_4 <-.-> X10_5
    K13_5 <-.-> X12_2
    K13_5 <-.-> X14_5
    K13_8 <-.-> X11_6
    K13_8 <-.-> X16_6
    K13_8 <-.-> X17_7
    X8_5("8.5 (этап 8)"):::todo
    X10_5("10.5 (этап 10)"):::todo
    X11_2("11.2 (этап 11)"):::todo
    X11_6("11.6 (этап 11)"):::todo
    X12_2("12.2 (этап 12)"):::todo
    X12_3("12.3 (этап 12)"):::todo
    X14_4("14.4 (этап 14)"):::todo
    X14_5("14.5 (этап 14)"):::todo
    X15_3("15.3 (этап 15)"):::todo
    X16_6("16.6 (этап 16)"):::todo
    X17_7("17.7 (этап 17)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**13.1** Сессия Android](../tasks/13/13.1.md) | Ожидает работы | 🔴 P0 · сложность средняя, риск средний | — | — | `client-android` | 8.5, 13.2 |
| [**13.2** Вход и доверие на Android](../tasks/13/13.2.md) | Ожидает зависимостей | 🔴 P0 · сложность средняя, риск высокий | C6 | — | `client-android` | 11.2, 11.6, 13.1, 13.3, 14.4, 17.7 |
| [**13.3** Чаты и группы на Android](../tasks/13/13.3.md) | Ожидает зависимостей | 🔴 P0 · сложность средняя, риск средний | — | — | `client-android` | 12.3, 13.2, 13.4, 13.5, 13.6, 15.3 |
| [**13.4** Доски на Android](../tasks/13/13.4.md) | Ожидает зависимостей | 🔴 P0 · сложность средняя, риск средний | C4 | — | `client-android` | 10.5, 13.3, 13.8 |
| [**13.5** Профили и настройки на Android](../tasks/13/13.5.md) | Ожидает зависимостей | 🟡 P1 · сложность низкая, риск низкий | — | — | `client-android` | 12.2, 13.3, 14.5 |
| [**13.6** Уведомления Android](../tasks/13/13.6.md) | Ожидает зависимостей | 🔴 P0 · сложность высокая, риск высокий | — | — | `client-android` | 13.3, 13.8 |
| [**13.8** Приёмка Android](../tasks/13/13.8.md) | Ожидает зависимостей | 🔴 P0 · сложность низкая, риск средний | — | D13 | `client-android` | 11.6, 13.4, 13.6, 16.6, 17.7 |

</details>

<details>
<summary><b>Этап 14. Свой сервер: мастер, контейнер, маршруты</b> — карточек: 6 (🔴 6)</summary>

```mermaid
flowchart LR
    S14[["Этап 14. Свой сервер: мастер, контейнер, маршруты"]]:::stage
    K14_1("14.1 · Настройки и первый владелец"):::p0
    S14 --> K14_1
    K14_1 --> C5
    K14_1 --> C9_2
    K14_1 -.-> D14
    K14_1 ==> V8
    K14_2("14.2 · Консольный мастер"):::p0
    S14 --> K14_2
    K14_2 --> C5
    K14_2 --> C10
    K14_2 -.-> D14
    K14_3("14.3 · Контейнер"):::p0
    S14 --> K14_3
    K14_3 -.-> D14
    K14_4("14.4 · Маршруты клиентов"):::p0
    S14 --> K14_4
    K14_4 --> C5
    K14_4 -.-> D12
    K14_5("14.5 · Диагностика"):::p0
    S14 --> K14_5
    K14_6("14.6 · Физическая сеть"):::p0
    S14 --> K14_6
    C5[/"C5 · Настройки сервера,<br/>регистрация, владелец"/]:::contract
    C9_2[/"C9.2 · Режимы регистрации и<br/>заявки (open/approval/invite/closed), j…"/]:::contract
    C10[/"C10 · Локальный хост:<br/>пространство в один щелчок"/]:::contract
    D12{{"D12 · Маршрут к серверу: direct,<br/>system, http, socks5"}}:::decision
    D14{{"D14 · Настройки сервера: что в<br/>файле (старт), что в базе (server_se…"}}:::decision
    V8[("V8")]:::migration
    K14_1 <-.-> X9_2
    K14_1 <-.-> X11_1
    K14_1 <-.-> X11_5
    K14_1 <-.-> X15_1
    K14_1 <-.-> X17_4
    K14_1 <-.-> X17_12
    K14_2 <-.-> X17_4
    K14_2 <-.-> X17_12
    K14_3 <-.-> X16_2
    K14_4 <-.-> X11_3
    K14_4 <-.-> X13_2
    K14_4 <-.-> X17_11
    K14_5 <-.-> X13_5
    K14_5 <-.-> X16_4
    K14_5 <-.-> X17_3
    K14_6 <-.-> X16_6
    K14_6 <-.-> X17_5
    K14_6 <-.-> X17_7
    X9_2("9.2 (этап 9)"):::todo
    X11_1("11.1 (этап 11)"):::todo
    X11_3("11.3 (этап 11)"):::todo
    X11_5("11.5 (этап 11)"):::todo
    X13_2("13.2 (этап 13)"):::todo
    X13_5("13.5 (этап 13)"):::todo
    X15_1("15.1 (этап 15)"):::todo
    X16_2("16.2 (этап 16)"):::todo
    X16_4("16.4 (этап 16)"):::todo
    X16_6("16.6 (этап 16)"):::todo
    X17_3("17.3 (этап 17)"):::todo
    X17_4("17.4 (этап 17)"):::todo
    X17_5("17.5 (этап 17)"):::todo
    X17_7("17.7 (этап 17)"):::todo
    X17_11("17.11 (этап 17)"):::todo
    X17_12("17.12 (этап 17)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**14.1** Настройки и первый владелец](../tasks/14/14.1.md) | Ожидает работы | 🔴 P0 · сложность высокая, риск высокий | C5, C9.2 · V8 | D14 | `client-desktop`, `server` | 9.2, 11.1, 11.5, 15.1, 17.4, 17.12 |
| [**14.2** Консольный мастер](../tasks/14/14.2.md) | Ожидает зависимостей | 🔴 P0 · сложность средняя, риск средний | C5, C10 | D14 | `server` | 14.3, 17.4, 17.12 |
| [**14.3** Контейнер](../tasks/14/14.3.md) | Ожидает зависимостей | 🔴 P0 · сложность низкая, риск средний | — | D14 | `server` | 14.2, 16.2 |
| [**14.4** Маршруты клиентов](../tasks/14/14.4.md) | Ожидает зависимостей | 🔴 P0 · сложность высокая, риск высокий | C5 | D12 | `client-core`, `client-okhttp` | 11.3, 13.2, 14.5, 17.11 |
| [**14.5** Диагностика](../tasks/14/14.5.md) | Ожидает зависимостей | 🔴 P0 · сложность средняя, риск низкий | — | — | `client-android`, `client-core`, `client-desktop`, `client-tui` | 13.5, 14.4, 14.6, 16.4, 17.3 |
| [**14.6** Физическая сеть](../tasks/14/14.6.md) | Ожидает зависимостей | 🔴 P0 · сложность низкая, риск низкий | — | — | — | 14.5, 16.6, 17.5, 17.7 |

</details>

<details>
<summary><b>Этап 15. Вложения и Git</b> — карточек: 3 (🔴 2 · 🟡 1)</summary>

```mermaid
flowchart LR
    S15[["Этап 15. Вложения и Git"]]:::stage
    K15_1("15.1 · Потоковые вложения для Git"):::p0
    S15 --> K15_1
    K15_1 --> C7
    K15_1 -.-> D15
    K15_1 ==> V9
    K15_2("15.2 · Обмен ветками"):::p0
    S15 --> K15_2
    K15_2 --> C7
    K15_2 -.-> D15
    K15_3("15.3 · Обычные файлы"):::p1
    S15 --> K15_3
    K15_3 --> C7
    C7[/"C7 · Вложения и Git"/]:::contract
    D15{{"D15 · Вложения и Git: blobs по<br/>sha256, Git-ветка как git-bundle"}}:::decision
    V9[("V9")]:::migration
    K15_1 <-.-> X11_5
    K15_1 <-.-> X11_6
    K15_1 <-.-> X12_3
    K15_1 <-.-> X14_1
    K15_1 <-.-> X17_10
    K15_1 <-.-> X18_6
    K15_2 <-.-> X9_2
    K15_2 <-.-> X16_3
    K15_2 <-.-> X16_4
    K15_3 <-.-> X13_3
    X9_2("9.2 (этап 9)"):::todo
    X11_5("11.5 (этап 11)"):::todo
    X11_6("11.6 (этап 11)"):::todo
    X12_3("12.3 (этап 12)"):::todo
    X13_3("13.3 (этап 13)"):::todo
    X14_1("14.1 (этап 14)"):::todo
    X16_3("16.3 (этап 16)"):::todo
    X16_4("16.4 (этап 16)"):::todo
    X17_10("17.10 (этап 17)"):::todo
    X18_6("18.6 (этап 18)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**15.1** Потоковые вложения для Git](../tasks/15/15.1.md) | Ожидает зависимостей | 🔴 P0 · сложность высокая, риск высокий | C7 · V9 | D15 | `client-core`, `server` | 11.5, 11.6, 12.3, 14.1, 15.2, 15.3, 17.10, 18.6 |
| [**15.2** Обмен ветками](../tasks/15/15.2.md) | Ожидает зависимостей | 🔴 P0 · сложность высокая, риск высокий | C7 | D15 | `client-desktop` | 9.2, 15.1, 16.3, 16.4 |
| [**15.3** Обычные файлы](../tasks/15/15.3.md) | Ожидает зависимостей | 🟡 P1 · сложность низкая, риск низкий | C7 | — | `client-android`, `client-desktop` | 13.3, 15.1 |

</details>

<details>
<summary><b>Этап 16. Замеры, платформы, подготовка к защите</b> — карточек: 7 (🔴 6 · 🟡 1)</summary>

```mermaid
flowchart LR
    S16[["Этап 16. Замеры, платформы, подготовка к защите"]]:::stage
    K16_1("16.1 · Нагрузка"):::p0
    S16 --> K16_1
    K16_2("16.2 · Развёртывание и память"):::p0
    S16 --> K16_2
    K16_3("16.3 · Проверки прав и доверия"):::p0
    S16 --> K16_3
    K16_4("16.4 · Windows и CI"):::p0
    S16 --> K16_4
    K16_5("16.5 · Установщики"):::p1
    S16 --> K16_5
    K16_6("16.6 · Заморозка и демонстрация"):::p0
    S16 --> K16_6
    K16_7("16.7 · Материалы ВКР"):::p0
    S16 --> K16_7
    K16_1 <-.-> X10_3
    K16_1 <-.-> X11_6
    K16_2 <-.-> X14_3
    K16_2 <-.-> X17_5
    K16_3 <-.-> X12_3
    K16_3 <-.-> X15_2
    K16_3 <-.-> X17_4
    K16_4 <-.-> X9_5
    K16_4 <-.-> X10_5
    K16_4 <-.-> X14_5
    K16_4 <-.-> X15_2
    K16_4 <-.-> X17_5
    K16_6 <-.-> X13_8
    K16_6 <-.-> X14_6
    K16_6 <-.-> X17_6
    X9_5("9.5 (этап 9)"):::todo
    X10_3("10.3 (этап 10)"):::todo
    X10_5("10.5 (этап 10)"):::todo
    X11_6("11.6 (этап 11)"):::todo
    X12_3("12.3 (этап 12)"):::todo
    X13_8("13.8 (этап 13)"):::todo
    X14_3("14.3 (этап 14)"):::todo
    X14_5("14.5 (этап 14)"):::todo
    X14_6("14.6 (этап 14)"):::todo
    X15_2("15.2 (этап 15)"):::todo
    X17_4("17.4 (этап 17)"):::todo
    X17_5("17.5 (этап 17)"):::todo
    X17_6("17.6 (этап 17)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**16.1** Нагрузка](../tasks/16/16.1.md) | Ожидает зависимостей | 🔴 P0 · сложность средняя, риск низкий | — | — | `client-core` | 10.3, 11.6, 16.6 |
| [**16.2** Развёртывание и память](../tasks/16/16.2.md) | Ожидает зависимостей | 🔴 P0 · — | — | — | `server` | 14.3, 16.6, 17.5 |
| [**16.3** Проверки прав и доверия](../tasks/16/16.3.md) | Ожидает зависимостей | 🔴 P0 · — | — | — | — | 12.3, 15.2, 16.6, 17.4 |
| [**16.4** Windows и CI](../tasks/16/16.4.md) | Ожидает зависимостей | 🔴 P0 · — | — | — | `client-desktop`, `client-tui` | 9.5, 10.5, 14.5, 15.2, 16.5, 16.6, 17.5 |
| [**16.5** Установщики](../tasks/16/16.5.md) | Ожидает зависимостей | 🟡 P1 · — | — | — | `packaging-linux` | 16.4 |
| [**16.6** Заморозка и демонстрация](../tasks/16/16.6.md) | Ожидает зависимостей | 🔴 P0 · — | — | — | — | 13.8, 14.6, 16.1, 16.2, 16.3, 16.4, 16.7, 17.6 |
| [**16.7** Материалы ВКР](../tasks/16/16.7.md) | Ожидает работы | 🔴 P0 · — | — | — | `protocol` | 16.6 |

</details>

<details>
<summary><b>Этап 17. Подключение без настройки</b> — карточек: 14 (🔴 9 · 🟡 5)</summary>

```mermaid
flowchart LR
    S17[["Этап 17. Подключение без настройки"]]:::stage
    K17_1("17.1 · Маяк и три ступени поиска"):::done
    S17 --> K17_1
    K17_1 --> C8
    K17_1 -.-> D19
    K17_1 -.-> D20
    K17_1 -.-> D21
    K17_2("17.2 · Экран «Найти» в десктопе и TUI"):::done
    S17 --> K17_2
    K17_2 -.-> D19
    K17_3("17.3 · Следование за адресом сервера"):::done
    S17 --> K17_3
    K17_3 --> C6
    K17_3 --> C8
    K17_3 -.-> D21
    K17_4("17.4 · Приглашения и заявки"):::p0
    S17 --> K17_4
    K17_4 --> C9
    K17_4 --> C9_2
    K17_4 --> C9_3
    K17_4 -.-> D22
    K17_4 -.-> D23
    K17_4b("17.4b · Второе устройство по QR"):::p1
    S17 --> K17_4b
    K17_4b --> C9_4
    K17_5("17.5 · Пространство в один щелчок"):::p0
    S17 --> K17_5
    K17_5 --> C10
    K17_5 -.-> D24
    K17_6("17.6 · Опыт: матрица поиска"):::p0
    S17 --> K17_6
    K17_7("17.7 · Android: сеть, поиск, приглашения"):::p0
    S17 --> K17_7
    K17_7 --> C8
    K17_7 --> C9
    K17_7 -.-> D8
    K17_8("17.8 · Нет общей сети: создать и найти сеть Wi-Fi"):::p1
    S17 --> K17_8
    K17_8 --> C9
    K17_9("17.9 · Страница загрузки клиентов"):::p1
    S17 --> K17_9
    K17_10("17.10 · Перенос пространства"):::p1
    S17 --> K17_10
    K17_10 --> C10
    K17_10 -.-> D24
    K17_11("17.11 · Через интернет: адрес VPN и скрытый сервис Tor"):::p1
    S17 --> K17_11
    K17_11 -.-> D12
    K17_11 -.-> D25
    K17_12("17.12 · Запуск сервера из приложения"):::p0
    S17 --> K17_12
    K17_12 --> C10
    K17_12 -.-> D24
    K17_13("17.13 · Управление локальным процессом"):::p0
    S17 --> K17_13
    K17_13 --> C10
    K17_13 -.-> D24
    C6[/"C6 · TLS и доверие"/]:::contract
    C8[/"C8 · Маяк: поиск сервера по UDP"/]:::contract
    C9[/"C9 · Приглашения, заявки, второе<br/>устройство"/]:::contract
    C9_2[/"C9.2 · Режимы регистрации и<br/>заявки (open/approval/invite/closed), j…"/]:::contract
    C9_3[/"C9.3 · Приглашение: код 80 бит,<br/>ссылка joint://j?a=&f=&i=, InviteLi…"/]:::contract
    C9_4[/"C9.4 · Второе устройство: POST<br/>/api/me/device-links, /api/auth/devi…"/]:::contract
    C10[/"C10 · Локальный хост:<br/>пространство в один щелчок"/]:::contract
    D8{{"D8 · Один транспорт на OkHttp<br/>(client-okhttp) для всех клиентов, с…"}}:::decision
    D12{{"D12 · Маршрут к серверу: direct,<br/>system, http, socks5"}}:::decision
    D19{{"D19 · Поиск сервера: три ступени<br/>(mDNS, UDP-маяк, обход подсети)"}}:::decision
    D20{{"D20 · Порт по умолчанию 27346<br/>(TCP и UDP-маяк)"}}:::decision
    D21{{"D21 · Идентификатор сервера<br/>(server-id) и следование за адресом"}}:::decision
    D22{{"D22 · Краткий отпечаток (100 бит,<br/>Crockford base32) и приглашение j…"}}:::decision
    D23{{"D23 · Регистрация по заявке<br/>(approval)"}}:::decision
    D24{{"D24 · Пространство в один щелчок:<br/>сервер отдельным процессом"}}:::decision
    D25{{"D25 · Границы: без общей сети,<br/>через интернет, без серверов"}}:::decision
    K17_1 <-.-> X7_6
    K17_3 <-.-> X11_2
    K17_3 <-.-> X14_5
    K17_3 <-.-> X18_3
    K17_4 <-.-> X11_6
    K17_4 <-.-> X14_1
    K17_4 <-.-> X14_2
    K17_4 <-.-> X16_3
    K17_4b <-.-> X18_2
    K17_5 <-.-> X14_6
    K17_5 <-.-> X16_2
    K17_5 <-.-> X16_4
    K17_6 <-.-> X16_6
    K17_7 <-.-> X13_2
    K17_7 <-.-> X13_8
    K17_7 <-.-> X14_6
    K17_7 <-.-> X18_5
    K17_10 <-.-> X15_1
    K17_11 <-.-> X14_4
    K17_12 <-.-> X14_1
    K17_12 <-.-> X14_2
    K17_13 <-.-> X11_2
    X7_6("7.6 (этап 7)"):::todo
    X11_2("11.2 (этап 11)"):::todo
    X11_6("11.6 (этап 11)"):::todo
    X13_2("13.2 (этап 13)"):::todo
    X13_8("13.8 (этап 13)"):::todo
    X14_1("14.1 (этап 14)"):::todo
    X14_2("14.2 (этап 14)"):::todo
    X14_4("14.4 (этап 14)"):::todo
    X14_5("14.5 (этап 14)"):::todo
    X14_6("14.6 (этап 14)"):::todo
    X15_1("15.1 (этап 15)"):::todo
    X16_2("16.2 (этап 16)"):::todo
    X16_3("16.3 (этап 16)"):::todo
    X16_4("16.4 (этап 16)"):::todo
    X16_6("16.6 (этап 16)"):::todo
    X18_2("18.2 (этап 18)"):::todo
    X18_3("18.3 (этап 18)"):::todo
    X18_5("18.5 (этап 18)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**17.1** Маяк и три ступени поиска](../tasks/17/17.1.md) | Выполнена | 🔴 P0 · сложность высокая, риск высокий | C8 | D19, D20, D21 | `client-core`, `client-tui`, `protocol`, `server` | 7.6, 17.2 |
| [**17.2** Экран «Найти» в десктопе и TUI](../tasks/17/17.2.md) | Выполнена | 🔴 P0 · сложность средняя, риск средний | — | D19 | `client-desktop`, `client-tui` | 17.1, 17.3, 17.4 |
| [**17.3** Следование за адресом сервера](../tasks/17/17.3.md) | Выполнена | 🔴 P0 · сложность средняя, риск высокий | C6, C8 | D21 | `client-core`, `client-desktop`, `client-jvm`, `client-tui` | 11.2, 14.5, 17.2, 18.3 |
| [**17.4** Приглашения и заявки](../tasks/17/17.4.md) | Ожидает зависимостей | 🔴 P0 · сложность высокая, риск высокий | C9, C9.2, C9.3 | D22, D23 | `client-android`, `client-core`, `client-desktop`, `client-tui`, `protocol`, `server` | 11.6, 14.1, 14.2, 16.3, 17.2, 17.4b, 17.5, 17.6, 17.7, 17.11 |
| [**17.4b** Второе устройство по QR](../tasks/17/17.4b.md) | Ожидает зависимостей | 🟡 P1 · сложность средняя, риск высокий | C9.4 | — | `client-android`, `client-desktop` | 17.4, 18.2 |
| [**17.5** Пространство в один щелчок](../tasks/17/17.5.md) | Ожидает зависимостей | 🔴 P0 · сложность высокая, риск высокий | C10 | D24 | `client-desktop`, `client-jvm`, `packaging-linux`, `server` | 14.6, 16.2, 16.4, 17.4, 17.8, 17.9, 17.10, 17.13 |
| [**17.6** Опыт: матрица поиска](../tasks/17/17.6.md) | Ожидает зависимостей | 🔴 P0 · сложность низкая, риск низкий | — | — | — | 16.6, 17.4 |
| [**17.7** Android: сеть, поиск, приглашения](../tasks/17/17.7.md) | Ожидает зависимостей | 🔴 P0 · сложность высокая, риск высокий | C8, C9 | D8 | `client-android`, `client-core` | 13.2, 13.8, 14.6, 17.4, 17.8, 18.5 |
| [**17.8** Нет общей сети: создать и найти сеть Wi-Fi](../tasks/17/17.8.md) | Ожидает зависимостей | 🟡 P1 · сложность высокая, риск средний | C9 | — | `client-android`, `client-desktop` | 17.5, 17.7 |
| [**17.9** Страница загрузки клиентов](../tasks/17/17.9.md) | Ожидает зависимостей | 🟡 P1 · сложность средняя, риск средний | — | — | `server` | 17.5 |
| [**17.10** Перенос пространства](../tasks/17/17.10.md) | Ожидает зависимостей | 🟡 P1 · сложность средняя, риск высокий | C10 | D24 | `server` | 15.1, 17.5 |
| [**17.11** Через интернет: адрес VPN и скрытый сервис Tor](../tasks/17/17.11.md) | Ожидает зависимостей | 🟡 P1 · сложность средняя, риск средний | — | D12, D25 | `client-core` | 14.4, 17.4 |
| [**17.12** Запуск сервера из приложения](../tasks/17/17.12.md) | Ожидает зависимостей | 🔴 P0 · сложность высокая, риск высокий | C10 | D24 | `server` | 14.1, 14.2, 17.13 |
| [**17.13** Управление локальным процессом](../tasks/17/17.13.md) | Ожидает зависимостей | 🔴 P0 · сложность высокая, риск высокий | C10 | D24 | `client-jvm` | 11.2, 17.5, 17.12 |

</details>

<details>
<summary><b>Этап 18. Личный буфер между устройствами</b> — карточек: 10 (🔴 0 · 🟡 10)</summary>

```mermaid
flowchart LR
    S18[["Этап 18. Личный буфер между устройствами"]]:::stage
    K18_1("18.1 · Границы личной ленты и контракт доставки"):::p1
    S18 --> K18_1
    K18_1 --> C7
    K18_1 --> C9_4
    K18_1 -.-> D21
    K18_2("18.2 · Связанные устройства и отзыв доступа"):::p1
    S18 --> K18_2
    K18_2 --> C9_4
    K18_3("18.3 · Личная лента и надёжная досылка текста"):::p1
    S18 --> K18_3
    K18_4("18.4 · Панель «Мой буфер» на ПК"):::p1
    S18 --> K18_4
    K18_5("18.5 · Android — заметка и системное «Поделиться»"):::p1
    S18 --> K18_5
    K18_6("18.6 · Файлы в личном буфере"):::p1
    S18 --> K18_6
    K18_7("18.7 · Карта доставки на хосте"):::p1
    S18 --> K18_7
    K18_8("18.8 · Windows 11 — трей и перетаскивание в Проводник"):::p1
    S18 --> K18_8
    K18_9("18.9 · Linux — быстрая панель для bspwm и других окружений"):::p1
    S18 --> K18_9
    K18_10("18.10 · Приёмка обмена Android, Windows 11 и Linux"):::p1
    S18 --> K18_10
    C7[/"C7 · Вложения и Git"/]:::contract
    C9_4[/"C9.4 · Второе устройство: POST<br/>/api/me/device-links, /api/auth/devi…"/]:::contract
    D21{{"D21 · Идентификатор сервера<br/>(server-id) и следование за адресом"}}:::decision
    K18_2 <-.-> X11_7
    K18_2 <-.-> X17_4b
    K18_3 <-.-> X17_3
    K18_4 <-.-> X9_4
    K18_5 <-.-> X17_7
    K18_6 <-.-> X15_1
    X9_4("9.4 (этап 9)"):::todo
    X11_7("11.7 (этап 11)"):::todo
    X15_1("15.1 (этап 15)"):::todo
    X17_3("17.3 (этап 17)"):::todo
    X17_4b("17.4b (этап 17)"):::todo
    X17_7("17.7 (этап 17)"):::todo
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |
|---|---|---|---|---|---|---|
| [**18.1** Границы личной ленты и контракт доставки](../tasks/18/18.1.md) | Ожидает работы | 🟡 P1 · — | C7, C9.4 | D21 | `protocol`, `server` | 18.2 |
| [**18.2** Связанные устройства и отзыв доступа](../tasks/18/18.2.md) | Ожидает зависимостей | 🟡 P1 · — | C9.4 | — | `client-android`, `client-core`, `client-desktop`, `client-jvm`, `protocol`, `server` | 11.7, 17.4b, 18.1, 18.3 |
| [**18.3** Личная лента и надёжная досылка текста](../tasks/18/18.3.md) | Ожидает зависимостей | 🟡 P1 · — | — | — | `client-android`, `client-core`, `client-jvm`, `protocol`, `server` | 17.3, 18.2, 18.4, 18.5 |
| [**18.4** Панель «Мой буфер» на ПК](../tasks/18/18.4.md) | Ожидает зависимостей | 🟡 P1 · — | — | — | `client-desktop`, `client-texts` | 9.4, 18.3, 18.6 |
| [**18.5** Android — заметка и системное «Поделиться»](../tasks/18/18.5.md) | Ожидает зависимостей | 🟡 P1 · — | — | — | `client-android`, `client-texts` | 17.7, 18.3, 18.6 |
| [**18.6** Файлы в личном буфере](../tasks/18/18.6.md) | Ожидает зависимостей | 🟡 P1 · — | — | — | `client-android`, `client-core`, `client-desktop`, `client-okhttp`, `protocol`, `server` | 15.1, 18.4, 18.5, 18.7, 18.8, 18.9 |
| [**18.7** Карта доставки на хосте](../tasks/18/18.7.md) | Ожидает зависимостей | 🟡 P1 · — | — | — | `client-android`, `client-core`, `client-desktop`, `protocol`, `server` | 18.6, 18.10 |
| [**18.8** Windows 11 — трей и перетаскивание в Проводник](../tasks/18/18.8.md) | Ожидает зависимостей | 🟡 P1 · — | — | — | `client-desktop` | 18.6, 18.10 |
| [**18.9** Linux — быстрая панель для bspwm и других окружений](../tasks/18/18.9.md) | Ожидает зависимостей | 🟡 P1 · — | — | — | `client-desktop`, `packaging-linux` | 18.6, 18.10 |
| [**18.10** Приёмка обмена Android, Windows 11 и Linux](../tasks/18/18.10.md) | Ожидает зависимостей | 🟡 P1 · — | — | — | `client-android`, `client-desktop`, `server` | 18.7, 18.8, 18.9 |

</details>

## 🧱 Какие модули трогает каждый этап

Число точек — сколько карточек этапа затрагивают модуль.

| Этап | `protocol` | `server` | `client-core` | `client-texts` | `client-okhttp` | `client-jvm` | `client-desktop` | `client-tui` | `client-android` | `packaging-linux` |
|---|---|---|---|---|---|---|---|---|---|---|
| **7** Страховочная сетка и фундамент | ●● | ●●●● | ●●●● | ● |  | ● | ●● | ●● |  |  |
| **8** Android: проверка пути |  |  | ●● | ● | ●●● | ● | ● | ● | ●●● |  |
| **9** Оформление десктопа и каркас навигации |  | ● |  |  |  | ● | ●●●●● |  |  |  |
| **10** Доски задач | ● | ●● | ●● |  |  |  | ●●● | ● |  |  |
| **11** TLS и защита сервера |  | ●●●●● | ●●●●● |  | ● |  | ●● | ●● | ● |  |
| **12** Профили пользователей, контакты, хвосты групп | ● | ●●●●● | ●●●●● | ● |  |  | ●●● | ●● |  |  |
| **13** Android-клиент полностью |  |  |  |  |  |  |  |  | ●●●●● |  |
| **14** Свой сервер: мастер, контейнер, маршруты |  | ●●● | ●● |  | ● |  | ●● | ● | ● |  |
| **15** Вложения и Git |  | ● | ● |  |  |  | ●● |  | ● |  |
| **16** Замеры, платформы, подготовка к защите | ● | ● | ● |  |  |  | ● | ● |  | ● |
| **17** Подключение без настройки | ●● | ●●●●● | ●●●●● |  |  | ●●● | ●●●●● | ●●●● | ●●●● | ● |
| **18** Личный буфер между устройствами | ●●●●● | ●●●●● | ●●●● | ●● | ● | ●● | ●●●●● |  | ●●●●● | ● |

## 📡 Подключение без настройки

Пять уровней из `docs/plan/connectivity.md`: чем хуже сеть, тем ниже уровень.

```mermaid
flowchart TD
    U(["👤 Хочу войти в пространство команды"]) --> Q1{"Устройства<br/>в одной сети?"}
    Q1 -->|да| A["<b>A. Поиск</b> · P0<br/>mDNS + UDP-маяк :27346 + обход подсети<br/><i>D19, D20, C8 · карточка 17.1</i>"]:::p0
    Q1 -->|разные подсети, VPN| B["<b>B. Приглашение</b> · P0<br/>ссылка joint:// или QR, заявка на вступление<br/><i>D22, D23, C9 · карточка 17.4</i>"]:::p0
    Q1 -->|сервера ещё нет| C["<b>C. Пространство в один щелчок</b> · P0<br/>«Создать» — сервер отдельным процессом<br/><i>D24, C10 · карточка 17.5</i>"]:::p0
    Q1 -->|общей сети нет| D["<b>D. Своя сеть Wi-Fi</b> · P1<br/>точка доступа + QR<br/><i>карточка 17.8</i>"]:::p1
    Q1 -->|через интернет| E["<b>E. Чужие сети</b> · P1<br/>VPN-оверлей или скрытый сервис Tor<br/><i>D25 · карточка 17.11</i>"]:::p1
    A -->|не нашлось| B
    A --> F["Сервер переехал → следуем по server-id<br/><i>D21 · 17.3</i>"]:::p0
    B --> T["Доверие: краткий отпечаток 100 бит<br/><i>D11, D22, C6 · этап 11</i>"]:::contract
    X["❌ Сервер на телефоне — P2<br/>❌ «как AirDrop» — нет в точном смысле"]:::warn
    M["✋ Ручной адрес — всегда доступен"]:::done
    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e
```

## 🛡️ Инварианты

Нарушение инварианта — дефект, даже если тесты зелёные.

| № | Инвариант |
|:-:|---|
| **I1** | Права решает сервер. Клиент только прячет недоступное. Отказ ничего не меняет в базе. |
| **I2** | Роль не открывает чат: сначала членство, потом роль. Доска наследует доступ чата. |
| **I3** | Сначала живой канал, потом сохранённое состояние; повторы убираются по id или версии. |
| **I4** | «Сохранить и раздать» — под одной блокировкой, без сетевого ввода-вывода под ней. |
| **I5** | Общий код не зависит от платформы и проходит проверку Android API 26. |
| **I6** | Коды ошибок стабильны и на английском; текст человеку даёт клиент на его языке. |
| **I7** | Миграции только добавляются; перед миграцией — копия базы. |
| **I8** | Никакого тихого перехода на другой адрес, на HTTP или мимо прокси. |
| **I9** | `./gradlew build` — без Android SDK, без дисплея, без root, без внешних служб. |
| **I10** | Логика двух клиентов — в `client-core`; интерфейс не ходит к серверу в обход `Messenger`. |
| **I11** | Все тексты интерфейса — в ресурсах, на двух языках, ключи совпадают. |

## 🪤 Ловушки

`docs/plan/pitfalls.md` — каталог по номерам. Карточка называет свои номера; разделы «Среда» и
«Тесты и процесс» читаются всегда.

```mermaid
pie showData
    title 112 ловушек по разделам
    "L · Поиск, сеть, хост (этап 17)" : 25
    "N · Сеть, TLS, прокси" : 13
    "A · Android" : 13
    "E · Среда (обязательно)" : 11
    "U · Интерфейс" : 10
    "DB · База данных" : 9
    "PR · Протокол" : 8
    "S · Права и параллельность" : 8
    "T · Тесты и процесс (обязательно)" : 8
    "B · Сборка" : 7
```

## ✂️ Что резать при нехватке времени

[Правила приоритета](plan/stages.md#что-резать-при-нехватке-времени) · [Список P1](../tasks/README.md).
Обязательный объём задают зависимости [финальной приёмки](../tasks/16/16.6.md).

## 🕸️ Как спросить граф

```bash
graphify explain "docs_plan_stages_card_10_1"        # всё вокруг карточки: контракт, решения, классы, ловушки
graphify path "docs_plan_stages_card_17_1" "docs_plan_contracts_c8"   # как связаны два понятия
graphify affected "ChatService"                      # что задевает правка класса
graphify query "доски и права гостя" --budget 3000   # широкий поиск
graphify export html                                 # интерактивная картинка graphify-out/graph.html
```

Имена узлов: карточка `docs_plan_stages_card_7_4b`, этап `docs_plan_stages_stage_17`, контракт
`docs_plan_contracts_c9_2`, решение `docs_plan_architecture_d19`, миграция
`docs_plan_architecture_migration_v5`, выполненный этап `joint_stage_5`, модуль `module_client_core`.
