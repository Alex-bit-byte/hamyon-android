#!/usr/bin/env python3
"""Макеты виджетов рабочего стола для Finance 1.7. Только картинки, код приложения не трогает.

Запуск: python3 widgets.py  ->  widgets-*.png, kalkulyator-*.png
"""
import pathlib, subprocess

OUT = pathlib.Path(__file__).parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"


def i(name, size=20, color=""):
    c = f"color:{color};" if color else ""
    return f'<span class="mi" style="font-size:{size}px;{c}">{name}</span>'


def dot(icon, color, size=30):
    return f'<span class="dot" style="width:{size}px;height:{size}px;color:{color};background:{color}22">{i(icon, int(size*.56))}</span>'


def slot(n, name, size, body, cls="", w=4):
    return f'<figure class="w{w}"><div class="wg {cls}">{body}</div><figcaption><b>{n}. {name}</b><span>{size}</span></figcaption></figure>'


def traj(h):
    fact = "M0,12 L150,12"
    plan = "M150,12 C190,14 205,20 230,30 C262,44 290,49 328,49"
    return f'''<svg viewBox="0 0 328 56" preserveAspectRatio="none" style="width:100%;height:{h}px;display:block;overflow:visible">
<defs><linearGradient id="f" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0F9D96" stop-opacity=".28"/><stop offset="1" stop-color="#0F9D96" stop-opacity="0"/></linearGradient></defs>
<path d="{fact} L150,56 L0,56Z" fill="url(#f)"/>
<path d="{fact}" fill="none" stroke="var(--a)" stroke-width="2.5" stroke-linecap="round"/>
<path d="{plan}" fill="none" stroke="var(--a)" stroke-width="2" stroke-dasharray="2 6" stroke-linecap="round" opacity=".75"/>
<circle cx="150" cy="12" r="9" fill="var(--a)" opacity=".18"/><circle cx="150" cy="12" r="4" fill="var(--a)"/></svg>'''


def change():
    return f'<div class="change">{i("arrow_upward", 14)} 0 % с начала месяца</div>'


def axis():
    return '<div class="axis"><span>1 дек.</span><span class="now">сегодня</span><span>31 дек.</span></div>'


def strip():
    return ('<div class="strip"><div><label>К концу месяца</label><b>≈ 39 732</b></div>'
            '<div><label>Можно отложить</label><b class="acc">≈ 6 718</b></div></div>')


def money(v, cents="", cls=""):
    c = f",{cents}" if cents else ""
    return f'<div class="money {cls}">{v}<small>{c} смн</small></div>'


def action(icon, name, color):
    return f'<div class="act"><span style="background:{color}">{i(icon, 22)}</span><em>{name}</em></div>'


ACTIONS = [("north_east", "Расход", "#DC5845"), ("south_west", "Доход", "#2E9E6B"),
           ("swap_horiz", "Перевод", "#7C5CD6"), ("handshake", "Долг", "#C98A1B")]


def acts():
    return '<div class="acts">' + "".join(action(*a) for a in ACTIONS) + "</div>"


