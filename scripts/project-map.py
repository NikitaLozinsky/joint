#!/usr/bin/env python3
"""Собирает docs/MAP.md — карту проекта со схемами Mermaid — из graphify-out/graph.json.

Запуск из корня репозитория: python3 scripts/project-map.py
Карточки, их контракты, решения, миграции и связи берутся из графа; остальные схемы
описаны здесь вручную по docs/plan/ (порядок этапов, уровни подключения, ловушки).
"""
import json
import re
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
GRAPH = ROOT / "graphify-out" / "graph.json"
OUT = ROOT / "docs" / "MAP.md"
STATUS = {}
for line in (ROOT / "docs" / "card-status.md").read_text(encoding="utf-8").splitlines():
    match = re.match(r"\| (\d+\.\d+b?) \| ([^|]+) \|", line)
    if match:
        STATUS[match[1]] = match[2].strip()

g = json.loads(GRAPH.read_text(encoding="utf-8"))
LABEL = {n["id"]: n.get("label", n["id"]) for n in g["nodes"]}
EDGES = g.get("links") or g.get("edges")

CARD = "docs_plan_stages_card_"
STAGE = "docs_plan_stages_stage_"
CONTRACT = "docs_plan_contracts_c"
DECISION = "docs_plan_architecture_d"
MIGRATION = "docs_plan_architecture_migration_v"
MODULE = "module_"

adj = defaultdict(set)
for e in EDGES:
    adj[e["source"]].add(e["target"])
    adj[e["target"]].add(e["source"])


def num(s):
    """'10_4b' -> (10, 4, 'b') для сортировки."""
    parts = re.findall(r"\d+|[a-z]+", s)
    return tuple(int(p) if p.isdigit() else p for p in parts)


def short(node_id, prefix):
    return node_id[len(prefix):]


cards = sorted((i for i in LABEL if re.fullmatch(CARD + r"\d+_\d+b?", i)),
               key=lambda i: num(short(i, CARD)))


def card_info(cid):
    key = short(cid, CARD)
    label = LABEL[cid]
    m = re.match(r"Карточка\s+\S+\s+(.*?)\s*(?:\((.*)\))?$", label)
    title, meta = (m.group(1), m.group(2) or "") if m else (label, "")
    prio = "P1" if meta.startswith("P1") else ("P0" if "P0" in meta else "—")
    nb = adj[cid]
    pick = lambda pre, pat: sorted({short(x, pre) for x in nb if re.fullmatch(pre + pat, x)}, key=num)
    return {
        "key": key, "dot": key.replace("_", "."), "stage": int(key.split("_")[0]),
        "title": title, "meta": meta, "prio": prio,
        "status": STATUS.get(key.replace("_", "."), "Не выполнена"),
        "C": pick(CONTRACT, r"\d+(_\d+)?"),
        "D": pick(DECISION, r"\d+"),
        "V": pick(MIGRATION, r"\d+"),
        "M": sorted(short(x, MODULE).replace("_", "-") for x in nb if x.startswith(MODULE)),
        "cards": sorted({short(x, CARD) for x in nb if re.fullmatch(CARD + r"\d+_\d+b?", x)}, key=num),
    }


INFO = [card_info(c) for c in cards]
BY_STAGE = defaultdict(list)
for c in INFO:
    BY_STAGE[c["stage"]].append(c)

STAGE_NAMES = {}
for i, lab in LABEL.items():
    m = re.fullmatch(STAGE + r"(\d+)", i)
    if m:
        STAGE_NAMES[int(m.group(1))] = re.sub(r"^Этап \d+\.\s*", "", lab)

