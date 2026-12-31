"""Phase 5b. Audit the three price treatments without excluding a lost campaign."""
import csv
import json
import sys
from collections import Counter
from itertools import groupby
from pathlib import Path

from compare_ally_opening import SEEDS, KICK, TETHER, metrics

ARMS = {'current': set(), 'kick': {KICK}, 'both': {KICK, TETHER}}
PANELS = ('varied', 'baseline')
POLICIES = ('ordinary', 'basic')


def load(folder, seed, check_against):
    data = []
    for prefix in ('passive', 'events', 'commands'):
        path = folder / f'{prefix}-{seed}.json'
        raw = path.read_bytes()
        for reference in check_against:
            assert raw == (reference / path.name).read_bytes(), (path, reference)
        data.append(json.loads(raw))
    return data


def measures(fight, orders, events, paid):
    m = metrics(dict(fight, orders=orders, events=events))
    assert Counter(x['actor'] for x in orders) == fight['turns']
    assert Counter(x['skill'] for x in orders if x['skill']) == fight['skills']
    assert sum(x['kind'] == 'item' for x in orders) == m['items']
    nova = [x for x in orders if x['actor'] == 'nova']
    free = [x['before'] == 0 and x['skill'] in (TETHER, KICK) for x in nova]
    longest = max((len(list(g)) for k, g in groupby(free) if k), default=0)
    basics = [x for x in nova if x['kind'] == 'basic']
    for x in nova:
        if x['before'] == 0:
            assert not paid.intersection(x['available']) and x['skill'] not in paid
        if x['skill'] in (TETHER, KICK):
            assert x['spent'] == x['before']
    misses = [x for x in basics if x['misses'] and x['before'] == 0]
    assert all(x['after'] == 1 and x['combo'] == 0 for x in misses)
    m.update(long=int(len(nova) >= 4), skipped=int(len(nova) >= 4 and not basics),
             four=int(longest >= 4), longest=longest, free=sum(free),
             warning=sum(z and bool(x['preparing']) for z, x in zip(free, nova)),
             direct=sum(x['interruptions'] for z, x in zip(free, nova)
                        if z and x['targets'][0] in x['preparing']),
             basicMiss=len(misses), bonus=sum(x['combo'] for x in basics),
             nextPaid=sum(x['kind'] == 'basic' and y['spent'] > 0 for x, y in zip(nova, nova[1:])),
             tether=fight['skills'].get(TETHER, 0), kick=fight['skills'].get(KICK, 0),
             repeatedWave=int(m['wave'] >= 2), win=int(fight['outcome'] == 'Victory'))
    return m


def schedule(route):
    return ([(s['room'], s['afterEncounters']) for s in route['rests']],
            [s.split(' remainingCredits')[0] for s in route['log'] if ' bought=' in s])


def examine(root, archive, arm, policy, panel, seed):
    group = f'{policy}-{panel}'
    checks = [archive / group] if arm == 'current' else []
    if arm == 'kick' or (arm == 'both' and policy == 'ordinary'):
        repeat = f'repeat-{panel}' if policy == 'ordinary' else f'repeat-basic-{panel}'
        checks.append(root / arm / repeat / 'build/reports' / f'ally-opening-{group}')
    if arm == 'both' and policy == 'basic':
        checks.append(root / arm / f'ordinary-{panel}')
    route, events, commands = load(root / arm / group, seed, checks)
    ref = json.loads((root / 'current' / group / f'passive-{seed}.json').read_text())
    assert not route['assistance']
    assert len(route['encounters']) == len(events) == len(commands) == len(route['progression'])
    assert len(commands) == 27, 'Report partial routes separately before aggregating'
    if route['creditsSeen']:
        assert sum('_mq' in q for q in route['quests']) == 30
        assert route['inventory'] == route['encounters'][-1]['carried']
    else:
        assert route['encounters'][-1]['outcome'] == 'Defeat'
    assert schedule(route) == schedule(ref)
    result = []
    for i, (fight, audit, orders) in enumerate(zip(route['encounters'], events, commands)):
        assert all(fight[k] == audit[k] for k in ('enemy', 'seed', 'room', 'outcome'))
        assert all(fight[k] == ref['encounters'][i][k] for k in ('enemy', 'room', 'crew', 'seed'))
        assert fight['seed'] == (17 if panel == 'baseline' and i < 9 else seed)
        if i < len(commands) - 1 or route['creditsSeen']:
            assert fight['outcome'] == ('Retreat' if i == 6 else 'Victory')
        a, b = route['progression'][i], ref['progression'][i]
        assert a.keys() == b.keys() and all(a[k] == b[k] for k in a.keys() - {'inventory', 'credits'}), (arm, group, seed, i)
        result.append(measures(fight, orders, audit['events'], ARMS[arm]))
    return result


def total(rows):
    out = Counter()
    for m in rows:
        out.update(m)
    out['longest'] = max(m['longest'] for m in rows)
    return out


def run(root, archive):
    results = []
    for panel in PANELS:
        for policy in POLICIES:
            for arm in ARMS:
                fights = []
                losses = []
                for seed in SEEDS:
                    rows = examine(root, archive, arm, policy, panel, seed)
                    if not rows[-1]['win']:
                        losses.append(seed)
                    for i, m in enumerate(rows):
                        results.append(dict(arm=arm, panel=panel, policy=policy, seed=seed, encounter=i, **m))
                    fights.extend(rows)
                m = total(fights)
                print(panel, policy, arm, 'credits', len(SEEDS) - len(losses), 'lost seeds', losses,
                      ' '.join(f'{k}={m[k]}' for k in 'actions items ko nova_basics nova_turns nextPaid '
                               'skipped long free four longest tether kick wave stasis alarms stops'.split()))
    with (root / 'fights.csv').open('w', newline='') as stream:
        writer = csv.DictWriter(stream, fieldnames=list(results[0]))
        writer.writeheader()
        writer.writerows(results)


if __name__ == '__main__':
    run(Path(sys.argv[1]), Path(sys.argv[2]))
