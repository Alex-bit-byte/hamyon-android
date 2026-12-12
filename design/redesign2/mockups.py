#!/usr/bin/env python3
"""Макеты «Изумруд»: второй вариант вида. Только картинки, код приложения не трогает.

Данные те же, что в тестовом наборе; функции экранов не меняются, меняется только вид.
Запуск: python3 mockups.py  ->  izumrud-temnaya.png, izumrud-svetlaya.png
"""
import pathlib, subprocess

OUT = pathlib.Path(__file__).parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"


def i(name, size=22, color=""):
    c = f"color:{color};" if color else ""
    return f'<span class="mi" style="font-size:{size}px;{c}">{name}</span>'


def dot(icon, color, size=40):
    return f'<span class="dot" style="width:{size}px;height:{size}px;color:{color};background:{color}1f">{i(icon, int(size*.52))}</span>'


def money(whole, cents="", cur="смн", cls=""):
    c = f",{cents}" if cents else ""
    return f'<span class="money {cls}">{whole}<small>{c} {cur}</small></span>'


def status():
    return '<div class="status"><b>9:41</b><span><i></i><i></i><i></i><em></em></span></div>'


def dock(on):
    items = [("home", "Главная"), ("receipt_long", "Записи"), ("donut_small", "Статистика"), ("event", "Планы")]
    cell = lambda k: f'<div class="nav{" on" if k == on else ""}">{i(items[k][0], 22)}<span>{items[k][1]}</span></div>'
    return f'<div class="shade"></div><div class="dock">{cell(0)}{cell(1)}<div class="plus">{i("add", 30)}</div>{cell(2)}{cell(3)}</div>'


def title(text, icons):
    return f'<div class="top"><h1>{text}</h1><div class="icons">{"".join(i(x, 21) for x in icons)}</div></div>'


def tabs(names, on):
    return '<div class="tabs">' + "".join(f'<span class="{"on" if k == on else ""}">{n}</span>' for k, n in enumerate(names)) + "</div>"


def section(name, link="Все"):
    return f'<div class="sec"><b>{name}</b><span>{link}</span></div>'


def row(lead, name, sub, value, vsub="", cls=""):
    s = f"<small>{sub}</small>" if sub else ""
    vs = f"<small>{vsub}</small>" if vsub else ""
    return f'<div class="row">{lead}<div class="m"><b>{name}</b>{s}</div><div class="v {cls}"><b>{value}</b>{vs}</div></div>'


def trajectory():
    # факт (сплошная) до сегодняшнего дня, дальше прогноз (пунктир) до конца месяца
    fact = "M0,34 L24,34 L48,33 L72,33 L96,33 L112,30 C122,18 126,16 138,16 L150,16"
    plan = "M150,16 C190,20 210,38 250,44 C290,52 330,66 390,74"
    return f'''<svg class="traj" viewBox="0 0 390 96" preserveAspectRatio="none">
<defs><linearGradient id="f" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="var(--a)" stop-opacity=".28"/><stop offset="1" stop-color="var(--a)" stop-opacity="0"/></linearGradient></defs>
<path d="{fact} L150,96 L0,96Z" fill="url(#f)"/>
<path d="{fact}" fill="none" stroke="var(--a)" stroke-width="2.5" stroke-linecap="round"/>
<path d="{plan}" fill="none" stroke="var(--a)" stroke-width="2" stroke-dasharray="2 6" stroke-linecap="round" opacity=".75"/>
<circle cx="150" cy="16" r="9" fill="var(--a)" opacity=".18"/><circle cx="150" cy="16" r="4" fill="var(--a)"/></svg>'''


def home():
    acc = "".join([
        row(dot("payments", "#4FB57A"), "Наличные", "", "9 206,90"),
        row(dot("credit_card", "#4B8FE8"), "Карта Алиф", "", "14 022,94"),
        row(dot("savings", "#E8705C"), "Сбережения", "", "21 420"),
        row(dot("attach_money", "#D9A032"), "Доллары", "", "925,69 $"),
        row(dot("credit_card", "#DB6C93"), "Карта в рублях", "", "20 212 ₽"),
    ])
    return (status()
        + f'<div class="top home"><span class="date">пт, 11 декабря</span><div class="icons">{i("visibility",21)}{i("notifications",21)}{i("settings",21)}</div></div>'
        + f'<div class="hero"><label>Общий баланс</label>{money("55 461","81",cls="xl")}<div class="chip">{i("north_east",14)} 0,5 % с начала месяца</div></div>'
        + trajectory()
        + '<div class="axis"><span>1 дек.</span><span class="now">сегодня</span><span>31 дек.</span></div>'
        + '<div class="pair"><div><label>К концу месяца</label><b>≈ 37 771</b></div><div><label>Можно отложить</label><b class="acc">≈ 6 353</b></div></div>'
        + section("Счета", "+ Счёт") + f'<div class="panel">{acc}</div>' + dock(0))


