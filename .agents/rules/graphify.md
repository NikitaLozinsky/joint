---
trigger: always_on
description: Граф знаний Joint (graphify-out/) — смотреть его до поиска по файлам.
---

Общие правила проекта — в AGENTS.md. Про граф:

`graphify-out/graph.json` — граф всей документации (план ВКР, `docs/`, `docs/plan/`, отчёты `STAGE*`, ревью, отчёт mDNS, `CLAUDE.md`/`AGENTS.md`) и кода (AST). Узлы документов связаны между собой и с классами кода: карточка → этап, контракт C*, решение D*, модуль, классы, тесты, ловушки. Сводка и сообщества — `graphify-out/GRAPH_REPORT.md`, картинка — `graphify export html` (в git не хранится).

- Прежде чем искать по файлам, спроси граф. Канонические id: карточка `docs_plan_stages_card_10_1` (7.4b → `..._card_7_4b`), этап `docs_plan_stages_stage_17`, контракт `docs_plan_contracts_c4` / `..._c9_2`, решение `docs_plan_architecture_d19`, миграция `docs_plan_architecture_migration_v5`, выполненный этап `joint_stage_5`, модуль `module_client_core`, документ `docs_plan_pitfalls_doc`.
- `graphify explain "docs_plan_stages_card_10_1"` — всё, что связано с карточкой (`--all` — полный список); `graphify path "A" "B"` — как связаны два понятия; `graphify affected "<класс или id>"` — какие карточки, контракты и ловушки задевает правка; `graphify query "<вопрос>" --budget 3000` — широкий поиск (по-русски неточен, лучше называть id или класс).
- В атрибуте `section` узла — заголовок раздела документа: текст читай `grep -n "<заголовок>" <файл>` и `Read` с этой строки. `graphify section` на этом графе не работает.
- Граф — указатель, источник правды — сами файлы. Код после правок обновляется без LLM: `graphify update .` — **только в основном каталоге, не в worktree** (ловушка E11: теряются узлы документов). Документы извлекались субагентами (Gemini давал 1–2 узла на файл); после заметных правок документов — перестроить их часть по skill graphify (`/graphify . --update`), а не `graphify extract` с Gemini.
