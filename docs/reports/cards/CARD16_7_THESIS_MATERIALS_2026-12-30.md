# Карточка 16.7 — Материалы ВКР, 30 декабря 2026

[Карточка](../../../tasks/16/16.7.md) · [План ВКР §3 и §9](../../thesis/plan.md) · [Сверка с архитектурой](../../plan/alignment.md)

## Сделано

1. **Сравнение аналогов по §9 и методика до замеров** ([analogs-and-methodology.md](../../thesis/analogs-and-methodology.md)):
   - Сопоставлены все системы из §9 плана ВКР (Slack, Microsoft Teams, Jira, Mattermost, Rocket.Chat, Matrix/Element, Taiga, Wekan) плюс расширенный список (GitLab Self-Managed, Gitea/Forgejo, Fossil, Radicle, git-bug, Briar, Jujutsu) и российские on-premise решения (GitFlic, Compass, VK Teams, Kaiten) с явным разделением статуса Joint на реализованное и запланированное.
   - Зафиксирована методика четырёх независимых групп экспериментов до проведения зачётных серий (развёртывание, цикл проверки исправления `v1`/`v2`, нагрузка и сеть, безопасность и экономическая шкала).
2. **Описание модулей, модели доверия, хранилища и протокола** ([architecture-and-protocol.md](../../thesis/architecture-and-protocol.md)):
   - Сведены границы всех модулей (`protocol`, `client-core`, `client-texts`, `client-okhttp`, `client-jvm`, `client-desktop`, `client-tui`, `client-android`, `server`), инвариант Java 17 / Android API 26, модель доверия C6/D11, протокол v3 (REST + WebSocket + идемпотентность + `BoardPatch` + C7), хранилище SQLite (`WAL + BEGIN IMMEDIATE`), границы децентрализации и известные ограничения.
3. **Матрица трассировки P0 ↔ карточки ↔ опыты** ([p0-matrix.md](../../thesis/p0-matrix.md)):
   - Каждое требование P0 из §3 и каждый эксперимент из §9 плана ВКР сопоставлены с конкретными карточками Joint, текущими статусами (на 30.12.2026) и способами проверки.

## Проверки

- `python3 scripts/roadmap.py --write && python3 scripts/roadmap.py` → **PASS** (29/88 карточек, 110/330 подзадач, включая параллельно закрытую `12.3`).
- Проверка локальных ссылок в `docs/thesis/*.md` и `docs/plan/alignment.md` → **PASS**.
- Сверка ведомости в дипломном репозитории (`python3 docs/research/check-evidence.py`) → **PASS**.

## Ограничения

- Это документационно-аналитическая карточка: итоговые зачётные замеры производительности, развёртывания, физической сети и презентация защиты остаются в `16.1–16.6`.
- Код приложения, тесты и установленная версия Joint в этой карточке не изменялись.
