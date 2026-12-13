#!/usr/bin/env python3
"""Макеты 1.8: пошаговое создание в разделе «Планы», в духе новой записи. Только картинки, код приложения не трогает.

Запуск: python3 mockups.py  ->  1-budget.png … 5-kredit.png
"""
import pathlib, subprocess

OUT = pathlib.Path(__file__).parent
FONT = (OUT / "../../app/src/main/res/font/manrope.ttf").resolve().as_uri()
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

GREEN, ORANGE, BLUE, PURPLE, GOLD, RED, TEAL, PINK, OLIVE, STEEL = (
    "#3E9A6B", "#CD7B35", "#3B7DD8", "#8A66C9", "#C48A1E", "#D9604E", "#2FA3A0", "#CE5C86", "#6E9B2F", "#5F7F9C")


def i(name, size=20, color=""):
    c = f"color:{color};" if color else ""
    return f'<span class="mi" style="font-size:{size}px;{c}">{name}</span>'


def dot(icon, color, size=30):
    return f'<span class="dot" style="width:{size}px;height:{size}px;color:{color};background:{color}26">{i(icon, int(size*.56))}</span>'


# Части экрана

def phone(caption, step, count, body, button, title="", first=False, keys=False):
    head = (f'<div class="head"><span class="link">{"Отмена" if first else i("arrow_back", 24)}</span><b>{title}</b></div>')
    bars = "".join(f'<i class="{"on" if n < step else ""}"></i>' for n in range(count))
    pad = keypad() if keys else ""
    return (f'<figure><figcaption><b>Шаг {step} из {count}</b>{caption}</figcaption><div class="phone"><div class="status"><b>9:41</b>'
            f'<span>{i("signal_cellular_alt", 15)}{i("wifi", 15)}{i("battery_full", 15)}</span></div>{head}'
            f'<div class="bars">{bars}</div><div class="body">{body}</div>{pad}<div class="big">{button}</div></div></figure>')


def keypad():
    return '<div class="keys">' + "".join(f'<span>{i("backspace", 22) if k == "<" else k}</span>' for k in "123456789,0<") + "</div>"


def seg(items, on=0):
    return '<div class="seg">' + "".join(f'<span class="{"on" if n == on else ""}">{x}</span>' for n, x in enumerate(items)) + "</div>"


def chips(items, on=-1):
    return '<div class="chips">' + "".join(f'<span class="{"on" if n == on else ""}">{x}</span>' for n, x in enumerate(items)) + "</div>"


def amount(value, extra="", color=""):
    style = f' style="color:{color}"' if color else ""
    return f'<div class="amount"><div><b{style}>{value}</b><small> смн</small></div>{extra}</div>'


def q(text, sub=""):
    return f'<h3>{text}</h3>' + (f'<p class="sub">{sub}</p>' if sub else "")


def summary(value, icon="", color="", note=""):
    badge = dot(icon, color, 26) if icon else ""
    return f'<div class="sum"><b>{value}</b>{badge}<span>{note}</span></div>'


def tiles(items, selected=(), new=False):
    plus = f'<div class="new">{dot("add", "#6EA8FF", 40)}<em>Категория</em></div>' if new else ""
    return '<div class="tiles">' + "".join(
        f'<div class="{"on" if name in selected else ""}">{dot(icon, color, 40)}<em>{name}</em></div>' for icon, color, name in items) + plus + "</div>"


def picked(text, icons, note=""):
    """Плашка выбранного со значками выбранных категорий."""
    badges = "".join(dot(icon, color, 28) for icon, color in icons)
    return f'<div class="sum"><b>{text}</b><span class="stack">{badges}</span><span>{note}</span></div>'


ACCOUNTS = [("credit_card", BLUE, "Карта Алиф", "12 480 смн"), ("payments", GREEN, "Наличные", "1 350 смн"),
            ("savings", TEAL, "Копилка", "8 000 смн"), ("account_balance", PURPLE, "Эсхата", "35 259 смн")]


def accounts(on="Карта Алиф"):
    return '<div class="accs">' + "".join(
        f'<div class="{"on" if n == on else ""}"><div>{dot(a, c, 26)}<em>{n}</em></div><b>{v}</b></div>' for a, c, n, v in ACCOUNTS) + "</div>"


def card(*rows):
    return '<div class="card">' + "".join(rows) + "</div>"


