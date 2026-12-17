#!/usr/bin/env python3
"""Макеты 1.9: как приложение выглядит после всех улучшений (основа «Изумруд»). Только картинки, код приложения не трогает.

Запуск: python3 mockups.py  ->  1-glavnaya.png … 7-vitrina.png
"""
import pathlib, subprocess

OUT = pathlib.Path(__file__).parent
FONT = (OUT / "../../app/src/main/res/font/manrope.ttf").resolve().as_uri()
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

GREEN, ORANGE, BLUE, PURPLE, GOLD, RED, TEAL, PINK, STEEL = (
    "#3E9A6B", "#E08A45", "#4C8DE8", "#9A78D9", "#D1A12E", "#E5604E", "#2FB5B0", "#D96B93", "#7C93AC")


def i(name, size=20, color=""):
    c = f"color:{color};" if color else ""
    return f'<span class="mi" style="font-size:{size}px;{c}">{name}</span>'


def dot(icon, color, size=40):
    return f'<span class="dot" style="width:{size}px;height:{size}px;color:{color};background:{color}22">{i(icon, int(size*.52))}</span>'


def phone(body, nav=None, theme="dark", title=None, extra=""):
    status = f'<div class="status"><b>9:41</b><span>{i("signal_cellular_alt", 15)}{i("wifi", 15)}{i("battery_full", 15)}</span></div>'
    bar = ""
    if nav is not None:
        items = [("home", "Главная"), ("receipt_long", "Записи"), None, ("pie_chart", "Статистика"), ("event", "Планы")]
        cells = ""
        for n, it in enumerate(items):
            if it is None:
                cells += f'<span class="fab">{i("add", 30)}</span>'
            else:
                cells += f'<span class="{"on" if nav == n else ""}">{i(it[0], 24)}<em>{it[1]}</em></span>'
        bar = f'<div class="nav">{cells}</div>'
    return f'<div class="phone {theme}">{status}<div class="screen">{body}</div>{bar}{extra}</div>'


def figure(caption, html):
    return f'<figure><figcaption>{caption}</figcaption>{html}</figure>'


def chart(w=360, h=120):
    # факт до «сегодня», потом прогноз пунктиром
    pts = [(0, 22), (60, 22), (120, 24), (150, 38), (215, 40), (230, 52)]
    d = "M" + " L".join(f"{x*w/360:.0f},{y*h/120:.0f}" for x, y in pts)
    fut = "M230,52 C270,62 320,72 360,80"
    return (f'<svg viewBox="0 0 360 120" width="{w}" height="{h}"><defs><linearGradient id="g" x1="0" y1="0" x2="0" y2="1">'
            f'<stop offset="0" stop-color="var(--a)" stop-opacity=".30"/><stop offset="1" stop-color="var(--a)" stop-opacity="0"/></linearGradient></defs>'
            f'<path d="{d} L230,120 L0,120 Z" fill="url(#g)"/><path d="{d}" fill="none" stroke="var(--a)" stroke-width="2.5"/>'
            f'<path d="{fut}" fill="none" stroke="var(--a)" stroke-width="2" stroke-dasharray="3 5" opacity=".7"/><circle cx="230" cy="52" r="5" fill="var(--a)"/></svg>')


def acc_row(icon, color, name, value, hidden=False):
    return f'<div class="line">{dot(icon, color, 40)}<b>{name}</b><span class="num">{value}</span></div>'


def rec_row(icon, color, name, sub, value, time="", income=False):
    cls = "inc" if income else ""
    return (f'<div class="line">{dot(icon, color, 40)}<div class="two"><b>{name}</b><em>{sub}</em></div>'
            f'<div class="right"><span class="num {cls}">{value}</span><em>{time}</em></div></div>')


# Экраны