def amount():
    keys = "".join(f"<span>{k}</span>" for k in "123456789,0") + f'<span>{i("backspace",24)}</span>'
    return (status()
        + f'<div class="top"><span class="close">{i("close",22)}</span>' + tabs(["Расход", "Доход", "Перевод"], 0) + '<span class="close ghost"></span></div>'
        + '<div class="steps"><i class="on"></i><i></i><i></i></div>'
        + '<div class="amount"><span class="num">245</span><span class="caret"></span><small>смн</small></div>'
        + f'<div class="meta"><span>{i("payments",16)} Наличные · 9 206,90</span><span>TJS</span><span>{i("bookmark",16)} Шаблон</span></div>'
        + f'<div class="keys">{keys}</div><div class="cta">Далее · категория</div>')


def stats():
    cats = [("shopping_cart", "#4FB57A", "Продукты", "2 583,70", 26), ("swap_horiz", "#8E9A95", "Долги и займы", "2 169,14", 22),
            ("shopping_bag", "#E8705C", "Покупки", "1 315", 13), ("restaurant", "#E58A45", "Кафе и рестораны", "1 116", 11),
            ("home", "#4B8FE8", "Жильё", "705", 7)]
    bar = "".join(f'<i style="flex:{p};background:{c}"></i>' for _, c, _, _, p in cats) + '<i style="flex:21;background:var(--line)"></i>'
    rows = "".join(row(dot(ic, c), n, f"{p} % расходов", v) for ic, c, n, v, p in cats)
    return (status() + title("Статистика", ["account_balance_wallet"])
        + tabs(["Баланс", "Расходы", "Обзор", "Отчёт"], 1)
        + f'<div class="month">{i("chevron_left",22)}<b>Октябрь 2026</b>{i("chevron_right",22)}</div>'
        + f'<div class="hero"><label>Потрачено за месяц</label>{money("9 788","72",cls="xl")}<div class="chip">{i("south_east",14)} 32,1 % к сентябрю</div></div>'
        + f'<div class="stack">{bar}</div>'
        + f'<div class="switch"><span class="on">Расходы</span><span>Доходы</span></div>'
        + f'<div class="plain">{rows}</div>' + dock(2))


def plans():
    def pay(day, mon, name, sub, v):
        return row(f'<div class="cal"><b>{day}</b><small>{mon}</small></div>', name, sub, v)
    def bud(name, left, pct, color, over=False):
        return (f'<div class="bud"><div><b>{name}</b><span class="{"over" if over else ""}">{left}</span></div>'
                f'<div class="track"><i style="width:{min(pct,100)}%;background:{color}"></i></div></div>')
    links = [("speed", "Бюджеты", "1 из 13"), ("event_repeat", "Платежи", "4"), ("flag", "Цели", "15 100"), ("swap_horiz", "Долги", "3"), ("percent", "Кредиты", "49 917")]
    grid = "".join(f'<div class="lnk">{i(ic,22,"var(--a)")}<span>{n}</span><small>{v}</small></div>' for ic, n, v in links)
    return (status() + title("Планы", ["format_list_bulleted", "settings"])
        + f'<div class="links">{grid}</div>'
        + section("Ближайшие платежи")
        + '<div class="panel">' + pay("15", "дек", "Аренда квартиры", "через 4 дня", "2 500") + pay("20", "дек", "Кружок по рисованию", "через 9 дней", "80")
        + pay("25", "дек", "Налог на имущество", "через 14 дней", "450") + '</div>'
        + section("Бюджеты сейчас")
        + '<div class="panel pad">' + bud("Одежда на год", "перерасход 498", 107, "#E8705C", True) + bud("Отпуск", "осталось 1 069", 79, "var(--a)")
        + bud("Кофе на неделю", "осталось 90", 2, "#E58A45") + '</div>' + dock(3))