def row(name, value="", toggle=None):
    right = f'<span class="sw {"on" if toggle else ""}"></span>' if toggle is not None else f'<span class="val">{value} {i("chevron_right", 18)}</span>'
    return f'<div class="row"><span>{name}</span>{right}</div>'


def field(label, value, hint=False):
    return f'<div class="field"><label>{label}</label><div class="{"hint" if hint else ""}">{value}</div></div>'


# Пять разделов

CATS = [("shopping_cart", GREEN, "Продукты"), ("restaurant", ORANGE, "Кафе"), ("home", BLUE, "Жильё"),
        ("directions_bus", PURPLE, "Транспорт"), ("directions_car", GOLD, "Авто"), ("favorite", RED, "Здоровье"),
        ("checkroom", PINK, "Одежда"), ("sports_esports", TEAL, "Досуг"), ("wifi", STEEL, "Связь")]


PICKED = [("shopping_cart", GREEN), ("restaurant", ORANGE)]
COLORS = (GREEN, ORANGE, BLUE, PURPLE, GOLD, RED, TEAL, PINK)


def colors(on=0):
    return '<div class="colors">' + "".join(f'<i style="background:{x}" class="{"on" if n == on else ""}"></i>' for n, x in enumerate(COLORS)) + "</div>"


def new_category():
    icons = ["pets", "redeem", "local_cafe", "fitness_center", "child_care", "local_gas_station",
             "content_cut", "park", "devices", "local_pharmacy", "build", "star"]
    grid = '<div class="icons">' + "".join(f'<span class="{"on" if n == 0 else ""}">{i(x, 22)}</span>' for n, x in enumerate(icons)) + "</div>"
    back = q("На что бюджет?", "Можно выбрать несколько") + tiles(CATS, ("Продукты", "Кафе"), new=True)
    sheet = (f'<div class="sheet"><u></u><div class="sheet-head"><span class="link">Отмена</span><b>Новая категория</b></div>'
             f'{field("Название", "Питомцы")}{grid}{colors(1)}<div class="big">Создать</div></div>')
    html = phone("нажал «+ Категория»", 1, 3, back, "Далее", first=True, title="Новый бюджет")
    html = html.replace("<b>Шаг 1 из 3</b>", "<b>Новая категория</b>")
    return html.replace('<div class="status">', '<div class="shade"></div>' + sheet + '<div class="status">', 1)


def budget():
    all_ = f'<div class="wide on">{dot("apps", BLUE, 32)}<b>Все расходы</b>{i("radio_button_unchecked", 20)}</div>'
    a = phone("что ограничиваем", 1, 3, q("На что бюджет?", "Можно выбрать несколько") + all_.replace("wide on", "wide") + tiles(CATS, ("Продукты", "Кафе"), new=True),
              "Далее", first=True, title="Новый бюджет")
    hint = f'<div class="tip">{i("lightbulb", 18)}<span>Обычно около 3 420 смн в месяц</span><b>Подставить</b></div>'
    b = phone("сколько и на какой срок", 2, 3,
              picked("Продукты, Кафе", PICKED) + seg(["Неделя", "Месяц", "Год", "Разовый"], 1) + amount("3 500", hint), "Далее", keys=True, title="Бюджет")
    c = phone("название уже заполнено", 3, 3,
              picked("3 500 смн", PICKED, "в месяц") + q("Готово, проверьте") + field("Название", "Еда и кафе") +
              card('<div class="row"><span>Предупредить с 80 %</span><span class="step">' + i("remove", 20) + i("add", 20) + "</span></div>",
                   row("Счета", "Все"), row("Метки", "Любые")) +
              colors(),
              "Сохранить", title="Бюджет")
    return a + new_category() + b + c


def planned():
    a = phone("тип и сумма, как в записи", 1, 4, seg(["Расход", "Доход", "Перевод"]) + amount("150"), "Далее", first=True, keys=True, title="Новый платёж")
    b = phone("категория", 2, 4, summary("150 смн") + q("Категория") + tiles(CATS, ("Связь",), new=True), "Далее", title="Расход")
    c = phone("с какого счёта", 3, 4, summary("150 смн", "wifi", STEEL, "Связь") + q("Откуда платим") + accounts(), "Далее", title="Расход")
    d = phone("когда и как часто", 4, 4,
              summary("150 смн", "wifi", STEEL, "Связь") + q("Как часто?") + chips(["Каждый месяц", "Неделя", "Год", "Один раз"], 0) +
              card(row("Первый платёж", "15 декабря")) + field("Название", "Интернет") +
              card(row("Записывать самому", toggle=False), row("Напоминать", toggle=True), row("Подробности")),
              "Сохранить", title="Расход")
    return a + b + c + d


