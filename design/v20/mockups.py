#!/usr/bin/env python3
"""Макеты «Изумруд 2026»: как можно освежить вид приложения. Блоки, порядок и функции экранов те же, меняется только вид.
Слева — снимок нынешнего приложения (old/), справа — макет. Только картинки, код приложения не трогает.

Запуск: python3 mockups.py  ->  1-glavnaya.png … 6-glavnaya-svetlaya.png
"""
import pathlib, subprocess

OUT = pathlib.Path(__file__).parent
FONT = (OUT / "../../app/src/main/res/font/manrope.ttf").resolve().as_uri()
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

# Цвета категорий как в приложении (значки те же).
GREEN, ORANGE, BLUE, PURPLE, GOLD, RED, TEAL, PINK, STEEL = (
    "#3FBF85", "#F0924A", "#5B9BF0", "#A585E8", "#E0B341", "#F26B5B", "#34C3BC", "#E8789F", "#8EA3B8")


def i(name, size=20, color="", extra=""):
    c = f"color:{color};" if color else ""
    return f'<span class="mi" style="font-size:{size}px;{c}{extra}">{name}</span>'


def sq(icon, color, size=42):
    """Значок категории или счёта в мягком квадрате (форма Material 3 Expressive вместо круга)."""
    return (f'<span class="sq" style="width:{size}px;height:{size}px;border-radius:{size*0.34:.0f}px;color:{color};'
            f'background:{color}26">{i(icon, int(size*.5))}</span>')


def status():
    return f'<div class="status"><b>9:41</b><span>{i("signal_cellular_alt", 16)}{i("wifi", 16)}{i("battery_full", 16)}</span></div>'


def nav(on):
    items = [("home", "Главная"), ("receipt_long", "Записи"), ("pie_chart", "Статистика"), ("event", "Планы")]
    cells = "".join(f'<span class="{"on" if n == on else ""}"><i>{i(ic, 24)}</i><em>{t}</em></span>' for n, (ic, t) in enumerate(items))
    return f'<div class="navwrap"><div class="nav glass">{cells}</div><div class="fab">{i("add", 32)}</div></div>'


def phone(body, on=None, theme="dark", glow=True):
    aurora = '<div class="aurora"></div>' if glow else ""
    return f'<div class="phone {theme}">{aurora}{status()}<div class="screen">{body}</div>{nav(on) if on is not None else ""}</div>'


def icons(*names, badge=None):
    cells = "".join(f'<span>{i(n, 23)}{"<b class=badge></b>" if badge == n else ""}</span>' for n in names)
    return f'<div class="icons glass">{cells}</div>'


def money(whole, cents="", cur="смн", size=58, cls=""):
    small = f'<small>{cents} {cur}</small>' if cents else f'<small> {cur}</small>'
    return f'<div class="money {cls}" style="font-size:{size}px">{whole}{small}</div>'


# MARK: Главная

def hero_chart():
    # Факт до «сегодня», дальше прогноз пунктиром; линия со свечением.
    pts = [(0, 40), (70, 40), (135, 41), (150, 52), (205, 53), (222, 66)]
    d = "M" + " L".join(f"{x},{y}" for x, y in pts)
    return f'''<svg class="chart" viewBox="0 0 390 150" width="390" height="150">
<defs><linearGradient id="ga" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="var(--a)" stop-opacity=".34"/><stop offset="1" stop-color="var(--a)" stop-opacity="0"/></linearGradient>
<filter id="gl" x="-20%" y="-50%" width="140%" height="200%"><feGaussianBlur stdDeviation="4"/></filter></defs>
<path d="{d} L222,150 L0,150 Z" fill="url(#ga)"/>
<path d="{d}" fill="none" stroke="var(--a)" stroke-width="6" opacity=".45" filter="url(#gl)"/>
<path d="{d}" fill="none" stroke="var(--a)" stroke-width="2.6" stroke-linejoin="round"/>
<path d="M222,66 C262,72 300,96 330,104 S372,110 390,111" fill="none" stroke="var(--a)" stroke-width="2.2" stroke-dasharray="2 6" stroke-linecap="round" opacity=".75"/>
<circle cx="222" cy="66" r="13" fill="var(--a)" opacity=".18"/><circle cx="222" cy="66" r="6" fill="var(--a)"/><circle cx="222" cy="66" r="2.4" fill="var(--bg)"/>
</svg>
<div class="axis"><span>1 дек.</span><b>сегодня</b><span>31 дек.</span></div>'''