# Пастельные цвета палитры Catppuccin + акцент #ff99cc; текст тёмный — читается в обеих темах.
CLASSES = """    classDef stage fill:#cba6f7,stroke:#8839ef,color:#1e1e2e,font-weight:bold
    classDef p0 fill:#ff99cc,stroke:#d20f6c,color:#1e1e2e
    classDef p1 fill:#f9e2af,stroke:#df8e1d,color:#1e1e2e
    classDef contract fill:#89b4fa,stroke:#1e66f5,color:#1e1e2e
    classDef decision fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef migration fill:#fab387,stroke:#fe640b,color:#1e1e2e
    classDef module fill:#94e2d5,stroke:#179299,color:#1e1e2e
    classDef doc fill:#b4befe,stroke:#7287fd,color:#1e1e2e
    classDef done fill:#a6e3a1,stroke:#40a02b,color:#1e1e2e
    classDef todo fill:#f5f5f5,stroke:#9ca0b0,color:#1e1e2e,stroke-dasharray:4 3
    classDef warn fill:#f38ba8,stroke:#d20f39,color:#1e1e2e"""


def q(text):
    return '"' + text.replace('"', "'") + '"'


def cut(label, width=34, lines=2):
    """'C4. Доски (этап 10, миграция V5)' -> 'C4 · Доски'; длинное — в две строки."""
    label = re.sub(r"\s*\((этап|карточк)[^)]*\)\s*$", "", label)
    label = re.sub(r"^([CD]\d+(?:\.\d+)?)\.?\s+", r"\1 · ", label)
    if len(label) > width * lines:
        label = label[: width * lines - 1].rstrip() + "…"
    if lines > 1 and len(label) > width:
        sp = label.rfind(" ", 0, width)
        if sp > 0:
            label = label[:sp] + "<br/>" + label[sp + 1:]
    return label


def stage_diagram(stage):
    lines = ["```mermaid", "flowchart LR"]
    used_c, used_d, used_v = set(), set(), set()
    lines.append(f"    S{stage}[[{q(f'Этап {stage}. ' + STAGE_NAMES.get(stage, ''))}]]:::stage")
    for c in BY_STAGE[stage]:
        k = c["key"]
        style = c["prio"].lower() if c["prio"] != "—" else "p0"
        if c["status"] == "Выполнена":
            style = "done"
        elif c["status"].startswith("Частично"):
            style = "warn"
        lines.append(f"    K{k}({q(c['dot'] + ' · ' + c['title'])}):::{style}")
        lines.append(f"    S{stage} --> K{k}")
        for x in c["C"]:
            used_c.add(x)
            lines.append(f"    K{k} --> C{x}")
        for x in c["D"]:
            used_d.add(x)
            lines.append(f"    K{k} -.-> D{x}")
        for x in c["V"]:
            used_v.add(x)
            lines.append(f"    K{k} ==> V{x}")
    for x in sorted(used_c, key=num):
        lines.append(f"    C{x}[/{q(cut(LABEL.get(CONTRACT + x, 'C' + x)))}/]:::contract")
    for x in sorted(used_d, key=num):
        lines.append(f"    D{x}{{{{{q(cut(LABEL.get(DECISION + x, 'D' + x)))}}}}}:::decision")
    for x in sorted(used_v, key=num):
        lines.append(f"    V{x}[({q('V' + x)})]:::migration")
    # связи с карточками других этапов
    own = {c["key"] for c in BY_STAGE[stage]}
    ext = set()
    for c in BY_STAGE[stage]:
        for o in c["cards"]:
            if o not in own:
                ext.add(o)
                lines.append(f"    K{c['key']} <-.-> X{o}")
    for o in sorted(ext, key=num):
        lines.append(f"    X{o}({q(o.replace('_', '.') + ' (этап ' + o.split('_')[0] + ')')}):::todo")
    lines.append(CLASSES)
    lines.append("```")
    return "\n".join(lines)


def card_table(stage):
    rows = ["| Карточка | Статус | Приоритет · сложность · риск | Контракт | Решения | Модули | Связана с |",
            "|---|---|---|---|---|---|---|"]
    for c in BY_STAGE[stage]:
        meta = re.sub(r"^P[01](\s*\([^)]*\))?,?\s*", "", c["meta"]) or "—"
        mark = "🔴 P0" if c["prio"] == "P0" else ("🟡 P1" if c["prio"] == "P1" else "⚪ —")
        rows.append("| **{}** {} | {} | {} · {} | {} | {} | {} | {} |".format(
            c["dot"], c["title"], c["status"], mark, meta,
            ", ".join("C" + x.replace("_", ".") for x in c["C"]) + (" · V" + ", V".join(c["V"]) if c["V"] else "") or "—",
            ", ".join("D" + x for x in c["D"]) or "—",
            ", ".join(f"`{m}`" for m in c["M"]) or "—",
            ", ".join(o.replace("_", ".") for o in c["cards"]) or "—"))
    return "\n".join(rows)


