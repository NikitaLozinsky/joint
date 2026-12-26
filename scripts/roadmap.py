#!/usr/bin/env python3
"""Проверить карточки tasks/. С --write обновить карточки, оглавления этапов и docs/roadmap.md."""
import argparse
import re
from collections import Counter
from graphlib import CycleError, TopologicalSorter
from pathlib import Path

root = Path(__file__).resolve().parents[1]
docs = root / 'docs'
roadmap = docs / 'roadmap.md'
marker = '<!-- roadmap.py -->'
done, active, ready, waiting = states = ('Выполнена', 'В работе', 'Ожидает работы', 'Ожидает зависимостей')
icons = dict(zip(states, ('✅', '🔵', '⬜', '⏳')))
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--write', action='store_true')
args = parser.parse_args()

index = (docs / 'plan/stages.md').read_text(encoding='utf-8')
stages = dict(re.findall(r'^## Этап (\d+)\. (.+)$', index, re.M))
cards, steps, deps, priorities = {}, {}, {}, {}
models, benefits = {}, {}


def card_order(key):
    stage, number = key.split('.')
    return int(stage), int(number.rstrip('b')), key


for path in (root / 'tasks').rglob('*.md'):
    if path.name == 'README.md':
        continue
    text = path.read_text(encoding='utf-8')
    header = re.match(
        r'# (\d+\.\d+b?) (.+?) · (?:.* · )?(P[01])\n\n'
        r'\*\*Статус:\*\* (.+)\n\n\*\*Зависимости:\*\* (.+)\n\n'
        r'\*\*Следующие карточки:\*\* .+\n\n'
        r'\*\*Тип:\*\* (?:Задача|Проверка|Исследование|Баг|Идея)\n\n'
        r'\*\*Категория:\*\* (Ядро|Необязательные)\n\n'
        r'(?:\*\*Польза:\*\* ([SABCD]) · ([^|\n]+)\n\n)?'
        r'\*\*Рекомендуемая модель:\*\* (gpt-[a-z0-9.-]+)\n\n'
        r'\*\*Уровень рассуждения:\*\* (?P<effort>low|medium|high)\n\n'
        r'\*\*Google Antigravity:\*\* (gemini-[a-z0-9.-]+-(?P=effort))\n\n'
        r'\*\*Почему:\*\* .+\n\n(?:## Что получит пользователь\n\n.+\n\n)?'
        r'## Подзадачи\n\n([\s\S]+?)\n\n## Задание\n', text)
    if not header:
        parser.error(f'{path.name}: проверьте заголовок и разделы по tasks/README.md')
    key, title, priority, status, parents, category, tier, benefit, model, effort, google, checklist = header.groups()
    if (priority == 'P1') != (category == 'Необязательные') or bool(tier) != (priority == 'P1'):
        parser.error(f'{key}: проверьте категорию и пользу P1')
    models[key] = f'{model} · {effort}<br>{google}'
    if tier:
        benefits[key] = tier, benefit
    stage = key.split('.')[0]
    if key in cards or stage not in stages or path.stem != key or path.parent != root / 'tasks' / stage.zfill(2):
        parser.error(f'{key}: проверьте номер, уникальность и путь')
    if status not in states:
        parser.error(f'{key}: неизвестный статус {status}')
    cards[key] = (path, title, text)
    priorities[key] = priority
    deps[key] = [] if parents == '—' else parents.split(', ')
    steps[key] = []
    for line in checklist.splitlines():
        item = re.fullmatch(r'- \[([ xX])\] (?:(🔵|⏳) )?([^|]+)', line)
        if not item:
            parser.error(f'{key}: неверный формат подзадачи {line!r}')
        checked, flag, label = item.groups()
        state = done if checked != ' ' else {'🔵': active, '⏳': waiting, None: ready}[flag]
        steps[key].append((state, label))