def widgets():
    balance = (f'<div class="cap"><div class="line"><label>Общий баланс</label>{i("visibility", 18)}</div>{money("57 089", "45", "xl")}</div>'
               f'<div class="under">{change()}{traj(48)}{axis()}</div>')

    today = (f'<label>Сегодня потрачено</label>{money("245", "", "l")}<small class="mute">2 записи</small>'
             f'<div class="btn">{i("add", 18)} Расход</div>')

    forecast = ('<label>К концу месяца</label><div class="big">≈ 39 732</div><hr>'
                '<label>Можно отложить</label><div class="big acc">≈ 6 718</div>')

    plans = [("wifi", "#3B7DD8", "Интернет", "вт, 15 декабря", "150"),
             ("percent", "#D9604E", "Кредит за телефон", "вс, 20 декабря", "1 250"),
             ("home", "#8A66C9", "Аренда", "пт, 1 января", "3 000")]
    pay = '<div class="head"><b>Ближайшие платежи</b><span>Все</span></div>' + "".join(
        f'<div class="row">{dot(a, c)}<div class="m"><b>{n}</b><small>{d}</small></div><b>{v} смн</b></div>' for a, c, n, d, v in plans)

    budgets = [("Кофе на неделю", "осталось 90 смн", 4, "var(--a)"),
               ("Отпуск", "осталось 1 069 смн", 79, "var(--a)"),
               ("Одежда на год", "превышено на 498 смн", 100, "#DC5845")]
    bud = '<div class="head"><b>Бюджеты</b><span>Все</span></div>' + "".join(
        f'<div class="bud"><div><b>{n}</b><small style="color:{c if p == 100 else "var(--mute)"}">{s}</small></div>'
        f'<div class="bar"><i style="width:{p}%;background:{c}"></i></div></div>' for n, s, p, c in budgets)

    combo = (f'<div class="cap big-cap"><div class="line"><span class="date">Сб, 12 декабря</span><span class="pill">{i("visibility", 17)}{i("notifications", 17)}{i("settings", 17)}</span></div>'
             f'<label>Общий баланс</label>{money("57 089", "45", "xxl")}</div>'
             f'<div class="under">{change()}{traj(62)}{axis()}{strip()}{acts()}</div>')

    plus = i("add", 34)

    cols = [
        [slot(1, "Баланс и график", "4 × 2", balance, "home b1"), slot(2, "Быстрая запись", "4 × 1", acts(), "h1"),
         '<div class="two">' + slot(3, "Сегодня", "2 × 2", today, "h2", 2) + slot(4, "Прогноз", "2 × 2", forecast, "h2", 2) + "</div>"],
        [slot(6, "Платежи", "4 × 2", pay, "h2"), slot(7, "Бюджеты", "4 × 2", bud, "h2"),
         '<div class="two">' + slot(9, "Кнопка «+»", "1 × 1", plus, "fab", 1) + "</div>"],
        [slot(8, "Главная целиком", "4 × 4", combo, "home b8")],
    ]
    return "".join('<div class="col">' + "".join(c) + "</div>" for c in cols)


def calc(cls=""):
    keys = ["C", "⌫", "%", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "00", "0", ",", "="]
    kind = lambda k: "eq" if k == "=" else "op" if k in "÷×−+" else "fn" if k in ("C", "⌫", "%") else ""
    cells = "".join(f'<span class="{kind(k)}">{k}</span>' for k in keys)
    return (f'<div class="calc {cls}"><div class="screen"><small>1 250 + 340 × 2</small><b>1 930</b></div>'
            f'<div class="keys">{cells}</div></div>')


def use():
    return (f'<div class="use"><span style="background:#DC5845">{i("north_east", 14)} Расход</span>'
            f'<span style="background:#2E9E6B">{i("south_west", 14)} Доход</span></div>')


def calc_widgets():
    side = (f'<div class="left"><label>Общий баланс</label>{money("57 089", "45", "m")}'
            '<label class="gap">К концу месяца</label><b>≈ 39 732</b><label class="gap">Можно отложить</label><b>≈ 6 718</b>'
            f'<div class="round">{i("add", 24)}</div></div><div class="right">{calc("tight")}{use()}</div>')
    below = (f'<div class="cap big-cap"><div class="line"><span class="date">Сб, 12 декабря</span><span class="pill">{i("visibility", 17)}{i("notifications", 17)}{i("settings", 17)}</span></div>'
             f'<label>Общий баланс</label>{money("57 089", "45", "xxl")}</div>'
             f'<div class="under">{strip()}{calc()}{use()}</div>')
    alone = calc() + use()
    a = slot("8А", "Баланс и калькулятор рядом", "4 × 3", side, "home va")
    b = slot("8Б", "Калькулятор под балансом", "4 × 5", below, "home vb")
    c = slot("8В", "Отдельный калькулятор", "4 × 3", alone, "vc")
    return "".join(f'<div class="col">{x}</div>' for x in (a, b, c))


def icons(items):
    return '<div class="icons">' + "".join(f'<div><span style="background:{c}">{i(a, 30)}</span><em>{n}</em></div>' for a, c, n in items) + "</div>"


def phone(name, note, body):
    dock = [("call", "#3B7DD8", ""), ("chat", "#2E9E6B", ""), ("language", "#7C5CD6", ""), ("photo_camera", "#5B7488", "")]
    return (f'<section><h2>{name}</h2><p>{note}</p><div class="phone"><div class="status"><b>9:41</b><span>{i("signal_cellular_alt", 17)}{i("wifi", 17)}{i("battery_full", 17)}</span></div>'
            f'<div class="desk">{body}</div><div class="bottom">{icons(dock)}<div class="search">{i("search", 24)}</div></div></div></section>')