def decisions_diagram():
    """Решения D → контракты C → миграции V, как их связывают карточки."""
    dc, cv = set(), set()
    for c in INFO:
        for d in c["D"]:
            for x in c["C"]:
                if "_" not in x:
                    dc.add((d, x))
        for x in c["C"]:
            for v in c["V"]:
                if "_" not in x:
                    cv.add((x, v))
    lines = ["```mermaid", "flowchart LR"]
    ds = sorted({d for d, _ in dc}, key=num)
    cs = sorted({x for _, x in dc} | {x for x, _ in cv}, key=num)
    vs = sorted({v for _, v in cv}, key=num)
    lines.append('    subgraph DEC["Решения · architecture.md"]')
    for d in ds:
        lines.append(f"        D{d}{{{{{q(cut(LABEL.get(DECISION + d, 'D' + d), 32, 1))}}}}}:::decision")
    lines.append("    end")
    lines.append('    subgraph CON["Контракты · contracts.md"]')
    for x in cs:
        lines.append(f"        C{x}[/{q(cut(LABEL.get(CONTRACT + x, 'C' + x)))}/]:::contract")
    lines.append("    end")
    lines.append('    subgraph MIG["Миграции БД"]')
    for v in vs:
        lines.append(f"        V{v}[({q('V' + v)})]:::migration")
    lines.append("    end")
    for d, x in sorted(dc, key=lambda p: (num(p[0]), num(p[1]))):
        lines.append(f"    D{d} --> C{x}")
    for x, v in sorted(cv, key=lambda p: (num(p[0]), num(p[1]))):
        lines.append(f"    C{x} ==> V{v}")
    lines.append("    style DEC fill:#eef9ec,stroke:#40a02b")
    lines.append("    style CON fill:#eaf1fe,stroke:#1e66f5")
    lines.append("    style MIG fill:#fff1e6,stroke:#fe640b")
    lines.append(CLASSES)
    lines.append("```")
    return "\n".join(lines)


def module_matrix():
    mods = ["protocol", "server", "client-core", "client-texts", "client-okhttp", "client-jvm",
            "client-desktop", "client-tui", "client-android", "packaging-linux"]
    head = "| Этап | " + " | ".join(f"`{m}`" for m in mods) + " |"
    rows = [head, "|---|" + "---|" * len(mods)]
    for s in sorted(BY_STAGE):
        cnt = defaultdict(int)
        for c in BY_STAGE[s]:
            for m in c["M"]:
                cnt[m] += 1
        cells = []
        for m in mods:
            n = cnt.get(m, 0)
            cells.append("" if n == 0 else ("●" * min(n, 5)))
        rows.append(f"| **{s}** {STAGE_NAMES.get(s, '')} | " + " | ".join(cells) + " |")
    return "\n".join(rows)


total = len(INFO)
p0 = sum(1 for c in INFO if c["prio"] == "P0")
p1 = sum(1 for c in INFO if c["prio"] == "P1")
nodes, links = len(g["nodes"]), len(EDGES)

parts = []
P = parts.append

