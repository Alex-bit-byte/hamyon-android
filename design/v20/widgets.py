#!/usr/bin/env python3
"""Виджеты: проверка по interface-limb. «Сейчас» — воспроизведено по коду (Widgets.kt, WidgetKit.kt: цвета, размеры шрифтов, радиус 28),
большой виджет с калькулятором — настоящий снимок с эмулятора. «Предлагаю» — то же содержимое в виде «Изумруд 2026».
Содержимое, порядок и нажатия не менялись. Только картинки, код приложения не трогает.

Запуск: python3 widgets.py  ->  widgets-1-temnaya.png, widgets-2-svetlaya.png, widgets-3-balans.png
"""
import pathlib, subprocess

OUT = pathlib.Path(__file__).parent
FONT = (OUT / "../../app/src/main/res/font/manrope.ttf").resolve().as_uri()
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"


def i(name, size=20, color="", extra=""):
    c = f"color:{color};" if color else ""
    return f'<span class="mi" style="font-size:{size}px;{c}{extra}">{name}</span>'


# Цвета из Color.kt (Teal) — как в нынешних виджетах.
GREEN, BLUE, PURPLE, GOLD, RED, PINK, TEAL, STEEL = "#3FBF85", "#5B9BF0", "#A585E8", "#E0B341", "#F26B5B", "#E8789F", "#34C3BC", "#8EA3B8"


# ---------- Сейчас (по коду) ----------

def n_trend(theme):
    return f'''<div class="w now" style="width:360px;height:190px">
<div class="hdr"><div class="lab">Общий баланс</div><div class="amt">50 252<small>,31 смн</small></div><span class="eye">{i("visibility", 20, "#fff")}</span></div>
<div class="delta" style="color:#DC5845">↓ 7,9 % с начала месяца</div>
<svg viewBox="0 0 328 62" width="328" height="62" style="position:absolute;left:16px;top:96px"><path d="M0,18 L150,18 L168,30 L206,30 L214,36" fill="none" stroke="var(--ac)" stroke-width="2"/><path d="M214,36 C250,40 290,52 328,54" stroke="var(--ac)" stroke-width="2" stroke-dasharray="2 5" fill="none"/><circle cx="214" cy="36" r="4" fill="var(--ac)"/></svg>
<div class="ax"><span>1 дек.</span><b>сегодня</b><span>31 дек.</span></div></div>'''


def n_quick(theme):
    items = [("north_east", "#DC5845", "Расход"), ("south_west", "#2E9E6B", "Доход"), ("swap_horiz", "#7C5CD6", "Перевод"), ("handshake", "#C98A1B", "Долг")]
    cells = "".join(f'<div class="qc"><span class="circ" style="background:{c}">{i(ic, 30, "#fff")}</span><em>{t}</em></div>' for ic, c, t in items)
    return f'<div class="w now" style="width:360px;height:100px;display:flex;align-items:center">{cells}</div>'


def n_today(theme):
    return '''<div class="w now" style="width:172px;height:190px">
<div class="t12 mute" style="position:absolute;left:16px;top:18px">Сегодня потрачено</div>
<div class="b30" style="position:absolute;left:16px;top:36px">68<small> смн</small></div>
<div class="t11 mute" style="position:absolute;left:16px;top:70px">3 записи</div>
<div class="sep" style="top:90px"></div>
<div class="r" style="top:96px"><span>Связь и интернет</span><b>12</b></div><div class="r" style="top:118px"><span>Продукты</span><b>5</b></div>
<div class="btn">+ Расход</div></div>'''


def n_forecast(theme):
    return '''<div class="w now" style="width:172px;height:190px">
<div class="t12 mute" style="position:absolute;left:16px;top:30px">К концу месяца</div><div class="b24" style="position:absolute;left:16px;top:42px">≈ 37 934</div>
<div class="sep" style="top:95px"></div>
<div class="t12 mute" style="position:absolute;left:16px;top:125px">Можно отложить</div><div class="b24 ac" style="position:absolute;left:16px;top:137px">≈ 6 629</div></div>'''