def account(icon, color, name, amount, cur="смн", hidden=False):
    eye = i("visibility_off", 18, "var(--t3)", "position:absolute;right:14px;top:16px") if hidden else ""
    return f'<div class="acc">{eye}{sq(icon, color, 34)}<span class="t2">{name}</span><b class="num">{amount}<small> {cur}</small></b></div>'


def home(theme="dark"):
    body = f'''
<div class="top"><span class="date">Чт, 17 декабря</span>{icons("visibility", "notifications", "settings", badge="notifications")}</div>
<div class="hero">
  <span class="label">Общий баланс</span>
  {money("50 252", ",31")}
  <span class="chip down">{i("south_east", 16)}7,9 % с начала месяца</span>
</div>
{hero_chart()}
<div class="pair">
  <div class="tile"><span class="t2">К концу месяца</span><b class="num big">≈ 37 934</b></div>
  <div class="tile accent"><span class="row">Можно отложить {i("savings", 17)}</span><b class="num big">≈ 6 629</b></div>
</div>
<div class="grid">
  {account("payments", GREEN, "Наличные", "7 259,40")}
  {account("credit_card", BLUE, "Карта Алиф", "9 011,16")}
  {account("savings", PINK, "Сбережения", "21 420")}
  {account("attach_money", GOLD, "Доллары", "925,69", "$")}
  {account("credit_card", RED, "Карта в рублях", "20 212", "₽")}
  {account("show_chart", GREEN, "Инвестиции", "2 000", "$", hidden=True)}
</div>'''
    return phone(body, 0, theme)


# MARK: Записи

def rec(icon, color, name, sub, amount, time, income=False, clip=False):
    sign = "+" if income else "−"
    cls = "inc" if income else ""
    pin = i("attach_file", 14, "var(--t3)", "margin-left:4px;vertical-align:-2px") if clip else ""
    return (f'<div class="rec">{sq(icon, color, 42)}<div class="grow"><b>{name}</b><span class="t2">{sub}</span></div>'
            f'<div class="right"><b class="num {cls}">{sign}{amount}<small> смн</small></b><span class="t3">{time}{pin}</span></div></div>')


def records():
    body = f'''
<div class="head"><h1>Записи</h1>{icons("calendar_month", "tune")}</div>
<div class="search">{i("search", 22, "var(--t3)")}<span>Поиск по записям</span></div>
<div class="month">{i("chevron_left", 24)}<b>Декабрь 2026 {i("expand_more", 18, "var(--t3)")}</b>{i("chevron_right", 24, "var(--t3)")}</div>
<div class="sum">
  <div><span class="t2">Доходы</span><b class="num inc">0<small> смн</small></b></div>
  <div><span class="t2">Расходы</span><b class="num">4 337,14<small> смн</small></b></div>
  <div class="end"><span class="t2">Итого</span><b class="num">−4 337,14<small> смн</small></b></div>
  <div class="split"><i style="width:2%;background:var(--a)"></i><i style="width:98%;background:var(--exp)"></i></div>
</div>
<div class="day"><span>Сегодня</span><span class="num">−68 смн</span></div>
<div class="card">
  {rec("delivery_dining", ORANGE, "Доставка еды", "Наличные", "50", "20:18", clip=True)}
  {rec("shopping_cart", GREEN, "Продукты", "Наличные", "5", "16:33")}
  {rec("shopping_cart", GREEN, "Продукты", "Наличные", "1", "15:04")}
  {rec("wifi", TEAL, "Связь и интернет", "Наличные", "12", "15:03")}
</div>
<div class="day"><span>Вчера</span><span class="num">−2 169,14 смн</span></div>
<div class="card">{rec("swap_horiz", STEEL, "Долги и займы", "Карта Алиф · Банк Эсхата", "2 169,14", "10:00")}</div>'''
    return phone(body, 1, glow=False)


# MARK: Статистика