P(f"""# 🗺️ Карта проекта Joint

> Живая карта плана работ, решений и документов — для человека. Собрана из графа знаний
> `graphify-out/graph.json` ({nodes} узлов, {links} связей) скриптом `scripts/project-map.py`.
> Схемы — Mermaid: их рисуют GitHub, GitLab, IntelliJ IDEA (Markdown-плагин), VS Code, Obsidian.
> После каждого задания: [обновить код и документы графа](graph-maintenance.md), затем `python3 scripts/project-map.py`.

**Текущее выполнение:** [реестр карточек](card-status.md), [состояние и границы проверок](agent-state.md).
Ниже — весь план этапов 7–17: **{total} карточек**, включая уже выполненные
(🔴 P0: {p0}, 🟡 P1: {p1}) · 25 решений D · 11 контрактов C · 11 инвариантов I · 111 ловушек.

<details>
<summary><b>🎨 Легенда цветов и фигур</b></summary>

```mermaid
flowchart LR
    S[["Этап"]]:::stage --> K0("Карточка P0"):::p0
    S --> K1("Карточка P1"):::p1
    K0 --> C[/"Контракт C"/]:::contract
    K0 -.-> D{{{{"Решение D"}}}}:::decision
    K0 ==> V[("Миграция V")]:::migration
    K0 <-.-> X("Карточка другого этапа"):::todo
    M["Модуль"]:::module
    F["Документ"]:::doc
    OK["Сделано"]:::done
    W["Проблема"]:::warn
{CLASSES}
```

Сплошная стрелка — «следует контракту», пунктир — «опирается на решение», двойная — «добавляет
миграцию», двусторонний пунктир — «связана с карточкой другого этапа».
</details>

## 📑 Оглавление

1. [Документы: что читать и в каком порядке](#-документы-что-читать-и-в-каком-порядке)
2. [Что уже сделано: этапы 1–6](#-что-уже-сделано-этапы-16)
3. [Архитектура: модули сейчас и цель](#-архитектура-модули-сейчас-и-цель)
4. [Дорога: этапы 7–17](#-дорога-этапы-717)
5. [Календарь](#-календарь)
6. [Решения → контракты → миграции](#-решения--контракты--миграции)
7. [Этапы и карточки подробно](#-этапы-и-карточки-подробно)
8. [Какие модули трогает каждый этап](#-какие-модули-трогает-каждый-этап)
9. [Подключение без настройки](#-подключение-без-настройки)
10. [Инварианты](#-инварианты)
11. [Ловушки](#-ловушки)
12. [Что резать при нехватке времени](#-что-резать-при-нехватке-времени)
13. [Как спросить граф](#-как-спросить-граф)
""")

P("""## 📚 Документы: что читать и в каком порядке

```mermaid
flowchart TD
    OWNER(["👤 Указание владельца"]):::warn
    PLAN["План ВКР v2<br/><i>приоритеты P0 / P1 / P2</i>"]:::doc
    AG["CLAUDE.md · AGENTS.md<br/>.agents/rules<br/><i>правила для агентов</i>"]:::doc
    README["README.md<br/><i>устройство и запуск</i>"]:::doc
    PR["docs/plan/README.md<br/><i>порядок работы, отчёт, модели</i>"]:::doc
    ARCH["architecture.md<br/><i>инварианты I1–I11, решения D1–D25</i>"]:::doc
    CON["contracts.md<br/><i>база, DTO, REST, события C0–C10</i>"]:::doc
    ST["stages.md<br/><i>этапы 7–17, карточки, приёмка</i>"]:::doc
    PIT["pitfalls.md<br/><i>111 ловушек по номерам</i>"]:::doc
    CONN["connectivity.md<br/><i>подключение без настройки</i>"]:::doc
    OLD["status · roadmap · platforms<br/>protocol · testing · quickstart"]:::doc
    REP["Отчёты STAGE2–6, REVIEW,<br/>mdns-host-report"]:::done
    GRAPH[("🕸️ graphify-out/graph.json")]:::module

    OWNER ==>|сильнее всего| CON & ARCH
    AG --> PLAN --> README --> PR
    PR --> ST
    ST -->|«Контракт»| CON
    ST -->|«Читать»| ARCH
    ST -->|«Ловушки»| PIT
    ST -->|этап 17, 13.7, 14.2, 14.5| CONN
    CON -.->|сильнее| ST -.->|сильнее| OLD
    REP -->|фактическое состояние| OLD
    GRAPH -. индекс всего .- PR
""" + CLASSES + """
```

| Порядок | Файл | Что в нём | Когда открывать |
|:-:|---|---|---|
| 1 | [`План_ВКР_v2…`](../План_ВКР_v2_автономная_система_для_команд_разработчиков.md) | цель, приоритеты P0/P1/P2, сроки | один раз, для общей картины |
| 2 | [`README.md`](../README.md) | устройство, запуск, модули | один раз |
| 3 | [`docs/status.md`](status.md) · [`roadmap.md`](roadmap.md) · [`platforms.md`](platforms.md) | что работает, чего нет, платформы | перед планированием |
| 4 | [`docs/plan/README.md`](plan/README.md) | как работать по карточкам, форма отчёта | **всегда первым** |
| 5 | [`stages.md`](plan/stages.md) | своя карточка целиком | перед задачей |
| 6 | [`architecture.md`](plan/architecture.md) · [`contracts.md`](plan/contracts.md) | решения D и контракты C из карточки | перед задачей |
| 7 | [`pitfalls.md`](plan/pitfalls.md) | ловушки из карточки + «Среда», «Тесты и процесс» | перед задачей |
| 8 | [`protocol.md`](protocol.md) · [`testing.md`](testing.md) · [`quickstart-linux.md`](quickstart-linux.md) | API, проверки, установка | по ходу |

> **Старшинство при противоречии:** владелец → `contracts.md` и `architecture.md` → карточка →
> прежние документы. Код сильнее документа: при расхождении — остановиться и сообщить.
""")

