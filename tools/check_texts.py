"""Шукає в коді ключі текстів, яких немає в мовних файлах. Запуск з кореня проєкту: python3 tools/check_texts.py"""
import glob, json, re, sys
L = [json.load(open(f'src/main/resources/assets/rasy/lang/{l}.json', encoding='utf-8')) for l in ('uk_ua', 'en_us')]
bad = [f'{a} є лише в одній мові' for a in set(L[0]) ^ set(L[1])]
for f in glob.glob('src/main/java/ua/rasy/folk/**/*.java', recursive=True):
    src = open(f, encoding='utf-8').read()
    race = re.search(r'super\(\d+, "(\w+)"\)', src)
    race = race and race.group(1)
    def need(k):
        if 'rasy.' + k not in L[0]: bad.append(f'{f}: rasy.{k}')
    for k in re.findall(r'(?:note\((?:r\.p, |p, )?|Rasy\.t\(|step\(\w+(?:\.\w)?, )"([\w.]+)"', src):
        if not k.endswith('.'): need(k)
    for k in re.findall(r'redo\("(\w+)"', src): need('redo.' + k)
    for k in re.findall(r'\bfail\("(\w+)"', src): need('fail.k.' + k)
    for k in re.findall(r'broken\("([\w.]+)"', src):
        if not k.endswith('.') and not any(f'rasy.{p}.{k}' in L[0] for p in ('redo', 'fail.k')): bad.append(f'{f}: broken {k}')
    if race:
        for k in re.findall(r'(?:text|say)\((?:[^"()]*\? )?"([\w.]+)"', src):
            if not k.endswith('.') and not any(f'rasy.{race}.q{q}.{k}' in L[0] for q in range(1, 6)): bad.append(f'{f}: q?.{k}')
print('\n'.join(sorted(set(bad))) or 'тексти на місці')
sys.exit(bool(bad))
