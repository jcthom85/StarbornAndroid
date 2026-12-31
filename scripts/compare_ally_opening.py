"""Phase 5a. Reconcile continuous campaign decisions with the frozen 4s controls."""
import csv
import json
import sys
from collections import Counter
from pathlib import Path
from statistics import median

SEEDS = (3, 17, 29, 41, 53, 67, 79, 97, 101, 113, 127, 139, 151, 163, 179, 191)
PLANS = ('ordinary', 'basic')
HEROES = ('nova', 'zeke', 'orion', 'gh0st')
STOCK = ('medkit', 'medkit_plus', 'ration_pack', 'orbital_glimmer_tonic')
TETHER, KICK = 'nova_arc_tether', 'nova_hydraulic_kick'
RECOVERY = ('orion_stasis_stitch', 'orion_field_treatment', 'orion_nano_repair')


def stock(inv):
    return sum(inv.get(k, 0) for k in STOCK)


def read(folder, panel, plan, seed, control):
    root = folder / f'{plan}-{panel}'
    if plan == 'ordinary':
        for name in (f'events-{seed}.json', f'passive-{seed}.json'):
            assert (root / name).read_bytes() == (control / panel / name).read_bytes(), name
    route, events, commands = [json.loads((root / f'{name}-{seed}.json').read_text())
                               for name in ('passive', 'events', 'commands')]
    assert not route['assistance'] and route['creditsSeen']
    assert sum('_mq' in q for q in route['quests']) == 30
    assert len(route['encounters']) == len(route['progression']) == len(events) == len(commands) == 27
    assert route['encounters'][-1]['carried'] == route['inventory']
    for i, (fight, audit, orders) in enumerate(zip(route['encounters'], events, commands)):
        assert fight['outcome'] == ('Retreat' if i == 6 else 'Victory')
        assert all(fight[k] == audit[k] for k in ('enemy', 'seed', 'room', 'outcome'))
        assert fight['seed'] == (17 if panel == 'baseline' and i < 9 else seed)
        assert Counter(r['actor'] for r in orders) == fight['turns']
        assert Counter(r['skill'] for r in orders if r['skill']) == fight['skills']
        assert sum(r['kind'] == 'item' for r in orders) == sum(fight['items'].values())
        # Some World 1 encounters award supplies before the final inventory snapshot.
        assert set(fight['items']) <= set(STOCK)
        for item in STOCK:
            drop = (fight['afterCombat'].get(item, 0) - fight['inventory'].get(item, 0)
                    + fight['items'].get(item, 0))
            assert drop == 0 or (i in (0, 1, 3, 4) and item in ('ration_pack', 'medkit') and drop > 0)
        for r in orders:
            assert 0 <= r['before'] <= 3 and 0 <= r['after'] <= 3
            if 'source' in r:
                assert r['actor'] == 'nova' and r['source'] in HEROES[1:]
                assert r['before'] == 0 and not r['preparing'] and r['target'] in r['openings']
                assert r['ordinary'] in (TETHER, KICK) and r['ordinary'] in r['available']
                assert r['targets'] == [r['target']]
                if plan == 'basic':
                    assert r['kind'] == 'basic'
                    assert (r['misses'], r['combo'], r['after']) in ((0, 1, 2), (1, 0, 1))
                else:
                    assert r['skill'] == r['ordinary']
        fight['orders'] = orders
        fight['events'] = audit['events']
    return route


def match(left, right):
    def schedule(r):
        return ([(s['room'], s['afterEncounters']) for s in r['rests']],
                [line.split(' remainingCredits')[0] for line in r['log'] if ' bought=' in line])
    assert schedule(left) == schedule(right)
    for a, b in zip(left['progression'], right['progression']):
        assert all(a[k] == b[k] for k in a.keys() - {'inventory', 'credits'})
    for a, b in zip(left['encounters'], right['encounters']):
        assert a['crew'] == b['crew'] and a['seed'] == b['seed']
    # The first fork in each continuous campaign must be exactly the proposed choice.
    for a, b in zip(left['encounters'], right['encounters']):
        for x, y in zip(a['orders'], b['orders']):
            if x != y:
                assert 'source' in x and 'source' in y
                assert all(x[k] == y[k] for k in ('before', 'available', 'ordinary', 'target', 'source'))
                return
        assert a == b
    raise AssertionError('No changes')