def home(theme):
    body = (
        f'<div class="top"><span class="date">Чт, 17 декабря</span><span class="icons">{i("visibility", 22)}{i("notifications", 22)}{i("settings", 22)}</span></div>'
        '<div class="lbl">Общий баланс</div>'
        '<div class="display">52 807<small>,31 смн</small></div>'
        f'<div class="delta">{i("south_east", 16)} 7,5 % с начала месяца</div>'
        f'<div class="chart">{chart()}<div class="axis"><span>1 дек.</span><span class="a">сегодня</span><span>31 дек.</span></div></div>'
        '<div class="twin"><div><span class="lbl">К концу месяца</span><b>≈ 37 989</b></div>'
        '<div class="hero"><span class="lbl">Можно отложить</span><b>≈ 6 629</b></div></div>'
        '<div class="sect"><h4>Счета</h4><span class="link">+ Счёт</span></div>'
        '<div class="list">'
        + acc_row("payments", GREEN, "Наличные", "7 314,40") + acc_row("credit_card", BLUE, "Карта Алиф", "11 511,16")
        + acc_row("savings", PINK, "Сбережения", "21 420") + acc_row("attach_money", GOLD, "Доллары", "925,69 $")
        + acc_row("credit_card", PINK, "Карта в рублях", "20 212 ₽") +
        '</div>')
    return phone(body, nav=0, theme=theme)


def records(theme):
    body = (
        f'<div class="title">Записи<span class="icons">{i("calendar_month", 22)}{i("tune", 22)}</span></div>'
        f'<div class="search">{i("search", 20)}<span>Поиск по записям</span></div>'
        f'<div class="month">{i("chevron_left", 22)}<b>Декабрь 2026 {i("arrow_drop_down", 18)}</b>{i("chevron_right", 22, "var(--mute2)")}</div>'
        '<div class="tri"><div><span class="lbl">Доходы</span><b class="num inc">0</b></div><div><span class="lbl">Расходы</span><b class="num exp">4 282,14</b></div>'
        '<div class="r"><span class="lbl">Итого</span><b class="num">−4 282,14</b></div></div>'
        '<div class="day"><span>Сегодня</span><span class="num">−13 смн</span></div><div class="list">'
        + rec_row("shopping_cart", GREEN, "Продукты", "Наличные", "−1", "15:04") + rec_row("wifi", TEAL, "Связь и интернет", "Наличные · Интернет", "−12", "15:03") +
        '</div><div class="day"><span>Вчера</span><span class="num">−2 169,14 смн</span></div><div class="list">'
        + rec_row("percent", GOLD, "Платёж по кредиту", "Карта Алиф · Автокредит · Эсхата", "−2 169,14", "10:00") +
        '</div><div class="day"><span>вс, 13 декабря</span><span class="num">−2 100 смн</span></div><div class="list">'
        + rec_row("swap_horiz", STEEL, "Долг: Брат", "Наличные · Дал в долг", "−2 100", "21:55") +
        '</div>')
    return phone(body, nav=1, theme=theme)


def stats(theme):
    segs = [(40, GREEN), (22, STEEL), (16, RED), (12, ORANGE), (6, BLUE), (4, "var(--line)")]
    bar = '<div class="seg">' + "".join(f'<i style="flex:{w};background:{c}"></i>' for w, c in segs) + "</div>"
    body = (
        f'<div class="title">Статистика<span class="icons">{i("account_balance_wallet", 22)}</span></div>'
        '<div class="tabs"><span>Баланс</span><span class="on">Расходы</span><span>Обзор</span><span>Отчёт</span></div>'
        f'<div class="month">{i("chevron_left", 22)}<b>Декабрь 2026 {i("arrow_drop_down", 18)}</b>{i("chevron_right", 22, "var(--mute2)")}</div>'
        '<div class="lbl">Потрачено за месяц</div><div class="display m">4 282<small>,14 смн</small></div>'
        f'<div class="delta good">{i("south_east", 16)} на 18,2 % меньше, чем в ноябре</div>{bar}'
        '<div class="pills"><span class="on">Расходы</span><span>Доходы</span></div><div class="list">'
        '<div class="line">' + dot("shopping_cart", GREEN) + '<div class="two"><b>Продукты</b><em>41 % расходов</em></div><span class="num">1 760</span></div>'
        '<div class="line">' + dot("swap_horiz", STEEL) + '<div class="two"><b>Долги и займы</b><em>26 % расходов</em></div><span class="num">1 100</span></div>'
        '<div class="line">' + dot("shopping_bag", RED) + '<div class="two"><b>Покупки</b><em>13 % расходов</em></div><span class="num">560</span></div>'
        '<div class="line">' + dot("restaurant", ORANGE) + '<div class="two"><b>Кафе и рестораны</b><em>11 % расходов</em></div><span class="num">470</span></div>'
        '<div class="line">' + dot("home", BLUE) + '<div class="two"><b>Жильё</b><em>7 % расходов</em></div><span class="num">300</span></div></div>')
    return phone(body, nav=3, theme=theme)