P("""## ✅ Что уже сделано: этапы 1–6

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
        a4["Переподключение без потерь"]:::done
        a5["RU / EN во всех клиентах"]:::done
        a6["JavaFX + полноэкранный TUI"]:::done
    end
    subgraph NO["⬜ Ещё нет"]
        direction TB
        b1["Android-клиент"]:::todo
        b2["TLS"]:::todo
        b3["Доски задач"]:::todo
        b4["Контакты и профили"]:::todo
        b5["Git и вложения"]:::todo
        b6["Мастер запуска, Docker"]:::todo
        b7["VPN / прокси"]:::todo
    end
    subgraph RISK["⚠️ Проблема"]
        r1["mDNS не находит сервер<br/>на хосте владельца<br/><i>фильтр пакетов</i>"]:::warn
    end
    YES ~~~ NO ~~~ RISK
    style YES fill:#eef9ec,stroke:#40a02b
    style NO fill:#f7f7f9,stroke:#9ca0b0
    style RISK fill:#fdecef,stroke:#d20f39
""" + CLASSES + """
```
""")

P("""## 🧩 Архитектура: модули сейчас и цель

```mermaid
flowchart BT
    subgraph SHARED["Общий код · Java 17 · Android API 26"]
        protocol["protocol<br/><i>DTO, типы сообщений</i>"]:::done
        core["client-core<br/><i>Messenger, JointApi<br/>+ BoardStore, TrustPolicy, Route</i>"]:::done
        texts["client-texts<br/><i>общий словарь RU/EN</i>"]:::todo
        okhttp["client-okhttp<br/><i>транспорт: TLS-отпечаток, прокси</i>"]:::todo
    end
    server["server<br/><i>Spring Boot + SQLite/Flyway<br/>+ доски, настройки, вложения, TLS</i>"]:::done
    jvm["client-jvm<br/><i>ClientStore v2: серверы, аккаунты</i>"]:::done
    desk["client-desktop<br/><i>JavaFX</i>"]:::done
    tui["client-tui<br/><i>терминал</i>"]:::done
    android["client-android<br/><i>Kotlin / Compose</i>"]:::todo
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
""" + CLASSES + """
```

🟩 — модуль есть, ⬜ пунктир — появится по плану (D8 транспорт OkHttp, D9 словарь, D13 Android).
`./gradlew build` обязан проходить **без Android SDK** (инвариант I9).
""")