def n_payments(theme):
    rows = [("wifi", BLUE, "Интернет", "Просрочен: ср, 4 ноября", "150 смн", True), ("percent", "#D9604E", "Кредит за телефон", "вс, 20 декабря", "1 250 смн", False),
            ("home", PURPLE, "Аренда", "пт, 1 января", "3 000 смн", False)]
    body = "".join(f'''<div class="pr" style="top:{44 + 42*k}px"><span class="bd" style="background:{c}38;color:{c}">{i(ic, 17)}</span>
<div class="pn"><b>{n}</b><span style="color:{"#DC5845" if o else "var(--mute)"}">{d}</span></div><b class="pa">{a}</b></div>''' for k, (ic, c, n, d, a, o) in enumerate(rows))
    return f'<div class="w now" style="width:360px;height:190px"><b class="t13" style="position:absolute;left:16px;top:17px">Ближайшие платежи</b><b class="t13 ac" style="position:absolute;right:16px;top:17px">Все</b>{body}</div>'


def n_budgets(theme):
    rows = [("Одежда на год", "превышено на 498 смн", 100, "#DC5845", True), ("Кафе на неделю", "превышено на 21 смн", 100, "#DC5845", True), ("Еда", "осталось 3 444 смн", 2, "var(--ac)", False)]
    body = "".join(f'''<div class="br" style="top:{40 + 44*k}px"><div class="bl"><b>{n}</b><span style="color:{"#DC5845" if o else "var(--mute)"}">{note}</span></div>
<div class="tr"><i style="width:{w}%;background:{c}"></i></div></div>''' for k, (n, note, w, c, o) in enumerate(rows))
    return f'<div class="w now" style="width:360px;height:190px"><b class="t13" style="position:absolute;left:16px;top:17px">Бюджеты</b><b class="t13 ac" style="position:absolute;right:16px;top:17px">Все</b>{body}</div>'


def n_add(theme):
    return f'<div class="w now plain" style="width:80px;height:80px"><span class="addbtn">{i("add", 36, "#fff")}</span></div>'


# ---------- Предлагаю ----------

def sq(icon, color, size=40):
    return f'<span class="sq" style="width:{size}px;height:{size}px;border-radius:{size*.34:.0f}px;background:{color}26;color:{color}">{i(icon, int(size*.52))}</span>'


def p_trend(theme):
    return f'''<div class="w new" style="width:360px;height:190px">
<div class="row" style="position:absolute;left:18px;right:14px;top:14px;justify-content:space-between"><span class="lbl">Общий баланс</span><span class="eyebtn">{i("visibility", 20)}</span></div>
<div class="big" style="position:absolute;left:18px;top:34px">50 252<small>,31 смн</small></div>
<span class="chip down" style="position:absolute;left:18px;top:92px">{i("south_east", 15)}7,9 % с начала месяца</span>
<svg viewBox="0 0 360 60" width="360" height="60" style="position:absolute;left:0;top:118px"><defs><linearGradient id="g1" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="var(--ac)" stop-opacity=".3"/><stop offset="1" stop-color="var(--ac)" stop-opacity="0"/></linearGradient></defs>
<path d="M0,14 L170,14 L190,26 L226,26 L240,34 L240,60 L0,60Z" fill="url(#g1)"/><path d="M0,14 L170,14 L190,26 L226,26 L240,34" fill="none" stroke="var(--ac)" stroke-width="2.4" stroke-linejoin="round"/>
<path d="M240,34 C275,40 320,48 360,50" stroke="var(--ac)" stroke-width="2.2" stroke-dasharray="2 5" stroke-linecap="round" fill="none"/><circle cx="240" cy="34" r="9" fill="var(--ac)" opacity=".2"/><circle cx="240" cy="34" r="4.5" fill="var(--ac)"/></svg>
<div class="ax2"><span>1 дек.</span><b>сегодня</b><span>31 дек.</span></div></div>'''


def p_quick(theme):
    items = [("north_east", RED, "Расход"), ("south_west", GREEN, "Доход"), ("swap_horiz", PURPLE, "Перевод"), ("handshake", GOLD, "Долг")]
    cells = "".join(f'<div class="qc2"><span class="sq tonal" style="background:{c}24;color:{c}">{i(ic, 28)}</span><em>{t}</em></div>' for ic, c, t in items)
    return f'<div class="w new" style="width:360px;height:100px;display:flex;align-items:center;padding:0 6px">{cells}</div>'