def donut(parts, r=92, w=26):
    """Кольцо из скруглённых долей с зазорами."""
    import math
    total = sum(p for p, _ in parts)
    c = 2 * math.pi * r
    gap = 7
    out, start = [], 0.0
    for p, color in parts:
        length = c * p / total
        seg = max(length - gap, 1)
        out.append(f'<circle cx="120" cy="120" r="{r}" fill="none" stroke="{color}" stroke-width="{w}" stroke-linecap="round" '
                   f'stroke-dasharray="{seg:.1f} {c:.1f}" stroke-dashoffset="{-start:.1f}" transform="rotate(-90 120 120)"/>')
        start += length
    return f'<svg viewBox="0 0 240 240" width="232" height="232">{"".join(out)}</svg>'


def cat(icon, color, name, amount, share, width):
    return (f'<div class="cat">{sq(icon, color, 40)}<div class="grow"><div class="row"><b>{name}</b><b class="num">{amount}<small> смн</small></b></div>'
            f'<div class="bar"><i style="width:{width}%;background:{color}"></i></div></div><span class="pct num">{share}</span></div>')


def stats():
    parts = [(1927, STEEL), (1240, GREEN), (640, ORANGE), (410, PURPLE), (120, TEAL)]
    body = f'''
<div class="head"><h1>Статистика</h1>{icons("dashboard", "account_balance_wallet")}</div>
<div class="seg glass"><span>Баланс</span><span class="on">Расходы</span><span>Обзор</span><span>Отчёт</span></div>
<div class="month split2"><span>{i("chevron_left", 22)}<b>Декабрь 2026</b>{i("chevron_right", 22, "var(--t3)")}</span>
  <span class="mini"><em class="on">Расходы</em><em>Доходы</em></span></div>
<div class="card pad">
  <div class="row"><span class="t2">Потрачено за период</span><span class="chip up">{i("south", 15)}17,2 %</span></div>
  {money("4 337", ",14", size=44)}
  <div class="donut">{donut(parts)}<div class="center"><span class="t2">Больше всего</span><b>Долги</b><span class="t2 num">44 %</span></div></div>
</div>
<div class="card list">
  {cat("swap_horiz", STEEL, "Долги и займы", "1 927", "44 %", 100)}
  {cat("shopping_cart", GREEN, "Продукты", "1 240", "29 %", 64)}
  {cat("restaurant", ORANGE, "Кафе и рестораны", "640", "15 %", 33)}
</div>'''
    return phone(body, 2, glow=False)


# MARK: Планы

def ring(pct, color, size=54, w=7):
    import math
    r = (size - w) / 2
    c = 2 * math.pi * r
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 {size} {size}"><circle cx="{size/2}" cy="{size/2}" r="{r}" fill="none" stroke="{color}" stroke-opacity=".18" stroke-width="{w}"/>'
            f'<circle cx="{size/2}" cy="{size/2}" r="{r}" fill="none" stroke="{color}" stroke-width="{w}" stroke-linecap="round" stroke-dasharray="{c*pct:.1f} {c:.1f}" transform="rotate(-90 {size/2} {size/2})"/></svg>')


def plans():
    bars = "".join(
        f'<div class="bud"><span>{n}</span><div class="bar"><i style="width:{w}%;background:{c}"></i></div><b class="num" style="color:{t}">{p}</b></div>'
        for n, w, c, t, p in [("Еда", 2, GREEN, "var(--t2)", "2 %"), ("Кафе на неделю", 100, "var(--exp)", "var(--exp)", "126 %"), ("Одежда на год", 100, "var(--exp)", "var(--exp)", "104 %")])
    body = f'''
<div class="head"><h1>Планы</h1>{icons("format_list_bulleted", "settings")}</div>
<div class="bento">
  <div class="b wide">
    <div class="row">{sq("speed", GREEN, 40)}<div class="grow"><b class="h">Бюджеты</b><span class="warn">Превышено: 2 из 8</span></div>{i("chevron_right", 24, "var(--t3)")}</div>
    {bars}
  </div>
  <div class="b">{sq("event_repeat", STEEL, 40)}<b class="h">Платежи</b><span class="pill red">Просрочен</span><span class="t2">с 4 ноября</span></div>
  <div class="b"><div class="row">{sq("flag", BLUE, 40)}<span class="ring">{ring(.62, BLUE, 44, 6)}</span></div><b class="h">Цели</b><span class="t2">Накоплено 15 100</span></div>
  <div class="b">{sq("swap_horiz", GOLD, 40)}<b class="h">Долги</b><span class="t2">Открытых: 4</span></div>
  <div class="b">{sq("percent", RED, 40)}<b class="h">Кредиты</b><span class="t2">Осталось 49 443</span></div>
  <div class="b wide shop">
    <div class="row">{sq("shopping_cart", TEAL, 40)}<div class="grow"><b class="h">Список покупок</b><span class="t2">Осталось 15 из 18 · 4 списка</span></div>{i("chevron_right", 24, "var(--t3)")}</div>
    <div class="bar thick"><i style="width:17%;background:{TEAL}"></i></div>
  </div>
</div>
<div class="card pad" style="margin-top:12px"><b class="h2">Бюджеты сейчас</b>
  <div class="row">{sq("speed", GREEN, 38)}<div class="grow"><b>Еда</b><span class="t2">Потрачено 56 из 3 500 смн</span></div><b class="num inc">2 %</b></div>
</div>'''
    return phone(body, 3, glow=False)