P("""## 🛣️ Дорога: этапы 7–17

```mermaid
flowchart LR
    E7[["7 · Фундамент<br/><i>аккаунты, без дублей</i>"]]:::stage
    E8[["8 · Android: проба<br/><i>APK входит в чат</i>"]]:::stage
    E9[["9 · Оформление десктопа"]]:::stage
    E10[["10 · Доски задач"]]:::stage
    E11[["11 · TLS и защита"]]:::stage
    E12[["12 · Профили, контакты"]]:::stage
    E13[["13 · Android полностью"]]:::stage
    E14[["14 · Свой сервер<br/><i>мастер, Docker, прокси</i>"]]:::stage
    E15[["15 · Вложения и Git"]]:::stage
    E16[["16 · Замеры и защита"]]:::stage
    F1("17.1 · 17.2 · 17.6<br/>поиск сервера"):::p0
    F3("17.3<br/>следование за адресом"):::p0
    F4("17.4 · 17.5<br/>приглашения, «Создать пространство»"):::p0
    F7("17.7<br/>Android: сеть"):::p0

    E7 --> E8 & E9 & F1
    E8 -->|8.1| E11
    E7 --> E11
    E9 --> E10 --> E12
    E8 & E10 & E11 --> E13
    E11 --> E14 --> E15 --> E16
    E12 --> E16
    E13 --> E16
    E11 --> F3
    F1 --> F3 --> F4
    E14 -->|14.1| F4
    E13 -. внутри .- F7
""" + CLASSES + """
```

Этап 17 идёт **частями**, а не в конце: поиск — сразу после фундамента, следование за адресом — после TLS,
приглашения и пространство в один щелчок — вместе с этапом 14. Параллельно можно вести 8 и 9, 10 и 11.
""")

P("""## 📅 Календарь

```mermaid
gantt
    title Ориентир по плану ВКР
    dateFormat YYYY-MM-DD
    axisFormat %d.%m
    section Фундамент
    7 Фундамент                 :e7, 2026-11-20, 18d
    8 Android-проба             :e8, after e7, 14d
    9 Оформление десктопа       :e9, after e7, 14d
    17.1·17.2·17.6 Поиск        :f1, after e7, 14d
    section Ядро
    10 Доски                    :e10, 2026-12-15, 30d
    11 TLS                      :e11, 2026-12-15, 30d
    17.3 Следование за адресом  :f3, after e11, 7d
    section Клиенты
    12 Профили, контакты        :e12, 2027-02-01, 28d
    13 Android + 17.7           :e13, 2027-02-01, 28d
    section Сервер
    14 Свой сервер              :e14, 2027-03-01, 18d
    17.4·17.5 Приглашения, хост :f4, 2027-03-01, 18d
    15 Вложения и Git           :e15, after e14, 12d
    section Защита
    16 Замеры, заморозка        :crit, e16, 2027-04-01, 30d
```

Если март не вмещает — первым сокращается этап 15.
""")

P("""## 🔗 Решения → контракты → миграции

Как решения из `architecture.md` раскрываются в контрактах `contracts.md` и миграциях базы
(по общим карточкам). Номер миграции закрепляется при слиянии в `master`; слитую не переименовывают.

""" + decisions_diagram() + """

<details>
<summary><b>Все 25 решений</b></summary>

| | Решение |
|---|---|
""" + "\n".join(f"| **D{n}** | {LABEL.get(DECISION + str(n), '').split('. ', 1)[-1]} |" for n in range(1, 26)) + """

</details>
""")

P("## 🃏 Этапы и карточки подробно\n\nУ каждого этапа — схема (карточки и их контракты, решения, миграции, связи "
  "с другими этапами) и таблица. Разверните нужный этап.\n")
for s in sorted(BY_STAGE):
    n0 = sum(1 for c in BY_STAGE[s] if c["prio"] == "P0")
    n1 = sum(1 for c in BY_STAGE[s] if c["prio"] == "P1")
    badge = f"🔴 {n0}" + (f" · 🟡 {n1}" if n1 else "")
    P(f"<details>\n<summary><b>Этап {s}. {STAGE_NAMES.get(s, '')}</b> — {len(BY_STAGE[s])} карточек ({badge})</summary>\n\n"
      + stage_diagram(s) + "\n\n" + card_table(s) + "\n\n</details>\n")