def p_today(theme):
    return f'''<div class="w new" style="width:172px;height:190px">
<span class="lbl" style="position:absolute;left:16px;top:14px">Сегодня потрачено</span>
<div class="big sm" style="position:absolute;left:16px;top:34px">68<small> смн</small></div>
<span class="t12 mute" style="position:absolute;left:16px;top:72px">3 записи</span>
<div class="list" style="position:absolute;left:16px;right:16px;top:98px"><div><span>Связь и интернет</span><b>−12</b></div></div>
<div class="pill" style="position:absolute;left:12px;right:12px;bottom:12px">{i("add", 20)}Расход</div></div>'''


def p_forecast(theme):
    return f'''<div class="w new" style="width:172px;height:190px;padding:12px">
<div class="half"><span class="lbl">К концу месяца</span><b class="v">≈ 37 934</b></div>
<div class="half acc"><span class="lbl ac" style="white-space:nowrap">Можно отложить</span><b class="v ac">≈ 6 629</b></div></div>'''


def p_payments(theme):
    rows = [("wifi", BLUE, "Интернет", "Просрочен", "150", True), ("percent", RED, "Кредит за телефон", "Вс, 20 дек.", "1 250", False), ("home", PURPLE, "Аренда", "Пт, 1 янв.", "3 000", False)]
    body = "".join(f'''<div class="pr2">{sq(ic, c, 36)}<div class="pn2"><b>{n}</b>{'<em class="late">Просрочен · 4 ноя</em>' if o else f'<span>{d}</span>'}</div><b class="pa2">{a}<small> смн</small></b></div>''' for ic, c, n, d, a, o in rows)
    return f'<div class="w new" style="width:360px;height:190px"><div class="hd"><b>Ближайшие платежи</b><span>{i("chevron_right", 22)}</span></div>{body}</div>'


def p_budgets(theme):
    rows = [("Одежда на год", "Превышен", "104 %", RED, 100, True), ("Кафе на неделю", "Превышен", "126 %", RED, 100, True), ("Еда", "Осталось 3 444", "2 %", None, 2, False)]
    body = "".join(f'''<div class="br2"><div class="top"><b>{n}</b><span class="{"over" if o else "ok"}">{note}</span><em>{p}</em></div>
<div class="tr2"><i style="width:{w}%;background:{c or "var(--ac)"}"></i></div></div>''' for n, note, p, c, w, o in rows)
    return f'<div class="w new" style="width:360px;height:190px"><div class="hd"><b>Бюджеты</b><span>{i("chevron_right", 22)}</span></div>{body}</div>'


def p_add(theme):
    return f'<div class="w new plain" style="width:80px;height:80px"><span class="addbtn2">{i("add", 38)}</span></div>'


WIDGETS = [
    ("1. Баланс и график · 4×2", n_trend, p_trend), ("2. Быстрая запись · 4×1", n_quick, p_quick),
    ("3. Сегодня · 2×2", n_today, p_today), ("4. Прогноз · 2×2", n_forecast, p_forecast),
    ("5. Платежи · 4×2", n_payments, p_payments), ("6. Бюджеты · 4×2", n_budgets, p_budgets), ("7. Кнопка «+» · 1×1", n_add, p_add),
]