def goal():
    goals = [("flight", BLUE, "Отпуск"), ("smartphone", PURPLE, "Телефон"), ("directions_car", GOLD, "Машина"),
             ("handyman", ORANGE, "Ремонт"), ("favorite", RED, "Свадьба"), ("shield", GREEN, "Подушка"),
             ("school", TEAL, "Учёба"), ("home", STEEL, "Жильё"), ("edit", PINK, "Своё")]
    a = phone("выбрал — название и значок готовы", 1, 3, q("На что копим?") + tiles(goals, ("Отпуск",)) + field("Название", "Отпуск"),
              "Далее", first=True, title="Новая цель")
    b = phone("сколько нужно", 2, 3, summary("Отпуск", "flight", BLUE) + q("Сколько нужно?") + amount("10 000", chips(["Уже есть сколько-то"])), "Далее", keys=True, title="Цель")
    c = phone("срок и сколько откладывать", 3, 3,
              summary("10 000 смн", "flight", BLUE, "Отпуск") + q("Когда нужны деньги?") + chips(["3 месяца", "6 месяцев", "Год", "Без срока"], 1) +
              card(row("Накопить к", "13 июня 2027")) +
              '<div class="result"><label>Откладывать в месяц</label><b>≈ 1 667 смн</b><span>10 000 смн за 6 месяцев</span></div>' +
              card(row("Цвет и заметка")),
              "Сохранить", title="Цель")
    return a + b + c


def debt():
    a = phone("кто кому и сколько", 1, 3, seg(["Я дал в долг", "Я взял в долг"]) + amount("500", color="var(--loan)"), "Далее", first=True, keys=True, title="Новый долг")
    b = phone("имя, прошлые — одним нажатием", 2, 3,
              summary("500 смн", note="дал в долг") + q("Кому дали?") + field("Имя", "Далер") + '<p class="sub">Раньше записывали</p>' +
              chips(["Далер", "Мадина", "Брат", "Фаррух"], 0), "Далее", title="Долг")
    c = phone("счёт и срок возврата", 3, 3,
              summary("500 смн", note="→ Далер") + q("С какого счёта?") + accounts("Наличные") +
              '<p class="sub">Вернуть до</p>' + chips(["Неделя", "Месяц", "Дата", "Без срока"], 1) +
              card(row("Дата долга", "Сегодня"), row("Заметка")),
              "Сохранить", title="Долг")
    return a + b + c


def loan():
    a = phone("сумма кредита", 1, 4, q("Сколько взяли?") + amount("12 000", color="var(--expense)"), "Далее", first=True, keys=True, title="Новый кредит")
    kinds = [("smartphone", PURPLE, "Телефон"), ("directions_car", GOLD, "Машина"), ("home", BLUE, "Ипотека"),
             ("shopping_bag", PINK, "Рассрочка"), ("payments", GREEN, "Наличными"), ("edit", STEEL, "Свой")]
    b = phone("на что и где", 2, 4, summary("12 000 смн") + q("Какой кредит?") + tiles(kinds, ("Телефон",)) +
              field("Название", "Кредит за телефон") + field("Банк (необязательно)", "Эсхата"), "Далее", title="Кредит")
    c = phone("ставка и срок — платёж виден сразу", 3, 4,
              summary("12 000 смн", "smartphone", PURPLE, "Телефон") + q("Ставка в год") + chips(["0 %", "18 %", "24 %", "28 %", "Своя"], 2) +
              q("Срок") + chips(["6 мес.", "12", "18", "24", "Свой"], 1) + seg(["Равные платежи", "Убывающие"]) +
              '<div class="result"><label>Платёж в месяц</label><b>≈ 1 134,72 смн</b><span>всего ≈ 13 617 · переплата ≈ 1 617</span></div>' +
              card(row("У банка другая сумма?", "Указать")),
              "Далее", title="Кредит")
    d = phone("даты и счёт", 4, 4,
              summary("1 134,72 смн", "smartphone", PURPLE, "в месяц · 12 мес.") + q("Откуда платить?") + accounts() +
              card(row("Получен", "Сегодня"), row("Первый платёж", "13 января")) +
              card(row("Зачислить сумму на счёт", toggle=False), row("Напоминать", toggle=True), row("Списывать самому", toggle=False)),
              "Сохранить", title="Кредит")
    return a + b + c + d