def metrics(f):
    orders, crew, sk = f['orders'], f['crew'], f['skills']
    ev = f['events']
    skips = [e[4] for e in ev if e[2] == 'skip' and e[3] not in crew]
    hits = [e for e in ev if e[2] == 'damage' and e[4] in crew]
    m = dict(actions=len(orders), enemyActions=sum(e[2] == 'action' and e[3] not in crew for e in ev),
             ms=f['ms'], incoming=sum(e[5] for e in hits), items=sum(f['items'].values()),
             ko=int(bool(f['ko'])), healing=sum(sk.get(k, 0) for k in RECOVERY),
             alarms=sum(s.startswith('Preparing ') for s in skips),
             stops=sum(s.endswith(' interrupted') for s in skips),
             shorts=skips.count('is shorting out'), stuns=skips.count('is stunned'),
             supplies=stock(f['inventory']), left=stock(f['afterCombat']),
             hp=sum(f['hp'].values()), endHp=sum(f['endHp'].values()),
             wave=sk.get('nova_blast_wave', 0), stasis=sk.get('source_art_stasis', 0),
             construct=sk.get('source_art_construct', 0), bolt=sk.get('nova_breaker_bolt', 0),
             switches=sum('source' in r for r in orders), guards=sum(r['kind'] == 'guard' for r in orders))
    for hero in HEROES:
        rows = [r for r in orders if r['actor'] == hero]
        for key, n in dict(turns=len(rows), basics=sum(r['kind'] == 'basic' for r in rows),
                           paid=sum(r['spent'] > 0 for r in rows),
                           heavy=sum(r['spent'] >= 2 for r in rows),
                           zero=sum(r['before'] == 0 and r['kind'] == 'skill' for r in rows)).items():
            m[hero + '_' + key] = n
    return m


def rhythm(fights):
    sources, next_action, first_paid, pips = Counter(), Counter(), Counter(), Counter()
    gates, threats, windows = Counter(), Counter(), Counter()
    for f in fights:
        nova = [x for x in f['orders'] if x['actor'] == 'nova']
        for i, r in enumerate(nova):
            if r['before'] == 0 and r['skill'] in (TETHER, KICK):
                gates[r['skill']] += 1
                if r['preparing']:
                    threats[r['skill']] += 1
                    if r['targets'][0] in r['preparing']:
                        windows[r['skill']] += r['interruptions']
            if 'source' not in r:
                continue
            sources[r['source']] += 1
            pips[r['after'], r['combo']] += 1
            tail = nova[i+1:]
            n = tail[0] if tail else None
            next_action[(n['skill'] or n['kind'], n['spent']) if n else ('end', 0)] += 1
            # Stop attribution at the next Basic, even if this bank could persist.
            for x in tail:
                if x['kind'] == 'basic':
                    break
                if x['spent']:
                    first_paid[x['skill'], x['spent']] += 1
                    break
    print('zero casts, during warnings, immediate interrupts targeting warning', gates, threats, windows)
    print('sources, (end bank, bonus)', sources, pips)
    print('next', next_action, 'immediately paid', sum(n for (_, cost), n in next_action.items() if cost))
    print('first spend before next Basic or end', sum(first_paid.values()), first_paid)


def power(paired):
    # Keep only a fight's first changed decision, with matching entry HP and command/event prefix.
    # Later forks can have different enemies, rolls, shields or HP.
    by_skill = {TETHER: [], KICK: []}
    for routes in paired.values():
        for a, b in zip(*(r['encounters'] for r in routes)):
            if a['hp'] != b['hp']:
                continue
            for x, y in zip(a['orders'], b['orders']):
                if x == y:
                    continue
                if 'source' in x and 'source' in y:
                    k = next((i for i, (u, v) in enumerate(zip(a['events'], b['events'])) if u != v), None)
                    if k is not None:
                        left, right = a['events'][k], b['events'][k]
                        if (left[2:6] == ['action', 'nova', 'SkillUse', x['ordinary']]
                                and right[2:5] == ['action', 'nova', 'BasicAttack']
                                and left[6] == right[6] == [x['target']] == [y['target']]
                                and x['source'] == y['source'] and x['available'] == y['available']):
                            by_skill[x['ordinary']].append((x['damage'], y['damage'], y['misses']))
                break
    for skill, pairs in by_skill.items():
        print('matched entry HP and prefix', skill, len(pairs), 'damage sums (skill/basic), basic misses',
              [sum(column) for column in zip(*pairs)], 'skill higher', sum(x > y for x, y, _ in pairs))