def plans(theme):
    grid = ('<div class="five">' + "".join(f'<div>{i(ic, 24, "var(--a)")}<b>{n}</b><em>{v}</em></div>' for ic, n, v in (
        ("speed", "Бюджеты", "1 из 7"), ("event_repeat", "Платежи", "4"), ("flag", "Цели", "15 100"), ("swap_horiz", "Долги", "3"), ("percent", "Кредиты", "49 917"))) + "</div>")
    pay = ('<div class="list">' + "".join(
        f'<div class="line"><div class="cal"><b>{d}</b><em>дек</em></div><div class="two"><b>{n}</b><em>{w}</em></div><span class="num">{v}</span></div>'
        for d, n, w, v in (("20", "Аренда квартиры", "через 3 дня", "2 500"), ("22", "Кружок по рисованию", "через 5 дней", "80"), ("25", "Налог на имущество", "через 8 дней", "450"))) + "</div>")
    def bud(n, right, w, col, over=False):
        return (f'<div class="bud"><div><b>{n}</b><span class="{"over" if over else ""}">{right}</span></div><div class="track"><i style="width:{w}%;background:{col}"></i></div></div>')
    body = (f'<div class="title">Планы<span class="icons">{i("view_list", 22)}{i("settings", 22)}</span></div>' + grid +
            '<div class="sect"><h4>Ближайшие платежи</h4><span class="link">Все</span></div>' + pay +
            '<div class="sect"><h4>Бюджеты сейчас</h4><span class="link">Все</span></div><div class="list pad">' +
            bud("Одежда на год", "перерасход 498", 100, "var(--exp)", True) + bud("Еда и кафе", "осталось 1 069", 68, "var(--a)") + bud("Кофе на неделю", "осталось 90", 4, "var(--a)") + "</div>")
    return phone(body, nav=4, theme=theme)


def welcome():
    body = ('<div class="wel"><div class="logo">' + i("account_balance_wallet", 44) + '</div><h2>Hamyon</h2>'
            '<p>Деньги под контролем.<br>Без рекламы и чужих серверов.</p>'
            '<div class="feat">' + "".join(f'<div>{i(ic, 22, "var(--a)")}<span>{t}</span></div>' for ic, t in (
                ("bolt", "Запись за три касания"), ("savings", "Видно, сколько можно отложить"), ("lock", "Данные только у вас"))) +
            '</div></div><div class="big" style="margin:8px 20px">Начать</div><div class="alt">У меня уже есть копия</div>')
    return phone(body, theme="dark")


def paywall():
    body = (f'<div class="title">Hamyon Plus<span class="icons">{i("close", 22)}</span></div>'
            '<p class="lead">Всё, что делает учёт удобнее. Оплата через Google Play, отмена в любой момент.</p>'
            '<div class="bento">' + "".join(f'<div>{i(ic, 26, "var(--a)")}<b>{t}</b><em>{s}</em></div>' for ic, t, s in (
                ("account_tree", "Подкатегории", "в записях и платежах"), ("palette", "Темы и сезоны", "чёрная тема, фоны"),
                ("photo_camera", "Фото чеков", "больше места"), ("insights", "Обзор и отчёты", "графики по месяцам"),
                ("search", "Поиск по сумме", "найти любую запись"), ("psychology", "Умный бюджет", "советы по тратам"))) + '</div>'
            '<div class="plans"><div class="on"><b>Год</b><span>1 190 смн</span><em>выгоднее месяца</em></div><div><b>Месяц</b><span>119 смн</span><em>&nbsp;</em></div></div>'
            '<div class="big">Оформить Plus</div><div class="alt">Восстановить покупку · Условия</div>')
    return phone(body, theme="dark")