def phones():
    side = (f'<div class="left"><label>Общий баланс</label>{money("57 089", "45", "m")}'
            '<label class="gap">К концу месяца</label><b>≈ 39 732</b><label class="gap">Можно отложить</label><b>≈ 6 718</b>'
            f'<div class="round">{i("add", 24)}</div></div><div class="right">{calc("tight")}{use()}</div>')
    below = (f'<div class="cap big-cap"><div class="line"><span class="date">Сб, 12 декабря</span><span class="pill">{i("visibility", 17)}{i("notifications", 17)}{i("settings", 17)}</span></div>'
             f'<label>Общий баланс</label>{money("57 089", "45", "xxl")}</div><div class="under">{strip()}{calc()}{use()}</div>')
    balance = (f'<div class="cap"><div class="line"><label>Общий баланс</label>{i("visibility", 18)}</div>{money("57 089", "45", "xl")}</div>'
               f'<div class="under">{change()}{traj(48)}{axis()}</div>')
    apps = [("account_balance_wallet", "#0C857F", "Finance"), ("event", "#DC5845", "Календарь"), ("map", "#2E9E6B", "Карты"), ("schedule", "#3B7DD8", "Часы")]
    more = [("mail", "#C98A1B", "Почта"), ("image", "#8C5A3C", "Фото"), ("play_arrow", "#C0443E", "Видео"), ("settings", "#5B7488", "Настройки")]
    return (phone("8А. Рядом", "баланс и калькулятор в одном виджете",
                  slot("8А", "", "", side, "home va") + slot(2, "", "", acts(), "h1") + icons(apps))
            + phone("8Б. Под балансом", "занимает около двух третей экрана", slot("8Б", "", "", below, "home vb"))
            + phone("8В. Отдельно", "калькулятор и виджет «Баланс и график»",
                    slot(1, "", "", balance, "home b1") + slot("8В", "", "", calc() + use(), "vc")))


def merged():
    body = (f'<div class="cap"><div class="line"><label>Общий баланс</label>{i("visibility", 18)}</div>{money("57 089", "45", "xl")}</div>'
            f'<div class="under">{change()}{traj(48)}{axis()}{calc()}{use()}</div>')
    return phone("Один виджет · 4 × 5", "баланс, график и калькулятор", slot("8Г", "", "", body, "home vg"))