listed = re.findall(r'^<a id="card-[^"]+"></a> .*\]\(\.\./\.\./(tasks/\d+/\d+\.\d+b?\.md)\)', index, re.M)
if '16.6' not in cards or sorted(listed) != sorted(p.relative_to(root).as_posix() for p, _, _ in cards.values()):
    parser.error('Сверьте файлы tasks/ и ссылки в docs/plan/stages.md')
for key, parents in deps.items():
    if len(set(parents)) != len(parents):
        parser.error(f'{key}: повтор зависимости')
    for parent in parents:
        if parent not in cards or priorities[parent] > priorities[key]:
            parser.error(f'{key}: неизвестная зависимость или P0 зависит от P1 ({parent})')
try:
    order = list(TopologicalSorter(deps).static_order())
except CycleError as error:
    parser.error(str(error))

reports = (docs / 'card-status.md').read_text(encoding='utf-8')
evidence = {key: link for key, link in re.findall(r'^\| (\d+\.\d+b?) \| .*?\]\(([^)]+)\)', reports, re.M)
            if (docs / link.split('#')[0]).is_file()}
statuses = {}
progress = {}
for key in order:
    counts = Counter(state for state, _ in steps[key])
    progress[key] = counts[done]
    blocked = [p for p in deps[key] if statuses[p] != done]
    if blocked and (counts[active] or counts[done] == len(steps[key])):
        parser.error(f'{key}: не закрыты {blocked}')
    if counts[done] == len(steps[key]):
        if key not in evidence:
            parser.error(f'{key}: добавьте ссылку на отчёт в docs/card-status.md')
        statuses[key] = done
    elif blocked:
        statuses[key] = waiting
    elif counts[active]:
        statuses[key] = active
    else:
        statuses[key] = ready if counts[ready] else waiting

required = {'16.6'}
for key in reversed(order):
    if key in required:
        required.update(deps[key])
    elif priorities[key] == 'P0' and statuses[key] != done:
        parser.error(f'{key}: незавершённая P0 не входит в приёмку 16.6')

summary = ['| Этап | ✅ Выполнено | 🔵 В работе | ⬜ Доступно | ⏳ Ждут | Подзадачи |',
           '|---|---:|---:|---:|---:|---:|']
tables = []
changes = {}
rows = []
for stage, name in stages.items():
    keys = sorted((k for k in cards if k.startswith(stage + '.')), key=card_order)
    counts = Counter(statuses[k] for k in keys)
    folder = stage.zfill(2)
    links = ' · '.join(f'{icons[statuses[k]]}[{k}]({folder}/{k}.md)' for k in keys)
    rows.append(f'| [{stage}. {name}]({folder}/) | {counts[done]}/{len(keys)} | {links} |')
    page = [f'# {stage}. {name}', '',
            f'[Все задания](../README.md) · [Условия этапа](../../docs/plan/stages.md#stage-{stage}) · '
            f'[Подзадачи](../../docs/roadmap.md#stage-{stage})', '',
            '| Карточка | Приоритет | Статус | Зависит от | Проверка |', '|---|---|---|---|---|']
    total = sum(len(steps[k]) for k in keys)
    complete = sum(progress[k] for k in keys)
    summary.append(f'| [{stage}. {name}](#stage-{stage}) | ' +
                   ' | '.join(str(counts[s]) for s in states) + f' | {complete}/{total} |')
    tables.extend(['', f'<a id="stage-{stage}"></a>', '', f'## {stage}. {name}', '',
                   '| Карточка | Статус | Подзадачи | Зависимости |', '|---|---|---|---|'])
    for key in keys:
        path, title, _ = cards[key]
        status = statuses[key]
        items = '<br>'.join(f'{icons[waiting if status == waiting and s == ready else s]} {label}'
                            for s, label in steps[key])
        parents = ', '.join(f'{icons[statuses[p]]} [{p}](../{cards[p][0].relative_to(root).as_posix()})'
                            for p in deps[key])
        proof = f'[Отчёт](../../docs/{evidence[key]})' if key in evidence else '—'
        dependencies = ', '.join(f'[{k}](../{cards[k][0].parent.name}/{k}.md)' for k in deps[key])
        page.append(f'| [{key} {title}]({key}.md) | {priorities[key]} | {icons[status]} {status} '
                    f'| {dependencies or "—"} | {proof} |')
        recommendation = '' if status == done else '<br>' + models[key]
        tables.append(f'| [{key} {title}](../{path.relative_to(root).as_posix()}) · {priorities[key]}{recommendation} '
                      f'| {icons[status]} {status} · {progress[key]}/{len(steps[key])} '
                      f'| {items} | {parents or "—"} |')

    target = root / 'tasks' / folder / 'README.md'
    content = '\n'.join(page) + '\n'
    if not target.exists() or target.read_text(encoding='utf-8') != content:
        changes[target] = content