def system():
    scale = (("Баланс на главной", "Display", "48 sp / 800", "52 807"), ("Крупное число", "Number", "36 sp / 800", "6 629"),
             ("Заголовок экрана", "Screen", "26 sp / 800", "Записи"), ("Значение в карточке", "Title", "21 sp / 800", "3 500 смн"),
             ("Раздел", "Heading", "18 sp / 800", "Платежи"), ("Строка списка", "Body", "15 sp / 600", "Продукты"),
             ("Подписи", "Label", "12.5 sp / 600", "Наличные · 15:04"), ("Мелкая подпись", "Caption", "11 sp / 600", "через 3 дня"))
    sc = "".join(f'<div class="ts"><span>{a}<em>{b} · {c}</em></span><b style="font-size:{c.split()[0]}px;font-weight:{c.split("/")[1].strip()}">{d}</b></div>' for a, b, c, d in scale)
    rad = "".join(f'<div class="rd"><i style="border-radius:{r}px"></i><b>{n}</b><em>{r} dp · {u}</em></div>' for n, r, u in (
        ("Малый", 12, "поля, чипы, кнопки в строке"), ("Средний", 20, "плитки, карточки списков"), ("Крупный", 28, "шторки, большие кнопки")))
    dlg = ('<div class="sheetdemo"><u></u><div class="h"><span class="link">Отмена</span><b>Выйти без сохранения?</b></div>'
           '<div class="danger">Не сохранять</div></div>')
    one = f'<div class="specs"><h3>Шкала шрифтов</h3>{sc}</div>'
    two = (f'<div class="specs"><h3>Радиусы</h3><div class="rds">{rad}</div><h3 style="margin-top:22px">Одна шторка вместо трёх окон</h3>'
           '<p class="lead">Подтверждения, сообщения и выбор — одна нижняя шторка. Пояснение только там, где без него теряют данные.</p>' + dlg + '</div>')
    return one, two