# MARK: Новый расход

def add():
    keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9", ",", "0", "⌫"]
    pad = "".join(
        f'<span class="{"press" if k == "5" else ""}{" del" if k == "⌫" else ""}">{i("backspace", 26) if k == "⌫" else k}</span>' for k in keys)
    body = f'''
<div class="wiz"><span class="cancel">Отмена</span><div class="steps"><i class="on"></i><i></i><i></i></div></div>
<div class="seg glass three"><span class="on">Расход</span><span>Доход</span><span>Перевод</span></div>
<div class="amount">{money("128", ",50", size=76, cls="center")}<span class="caret"></span></div>
<div class="chips"><span>{i("payments", 18, GREEN)}Наличные {i("expand_more", 18, "var(--t3)")}</span><span>TJS</span><span>{i("bookmark", 18, "var(--t3)")}Шаблон</span></div>
<div class="keys">{pad}</div>
<div class="next">Далее {i("arrow_forward", 22)}</div>'''
    return phone(body, None, glow=True)


# MARK: Страница сравнения

CSS = """
*{margin:0;padding:0;box-sizing:border-box}
@font-face{font-family:Manrope;src:url(%FONT%);font-weight:200 800}
body{font-family:Manrope,sans-serif;font-variant-numeric:tabular-nums;background:#060A09;color:#EEF4F1;padding:34px 36px 40px}
h2{font-size:26px;font-weight:800;letter-spacing:-.5px;margin-bottom:6px}
.note{color:#8E9C95;font-size:15px;font-weight:600;line-height:1.45;margin-bottom:24px;max-width:840px}
.cols{display:flex;gap:44px;align-items:flex-start}
.col>h3{font-size:15px;font-weight:700;color:#8E9C95;margin:0 0 12px 4px}
.col>h3 b{color:#3EE0A5}
.shot{width:390px;height:866px;border-radius:46px;overflow:hidden;border:1px solid rgba(255,255,255,.08)}
.shot img{width:390px;height:867px;display:block}
ul.why{margin-top:22px;max-width:840px;list-style:none;display:grid;grid-template-columns:1fr 1fr;gap:10px 28px}
ul.why li{font-size:14px;font-weight:600;color:#B9C6C0;line-height:1.4;padding-left:18px;position:relative}
ul.why li:before{content:"";position:absolute;left:0;top:7px;width:7px;height:7px;border-radius:3px;background:#3EE0A5}

.mi{font-family:'Material Icons Round';line-height:1;display:inline-block;white-space:nowrap;font-weight:400;font-style:normal;font-feature-settings:'liga'}
.phone{--bg:#0A100E;--s1:#111916;--s2:#17211D;--s3:#22302A;--line:rgba(255,255,255,.06);--t1:#EEF4F1;--t2:#93A39C;--t3:#5F6E68;
  --a:#3EE0A5;--a2:#12B886;--aBg:rgba(62,224,165,.13);--exp:#FF7B68;--expBg:rgba(255,123,104,.14);
  --glass:rgba(24,34,30,.62);--glassLine:rgba(255,255,255,.09);
  position:relative;width:390px;height:866px;border-radius:46px;overflow:hidden;background:var(--bg);color:var(--t1);border:1px solid rgba(255,255,255,.08)}
.phone.light{--bg:#F3F6F2;--s1:#FFFFFF;--s2:#EEF3EF;--s3:#E1E9E4;--line:rgba(10,30,20,.07);--t1:#0E1613;--t2:#5D6B65;--t3:#98A59F;
  --a:#0E9F6E;--a2:#0B8A5F;--aBg:rgba(14,159,110,.11);--exp:#E2553F;--expBg:rgba(226,85,63,.10);
  --glass:rgba(255,255,255,.72);--glassLine:rgba(10,30,20,.08);border-color:rgba(0,0,0,.08)}
.aurora{position:absolute;inset:-120px -80px auto -80px;height:560px;pointer-events:none;
  background:radial-gradient(60% 55% at 22% 38%,rgba(62,224,165,.30),transparent 70%),radial-gradient(45% 45% at 88% 22%,rgba(46,170,210,.20),transparent 70%)}
.light .aurora{background:radial-gradient(60% 55% at 22% 38%,rgba(14,159,110,.20),transparent 70%),radial-gradient(45% 45% at 88% 22%,rgba(60,170,220,.14),transparent 70%)}
.status{position:relative;height:46px;display:flex;justify-content:space-between;align-items:center;padding:6px 30px 0 34px;font-size:15px}
.status>span{display:flex;gap:5px}
.screen{position:relative;padding:0 20px}
.glass{background:var(--glass);border:1px solid var(--glassLine);backdrop-filter:blur(22px) saturate(160%);-webkit-backdrop-filter:blur(22px) saturate(160%);
  box-shadow:inset 0 1px 0 rgba(255,255,255,.08),0 10px 30px rgba(0,0,0,.25)}
.light .glass{box-shadow:inset 0 1px 0 rgba(255,255,255,.9),0 10px 30px rgba(10,40,30,.10)}
.t2{color:var(--t2);font-size:14px;font-weight:600}.t3{color:var(--t3);font-size:12.5px;font-weight:600}
.num{font-variant-numeric:tabular-nums;letter-spacing:-.3px}
.num small{font-size:.68em;color:var(--t2);font-weight:700;letter-spacing:0}
.inc{color:var(--a)!important}
.row{display:flex;align-items:center;gap:10px}.grow{flex:1;min-width:0}
.sq{display:inline-flex;align-items:center;justify-content:center;flex:none}
.icons{display:flex;gap:2px;padding:5px;border-radius:999px}
.icons>span{width:42px;height:42px;display:flex;align-items:center;justify-content:center;position:relative;color:var(--t1)}
.badge{position:absolute;top:9px;right:10px;width:8px;height:8px;border-radius:50%;background:var(--exp);border:2px solid var(--bg)}
.top{display:flex;justify-content:space-between;align-items:center;margin:4px 0 14px}
.date{font-size:16px;font-weight:700;color:var(--t2)}
.hero{display:flex;flex-direction:column;gap:6px}
.label{font-size:15px;font-weight:700;color:var(--t2)}
.money{font-weight:800;letter-spacing:-2.4px;line-height:1.02}
.money small{font-size:.42em;letter-spacing:-.4px;color:var(--t2);font-weight:700;margin-left:2px}
.money.center{text-align:center}
.chip{align-self:flex-start;display:inline-flex;align-items:center;gap:4px;padding:6px 11px 6px 8px;border-radius:999px;font-size:13.5px;font-weight:700}
.chip.down{background:var(--expBg);color:var(--exp)}.chip.up{background:var(--aBg);color:var(--a)}
.chart{display:block;margin:10px -20px 0}
.axis{display:flex;justify-content:space-between;font-size:12.5px;font-weight:700;color:var(--t3);margin:4px 2px 16px}.axis b{color:var(--a)}
.pair{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:12px}
.tile{background:var(--s1);border-radius:24px;padding:14px 16px;display:flex;flex-direction:column;gap:6px;border:1px solid var(--line)}
.tile .big{font-size:25px;font-weight:800}
.tile.accent{background:linear-gradient(145deg,rgba(62,224,165,.22),rgba(62,224,165,.07));border-color:rgba(62,224,165,.25)}
.light .tile.accent{background:linear-gradient(145deg,rgba(14,159,110,.16),rgba(14,159,110,.05));border-color:rgba(14,159,110,.2)}
.tile.accent .row{color:var(--a);font-size:14px;font-weight:700;gap:4px;white-space:nowrap}.tile.accent .big{color:var(--a)}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:10px}
.acc{position:relative;background:var(--s1);border:1px solid var(--line);border-radius:22px;padding:13px 14px;display:flex;flex-direction:column;gap:8px}
.acc b{font-size:19px;font-weight:800}
.acc .t2{position:absolute;left:56px;top:21px}
.navwrap{position:absolute;left:14px;right:14px;bottom:22px;display:flex;gap:10px;align-items:center}
.nav{flex:1;height:70px;border-radius:999px;display:flex;justify-content:space-around;align-items:center;padding:0 6px}
.nav>span{display:flex;flex-direction:column;align-items:center;gap:3px;color:var(--t2);font-size:11.5px;font-weight:700}
.nav>span i{width:54px;height:30px;border-radius:999px;display:flex;align-items:center;justify-content:center;font-style:normal}
.nav>span em{font-style:normal}
.nav>span.on{color:var(--a)}.nav>span.on i{background:var(--aBg)}
.fab{width:70px;height:70px;border-radius:24px;display:flex;align-items:center;justify-content:center;color:#05130D;
  background:linear-gradient(150deg,#5BF0B8,#12B886);box-shadow:0 10px 28px rgba(18,184,134,.45),inset 0 1px 0 rgba(255,255,255,.5)}
.light .fab{color:#fff;background:linear-gradient(150deg,#22C58A,#0B8A5F)}
.head{display:flex;justify-content:space-between;align-items:center;margin:6px 0 14px}
h1{font-size:34px;font-weight:800;letter-spacing:-1.2px}
.search{height:52px;border-radius:999px;background:var(--s1);border:1px solid var(--line);display:flex;align-items:center;gap:10px;padding:0 18px;color:var(--t3);font-size:16px;font-weight:600;margin-bottom:12px}
.month{display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;color:var(--t1)}
.month b{font-size:17px;font-weight:800;display:flex;align-items:center;gap:2px}
.month.split2>span:first-child{display:flex;align-items:center;gap:6px}
.mini{display:flex;background:var(--s1);border:1px solid var(--line);border-radius:999px;padding:3px}
.mini em{font-style:normal;font-size:13px;font-weight:700;color:var(--t2);padding:6px 12px;border-radius:999px}
.mini em.on{background:var(--s3);color:var(--t1)}
.sum{background:var(--s1);border:1px solid var(--line);border-radius:24px;padding:14px 16px 14px;display:grid;grid-template-columns:auto auto 1fr;gap:4px 18px;margin-bottom:14px}
.sum>div{display:flex;flex-direction:column;gap:3px}.sum b{font-size:16.5px;font-weight:800}.sum .end{align-items:flex-end}
.split{grid-column:1/4;height:6px;border-radius:9px;display:flex;gap:3px;margin-top:8px}.split i{display:block;height:100%;border-radius:9px}
.day{display:flex;justify-content:space-between;font-size:13.5px;font-weight:800;color:var(--t2);text-transform:uppercase;letter-spacing:.6px;margin:2px 6px 8px}
.day .num{text-transform:none;letter-spacing:0;color:var(--t1)}
.card{background:var(--s1);border:1px solid var(--line);border-radius:26px;margin-bottom:14px;overflow:hidden}
.card.pad{padding:16px 18px 10px;display:flex;flex-direction:column;gap:6px}
.card.pad>.row{justify-content:space-between}
.rec{display:flex;align-items:center;gap:12px;padding:11px 14px;position:relative}
.rec+.rec:before{content:"";position:absolute;left:68px;right:14px;top:0;height:1px;background:var(--line)}
.rec .grow{display:flex;flex-direction:column;gap:2px}.rec .grow .t2{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.rec b{font-size:16px;font-weight:700}
.rec .right{display:flex;flex-direction:column;align-items:flex-end;gap:3px}.rec .right b{font-size:16px;font-weight:800}
.seg{display:flex;border-radius:999px;padding:4px;margin-bottom:14px}
.seg>span{flex:1;text-align:center;font-size:14.5px;font-weight:700;color:var(--t2);padding:10px 0;border-radius:999px}
.seg>span.on{background:var(--aBg);color:var(--a);box-shadow:inset 0 0 0 1px rgba(62,224,165,.25)}
.donut{position:relative;display:flex;justify-content:center;margin:6px 0 4px}
.donut .center{position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px}
.donut .center b{font-size:22px;font-weight:800}
.list{padding:6px 0}
.cat{display:flex;align-items:center;gap:12px;padding:10px 16px}
.cat .row{justify-content:space-between}.cat b{font-size:15.5px;font-weight:700}
.bar{height:7px;border-radius:9px;background:var(--s3);margin-top:7px;overflow:hidden}.bar i{display:block;height:100%;border-radius:9px}
.bar.thick{height:10px;margin-top:12px}
.pct{width:38px;text-align:right;font-size:13.5px;font-weight:700;color:var(--t2)}
.bento{display:grid;grid-template-columns:1fr 1fr;gap:10px}
.b{background:var(--s1);border:1px solid var(--line);border-radius:26px;padding:15px 16px;display:flex;flex-direction:column;gap:8px;min-height:132px}
.b.wide{grid-column:1/3;min-height:0}
.b .h{font-size:18px;font-weight:800;letter-spacing:-.3px}
.b .row{justify-content:space-between}.b.wide .row{justify-content:flex-start;gap:12px}
.b .grow{display:flex;flex-direction:column;gap:2px}
.b .warn{color:var(--exp);font-size:14px;font-weight:700}
.bud{display:grid;grid-template-columns:118px 1fr 44px;align-items:center;gap:10px;font-size:13.5px;font-weight:700;color:var(--t2)}
.bud .bar{margin-top:0}.bud b{text-align:right;font-size:13px}
.pill{align-self:flex-start;font-size:12.5px;font-weight:800;padding:5px 10px;border-radius:999px}
.h2{font-size:17px;font-weight:800}
.card.pad .grow{display:flex;flex-direction:column;gap:1px}
.pill.red{background:var(--expBg);color:var(--exp)}
.ring{display:flex}
.shop{background:linear-gradient(145deg,rgba(52,195,188,.16),rgba(52,195,188,.04));border-color:rgba(52,195,188,.22)}
.wiz{display:flex;align-items:center;gap:18px;margin:6px 0 18px}
.cancel{color:var(--a);font-weight:700;font-size:16px}
.steps{flex:1;display:flex;gap:6px}.steps i{flex:1;height:5px;border-radius:9px;background:var(--s3)}.steps i.on{background:var(--a)}
.seg.three>span{padding:11px 0}
.amount{margin:92px 0 20px;display:flex;justify-content:center;align-items:center;gap:4px}
.caret{width:3px;height:62px;border-radius:3px;background:var(--a);margin-left:4px;box-shadow:0 0 12px var(--a)}
.chips{display:flex;justify-content:center;gap:8px;margin-bottom:78px}
.chips>span{display:flex;align-items:center;gap:5px;height:40px;padding:0 14px;border-radius:999px;background:var(--s1);border:1px solid var(--line);font-size:14px;font-weight:700}
.keys{display:grid;grid-template-columns:repeat(3,1fr);gap:9px;margin-bottom:12px}
.keys>span{height:64px;border-radius:22px;background:var(--s1);border:1px solid var(--line);display:flex;align-items:center;justify-content:center;font-size:28px;font-weight:700;
  box-shadow:inset 0 1px 0 rgba(255,255,255,.05)}
.keys>span.press{border-radius:32px;background:var(--aBg);color:var(--a);border-color:rgba(62,224,165,.3)}
.keys>span.del{color:var(--t2)}
.next{height:62px;border-radius:999px;display:flex;align-items:center;justify-content:center;gap:8px;font-size:18px;font-weight:800;color:#05130D;
  background:linear-gradient(150deg,#5BF0B8,#12B886);box-shadow:0 12px 30px rgba(18,184,134,.35),inset 0 1px 0 rgba(255,255,255,.5)}
"""