counts = Counter(statuses.values())
summary.append(f'| **Всего карточек — {len(cards)}** | ' + ' | '.join(str(counts[s]) for s in states)
               + f' | {sum(progress.values())}/{sum(map(len, steps.values()))} |')
old = roadmap.read_text(encoding='utf-8')
if old.count(marker) != 2:
    parser.error('Нужны две метки таблиц roadmap.py')
before, _, after = old.split(marker)
new = before + marker + '\n\n' + '\n'.join(summary + tables) + '\n\n' + marker + after
for key, (path, _, text) in cards.items():
    updated = re.sub(r'^\*\*Статус:\*\* .*$', '**Статус:** ' + statuses[key], text, count=1, flags=re.M)
    children = sorted((k for k in cards if key in deps[k]), key=card_order)
    links = ', '.join(f'[{k}](../{cards[k][0].parent.name}/{k}.md)' for k in children)
    updated = re.sub(r'^\*\*Следующие карточки:\*\* .*$', '**Следующие карточки:** ' + (links or 'Нет'),
                     updated, count=1, flags=re.M)
    if updated != text:
        changes[path] = updated
registry = root / 'tasks/README.md'
intro = registry.read_text(encoding='utf-8')
if intro.count(marker) != 2:
    parser.error('Нужны две метки roadmap.py в tasks/README.md')
start, _, end = intro.split(marker)
queue = [k for k in sorted(cards, key=card_order) if statuses[k] in (active, ready) and priorities[k] == 'P0']
rows = [f'**{len(cards)} заданий** · ✅ выполнено {counts[done]} · 🔵 в работе {counts[active]} · '
        f'⬜ доступно {counts[ready]} · ⏳ ждут {counts[waiting]}', '',
        '| Этап | Готово | Все карточки |', '|---|---:|---|', *rows, '', '## Доступные P0', '']
for key in queue:
    path, title, _ = cards[key]
    rows.append(f'- {icons[statuses[key]]} [{key} {title}]({path.parent.name}/{path.name})')
if not queue:
    rows.append('Нет открытых P0 без блокировок.')
rows.extend(['', '<details>', '<summary>Дополнительные задачи P1 по убыванию пользы (S–D)</summary>', '',
             '| Польза | Задача | Результат |', '|---|---|---|'])
for key in sorted(benefits, key=lambda k: ('SABCD'.index(benefits[k][0]), card_order(k))):
    if statuses[key] != done:
        path, title, _ = cards[key]
        tier, benefit = benefits[key]
        rows.append(f'| {tier} | {icons[statuses[key]]} [{key} {title}]({path.parent.name}/{path.name}) | {benefit} |')
rows.extend(['', '</details>'])
content = start + marker + '\n\n' + '\n'.join(rows) + '\n\n' + marker + end
if intro != content:
    changes[registry] = content
if old != new:
    changes[roadmap] = new
if changes and not args.write:
    parser.error('Устарели ' + ', '.join(p.relative_to(root).as_posix() for p in changes) + '. Выполните python3 scripts/roadmap.py --write')
for path, content in changes.items():
    path.write_text(content, encoding='utf-8')
print(summary[-1])