CSS = """
*{margin:0;padding:0;box-sizing:border-box}
@font-face{font-family:Manrope;src:url(%FONT%);font-weight:200 800}
body{font-family:Manrope,sans-serif;font-variant-numeric:tabular-nums;background:#050807;color:#F2F6F4;padding:30px 30px 36px}
h1{font-size:24px;font-weight:800;margin-bottom:4px}.note{color:#8A978F;font-size:14px;font-weight:600;margin-bottom:22px}
.row-of{display:flex;gap:26px;align-items:flex-start}
figure{width:360px}figcaption{font-size:14px;color:#8A978F;font-weight:600;margin-bottom:10px}
.phone{--r-s:12px;--r-m:18px;--r-l:28px;width:360px;height:780px;border-radius:42px;overflow:hidden;position:relative;display:flex;flex-direction:column;border:1px solid var(--line)}
.dark{--bg:#080B0A;--card:#111715;--line:#1E2723;--ink:#F2F6F4;--mute:#8A978F;--mute2:#4A554F;--a:#3DE6A8;--on-a:#04140D;--exp:#EE6A57;--inc:#3DE6A8;background:var(--bg);color:var(--ink)}
.light{--bg:#F4F6F3;--card:#FFFFFF;--line:#E4E8E4;--ink:#0F1512;--mute:#6B7770;--mute2:#B5BEB8;--a:#0E9F6E;--on-a:#FFFFFF;--exp:#D2493A;--inc:#0E9F6E;background:var(--bg);color:var(--ink)}
.status{display:flex;justify-content:space-between;padding:14px 26px 6px;font-size:13px;flex:none}.status span{display:flex;gap:5px}
.screen{flex:1;min-height:0;overflow:hidden;padding:4px 20px 0;display:flex;flex-direction:column}
.top{display:flex;justify-content:space-between;align-items:center;margin:6px 0 14px}.date{font-size:13px;color:var(--mute);font-weight:600}.icons{display:flex;gap:16px;color:var(--ink)}
.lbl{font-size:13px;font-weight:600;color:var(--mute)}
.display{font-size:52px;font-weight:800;letter-spacing:-.03em;line-height:1.05;margin-top:2px}.display small{font-size:24px;color:var(--mute);font-weight:700;letter-spacing:0}.display.m{font-size:44px}
.delta{display:flex;align-items:center;gap:4px;font-size:13px;font-weight:700;color:var(--exp);margin:6px 0 8px}.delta.good{color:var(--inc)}
.chart{margin:0 -20px}.axis{display:flex;justify-content:space-between;padding:2px 20px 0;font-size:11px;color:var(--mute);font-weight:600}.axis .a{color:var(--a)}
.twin{display:grid;grid-template-columns:1fr 1fr;border-top:1px solid var(--line);border-bottom:1px solid var(--line);margin:12px 0 8px}
.twin>div{padding:12px 0}.twin>div+div{padding-left:16px;border-left:1px solid var(--line)}.twin b{display:block;font-size:22px;font-weight:800;margin-top:2px}.twin .hero b{color:var(--a);font-size:26px}
.sect{display:flex;justify-content:space-between;align-items:baseline;margin:12px 0 4px}.sect h4{font-size:19px;font-weight:800}.link{font-size:14px;font-weight:700;color:var(--a)}
.list{display:flex;flex-direction:column}.list.pad{background:var(--card);border-radius:var(--r-m);padding:6px 16px}
.line{display:flex;align-items:center;gap:12px;min-height:56px;border-bottom:1px solid var(--line)}.list .line:last-child{border-bottom:none}
.line>b{flex:1;font-size:15px;font-weight:700}.two{flex:1;display:flex;flex-direction:column;gap:2px;min-width:0}.two b{font-size:15px;font-weight:700}.two em,.right em{font-style:normal;font-size:12px;color:var(--mute);font-weight:600;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.num{font-size:15px;font-weight:800}.num.inc{color:var(--inc)}.num.exp{color:var(--exp)}.right{display:flex;flex-direction:column;align-items:flex-end;gap:2px}
.dot{border-radius:50%;display:grid;place-items:center;flex:none}
.title{display:flex;justify-content:space-between;align-items:center;font-size:28px;font-weight:800;margin:6px 0 12px}.title .icons{font-size:0}
.search{display:flex;align-items:center;gap:10px;height:46px;border:1px solid var(--line);border-radius:var(--r-s);padding:0 14px;color:var(--mute);font-size:14px;font-weight:600;margin-bottom:6px}
.month{display:flex;justify-content:space-between;align-items:center;padding:6px 0}.month b{display:flex;align-items:center;font-size:15px;background:var(--card);padding:6px 12px;border-radius:var(--r-s)}
.tri{display:grid;grid-template-columns:1fr 1fr 1.3fr;gap:8px;background:var(--card);border-radius:var(--r-m);padding:12px 14px;margin:4px 0 4px}.tri b{display:block;font-size:16px;font-weight:800;margin-top:2px}.tri .r{text-align:right}
.day{display:flex;justify-content:space-between;font-size:13px;font-weight:700;color:var(--mute);margin:12px 0 2px}.day .num{font-size:13px;color:var(--ink)}
.tabs{display:flex;gap:18px;border-bottom:1px solid var(--line);margin-bottom:6px}.tabs span{padding:8px 0;font-size:14px;font-weight:700;color:var(--mute)}.tabs .on{color:var(--ink);border-bottom:2px solid var(--a);margin-bottom:-1px}
.seg{display:flex;gap:3px;height:10px;margin:8px 0 12px}.seg i{border-radius:5px}
.pills{display:flex;gap:6px;margin:4px 0}.pills span{padding:8px 16px;border-radius:20px;font-size:14px;font-weight:700;color:var(--mute)}.pills .on{background:var(--ink);color:var(--bg)}
.five{display:grid;grid-template-columns:repeat(5,1fr);gap:6px;margin-bottom:6px}.five>div{background:var(--card);border-radius:var(--r-m);padding:10px 2px;display:flex;flex-direction:column;align-items:center;gap:3px;text-align:center}
.five b{font-size:11px;font-weight:700}.five em{font-style:normal;font-size:10.5px;color:var(--mute);font-weight:600}
.cal{width:42px;height:46px;border-radius:var(--r-s);background:var(--card);display:flex;flex-direction:column;align-items:center;justify-content:center}.cal b{font-size:17px;font-weight:800;line-height:1}.cal em{font-style:normal;font-size:10px;color:var(--mute);font-weight:700}
.bud{padding:9px 0}.bud>div:first-child{display:flex;justify-content:space-between;font-size:14px;font-weight:700;margin-bottom:7px}.bud span{font-size:12px;color:var(--mute)}.bud .over{color:var(--exp)}
.track{height:8px;border-radius:4px;background:var(--line);overflow:hidden}.track i{display:block;height:100%;border-radius:4px}
.nav{position:absolute;left:12px;right:12px;bottom:14px;height:66px;border-radius:33px;background:var(--card);border:1px solid var(--line);display:grid;grid-template-columns:1fr 1fr 78px 1fr 1fr;align-items:center;box-shadow:0 8px 24px #0006}
.nav span{display:flex;flex-direction:column;align-items:center;gap:1px;color:var(--mute)}.nav span.on{color:var(--a)}.nav em{font-style:normal;font-size:10.5px;font-weight:700}
.nav .fab span{color:inherit}.nav .fab{width:58px;height:58px;border-radius:50%;background:var(--a);color:var(--on-a);justify-content:center;margin:0 auto;box-shadow:0 6px 18px #3DE6A855}
.wel{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:16px;text-align:center}.logo{width:92px;height:92px;border-radius:30px;background:var(--a);color:var(--on-a);display:grid;place-items:center}
.wel h2{font-size:34px;font-weight:800}.wel p{font-size:16px;color:var(--mute);font-weight:600;line-height:1.45}.feat{display:flex;flex-direction:column;gap:12px;margin-top:10px;text-align:left}.feat div{display:flex;gap:12px;align-items:center;font-size:15px;font-weight:700}
.big{margin:8px 0 8px;white-space:nowrap;height:54px;flex:none;border-radius:var(--r-l);background:var(--a);color:var(--on-a);display:grid;place-items:center;font-size:17px;font-weight:800}
.alt{text-align:center;color:var(--mute);font-size:14px;font-weight:700;padding:6px 0 22px}
.lead{font-size:14px;color:var(--mute);font-weight:600;line-height:1.45;margin-bottom:10px}
.bento{display:grid;grid-template-columns:1fr 1fr;gap:8px}.bento div{background:var(--card);border-radius:var(--r-m);padding:14px;display:flex;flex-direction:column;gap:3px}.bento b{font-size:14px;font-weight:800;margin-top:6px}.bento em{font-style:normal;font-size:12px;color:var(--mute);font-weight:600}
.plans{display:grid;grid-template-columns:1.4fr 1fr;gap:8px;margin:12px 0 0}.plans div{border:1.5px solid var(--line);border-radius:var(--r-m);padding:12px 14px;display:flex;flex-direction:column;gap:2px}.plans .on{border-color:var(--a);background:#3DE6A81A}
.plans b{font-size:14px}.plans span{font-size:20px;font-weight:800}.plans em{font-style:normal;font-size:11px;color:var(--mute);font-weight:600}
.specs{width:360px;background:#0E1311;border-radius:28px;padding:22px}.specs h3{font-size:16px;font-weight:800;margin-bottom:12px;color:#3DE6A8}
.ts{display:flex;justify-content:space-between;align-items:baseline;gap:10px;padding:9px 0;border-bottom:1px solid #1E2723}.ts span{font-size:12.5px;color:#8A978F;font-weight:600;display:flex;flex-direction:column}.ts em{font-style:normal;color:#5F6C65}
.rds{display:flex;gap:10px}.rd{flex:1;text-align:center}.rd i{display:block;height:64px;background:#1A231F;border:1.5px solid #3DE6A8;margin-bottom:8px}.rd b{display:block;font-size:13px}.rd em{font-style:normal;font-size:10.5px;color:#8A978F;font-weight:600}
.sheetdemo{background:#080B0A;border:1px solid #1E2723;border-radius:28px 28px 0 0;padding:10px 16px 18px;display:flex;flex-direction:column;gap:14px}.sheetdemo u{width:36px;height:4px;background:#4A554F;border-radius:2px;margin:0 auto}
.sheetdemo .h{display:flex;gap:16px;align-items:center}.sheetdemo .h b{font-size:17px}.danger{height:52px;border-radius:28px;background:#E5604E;display:grid;place-items:center;font-weight:800;color:#fff}
.store{width:360px}.store .cap{height:120px;display:flex;flex-direction:column;justify-content:center;gap:6px;padding:0 6px}.store .cap b{font-size:25px;font-weight:800;line-height:1.1}.store .cap em{font-style:normal;color:#8A978F;font-weight:600;font-size:14px}
.mi{font-family:'Material Icons Round';line-height:1;display:inline-block;white-space:nowrap;font-weight:400;font-feature-settings:'liga'}
""".replace("%FONT%", FONT)