CSS = """
*{margin:0;padding:0;box-sizing:border-box}
body{font-family:Manrope,sans-serif;font-variant-numeric:tabular-nums;width:1240px;height:790px;padding:32px 40px;color:var(--ink);background:var(--wall)}
body.light{--ink:#0E1726;--mute:#737E8F;--card:#fff;--tile:#F4F6F3;--bg:#F4F6F3;--line:#EBEEF2;--a:#0F9D96;--cap:#0E1726;--wall:linear-gradient(160deg,#C9D6D3,#B9C4CF)}
body.dark{--ink:#F1F4F8;--mute:#8C97A8;--card:#171F29;--tile:#222C39;--bg:#0C1117;--line:#232D3A;--a:#2DD4BF;--cap:#E8EDF3;--wall:linear-gradient(160deg,#27333B,#0B1015)}
h1{font-size:22px;font-weight:800;margin-bottom:22px}
.cols{display:flex;gap:40px}.col{width:360px;display:flex;flex-direction:column;gap:18px}
.two{display:flex;gap:16px}figure.w2{width:172px}figure.w4{width:360px}figure.w1{width:190px}figure.w1 figcaption{justify-content:flex-start;gap:12px}
figcaption{display:flex;justify-content:space-between;gap:6px;margin-top:8px;font-size:12px;padding:0 4px;color:var(--cap)}figcaption b{font-weight:800}figcaption span{opacity:.65;white-space:nowrap}
.wg{background:var(--card);border-radius:28px;padding:16px;overflow:hidden;box-shadow:0 8px 22px rgba(0,0,0,.14)}
.h1{height:100px;display:flex;align-items:center}.h2{height:190px}
.cap{background:linear-gradient(90deg,#085652,#0C857F 55%,#29948F);color:#fff;border-radius:0 0 24px 24px;padding:14px 16px 14px}
label{display:block;font-size:12px;font-weight:700;color:var(--mute)}.cap label{color:#ffffffc4}
.money{font-weight:800;letter-spacing:-.02em;line-height:1.15}.money small{font-size:.5em;opacity:.7;letter-spacing:0;margin-left:1px}.xl{font-size:38px}.xxl{font-size:46px}.l{font-size:32px;margin-top:6px}
.line{display:flex;justify-content:space-between;align-items:center}
.chip{display:inline-flex;align-items:center;gap:3px;font-size:11px;font-weight:700;background:#ffffff26;border-radius:20px;padding:2px 9px}
.axis{display:flex;justify-content:space-between;font-size:10px;font-weight:600;color:var(--mute);padding:0 6px}.axis .now{color:var(--a);margin-right:44px}
.acts{display:flex;justify-content:space-between;width:100%}
.act{flex:1;display:flex;flex-direction:column;align-items:center;gap:4px}.act span{width:46px;height:46px;border-radius:50%;display:grid;place-items:center;color:#fff}
.act em{font-style:normal;font-size:11px;font-weight:700}
.mute{color:var(--mute);font-size:11px;font-weight:700;display:block}
.btn{margin-top:30px;height:40px;border-radius:20px;background:var(--a);color:#fff;display:flex;align-items:center;justify-content:center;gap:4px;font-size:13px;font-weight:800}
.big{font-size:24px;font-weight:800;margin-top:4px}.acc{color:var(--a)}hr{border:0;border-top:1px solid var(--line);margin:16px 0}
.head{display:flex;justify-content:space-between;font-size:13px;margin-bottom:10px}.head b{font-weight:800}.head span{color:var(--a);font-weight:700}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:8px}.tile{background:var(--tile);border-radius:18px;padding:12px 10px;display:flex;gap:8px;align-items:center;height:60px}
.tile small{display:block;font-size:11px;color:var(--mute);font-weight:700;white-space:nowrap}.tile b{font-size:14px;font-weight:800;white-space:nowrap}
.dot{border-radius:50%;display:grid;place-items:center;flex:none}
.row{display:flex;align-items:center;gap:10px;height:42px;font-size:13px;font-weight:800}.row .m{flex:1}.row .m b{display:block;font-weight:700}.row small{display:block;font-size:10.5px;color:var(--mute);font-weight:600}
.bud{margin-bottom:13px}.bud>div:first-child{display:flex;justify-content:space-between;font-size:12.5px;margin-bottom:6px}.bud small{font-size:11px;font-weight:700}
.bar{height:8px;border-radius:4px;background:var(--line);overflow:hidden}.bar i{display:block;height:100%;border-radius:4px}
.home{padding:0;background:var(--bg)}.under{padding:10px 16px 12px}
.b1{height:190px}.b1 .cap{padding:12px 16px 8px}.b1 .under{padding:8px 16px}
.change{display:flex;align-items:center;gap:4px;font-size:12px;font-weight:700;color:#23996A;margin-bottom:6px}
.date{font-size:15px;font-weight:700}.pill{display:flex;gap:16px;background:#ffffff29;border-radius:20px;padding:8px 14px}
.big-cap label{margin-top:18px}.big-cap{padding-bottom:18px}
.strip{display:flex;border-top:1px solid var(--line);border-bottom:1px solid var(--line);margin:12px 0 14px}
.strip>div{flex:1;padding:10px 4px}.strip>div+div{border-left:1px solid var(--line);padding-left:16px}.strip b{font-size:19px;font-weight:800}
.acc-w{padding:10px;height:190px}.acc-w .grid{height:100%}.acc-w .tile{background:var(--card);height:auto;flex-direction:column;align-items:flex-start;justify-content:center;gap:8px;padding:10px 12px;border-radius:20px}
.acc-w .tile>div{display:flex;align-items:center;gap:8px}.acc-w .tile small{font-size:12px;font-weight:600}
.fab{width:80px;height:80px;border-radius:26px;display:grid;place-items:center;color:#fff;background:linear-gradient(135deg,#0F9D96,#25C3B1)}
.money.m{font-size:22px;white-space:nowrap}.money.m small{font-size:.55em}
.calc{display:flex;flex-direction:column;gap:8px}.screen{text-align:right;padding:2px 6px}.screen small{display:block;font-size:12px;font-weight:600;color:var(--mute)}.screen b{font-size:32px;font-weight:800;line-height:1.15}
.keys{display:grid;grid-template-columns:repeat(4,1fr);gap:6px}.keys span{height:42px;border-radius:14px;background:var(--tile);display:grid;place-items:center;font-size:18px;font-weight:700}
.keys .fn{color:var(--mute)}.keys .op{color:var(--a);font-size:21px}.keys .eq{background:var(--a);color:#fff;font-size:22px}
.home .keys span{background:var(--card)}.home .keys .eq{background:var(--a)}
.use{display:flex;gap:6px;margin-top:8px}.use>span{flex:1;height:36px;border-radius:18px;color:#fff;display:flex;align-items:center;justify-content:center;gap:4px;font-size:12.5px;font-weight:800}
.va{display:flex}.left{width:140px;flex:none;background:linear-gradient(170deg,#085652,#0C857F 60%,#29948F);color:#fff;padding:16px 12px;display:flex;flex-direction:column;border-radius:0 24px 24px 0}
.left label{color:#ffffffc4;font-size:11px}.left .gap{margin-top:14px}.left>b{font-size:18px;font-weight:800}.round{margin-top:auto;width:46px;height:46px;border-radius:16px;background:#ffffff29;display:grid;place-items:center}
.right{flex:1;padding:10px}.tight{gap:6px}.tight .screen b{font-size:28px}.tight .keys{gap:5px}.tight .keys span{height:40px;border-radius:12px;font-size:16px}
.vb .under .strip{margin:0 0 10px}.vc{padding:14px}
.phones{display:flex;gap:40px}section{width:468px}h2{font-size:19px;font-weight:800}section p{font-size:13px;font-weight:600;color:var(--mute);margin:2px 0 12px}
.phone{width:468px;height:1017px;border:10px solid #10151C;border-radius:58px;overflow:hidden;position:relative;background:var(--wall);box-shadow:0 18px 40px rgba(0,0,0,.25)}
.status{height:52px;display:flex;justify-content:space-between;align-items:center;padding:0 30px 0 34px;font-size:15px;color:var(--ink)}.status span{display:flex;gap:6px}
.desk{padding:14px 16px 0;display:flex;flex-direction:column;gap:16px}.phone figure.w4{width:416px}.phone figcaption{display:none}
.icons{display:grid;grid-template-columns:repeat(4,1fr);justify-items:center}.icons>div{display:flex;flex-direction:column;align-items:center;gap:6px}
.icons span{width:58px;height:58px;border-radius:50%;display:grid;place-items:center;color:#fff}.icons em{font-style:normal;font-size:12px;font-weight:700;color:var(--ink)}
.desk>.icons{margin-top:8px}.bottom{position:absolute;left:16px;right:16px;bottom:30px;display:flex;flex-direction:column;gap:20px}.bottom .icons em{display:none}
.search{height:54px;border-radius:27px;background:var(--card);display:flex;align-items:center;padding:0 20px;color:var(--mute)}
.vg .cap{padding:14px 18px}.vg .under{padding:10px 16px 16px}.vg .calc{margin-top:8px}
.mi{font-family:'Material Icons Round';line-height:1;display:inline-block;white-space:nowrap;font-weight:400;font-feature-settings:'liga'}
"""