P("""## 🧱 Какие модули трогает каждый этап

Число точек — сколько карточек этапа затрагивают модуль.

""" + module_matrix() + "\n")

P("""## 📡 Подключение без настройки

Пять уровней из `docs/plan/connectivity.md`: чем хуже сеть, тем ниже уровень.

```mermaid
flowchart TD
    U(["👤 Хочу войти в пространство команды"]) --> Q1{"Устройства<br/>в одной сети?"}
    Q1 -->|да| A["<b>A. Поиск</b> · P0<br/>mDNS + UDP-маяк :5646 + обход подсети<br/><i>D19, D20, C8 · карточка 17.1</i>"]:::p0
    Q1 -->|разные подсети, VPN| B["<b>B. Приглашение</b> · P0<br/>ссылка joint:// или QR, заявка на вступление<br/><i>D22, D23, C9 · карточка 17.4</i>"]:::p0
    Q1 -->|сервера ещё нет| C["<b>C. Пространство в один щелчок</b> · P0<br/>«Создать» — сервер отдельным процессом<br/><i>D24, C10 · карточка 17.5</i>"]:::p0
    Q1 -->|общей сети нет| D["<b>D. Своя сеть Wi-Fi</b> · P1<br/>точка доступа + QR<br/><i>карточка 17.8</i>"]:::p1
    Q1 -->|через интернет| E["<b>E. Чужие сети</b> · P1<br/>VPN-оверлей или скрытый сервис Tor<br/><i>D25 · карточка 17.11</i>"]:::p1
    A -->|не нашлось| B
    A --> F["Сервер переехал → следуем по server-id<br/><i>D21 · 17.3</i>"]:::p0
    B --> T["Доверие: краткий отпечаток 100 бит<br/><i>D11, D22, C6 · этап 11</i>"]:::contract
    X["❌ Сервер на телефоне — P2<br/>❌ «как AirDrop» — нет в точном смысле"]:::warn
    M["✋ Ручной адрес — всегда доступен"]:::done
""" + CLASSES + """
```
""")

P("""## 🛡️ Инварианты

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
""")

P("""## 🪤 Ловушки

`docs/plan/pitfalls.md` — каталог по номерам. Карточка называет свои номера; разделы «Среда» и
«Тесты и процесс» читаются всегда.

```mermaid
pie showData
    title 111 ловушек по разделам
    "L · Поиск, сеть, хост (этап 17)" : 25
    "N · Сеть, TLS, прокси" : 13
    "A · Android" : 13
    "E · Среда (обязательно)" : 10
    "U · Интерфейс" : 10
    "DB · База данных" : 9
    "PR · Протокол" : 8
    "S · Права и параллельность" : 8
    "T · Тесты и процесс (обязательно)" : 8
    "B · Сборка" : 7
```
""")

P("""## ✂️ Что резать при нехватке времени

```mermaid
flowchart LR
    subgraph CUT["Режется по порядку"]
        direction TB
        c1["1 · 10.4 и доработки TUI"]:::p1 --> c2["2 · шаблон waterfall, активность 10.5"]:::p1
        c2 --> c3["3 · этап 15 → только «отправить ветку»"]:::p1
        c3 --> c4["4 · Android: 13.5, упрощённый 13.6"]:::p1
        c4 --> c5["5 · этап 17: все P1 (17.4b, 17.8–17.11)"]:::p1
    end
    subgraph KEEP["Не режется никогда"]
        direction TB
        k["этап 7 · 10.1–10.3 · этап 11<br/>13.1–13.4 · 14.1–14.3<br/>17.1–17.5 · 17.7"]:::p0
    end
    CUT ~~~ KEEP
    style CUT fill:#fff8e6,stroke:#df8e1d
    style KEEP fill:#ffeef6,stroke:#d20f6c
""" + CLASSES + """
```
""")

P("""## 🕸️ Как спросить граф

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
""")

OUT.write_text("\n".join(parts), encoding="utf-8")
print(f"{OUT.relative_to(ROOT)}: {total} карточек, {len(BY_STAGE)} этапов")