CSS = """
*{margin:0;padding:0;box-sizing:border-box}
@font-face{font-family:Manrope;src:url(%FONT%);font-weight:200 800}
body{font-family:Manrope,sans-serif;font-variant-numeric:tabular-nums;padding:30px 34px 36px}
body.dark{background:#070B0A;color:#EEF4F1;--page:#050807}body.light{background:#E7ECE8;color:#0E1613;--page:#E7ECE8}
h2{font-size:25px;font-weight:800;letter-spacing:-.5px;margin-bottom:6px}.note{font-size:14.5px;font-weight:600;opacity:.65;line-height:1.45;max-width:900px;margin-bottom:22px}
.grid{display:grid;grid-template-columns:420px 420px;gap:26px 40px;align-items:start}
.cap{font-size:13.5px;font-weight:800;opacity:.55;margin:0 0 8px 4px}.cap b{opacity:1;color:#3EE0A5}.light .cap b{color:#0E9F6E}
.cell{display:flex;flex-direction:column}
.stage{padding:18px;border-radius:26px;display:flex;align-items:center;justify-content:center;min-height:210px}
.dark .stage{background:linear-gradient(160deg,#16252E,#0C1318)}.light .stage{background:linear-gradient(160deg,#C9D8D4,#B8C9C6)}
.mi{font-family:'Material Icons Round';line-height:1;display:inline-block;white-space:nowrap;font-weight:400;font-style:normal;font-feature-settings:'liga'}
.w{position:relative;overflow:hidden}
/* Сейчас */
.dark .now{--card:#171F29;--bg:#0C1117;--line:#232D3A;--tx:#F1F4F8;--mute:#8C97A8;--ac:#2DD4BF}
.light .now{--card:#FFFFFF;--bg:#F4F6F3;--line:#EBEEF2;--tx:#0E1726;--mute:#737E8F;--ac:#0F9D96}
.now{background:var(--card);border-radius:28px;color:var(--tx)}.now.plain{background:none}
.now .mute,.now .ac{color:var(--mute)}.now .ac{color:var(--ac)}
.t11{font-size:11px;font-weight:700}.t12{font-size:12px;font-weight:700}.t13{font-size:13px;font-weight:800}
.b30{font-size:30px;font-weight:800}.b30 small,.b24 small{font-size:.5em}.b24{font-size:24px;font-weight:800}
.hdr{position:absolute;left:0;right:0;top:0;height:66px;border-radius:28px;background:linear-gradient(90deg,#0B5F5A,#0F9D96 55%,#3FA9A2);padding:12px 16px}
.hdr .lab{font-size:11px;font-weight:700;color:#D9F3F0}.hdr .amt{font-size:30px;font-weight:800;color:#fff;margin-top:2px}.hdr .amt small{font-size:.5em;opacity:.8}
.eye{position:absolute;right:14px;top:12px}
.now:has(.hdr){background:var(--bg)}
.delta{position:absolute;left:16px;top:78px;font-size:12px;font-weight:700}
.ax{position:absolute;left:16px;right:16px;bottom:10px;display:flex;justify-content:space-between;font-size:11px;font-weight:700;color:var(--mute)}.ax b{color:var(--ac)}
.qc{flex:1;text-align:center}.circ{width:60px;height:60px;border-radius:50%;display:inline-flex;align-items:center;justify-content:center}
.qc em{display:block;font-style:normal;font-size:11px;font-weight:700;margin-top:6px}
.sep{position:absolute;left:16px;right:16px;height:1px;background:var(--line)}
.r{position:absolute;left:16px;right:16px;display:flex;justify-content:space-between;font-size:11.5px;font-weight:700}
.btn{position:absolute;left:16px;right:16px;bottom:12px;height:40px;border-radius:20px;background:var(--ac);color:#fff;font-weight:800;font-size:13px;display:flex;align-items:center;justify-content:center}
.pr{position:absolute;left:16px;right:16px;height:36px}.bd{position:absolute;left:0;top:3px;width:30px;height:30px;border-radius:50%;display:flex;align-items:center;justify-content:center}
.pn{position:absolute;left:40px;top:0;display:flex;flex-direction:column;gap:1px}.pn b{font-size:13px;font-weight:700}.pn span{font-size:10.5px;font-weight:600}.pa{position:absolute;right:0;top:9px;font-size:13px;font-weight:800}
.br{position:absolute;left:16px;right:16px}.bl{display:flex;justify-content:space-between;font-size:12.5px;font-weight:700;margin-bottom:6px}.bl span{font-size:11px;font-weight:700}
.tr{height:8px;border-radius:4px;background:var(--line)}.tr i{display:block;height:100%;border-radius:4px}
.addbtn{width:80px;height:80px;border-radius:26px;display:flex;align-items:center;justify-content:center;background:linear-gradient(135deg,#0F9D96,#2DD4BF)}
/* Предлагаю */
.dark .new{--card:#101916;--tx:#EEF4F1;--mute:#9AABA3;--ac:#3EE0A5;--s2:#18231F;--exp:#FF7B68;--line:rgba(255,255,255,.07)}
.light .new{--card:#FFFFFF;--tx:#0E1613;--mute:#5D6B65;--ac:#0E8F63;--s2:#EDF3EF;--exp:#D8442F;--line:rgba(10,30,20,.08)}
.new{background:var(--card);border-radius:28px;color:var(--tx);border:1px solid var(--line)}.new.plain{background:none;border:0}
.lbl{font-size:13px;font-weight:700;color:var(--mute);display:flex;align-items:center;gap:4px}.ac{color:var(--ac)!important}
.big{font-size:44px;font-weight:800;letter-spacing:-1.6px}.big small{font-size:.4em;color:var(--mute);letter-spacing:0;font-weight:700}.big.sm{font-size:34px;letter-spacing:-1px}
.chip{display:inline-flex;align-items:center;gap:4px;padding:5px 10px 5px 7px;border-radius:999px;font-size:13px;font-weight:700}.chip.down{background:color-mix(in srgb,var(--exp) 16%,transparent);color:var(--exp)}
.eyebtn{width:40px;height:40px;border-radius:14px;display:flex;align-items:center;justify-content:center;background:var(--s2)}
.ax2{position:absolute;left:18px;right:18px;bottom:8px;display:flex;justify-content:space-between;font-size:12px;font-weight:700;color:var(--mute)}.ax2 b{color:var(--ac)}
.row{display:flex;align-items:center}
.sq{display:inline-flex;align-items:center;justify-content:center;flex:none}
.qc2{flex:1;text-align:center}.qc2 .sq{width:64px;height:64px;border-radius:22px}.qc2 em{display:block;font-style:normal;font-size:12.5px;font-weight:700;margin-top:7px}
.list div{display:flex;justify-content:space-between;font-size:13px;font-weight:700;padding:3px 0;color:var(--mute)}.list b{color:var(--tx)}
.pill{height:44px;border-radius:999px;background:linear-gradient(150deg,#5BF0B8,#12B886);color:#05130D;font-size:15px;font-weight:800;display:flex;align-items:center;justify-content:center;gap:4px}
.light .pill{background:linear-gradient(150deg,#22C58A,#0B8A5F);color:#fff}
.half{border-radius:20px;padding:10px 12px;height:81px;display:flex;flex-direction:column;justify-content:space-between;background:var(--s2)}.half+.half{margin-top:8px}
.half .v{font-size:25px;font-weight:800;letter-spacing:-.6px}.half.acc{background:color-mix(in srgb,var(--ac) 16%,transparent)}
.hd{display:flex;justify-content:space-between;align-items:center;padding:14px 16px 4px 18px}.hd b{font-size:16px;font-weight:800}.hd span{color:var(--mute);display:flex}
.pr2{display:flex;align-items:center;gap:12px;padding:5px 16px 5px 16px;height:46px}.pn2{flex:1;display:flex;flex-direction:column;gap:1px;min-width:0}.pn2 b{font-size:14.5px;font-weight:700}.pn2 span{font-size:12.5px;font-weight:600;color:var(--mute)}
.late{font-style:normal;font-size:12px;font-weight:800;color:var(--exp)}
.pa2{font-size:15px;font-weight:800}.pa2 small{font-size:.74em;color:var(--mute)}
.br2{padding:5px 18px}.br2 .top{display:flex;align-items:baseline;gap:8px;font-size:13.5px}.br2 .top b{font-weight:700;flex:1}.br2 .top span{font-size:12.5px;font-weight:700}.over{color:var(--exp)}.ok{color:var(--mute)}.br2 em{font-style:normal;font-weight:800;width:42px;text-align:right}
.tr2{height:10px;border-radius:6px;background:var(--s2);margin-top:5px;overflow:hidden}.tr2 i{display:block;height:100%;border-radius:6px}
.addbtn2{width:80px;height:80px;border-radius:28px;display:flex;align-items:center;justify-content:center;color:#05130D;background:linear-gradient(150deg,#5BF0B8,#12B886);box-shadow:0 8px 22px rgba(18,184,134,.35)}
.light .addbtn2{color:#fff;background:linear-gradient(150deg,#22C58A,#0B8A5F)}
/* Большой виджет */
.shot{border-radius:28px;overflow:hidden;width:360px}.shot img{width:360px;display:block}
.calc{width:360px;height:520px;padding:16px;display:flex;flex-direction:column}
.cb{display:grid;grid-template-columns:repeat(4,1fr);gap:7px;margin-top:10px;flex:1}
.cb span{border-radius:16px;background:var(--s2);display:flex;align-items:center;justify-content:center;font-size:20px;font-weight:700}.cb .op{color:var(--ac)}.cb .eq{background:var(--ac);color:#05130D}
.two{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:8px}.two div{height:42px;border-radius:999px;display:flex;align-items:center;justify-content:center;gap:4px;font-weight:800;font-size:15px}
.two .e{background:color-mix(in srgb,var(--exp) 20%,transparent);color:var(--exp)}.two .i{background:color-mix(in srgb,var(--ac) 20%,transparent);color:var(--ac)}
.amount{text-align:right;font-size:34px;font-weight:800;margin:8px 4px 0}
"""