HEAD = '<meta charset="utf-8"><link href="https://fonts.googleapis.com/icon?family=Material+Icons+Round" rel="stylesheet">'

PAGES = [
    ("1-glavnaya", "Главная", "1-home.png", home(),
     "Шапка-плита уступает место изумрудному сиянию: баланс и график — одно целое. «Можно отложить» стало главной плиткой.",
     ["Фон с зелёным оттенком вместо сине-серого — тёплее и «дороже»",
      "График внутри шапки, линия со свечением, «сегодня» с ореолом",
      "«Можно отложить» выделено цветом: это то, ради чего открывают приложение",
      "Значки счетов в мягких квадратах, суммы плотнее и крупнее",
      "Панель вкладок — «жидкое стекло», «+» стал мягким квадратом (Material 3 Expressive)",
      "Красный только для того, что требует внимания"]),
    ("2-zapisi", "Записи", "2-records.png", records(),
     "Список спокойнее: траты набраны обычным цветом со знаком «−», зелёный остаётся доходам. Сводка показывает долю доходов и расходов полосой.",
     ["Без сплошного красного: глаз находит доходы и проблемы, а не шум",
      "Заголовки дней мелкими прописными — читается как оглавление",
      "Полоса «доходы / расходы» в сводке месяца",
      "Строки с тонкими разделителями внутри одной карточки дня"]),
    ("3-statistika", "Статистика", "3-stats.png", stats(),
     "Один переключатель разделов вместо двух друг над другом: «Расходы / Доходы» ушли в строку месяца. Кольцо из скруглённых долей с зазорами.",
     ["Меньше этажей управления — график поднялся выше",
      "Доли кольца скруглены и разделены, у каждой категории свой цвет",
      "В центре — самая крупная категория, а не повтор суммы",
      "Полоски категорий цветные, а не серые"]),
    ("4-plany", "Планы", "4-plans.png", plans(),
     "Плитки разного размера (бенто): бюджеты сразу показывают, какие превышены, цели — кольцом прогресса, список покупок — полосой.",
     ["Бюджеты на всю ширину: три главных со шкалами прямо на плитке",
      "Просроченный платёж — красной меткой, видно издалека",
      "Цель с кольцом прогресса",
      "Список покупок с полосой «куплено» и своим бирюзовым оттенком"]),
    ("5-rashod", "Новый расход", "5-add.png", add(),
     "Сумма в центре с мигающим курсором, счёт и шаблон — капсулами под ней. Клавиши мягкие, нажатая округляется (как в Android 16).",
     ["Счёт виден сразу, на первом шаге",
      "Нажатая клавиша меняет форму — живой отклик",
      "Кнопка «Далее» — капсула со стрелкой",
      "Переключатель «Расход / Доход / Перевод» из стекла"]),
]