def rotations(fights):
    for hero in HEROES:
        rows = [[r for r in f['orders'] if r['actor'] == hero] for f in fights]
        attack = {'nova': [TETHER, KICK], 'gh0st': ['gh0st_headshot'], 'zeke': ['zeke_shatter_blow'],
                  'orion': ['orion_prism_lance']}[hero]
        print(hero, 'zero attacks', sum(r['skill'] in attack and not r['before'] for c in rows for r in c),
              '4+ commands without Basic / 4+ commands',
              sum(len(c) >= 4 and all(r['kind'] != 'basic' for r in c) for c in rows), sum(len(c) >= 4 for c in rows))
    streaks = []
    for f in fights:
        rmax = run = 0
        for r in f['orders']:
            if r['actor'] != 'nova':
                continue
            run = run+1 if r['skill'] in (TETHER, KICK) and not r['before'] else 0
            rmax = max(run, rmax)
        streaks.append(rmax)
    print('4+ zero attacks in a row, max', sum(r >= 4 for r in streaks), max(streaks))
    for skill in (TETHER, KICK, 'nova_blast_wave', 'source_art_stasis'):
        commands = [r for f in fights for r in f['orders'] if r['skill'] == skill]
        if skill in (TETHER, KICK):
            commands = [r for r in commands if not r['before']]
        print(skill, 'casts/damage/interrupts/live warning/first action',
              len(commands), sum(r['damage'] for r in commands), sum(r['interruptions'] for r in commands),
              sum(bool(r['preparing']) for r in commands),
              sum(next((r['skill'] == skill and not r['before'] for r in f['orders'] if r['actor'] == 'nova'), False)
                  for f in fights))
    nova = [x for f in fights for x in f['orders'] if x['actor'] == 'nova']
    both = [x for x in nova if {'source_art_stasis', 'nova_blast_wave'} <= set(x['available'])]
    print('both ready', len(both), Counter(x['skill'] or x['kind'] for x in both))
    print('Construct available during warning', sum('source_art_construct' in x['available']
                                                     and bool(x['preparing']) for x in nova))
    print('Tether/Kick zero misses', sum(x['misses'] for x in nova
                                          if x['skill'] in (TETHER, KICK) and not x['before']))
    switched = [x for f in fights for x in f['orders'] if 'source' in x and x['kind'] == 'basic']
    print('basic hit/bonus/after', Counter((r['misses'], r['combo'], r['after']) for r in switched))


def run(root, control):
    result = []
    for panel in ('baseline', 'varied'):
        paired = {s: [read(root, panel, p, s, control) for p in PLANS] for s in SEEDS}
        for a, b in paired.values():
            match(a, b)
        print(panel, 'first change per eligible fight')
        power(paired)
        totals = {}
        for j, plan in enumerate(PLANS):
            print(panel, plan)
            rows = []
            for seed, routes in paired.items():
                fights = routes[j]['encounters']
                cols = [metrics(f) for f in fights]
                rows.append(cols)
                for i, (f, m) in enumerate(zip(fights, cols)):
                    result.append(dict(panel=panel, plan=plan, seed=seed, index=i, enemy=f['enemy'], **m))
            totals[plan] = [Counter({k: sum(m[k] for m in row) for k in row[0]}) for row in rows]
            print(sum(totals[plan], Counter()))
            all_fights = [f for routes in paired.values() for f in routes[j]['encounters']]
            rhythm(all_fights)
            rotations(all_fights)
            print('items per world', [sum(f['items'] for row in rows for f in row[a:b])
                                      for a, b in [(0, 6), (6, 9), (9, 12), (12, 15), (15, 20), (20, 27)]])
            print('KOs', [(seed, i) for seed, row in zip(SEEDS, rows) for i, f in enumerate(row) if f['ko']])
            print('index items ko supplies left hp actions incoming alarms stops ms')
            for i in (5, 14, 19, 22, 25, 26):
                names = 'items ko supplies left hp actions incoming alarms stops ms'.split()
                print(i, *(sum(row[i][k] for row in rows) for k in names),
                      'min stock', min(row[i]['supplies'] for row in rows),
                      'zero after', sum(row[i]['left'] == 0 for row in rows))
            for seed, i in [(79, 19), (29, 26)]:
                f = paired[seed][j]['encounters'][i]
                print(seed, i, 'entry', f['hp'], stock(f['inventory']), f['items'], f['endHp'])
        for k in ('items', 'actions', 'incoming', 'stops', 'ms'):
            delta = [y[k]-x[k] for x, y in zip(*totals.values())]
            print(k, 'decrease/same/increase', sum(d < 0 for d in delta), delta.count(0),
                  sum(d > 0 for d in delta), 'min/median/max', min(delta), median(delta), max(delta))
    with (root / 'fights.csv').open('w', newline='') as file:
        writer = csv.DictWriter(file, fieldnames=list(result[0]))
        writer.writeheader()
        writer.writerows(result)


if __name__ == '__main__':
    run(*map(Path, sys.argv[1:]))