CSS = """
*{margin:0;padding:0;box-sizing:border-box}
@font-face{font-family:Manrope;src:url(%FONT%);font-weight:200 800}
body{--bg:#0C1117;--card:#171F29;--key:#222C39;--line:#232D3A;--ink:#F1F4F8;--mute:#8C97A8;--a:#6EA8FF;--btn:#2F6BC4;--loan:#C48A1E;--expense:#DC5845;
 font-family:Manrope,sans-serif;font-variant-numeric:tabular-nums;background:#05070A;color:var(--ink);padding:28px 28px 32px}
h1{font-size:24px;font-weight:800;margin-bottom:20px}
.row-of{display:flex;gap:24px}
figure{width:360px}figcaption{font-size:14px;color:var(--mute);font-weight:600;margin-bottom:10px}figcaption b{color:var(--ink);font-weight:800;margin-right:8px}
.phone{width:360px;height:780px;background:var(--bg);border:1px solid #2A3442;border-radius:40px;overflow:hidden;display:flex;flex-direction:column}
.status{display:flex;justify-content:space-between;padding:14px 24px 6px;font-size:13px}.status span{display:flex;gap:5px}
.head{display:flex;align-items:center;gap:14px;height:44px;padding:0 18px}.head b{font-size:19px;font-weight:800}.link{color:var(--a);font-size:14px;font-weight:700}
.bars{display:flex;gap:6px;padding:4px 16px 12px}.bars i{flex:1;height:4px;border-radius:2px;background:var(--line)}.bars i.on{background:var(--a)}
.body{flex:1;min-height:0;padding:0 16px;display:flex;flex-direction:column;gap:10px;overflow:hidden}
h3{font-size:19px;font-weight:800;padding:0 4px}.sub{font-size:12px;font-weight:700;color:var(--mute);padding:0 4px;margin-top:-4px}
.big{margin:8px 16px 16px;height:52px;flex:none;border-radius:22px;background:linear-gradient(90deg,var(--btn),#4C8BE4);display:grid;place-items:center;font-size:17px;font-weight:800;color:#fff}
.keys{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;padding:0 16px}.keys span{height:52px;border-radius:18px;background:var(--card);display:grid;place-items:center;font-size:23px;font-weight:600}
.amount{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px}.amount>div:first-child>b{font-size:54px;font-weight:800;letter-spacing:-.02em}.amount small{font-size:21px;color:var(--mute)}
.seg{display:flex;background:var(--card);border-radius:18px;padding:4px}.seg span{flex:1;text-align:center;padding:9px 2px;border-radius:14px;font-size:13px;font-weight:700;color:var(--mute)}.seg .on{background:#3A4757;color:var(--ink)}
.chips{display:flex;gap:6px;flex-wrap:wrap}.chips span{border:1px solid var(--line);border-radius:14px;padding:9px 13px;font-size:13px;font-weight:700}.chips .on{border-color:var(--a);color:var(--a);background:#6EA8FF29}
.sum{display:flex;align-items:center;gap:8px;background:var(--card);border-radius:18px;padding:10px 14px;min-height:46px}.sum b{flex:1;font-size:17px;font-weight:800}.sum span{font-size:13px;color:var(--mute);font-weight:600}
.tiles{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}.tiles>div{height:92px;background:var(--card);border:2px solid transparent;border-radius:22px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px}
.tiles em{font-style:normal;font-size:12px;font-weight:700}.tiles>.on,.accs>.on{border-color:var(--a);background:#6EA8FF29}
.wide{display:flex;align-items:center;gap:10px;background:var(--card);border-radius:18px;padding:11px 14px;color:var(--mute)}.wide b{flex:1;font-size:14px;color:var(--ink)}
.accs{display:grid;grid-template-columns:1fr 1fr;gap:9px}.accs>div{background:var(--card);border:2px solid transparent;border-radius:20px;padding:10px 12px}
.accs>div>div{display:flex;align-items:center;gap:8px;margin-bottom:6px}.accs em{font-style:normal;font-size:12.5px;font-weight:700;color:var(--mute)}.accs b{font-size:16px;font-weight:800}
.card{background:var(--card);border-radius:22px;padding:2px 14px;flex:none}.row{display:flex;justify-content:space-between;align-items:center;min-height:43px;font-size:14px;font-weight:600}
.val{display:flex;align-items:center;color:var(--mute)}.step{display:flex;gap:26px;color:var(--a)}
.sw{width:42px;height:25px;border-radius:13px;background:var(--line);position:relative}.sw:after{content:"";position:absolute;width:17px;height:17px;border-radius:50%;background:var(--mute);left:4px;top:4px}
.sw.on{background:var(--a)}.sw.on:after{background:#fff;left:21px}
.field{position:relative;border:1px solid var(--line);border-radius:16px;padding:13px 14px;flex:none;margin-top:4px}.field label{position:absolute;top:-8px;left:12px;background:var(--bg);padding:0 5px;font-size:11px;font-weight:700;color:var(--mute)}.field div{font-size:15px;font-weight:600}
.tip{display:flex;align-items:center;gap:8px;font-size:12px;color:var(--mute);font-weight:600}.tip b{color:var(--a)}
.result{background:#6EA8FF1F;border-radius:22px;padding:14px 16px;text-align:center}.result label{display:block;font-size:12px;font-weight:700;color:var(--mute)}.result b{display:block;font-size:28px;font-weight:800;color:var(--a)}.result span{font-size:12px;font-weight:600;color:var(--mute)}
.colors{display:flex;justify-content:space-between;padding:4px 6px}.colors i{width:30px;height:30px;border-radius:50%}.colors i.on{outline:3px solid var(--ink);outline-offset:2px}
.dot{border-radius:50%;display:grid;place-items:center;flex:none}
.phone{position:relative}.tiles>.new{border:2px dashed var(--line)}.tiles>.new em{color:var(--a)}
.sum .dot .mi{color:inherit}.stack{display:flex}.stack .dot{margin-left:-6px;box-shadow:0 0 0 2px var(--card)}
.shade{position:absolute;inset:0;background:#000a;z-index:1}
.sheet{position:absolute;left:0;right:0;bottom:0;z-index:2;background:var(--bg);border-top:1px solid var(--line);border-radius:30px 30px 0 0;padding:10px 16px 0;display:flex;flex-direction:column;gap:14px}
.sheet u{width:36px;height:4px;border-radius:2px;background:var(--mute);margin:0 auto}.sheet-head{display:flex;align-items:center;gap:16px;padding:0 4px}.sheet-head b{font-size:18px}.sheet .big{margin:4px 0 16px}
.icons{display:grid;grid-template-columns:repeat(6,1fr);gap:8px}.icons span{height:46px;border-radius:14px;background:var(--card);display:grid;place-items:center;border:2px solid transparent}.icons .on{border-color:var(--a);color:var(--a)}
.mi{font-family:'Material Icons Round';line-height:1;display:inline-block;white-space:nowrap;font-weight:400;font-feature-settings:'liga'}
""".replace("%FONT%", FONT)

HEAD = '<meta charset="utf-8"><link href="https://fonts.googleapis.com/icon?family=Material+Icons+Round" rel="stylesheet">'

SHEETS = (("1-budget", "Новый бюджет", budget, 4), ("2-platezh", "Новый плановый платёж", planned, 4), ("3-cel", "Новая цель", goal, 3),
          ("4-dolg", "Новый долг", debt, 3), ("5-kredit", "Новый кредит", loan, 4))

for name, title, body, count in SHEETS:
    page = OUT / f"{name}.html"
    page.write_text(f'<!doctype html>{HEAD}<style>{CSS}</style><body><h1>{title} по шагам · 1.8</h1><div class="row-of">{body()}</div>', encoding="utf-8")
    width = 56 + count * 360 + (count - 1) * 24
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", "--virtual-time-budget=8000",
                    "--allow-file-access-from-files", f"--window-size={width},910", f"--screenshot={OUT / (name + '.png')}", page.as_uri()],
                   check=True, capture_output=True)
    print(name)