def page(name, title, old, mock, note, why):
    cols = (f'<div class="cols"><div class="col"><h3>Сейчас · 1.9</h3><div class="shot"><img src="old/{old}"></div></div>'
            f'<div class="col"><h3><b>Изумруд 2026</b></h3>{mock}</div></div>')
    items = "".join(f"<li>{w}</li>" for w in why)
    return f'<!doctype html>{HEAD}<style>{CSS.replace("%FONT%", FONT)}</style><body><h2>{title}</h2><p class="note">{note}</p>{cols}<ul class="why">{items}</ul>'


def render(name, html, height):
    path = OUT / f"{name}.html"
    path.write_text(html, encoding="utf-8")
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", "--virtual-time-budget=10000",
                    "--allow-file-access-from-files", f"--window-size=946,{height}", f"--screenshot={OUT / (name + '.png')}", path.as_uri()],
                   check=True, capture_output=True)


if __name__ == "__main__":
    for name, title, old, mock, note, why in PAGES:
        render(name, page(name, title, old, mock, note, why), 1240)
    light = (f'<!doctype html>{HEAD}<style>{CSS.replace("%FONT%", FONT)}</style><body><h2>Главная · светлая и тёмная</h2>'
             f'<p class="note">То же направление в обеих темах: сияние, стекло и мягкие формы работают и на светлом фоне.</p>'
             f'<div class="cols"><div class="col">{home("light")}</div><div class="col">{home()}</div></div>')
    render("6-glavnaya-svetlaya", light, 1040)
    print("ok")