CSS = """
*{margin:0;padding:0;box-sizing:border-box}
body{font-family:Manrope,system-ui;font-variant-numeric:tabular-nums;padding:36px;display:flex;gap:36px;width:max-content}
body.dark{background:#050706;--bg:#0A0F0D;--surf:#121916;--ink:#EEF4F1;--mute:#86958E;--line:#212B26;--a:#3BE3A4;--on:#04140D;--glass:rgba(24,33,29,.86);--neg:#FF7A6B}
body.light{background:#E4E8E4;--bg:#F4F6F3;--surf:#FFFFFF;--ink:#0F1A15;--mute:#66746D;--line:#E4E9E5;--a:#0C8A5E;--on:#FFFFFF;--glass:rgba(255,255,255,.9);--neg:#C8402F}
.col h2{font-size:17px;margin:0 0 14px 6px;color:#9aa8a1}
.phone{width:390px;height:844px;border-radius:48px;background:var(--bg);color:var(--ink);overflow:hidden;position:relative;border:1px solid var(--line);padding:0 20px}
.mi{font-family:'Material Icons Round';line-height:1;display:inline-block;white-space:nowrap;font-style:normal;font-weight:400;-webkit-font-feature-settings:'liga'}
.status{display:flex;justify-content:space-between;align-items:center;height:46px;padding:4px 8px 0;font-size:14px}
.status span{display:flex;align-items:flex-end;gap:2px}.status i{width:3px;height:7px;background:var(--ink);border-radius:1px}.status i+i{height:9px}.status i+i+i{height:11px}.status em{width:22px;height:11px;background:var(--ink);border-radius:3px;margin-left:6px}
.top{display:flex;justify-content:space-between;align-items:center;height:56px;gap:12px}
h1{font-size:28px;font-weight:800;letter-spacing:-.8px}
.date{color:var(--mute);font-weight:600;font-size:14px}.icons{display:flex;gap:20px;color:var(--ink)}
.hero{margin-top:6px}label{display:block;color:var(--mute);font-size:13px;font-weight:600}
.money{display:block;font-weight:800;letter-spacing:-2px;line-height:1.1}.money small{font-size:.42em;color:var(--mute);letter-spacing:-.3px;font-weight:700}
.xl{font-size:52px;margin:2px 0 8px}
.chip{display:inline-flex;align-items:center;gap:5px;color:var(--a);font-size:12.5px;font-weight:700}
.traj{display:block;width:390px;height:96px;margin:10px -20px 0}
.axis{display:grid;grid-template-columns:130px 1fr auto;font-size:11px;color:var(--mute);margin-top:4px;font-weight:600}.axis .now{color:var(--a);padding-left:3px}
.pair{display:flex;margin-top:16px;border-top:1px solid var(--line);border-bottom:1px solid var(--line)}.pair>div{flex:1;padding:12px 0}.pair>div+div{border-left:1px solid var(--line);padding-left:18px}.pair b{font-size:20px;font-weight:800;letter-spacing:-.5px}.acc{color:var(--a)}
.sec{display:flex;justify-content:space-between;align-items:baseline;margin:20px 2px 10px}.sec b{font-size:17px;font-weight:800;letter-spacing:-.3px}.sec span{font-size:13px;color:var(--a);font-weight:700}
.panel{background:var(--surf);border-radius:24px;padding:4px 14px}.panel.pad{padding:8px 16px 14px}
.dot{border-radius:14px;display:grid;place-items:center;flex:none}
.row{display:flex;align-items:center;gap:13px;min-height:58px}.row+.row{border-top:1px solid var(--line)}
.row .m{flex:1}.row b{display:block;font-size:15px;font-weight:700}.row small{display:block;color:var(--mute);font-size:12px;font-weight:600}.row .v{text-align:right}.row .v b{font-size:16px;font-weight:800;letter-spacing:-.3px}
.shade{position:absolute;left:0;right:0;bottom:0;height:130px;background:linear-gradient(transparent,var(--bg) 72%)}
.dock{position:absolute;left:14px;right:14px;bottom:18px;height:64px;border-radius:32px;background:var(--glass);border:1px solid var(--line);display:flex;align-items:center;padding:0 6px;box-shadow:0 14px 34px -14px rgba(0,0,0,.45);backdrop-filter:blur(18px)}
.nav{flex:1;display:flex;flex-direction:column;align-items:center;gap:3px;color:var(--mute);font-size:10.5px;font-weight:700}.nav.on{color:var(--ink)}.nav.on .mi{color:var(--a)}
.plus{width:52px;height:52px;border-radius:50%;background:var(--a);color:var(--on);display:grid;place-items:center;margin:0 6px;flex:none}
.tabs{display:flex;gap:22px;font-size:14px;font-weight:700;color:var(--mute);border-bottom:1px solid var(--line)}.tabs span{padding:8px 0 10px;border-bottom:2px solid transparent;margin-bottom:-1px}.tabs span.on{color:var(--ink);border-color:var(--a)}
.top .tabs{border:0;gap:20px}
.month{display:flex;justify-content:space-between;align-items:center;margin:12px 0 8px;color:var(--mute)}.month b{color:var(--ink);font-size:15px}
.stack{display:flex;gap:3px;height:14px;margin:14px 0 16px}.stack i{border-radius:5px}
.switch{display:flex;gap:6px;margin-bottom:4px}.switch span{padding:7px 16px;border-radius:20px;font-size:13px;font-weight:700;color:var(--mute)}.switch .on{background:var(--ink);color:var(--bg)}
.plain .row{min-height:60px}
.close{width:40px;height:40px;border-radius:50%;background:var(--surf);display:grid;place-items:center;flex:none}.ghost{background:none}
.steps{display:flex;gap:6px;justify-content:center;margin-top:4px}.steps i{width:26px;height:4px;border-radius:2px;background:var(--line)}.steps .on{background:var(--a)}
.amount{display:flex;justify-content:center;align-items:baseline;gap:6px;margin:104px 0 18px}.amount .num{font-size:84px;font-weight:800;letter-spacing:-4px;line-height:1}.amount small{font-size:22px;color:var(--mute);font-weight:700}.caret{width:3px;height:60px;background:var(--a);border-radius:2px;align-self:center}
.meta{display:flex;justify-content:center;gap:8px}.meta>span{white-space:nowrap;display:flex;align-items:center;gap:6px;background:var(--surf);border-radius:20px;padding:8px 13px;font-size:12.5px;font-weight:700}
.keys{position:absolute;left:20px;right:20px;bottom:96px;display:grid;grid-template-columns:repeat(3,1fr);row-gap:4px}.keys span{height:58px;display:grid;place-items:center;font-size:28px;font-weight:600}
.cta{position:absolute;left:20px;right:20px;bottom:22px;height:58px;border-radius:29px;background:var(--a);color:var(--on);display:grid;place-items:center;font-weight:800;font-size:16px}
.links{display:flex;gap:6px;margin-top:6px}.lnk{flex:1;background:var(--surf);border-radius:18px;padding:12px 0 10px;display:flex;flex-direction:column;align-items:center;gap:5px}.lnk span{font-size:11px;font-weight:700}.lnk small{font-size:11px;color:var(--mute);font-weight:600}
.cal{width:40px;height:44px;border-radius:14px;background:var(--bg);display:flex;flex-direction:column;align-items:center;justify-content:center;flex:none}.cal b{font-size:16px;font-weight:800;line-height:1}.cal small{font-size:10px;color:var(--mute);font-weight:700}
.bud{padding:9px 0}.bud>div:first-child{display:flex;justify-content:space-between;margin-bottom:8px}.bud b{font-size:14.5px}.bud span{font-size:12.5px;color:var(--mute);font-weight:600}.bud .over{color:var(--neg);font-weight:700}
.track{height:8px;border-radius:4px;background:var(--line);overflow:hidden}.track i{display:block;height:100%;border-radius:4px}
"""

HEAD = ('<meta charset="utf-8"><link href="https://fonts.googleapis.com/css2?family=Manrope:wght@500;600;700;800&display=swap" rel="stylesheet">'
        '<link href="https://fonts.googleapis.com/icon?family=Material+Icons+Round" rel="stylesheet">')
SCREENS = [("Главная", home), ("Новый расход", amount), ("Статистика", stats), ("Планы", plans)]


def render(name, theme):
    cols = "".join(f'<div class="col"><h2>{t}</h2><div class="phone">{f()}</div></div>' for t, f in SCREENS)
    page = OUT / f"{name}.html"
    page.write_text(f'<!doctype html>{HEAD}<style>{CSS}</style><body class="{theme}">{cols}</body>')
    w = 36 * 2 + len(SCREENS) * 390 + (len(SCREENS) - 1) * 36
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", "--virtual-time-budget=8000",
                    f"--window-size={w},953", f"--screenshot={OUT / name}.png", page.as_uri()], check=True, capture_output=True, timeout=120)


render("izumrud-temnaya", "dark")
render("izumrud-svetlaya", "light")
