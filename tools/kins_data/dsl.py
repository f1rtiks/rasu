"""Короткий запис рас для tools/kins.py."""
def spell(what): return ['Закляття 1 рівня'] + [f'Закляття {i} рівня, {what}' for i in range(2, 6)]

def S(id, branch, name, text, lv, icon=None, key=False, pic=None):
    """Навичка. icon — предмет Minecraft для здібності з клавішею; key — без закляття, але з клавішею; pic — піктограма з icons.py."""
    return dict(id=id, b=branch, n=name, d=text, lv=lv, icon=icon, key=key, pic=pic, spell=icon is not None and not key)

def Q(name, text, steps, reward, go, h, x=None): return dict(n=name, d=text, s=steps, r=reward, go=go, h=h, x=x or {})

def race(id, index, name, genitive, book, ranks, welcome, returned, skills, flaws, quests, **more):
    """ranks — описи ступенів II–V; more: t, p, m для races.json, extra — приховані сили, text — інші тексти раси."""
    return dict(id=id, index=index, name=name, gen=genitive, book=book, ranks=ranks, welcome=welcome, returned=returned, skills=skills, flaws=flaws, quests=quests, **more)