HEAD = ('<meta charset="utf-8"><link href="https://fonts.googleapis.com/css2?family=Manrope:wght@500;600;700;800&display=swap" rel="stylesheet">'
        '<link href="https://fonts.googleapis.com/icon?family=Material+Icons+Round" rel="stylesheet">')

SHEETS = (("widgets", "Виджеты Finance", widgets, 790), ("kalkulyator", "Виджет 8 с калькулятором: три варианта", calc_widgets, 820),
          ("telefon", "На телефоне", phones, 1180),
          ("vmeste", "8Г. Вместе", merged, 1180))

for base, title, body, height in SHEETS:
    width = {"telefon": 1564, "vmeste": 548}.get(base, 1240)
    for suffix, cls, theme in (("svetlaya", "light", "светлая тема"), ("temnaya", "dark", "тёмная тема")):
        name = f"{base}-{suffix}"
        page = OUT / f"{name}.html"
        page.write_text(f'<!doctype html>{HEAD}<style>{CSS}body{{height:{height}px;width:{width}px}}</style><body class="{cls}"><h1>{title} · {theme}</h1><div class="{"phones" if base in ("telefon", "vmeste") else "cols"}">{body()}</div>', encoding="utf-8")
        subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", "--virtual-time-budget=8000",
                        f"--window-size={width},{height}", f"--screenshot={OUT / name}.png", page.as_uri()], check=True, capture_output=True, timeout=120)
        page.unlink()
        print(name)