HEAD = '<meta charset="utf-8"><link href="https://fonts.googleapis.com/icon?family=Material+Icons+Round" rel="stylesheet">'


def grid(theme):
    cells = ""
    for title, now, new in WIDGETS:
        cells += (f'<div class="cell"><div class="cap">Сейчас · {title}</div><div class="stage">{now(theme)}</div></div>'
                  f'<div class="cell"><div class="cap"><b>Предлагаю</b></div><div class="stage">{new(theme)}</div></div>')
    return f'<div class="grid">{cells}</div>'


def page(theme, title, note, body):
    return f'<!doctype html>{HEAD}<style>{CSS.replace("%FONT%", FONT)}</style><body class="{theme}"><h2>{title}</h2><p class="note">{note}</p>{body}'


def balance_page():
    real = '<div class="shot"><img src="old/widget-balance-now.png"></div>'
    keys = "".join(f'<span class="{c}">{t}</span>' for t, c in [("C", ""), ("⌫", ""), ("%", "op"), ("÷", "op"), ("7", ""), ("8", ""), ("9", ""), ("×", "op"), ("4", ""), ("5", ""), ("6", ""), ("−", "op"),
                                                                 ("1", ""), ("2", ""), ("3", ""), ("+", "op"), ("00", ""), ("0", ""), (",", ""), ("=", "eq")])
    new = f'''<div class="w new calc"><div class="row" style="display:flex;justify-content:space-between;align-items:center"><span class="lbl">Общий баланс</span><span class="eyebtn">{i("visibility", 20)}</span></div>
<div class="big" style="font-size:40px;margin-top:2px">50 252<small>,31 смн</small></div>
<span class="chip down" style="margin-top:6px;align-self:flex-start">{i("south_east", 15)}7,9 % с начала месяца</span>
<div class="amount">0</div><div class="cb">{keys}</div>
<div class="two"><div class="e">{i("north_east", 20)}Расход</div><div class="i">{i("south_west", 20)}Доход</div></div></div>'''
    return (f'<div class="grid" style="grid-template-columns:380px 380px"><div class="cell"><div class="cap">Сейчас · 8. Главная целиком · 4×5 (настоящий снимок)</div><div class="stage">{real}</div></div>'
            f'<div class="cell"><div class="cap"><b>Предлагаю</b></div><div class="stage">{new}</div></div></div>')


def render(name, html, width, height):
    path = OUT / f"{name}.html"
    path.write_text(html, encoding="utf-8")
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", "--virtual-time-budget=10000",
                    "--allow-file-access-from-files", f"--window-size={width},{height}", f"--screenshot={OUT / (name + '.png')}", path.as_uri()],
                   check=True, capture_output=True)


if __name__ == "__main__":
    note = "Слева — как сегодня (воспроизведено по коду), справа — то же содержимое в виде «Изумруд 2026». Состав, порядок и нажатия те же."
    render("widgets-1-temnaya", page("dark", "Виджеты · тёмная тема", note, grid("dark")), 960, 1780)
    render("widgets-2-svetlaya", page("light", "Виджеты · светлая тема", note, grid("light")), 960, 1780)
    render("widgets-3-balans", page("dark", "Большой виджет 4×5: баланс и калькулятор",
                                    "Слева настоящий снимок с эмулятора, справа предложение: те же блоки, крупнее текст, клавиши мягче.", balance_page()), 960, 760)
    print("ok")