HEAD = '<meta charset="utf-8"><link href="https://fonts.googleapis.com/icon?family=Material+Icons+Round" rel="stylesheet">'


def store(headline, sub, ph):
    return f'<div class="store"><div class="cap"><b>{headline}</b><em>{sub}</em></div>{ph}</div>'


SHEETS = (
    ("1-glavnaya", "Главная", "Тёмная и светлая. «Можно отложить» — главное число, «+ Счёт» тихой ссылкой, счета строками, а не коробками.",
     [("Тёмная", home("dark")), ("Светлая", home("light"))]),
    ("2-zapisi", "Записи", "Короткий поиск, цвет и название категории, у платежа по кредиту своя подпись, итоги по дням.",
     [("Тёмная", records("dark")), ("Светлая", records("light"))]),
    ("3-statistika-plany", "Статистика и Планы", "Одна полоса долей и строки категорий; планы — ближайшее и бюджеты без лишних рамок.",
     [("Статистика", stats("dark")), ("Планы", plans("dark")), ("Планы · светлая", plans("light"))]),
    ("4-nachalo-plus", "Начало и Plus", "Приветствие с тремя обещаниями и экран оплаты: что входит и год рядом с месяцем. Цены на макете условные, настоящие берутся из Google Play.",
     [("Приветствие", welcome()), ("Hamyon Plus", paywall())]),
    ("5-sistema", "Основа", "Восемь стилей текста, три радиуса, одна шторка для подтверждений. Всё остальное строится из них.",
     [("Шрифты", system()[0]), ("Радиусы и шторка", system()[1])]),
    ("6-vitrina", "Витрина Google Play", "Четыре кадра: одно обещание на кадр, крупный заголовок над телефоном.",
     [("", store("Сколько можно отложить — сразу", "Баланс, прогноз и свободные деньги месяца", home("dark"))),
      ("", store("Запись за три касания", "Сумма, категория, счёт — и готово", phone(
          '<div style="flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px"><div class="display">245<small> смн</small></div></div>'
          '<div style="display:grid;grid-template-columns:repeat(3,1fr);gap:8px;padding-bottom:12px">' + "".join(
              f'<div style="height:56px;border-radius:18px;background:var(--card);display:grid;place-items:center;font-size:22px;font-weight:700">{k}</div>' for k in "123456789,0⌫") + '</div><div class="big" style="margin:0 0 20px">Далее · категория</div>', theme="dark"))),
      ("", store("Планы без хлопот", "Бюджеты, платежи, цели, долги и кредиты", plans("dark"))),
      ("", store("Данные только у вас", "Без рекламы. Копия — на вашем Google Диске", welcome()))]),
)

for name, title, note, shots in SHEETS:
    figs = "".join(f"<div>{figure(c, h)}</div>" if c else h for c, h in shots)
    page = OUT / f"{name}.html"
    page.write_text(f'<!doctype html>{HEAD}<style>{CSS}</style><body><h1>{title} · 1.9</h1><p class="note">{note}</p><div class="row-of">{figs}</div>', encoding="utf-8")
    count = len(shots)
    width = 60 + count * 360 + (count - 1) * 26
    height = 1000 if name == "5-sistema" else (1130 if name == "6-vitrina" else 960)
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", "--virtual-time-budget=10000",
                    "--allow-file-access-from-files", f"--window-size={width},{height}", f"--screenshot={OUT / (name + '.png')}", page.as_uri()],
                   check=True, capture_output=True)
    print(name)
