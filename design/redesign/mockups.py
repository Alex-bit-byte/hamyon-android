#!/usr/bin/env python3
"""Макеты редизайна: только картинки, код приложения не трогает.

Содержимое каждого экрана повторяет настоящее приложение (снято с эмулятора на тестовых данных): меняется только вид.
Значки те же, что в приложении: Material Icons Rounded.
"""
import pathlib

OUT = pathlib.Path(__file__).parent
DARK = False

GREEN, BLUE, RED, GOLD, PINK, OLIVE, VIOLET, ORANGE, SLATE, TEAL, GRAY, BROWN = (
    "#3E9A6B", "#3B7DD8", "#D9604E", "#C48A1E", "#CE5C86", "#6E9B2F", "#8A66C9", "#CD7B35", "#5F7F9C", "#2FA3A0", "#8A8A99", "#9A6544")


def mi(name, size=22, color=""):
    c = f"color:{color};" if color else ""
    return f'<span class="mi" style="font-size:{size}px;{c}">{name}</span>'


def badge(name, color, size=40):
    return f'<span class="badge" style="width:{size}px;height:{size}px;background:{color}24;color:{color}">{mi(name, int(size * .55))}</span>'


def brand(size, extra=""):
    folder = "drawable-night-nodpi" if DARK else "drawable-nodpi"
    return (f'<img src="../../app/src/main/res/{folder}/brand_icon.png" style="width:{size}px;height:{size}px;'
            f'border-radius:{size * .225:.0f}px;position:relative;box-shadow:0 18px 36px -14px rgba(0,0,0,.35);{extra}">')


def status():
    return ('<div class="status"><b>9:41</b><span class="sig"><i style="height:5px"></i><i style="height:7px"></i>'
            '<i style="height:9px"></i><i style="height:11px"></i><em></em></span></div>')


def head(title, actions=(), back=False, text=""):
    left = f'<span class="round">{mi("arrow_back", 20)}</span>' if back else ""
    acts = f'<div class="actpill">{"".join(mi(a, 21) for a in actions)}</div>' if actions else ""
    if text:
        acts = f'<span class="textbtn">{text}</span>'
    return f'<div class="head{" sm" if back else ""}">{left}<div class="ttl"><h1>{title}</h1></div>{acts}</div>'


def tabs(active, fab=True):
    items = [("home", "Главная"), ("receipt_long", "Записи"), ("pie_chart", "Статистика"), ("calendar_month", "Планы")]
    inner = "".join(f'<div class="tab{" on" if i == active else ""}">{mi(n, 23)}<span>{t}</span></div>' for i, (n, t) in enumerate(items))
    plus = f'<div class="fab">{mi("add", 30, "#fff")}</div>' if fab else ""
    return f'<div class="fade"></div><div class="bar"><div class="pill">{inner}</div>{plus}</div>'


def seg(items, on=0):
    return '<div class="seg">' + "".join(f'<span class="{"on" if i == on else ""}">{t}</span>' for i, t in enumerate(items)) + "</div>"


def card(body, cls=""):
    return f'<div class="card {cls}">{body}</div>'


def sect(title, link=""):
    return f'<div class="sect"><b>{title}</b><span>{link}</span></div>'


def title_row(title, link="Все"):
    return f'<div class="trow"><b>{title}</b><span>{link}</span></div>'


def row(icon, color, title, sub="", right="", rsub="", cls="", tag=""):
    r = f'<div class="r"><b class="{cls}">{right}</b><small>{rsub}</small></div>' if right or rsub else ""
    s = f'<small>{sub}</small>' if sub else ""
    t = f'<span class="tag">{tag}</span>' if tag else ""
    return f'<div class="row">{badge(icon, color)}<div class="m"><b>{title}</b>{s}{t}</div>{r}</div>'


def kv(k, v, cls=""):
    return f'<div class="kv"><span>{k}</span><b class="{cls}">{v}</b></div>'


def bar(pct, color="var(--a)"):
    return f'<div class="prog"><i style="width:{max(pct, 0)}%;background:{color}"></i></div>'


def change(text, good):
    return f'<span class="chg {"good" if good else "bad"}">{text}</span>'


def money_hero(label, value, badge_html="", cls=""):
    return f'<div class="hrow"><div><small>{label}</small><div class="mid {cls}">{value}</div></div>{badge_html}</div>'


def month(name, prev=True, nxt=True):
    return (f'<div class="month">{mi("chevron_left", 22)}<b>{name} {mi("arrow_drop_down", 18)}</b>'
            f'<span style="opacity:{1 if nxt else .3}">{mi("chevron_right", 22)}</span></div>')


def line(points, w=325, h=110, color="var(--a)", fill=True, uid="g", labels=()):
    step = w / (len(points) - 1)
    hi, lo = max(points), min(points)
    xy = [(i * step, h - 6 - (p - lo) / (hi - lo or 1) * (h - 14)) for i, p in enumerate(points)]
    d = f"M{xy[0][0]:.1f} {xy[0][1]:.1f}"
    for (x0, y0), (x1, y1) in zip(xy, xy[1:]):
        c = (x1 - x0) / 2
        d += f" C{x0 + c:.1f} {y0:.1f} {x1 - c:.1f} {y1:.1f} {x1:.1f} {y1:.1f}"
    f = (f'<defs><linearGradient id="{uid}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{color}" stop-opacity=".28"/>'
         f'<stop offset="1" stop-color="{color}" stop-opacity="0"/></linearGradient></defs>'
         f'<path d="{d} L{w} {h} L0 {h}Z" fill="url(#{uid})"/>') if fill else ""
    axis = '<div class="axis">' + "".join(f"<span>{t}</span>" for t in labels) + "</div>" if labels else ""
    return (f'<svg width="100%" viewBox="0 0 {w} {h}" style="overflow:visible;display:block">{f}'
            f'<path d="{d}" fill="none" stroke="{color}" stroke-width="2.6" stroke-linecap="round"/></svg>{axis}')


BAL_OCT = [47, 46.8, 46, 45.2, 45, 44.4, 44.1, 51.5, 51.7, 51, 50.6, 51.4, 49, 48.6, 48.2, 47.6, 47.2, 47, 54, 53.8, 53.6, 54.3, 54.1]


def budget_row(icon, color, name, spent, limit, pct, left, over=False):
    c = RED if over else color
    return (f'<div class="bud"><div class="row">{badge(icon, color)}<div class="m"><b>{name}</b><small>Потрачено {spent} из {limit}</small></div>'
            f'<b class="pct" style="color:{c}">{pct} %</b></div>{bar(min(pct, 100), c)}<small class="{"neg" if over else ""}">{left}</small></div>')


# ---------- главная и записи ----------
def home():
    acc = [("payments", GREEN, "Наличные", "9 351,90 смн", ""), ("credit_card", BLUE, "Карта Алиф", "13 622,94 смн", ""),
           ("savings", RED, "Сбережения", "21 420 смн", ""), ("payments", GOLD, "Доллары", "925,69 $", ""),
           ("credit_card", PINK, "Карта в рублях", "20 212 ₽", ""), ("show_chart", OLIVE, "Инвестиции", "2 000 $", "visibility_off")]
    tiles = "".join(f'<div class="tile">{badge(i, c, 34)}<small>{n}</small>{mi(h, 14) if h else "<i></i>"}<b>{v}</b></div>' for i, c, n, v, h in acc)
    tiles += f'<div class="tile add">{mi("add", 28)}<b>Счёт</b></div>'
    hero = '<div class="hero"><small>Общий баланс</small><div class="big">55 206<span>,81 смн</span></div></div>'
    trend = card(title_row("Динамика баланса") + money_hero("", "55 206<span>,81 смн</span>", change("↑ 0 %", True))
                 + '<small>С начала месяца</small>')
    return head("Главная", ["visibility", "notifications", "settings"]) + hero + f'<div class="grid2">{tiles}</div>' + trend + tabs(0)


def home2():
    trend = card(title_row("Динамика баланса") + money_hero("", "55 206<span>,81 смн</span>", change("↑ 0 %", True))
                 + '<small>С начала месяца</small><div class="fc">К концу месяца останется ≈ 37 408,74 смн</div><small>Можно отложить на цели ≈ 6 203,91 смн</small>'
                 + line([55.2, 55.2, 55.2, 55.2], h=40, uid="h2", color="#3B7DD8"))
    recs = card(title_row("Последние записи")
                + row("shopping_bag", RED, "Покупки", "Карта Алиф · WEIXIN*Panduo platform", "−57,36 смн", "41,50 ¥", "neg")
                + row("shopping_cart", GREEN, "Продукты", "Наличные", "−5 смн", "17:21", "neg")
                + row("undo", TEAL, "Возвраты", "Наличные · 992*****3333", "+50 смн", "14:55", "pos"), "list")
    spend = card(title_row("Куда ушли деньги") + f'<div class="empty">{mi("pie_chart", 30)}<b>В этом месяце трат нет</b><small>Здесь появится, на что уходят деньги.</small></div>')
    return head("Главная", ["visibility", "notifications", "settings"]) + trend + recs + spend + tabs(0)


def home3():
    pays = card(title_row("Ближайшие платежи")
                + row("vpn_key", SLATE, "Аренда квартиры", "чт, 15 октября", "−2 500 смн", "", "neg")
                + row("redeem", SLATE, "Подарок на свадьбу", "ср, 4 ноября", "−1 000 смн", "", "neg")
                + row("school", SLATE, "Кружок по рисованию", "чт, 5 ноября", "−80 смн", "", "neg")
                + row("description", BROWN, "Налог на имущество", "ср, 25 ноября", "−450 смн", "", "neg"), "list")
    buds = card(title_row("Бюджеты") + budget_row("local_cafe", ORANGE, "Кофе на неделю", "0 смн", "90 смн", 0, "Осталось 90 смн")
                + budget_row("checkroom", RED, "Одежда на год", "7 498 смн", "7 000 смн", 107, "Превышено на 498 смн", True)
                + budget_row("speed", TEAL, "Отпуск", "3 931 смн", "5 000 смн", 79, "Осталось 1 069 смн"))
    return head("Главная", ["visibility", "notifications", "settings"]) + pays + buds + tabs(0)


def records():
    total = card('<div class="three"><div><small>Доходы</small><b class="pos">+16 790 смн</b></div><div><small>Расходы</small>'
                 '<b class="neg">9 785,83 смн</b></div><div><small>Итого</small><b>7 004,17 смн</b></div></div>')
    d1 = (row("shopping_basket", GREEN, "Магазин у дома", "Карта Алиф · Ёвар", "−53,90 смн", "19:00", "neg")
          + row("tram", VIOLET, "Общественный транспорт", "Наличные", "−3 смн", "08:23", "neg"))
    d2 = (row("local_taxi", VIOLET, "Такси", "Наличные", "−42 смн", "19:46", "neg")
          + row("shopping_basket", GREEN, "Магазин у дома", "Карта Алиф · Пайкар", "−82,70 смн", "17:10", "neg")
          + row("school", SLATE, "Образование", "Карта Алиф · Кружок и тетради", "−52 смн", "16:04", "neg", "Дети")
          + row("local_cafe", ORANGE, "Кофе", "Карта Алиф · Кофейня", "−19 смн", "09:22", "neg"))
    return (head("Записи", ["calendar_month", "filter_list"]) + f'<div class="search">{mi("search", 20)}<span>Заметка, получатель, категория или сумма</span></div>'
            + month("Октябрь 2026") + total + sect("сб, 31 октября", "-56,90 смн") + card(d1, "list")
            + sect("пт, 30 октября", "-200,70 смн") + card(d2, "list") + tabs(1))


def new_record():
    def frow(label, value, icon="", color=""):
        b = badge(icon, color, 32) if icon else ""
        return f'<div class="frow">{b}<span>{label}</span><em>{value}</em>{mi("chevron_right", 20)}</div>'
    keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9", ",", "0", "⌫"]
    pad = "".join(f'<span>{mi("backspace", 22) if k == "⌫" else k}</span>' for k in keys)
    top = card(seg(["Расход", "Доход", "Перевод"]) + frow("Заполнить из шаблона", "")
               + '<small>Сумма</small><div class="input">0<i>смн</i></div>' + frow("Валюта: TJS", ""))
    mid = card(frow("Счёт", "Наличные · смн", "payments", GREEN) + frow("Категория", "Выберите", "grid_view", "#0F9D96")
               + frow("Дата", "10 дек. 2026") + frow("Время", "22:04"))
    return (head("Новая запись", text="Сохранить").replace('<div class="head">', '<div class="head sm"><span class="cancel">Отмена</span>')
            + top + mid + f'<div class="padbox"><div class="keys three-k">{pad}</div><div class="cta">Далее</div></div>')


# ---------- статистика ----------
def stats_head(on, actions=("account_balance_wallet",), period=True):
    return (head("Статистика", actions) + seg(["Баланс", "Расходы", "Обзор", "Отчёт"], on)
            + (month("Декабрь 2026", nxt=False) if period and on == 0 else month("Октябрь 2026") if period else ""))


def balance():
    top = card(money_hero("Баланс на конец периода", "55 206<span>,81 смн</span>", change("↑ 0 %", True))
               + line([55.2] * 5, h=60, uid="b1", color="#3B7DD8", labels=["1 дек.", "10 дек."]))
    fc = card(money_hero("К концу периода останется", "37 408<span>,74 смн</span>", change("↓ 32,2 %", False))
              + '<small>Баланс, плановые платежи, кредиты и долги до конца периода и обычные траты в темпе последних 30 дней '
                '(без плановых платежей, долгов, кредитов и вкладов в цели). Дней до конца: 22.</small>')
    start = card(kv("В начале периода", "55 206,81 смн") + kv("Изменение", "0 смн", "pos"))
    return stats_head(0) + top + fc + start + tabs(2)


def savings():
    body = ('<b class="h">Сколько можно отложить на цели</b>' + kv("На счетах", "55 206,81 смн") + kv("Кредиты", "-3 335,81 смн", "neg")
            + kv("Долги", "-2 000 смн", "neg") + kv("Бюджеты", "-18 851,43 смн", "neg") + '<hr>' + kv("Остаток", "31 019,57 смн")
            + seg(["В день", "В неделю", "За месяц"], 2) + '<div class="save"><small>Можно отложить</small><b>6 203,91 смн</b></div>'
            + '<small class="note">Это 20 % остатка: остальное остаётся запасом на непредвиденное.</small>'
            + '<small class="note">В бюджеты входят плановые платежи, которые лежат внутри них, поэтому они не показаны отдельно и не считаются дважды. '
              'Доходы вне плановых платежей и деньги, которые должны вам, не учитываются.</small>')
    start = card(kv("В начале периода", "55 206,81 смн") + kv("Изменение", "0 смн", "pos"))
    return head("Статистика", ["account_balance_wallet"]) + card(body) + start + tabs(2)


SHARES = [("shopping_cart", GREEN, "Продукты", "2 583,70", 26), ("swap_horiz", GRAY, "Долги и займы", "2 169,14", 22),
          ("shopping_bag", RED, "Покупки", "1 315", 13), ("restaurant", ORANGE, "Кафе и рестораны", "1 116", 11),
          ("family_restroom", SLATE, "Семья и дети", "815", 8), ("confirmation_number", OLIVE, "Отдых", "393", 4),
          ("directions_bus", VIOLET, "Транспорт", "335", 3), ("medical_services", PINK, "Здоровье", "322", 3),
          ("home", BLUE, "Жильё", "281", 3), ("wifi", TEAL, "Связь и интернет", "257,88", 3), ("directions_car", GOLD, "Автомобиль", "201", 2)]


def donut():
    r, c, off, out = 70, 2 * 3.14159 * 70, 0, ""
    total = sum(s[4] for s in SHARES)
    for s in SHARES:
        share = s[4] / total
        out += (f'<circle cx="90" cy="90" r="{r}" fill="none" stroke="{s[1]}" stroke-width="22" stroke-dasharray="{max(share * c - 2, 1):.1f} {c:.1f}" '
                f'stroke-dashoffset="{-off:.1f}" transform="rotate(-90 90 90)"/>')
        off += share * c
    return f'<div class="donut"><svg width="180" height="180" viewBox="0 0 180 180">{out}</svg><div><small>Всего</small><b>9 788,72 смн</b></div></div>'


def spending():
    top = card(money_hero("Потрачено за период", "9 788<span>,72 смн</span>", change("↓ 32,1 %", True)) + donut())
    rows = "".join(f'<div class="row">{badge(i, c)}<div class="m"><div class="line"><b>{n}</b><b>{v} смн</b></div>{bar(p, c)}</div><em class="p">{p} %</em></div>'
                   for i, c, n, v, p in SHARES[:5])
    return (stats_head(1, ("grid_view", "account_balance_wallet")) + seg(["Расходы", "Доходы"]) + top + card(rows, "list") + tabs(2))


def overview():
    def m(name, inc, debts, loans, budget, free, neg=False):
        return card(f'<b class="h {"neg" if neg else ""}">{name}</b>' + kv("Доходы", inc, "pos") + kv("Долги", debts, "loan")
                    + kv("Кредиты", loans, "loan") + kv("Бюджет", budget, "neg") + kv("Свободные деньги", free, "neg" if neg else "free"), "tight")
    return (head("Статистика", ["screen_rotation", "account_balance_wallet"]) + seg(["Баланс", "Расходы", "Обзор", "Отчёт"], 2)
            + f'<div class="month">{mi("chevron_left", 22)}<b>2026</b>{mi("chevron_right", 22)}</div>'
            + m("Январь 2026", "14 329 смн", "0 смн", "0 смн", "11 681,90 смн", "2 647,10 смн")
            + m("Февраль 2026", "13 500 смн", "0 смн", "2 169,14 смн", "11 643,33 смн", "-312,47 смн", True)
            + m("Март 2026", "13 597 смн", "50 смн", "2 169,14 смн", "11 681,90 смн", "-304,04 смн", True)
            + m("Апрель 2026", "16 041 смн", "0 смн", "2 169,14 смн", "11 669,04 смн", "2 202,82 смн") + tabs(2))


def report():
    inc = [0] * 31
    for d, v in ((9, 6.7), (10, .4), (15, 1), (25, 7), (29, 2.1)):
        inc[d] = v
    exp = [.3, .1, .5, .7, .4, .6, .1, .4, .3, 0, .1, .2, .4, .1, .3, 2.2, .4, .1, .2, .6, .2, .1, .1, 0, 0, .2, .2, .1, .9, .2, .1]

    def poly(vals, color):
        pts = " ".join(f"{i * 325 / 30:.1f},{96 - v / 7.1 * 90:.1f}" for i, v in enumerate(vals))
        return f'<polyline points="{pts}" fill="none" stroke="{color}" stroke-width="2.2" stroke-linejoin="round"/>'
    chart = card('<b>Доходы и расходы</b><svg width="100%" viewBox="0 0 325 100" style="display:block;margin-top:8px">' + poly(inc, GREEN) + poly(exp, RED)
                 + '</svg><div class="axis"><span>1 окт.</span><span>8 окт.</span><span>16 окт.</span><span>24 окт.</span><span>31 окт.</span></div>')

    def r(icon, color, name, ch, val):
        return f'<div class="rrow">{badge(icon, color, 28)}<span>{name}</span>{ch}<b>{val}</b></div>'
    incomes = card('<div class="trow"><b>Доходы</b><span class="grp">' + change("↑ 4 %", True) + '<b class="pos">+16 790 смн</b></span></div>'
                   + r("work", GREEN, "Зарплата", change("↑ 0 %", True), "13 500 смн") + r("swap_horiz", GRAY, "Долги и займы", change("↑ 400 %", True), "2 000 смн")
                   + r("handyman", VIOLET, "Подработка", change("↓ 23 %", False), "970 смн") + r("undo", TEAL, "Возвраты", "", "320 смн")
                   + r("redeem", RED, "Подарки и помощь", change("↓ 100 %", False), "0 смн") + r("percent", BROWN, "Проценты и кешбэк", change("↓ 100 %", False), "0 смн"))
    expenses = card('<div class="trow"><b>Расходы</b><span class="grp">' + change("↓ 32,1 %", True) + '<b class="neg">−9 788,72 смн</b></span></div>'
                    + r("shopping_cart", GREEN, "Продукты", change("↑ 19,7 %", False), "2 583,70 смн") + r("swap_horiz", GRAY, "Долги и займы", change("↓ 54,5 %", True), "2 169,14 смн")
                    + r("shopping_bag", RED, "Покупки", change("↑ 59 %", False), "1 315 смн"))
    return stats_head(3) + chart + incomes + expenses + tabs(2)


# ---------- планы ----------
def plans():
    items = [("speed", "#0F9D96", "Бюджеты", "Превышено: 1 из 13"), ("calendar_month", SLATE, "Платежи", "Ближайший: чт, 15 октября"),
             ("flag", BLUE, "Цели", "Накоплено 15 100 смн"), ("swap_horiz", GOLD, "Долги", "Открытых: 3"), ("percent", RED, "Кредиты", "Осталось 49 916,75 смн")]
    tiles = "".join(f'<div class="tile tall">{badge(i, c, 42)}<b>{n}</b><small>{v}</small></div>' for i, c, n, v in items)
    now = card('<b class="h">Бюджеты сейчас</b>' + budget_row("local_cafe", ORANGE, "Кофе на неделю", "0 смн", "90 смн", 0, "Осталось 90 смн")
               + budget_row("checkroom", RED, "Одежда на год", "7 498 смн", "7 000 смн", 107, "Превышено на 498 смн", True))
    return head("Планы", ["format_list_bulleted", "settings"]) + f'<div class="grid2">{tiles}</div>' + now + tabs(3)


def budgets():
    smart = f'<div class="promo">{mi("auto_fix_high", 22)}<div><b>Бюджет по моим тратам</b><small>Лимиты по расходам за последние месяцы</small></div>{mi("chevron_right", 22)}</div>'
    data = [("local_cafe", ORANGE, "Кофе на неделю", "0 смн", "90 смн", 0, "Осталось 90 смн", False),
            ("checkroom", RED, "Одежда на год", "7 498 смн", "7 000 смн", 107, "Превышено на 498 смн", True),
            ("speed", TEAL, "Отпуск", "3 931 смн", "5 000 смн", 79, "Осталось 1 069 смн", False),
            ("payments", GREEN, "Наличные", "0 смн", "2 000 смн", 0, "Осталось 2 000 смн", False),
            ("home", BLUE, "Жильё", "0 смн", "2 500 смн", 0, "Осталось 2 500 смн", False),
            ("shopping_cart", GREEN, "Продукты", "0 смн", "2 000 смн", 0, "Осталось 2 000 смн", False)]
    return head("Бюджеты", ["add"], back=True) + smart + "".join(card(budget_row(*d), "tight") for d in data)


def budget_detail():
    top = card('<small>1 янв. – 31 дек.</small><small class="neg">Не хватит на плановые платежи</small><div class="mid neg">498 смн</div>'
               + kv("Лимит", "7 000 смн") + kv("Потрачено", "7 498 смн") + kv("Плановые платежи до конца", "0 смн") + kv("Перерасход", "498 смн", "neg"))
    fc = card('<b class="h">Прогноз по средним тратам</b>' + kv("Обычные траты до конца, в среднем", "0 смн") + kv("Ожидается всего", "7 498 смн")
              + kv("Ожидаемый остаток", "-498 смн", "neg") + '<small class="note">Это оценка, а не план: среднее за три прошлых периода без плановых платежей, '
              'на оставшиеся дни. Точная цифра — «Свободно после плановых» выше.</small>')
    recs = card("".join(row("checkroom", RED, "Одежда и обувь", "Карта Алиф", a, t, "neg") for a, t in
                        (("−294 смн", "15:32"), ("−525 смн", "15:07"), ("−280 смн", "15:10"))), "list")
    return head("Одежда на год", ["edit"], back=True) + top + fc + sect("Записи") + recs


def planned():
    def p(icon, color, name, date, amount, cls="neg"):
        return card(f'<div class="row">{badge(icon, color)}<div class="m"><b>{name}</b><small class="neg">{date}</small></div><div class="r"><b class="{cls}">{amount}</b></div></div>'
                    f'<small>по подтверждению</small><div class="btns"><span class="tonal">{mi("check", 17)} Записать</span><span>Пропустить</span></div>', "tight")
    return (head("Платежи", ["add"], back=True) + card('<div class="kv"><span>Плановых трат до конца месяца</span><b class="neg">3 030 смн</b></div>', "tight")
            + sect("Предстоящие") + p("vpn_key", SLATE, "Аренда квартиры", "чт, 15 октября", "−2 500 смн") + p("redeem", SLATE, "Подарок на свадьбу", "ср, 4 ноября", "−1 000 смн")
            + p("school", SLATE, "Кружок по рисованию", "чт, 5 ноября", "−80 смн") + p("description", BROWN, "Налог на имущество", "ср, 25 ноября", "−450 смн"))


def goals():
    def g(icon, color, name, have, need, pct, monthly=""):
        m = f'<small style="color:var(--a)">{monthly}</small>' if monthly else ""
        return card(f'<div class="row">{badge(icon, color)}<div class="m"><b>{name}</b><small>Отложено {have} из {need}</small></div><b class="pct" style="color:{color}">{pct} %</b></div>'
                    f'{bar(pct, color)}{m}<div class="btns left"><span>Снять</span><span class="tonal">{mi("add", 17)} Внести</span></div>', "tight")
    return (head("Цели", ["add"], back=True) + sect("Активные") + g("flight", TEAL, "Отпуск на море", "4 600 смн", "12 000 смн", 38, "Откладывать 1 057,15 смн в месяц")
            + g("computer", VIOLET, "Новый ноутбук", "9 000 смн", "9 000 смн", 100) + g("hardware", GOLD, "Ремонт кухни", "1 500 смн", "20 000 смн", 8, "Откладывать 18 500 смн в месяц")
            + sect("На паузе") + g("payments", GREEN, "Подушка безопасности", "11 000 смн", "30 000 смн", 37))


def debts():
    def d(name, sub, amount, of):
        return row("swap_horiz", GOLD, name, sub, amount, of)
    return (head("Долги", ["add"], back=True) + sect("Мне должны") + card(d("Фаррух", "Вернуть до 3 дек. 2026", "600 смн", "из 1 000 смн")
            + d("Бахтиёр", "Вернуть до 3 нояб. 2026", "100 $", "из 100 $"), "list") + sect("Я должен")
            + card(d("Брат", "Вернуть до 28 дек. 2026", "2 000 смн", "из 2 000 смн"), "list") + sect("Закрытые")
            + card(d("Зарина", "Закрыт", "700 смн", "из 700 смн") + d("Сосед", "Прощён", "50 смн", "из 50 смн"), "list"))


def loans():
    def l(name, bank, pct, left, when, pay):
        return card(f'<div class="row">{badge("percent", RED)}<div class="m"><b>{name}</b><small>{bank}</small></div><b class="pct">{pct} %</b></div>{bar(pct)}'
                    + kv("Осталось платить", left) + kv(when, pay))
    return (head("Кредиты", ["add"], back=True) + l("Автокредит", "Банк Эсхата", 23, "46 416,75 смн", "Следующий платёж · 16 дек. 2026", "2 169,14 смн")
            + l("Телефон в рассрочку", "Магазин техники", 42, "3 500 смн", "Следующий платёж · 16 окт. 2026", "388,89 смн"))


def loan():
    top = ('<div class="hero"><small>Осталось платить</small><div class="big">46 416<span>,75 смн</span></div>' + bar(23, "#fff") + '</div>')
    stats = card(kv("Погашено основного долга", "13 583,25 смн", "pos") + kv("Выплачено процентов", "8 108,15 смн") + kv("Процентов впереди", "9 981,06 смн", "loan")
                 + kv("Переплата всего", "18 089,21 смн", "neg") + kv("Платежей осталось", "26"), "tight")
    nxt = card(f'<b>Следующий платёж · ср, 16 декабря</b><div class="mid">2 169<span>,14 смн</span></div><div class="cta small">{mi("check", 18)} Записать платёж</div>'
               '<div class="link">Досрочный платёж</div>')
    sch = "".join(f'<div class="sch"><div><b>{d}</b><small>#{n} · основной долг {a} смн, проценты {p} смн</small></div><b class="pos">2 169,14 смн</b></div>'
                  for n, d, a, p in ((1, "16 февр. 2026", "1 269,14", "900"), (2, "16 мар. 2026", "1 288,18", "880,96"), (3, "16 апр. 2026", "1 307,50", "861,64")))
    return head("Автокредит", ["edit"], back=True) + top + stats + nxt + card('<b class="h">График платежей</b>' + sch)


# ---------- счёт, уведомления, настройки ----------
def account():
    top = f'<div class="hero"><div class="acchead">{badge("payments", "#ffffff", 36)}<span>Наличные</span></div><small>Баланс</small><div class="big">9 351<span>,90 смн</span></div></div>'
    empty = card(f'<div class="empty">{mi("inbox", 32)}<b>Нет записей</b><small>За этот период по счёту ничего не было.</small></div>')
    return head("Наличные", ["edit"], back=True) + top + month("Декабрь 2026", nxt=False) + empty + f'<div class="fab solo">{mi("add", 30, "#fff")}</div>'


def notifications():
    def n(t, s):
        return card(f'<b>{t}</b><small>{s}</small>', "tight")
    return (head("Уведомления", back=True, text="Очистить") + card(f'<div class="link">{mi("settings", 18)} Настроить уведомления</div>', "tight")
            + n("Записать расход 33 смн?", "сб, 21 ноября, 17:30") + n("Записать расход 32 смн?", "SMS пришло: сб, 21 ноября, 17:15")
            + n("Записать расход 220 ₺?", "сб, 21 ноября, 16:56 · MIGROS") + n("Записать расход 15 000 ₸?", "сб, 21 ноября, 16:55 · MAGNUM")
            + n("Записать расход 350 сом?", "сб, 21 ноября, 16:54 · NARODNY SUPERMARKET") + sect("28 ноября, суббота")
            + n("Сегодня: Страховка машины", "1 400 смн, подтвердите в «Планах»."))


def srow(i, c, t, v=""):
    return f'<div class="row s">{badge(i, c, 32)}<div class="m"><b>{t}</b></div><div class="r"><small>{v}</small></div>{mi("chevron_right", 18, "var(--mute)")}</div>'


def settings():
    a = card(srow("account_circle", VIOLET, "Войти через Google"), "list")
    b = card(srow("tune", ORANGE, "Общие") + srow("grid_view", SLATE, "Главная", "Виджеты") + srow("palette", "#0F9D96", "Тема", "Бирюзовый"), "list")
    c = card(srow("account_balance_wallet", GREEN, "Счета", "7") + srow("payments", GOLD, "Валюты", "TJS") + srow("grid_view", ORANGE, "Категории", "20")
             + srow("sell", VIOLET, "Метки", "4") + srow("content_copy", TEAL, "Шаблоны", "4"), "list")
    d = card(srow("notifications", RED, "Уведомления", "2 из 4") + srow("credit_card", GREEN, "Платежи из сообщений", "Включена") + srow("lock", PINK, "Безопасность", "Выключена")
             + srow("storage", SLATE, "Данные") + srow("star", OLIVE, "Подписка Плюс") + srow("help_outline", GOLD, "О приложении"), "list")
    return head("Настройки", back=True) + a + b + c + d


def theme():
    colors = [("#0F9D96", "Бирюзовый"), ("#4E9A66", "Зелёный"), ("#3B7DD8", "Синий"), ("#7C5CD6", "Фиолетовый"),
              ("#D4588A", "Розовый"), ("#E07A2F", "Оранжевый"), ("#C9443C", "Красный"), ("#A8841C", "Жёлтый")]
    sw = "".join(f'<div class="swc"><span class="sw{" on" if i == 0 else ""}" style="background:{c}">{mi("check", 24, "#fff") if i == 0 else ""}</span><small>{n}</small></div>'
                 for i, (c, n) in enumerate(colors))
    return head("Тема", back=True) + sect("Цвет") + card(f'<div class="sws">{sw}</div>') + sect("Режим") + card(seg(["Система", "Светлый", "Тёмный", "Чёрный"], 2 if DARK else 1))


def sms():
    def step(t):
        return f'<div class="step">{mi("check_circle", 20, GREEN)}<span>{t}</span></div>'
    info = card('<small class="note">Когда банк присылает SMS или пуш о списании или зачислении, приложение предлагает записать платёж. Запись никогда не сохраняется сама: вы проверяете её и нажимаете «Сохранить».</small>', "tight")
    read = card(f'<div class="switch"><b>Читать уведомления банка</b><i></i></div><small class="note">Приложение получает доступ ко всем уведомлениям телефона, но разбирает только те, что похожи на платёж '
                '(есть сумма с валютой и слово вроде «списано» или «зачислено»). Тексты сообщений обрабатываются только на этом устройстве, нигде не сохраняются и никуда не отправляются. '
                'Из мессенджеров уведомления не читаются.</small><small class="note">Не читаются мессенджеры: Telegram, WhatsApp, Viber, Instagram, Messenger, VK.</small>')
    setup = card('<small class="note">Чтобы предложения приходили сами, нужно пройти шаги ниже. Каждый шаг проверяется автоматически.</small>'
                 + step("Разрешение на уведомления") + step("Доступ к уведомлениям") + step("Служба чтения запущена") + step("Без ограничений энергосбережения")
                 + '<div class="link">Открыть настройки</div>')
    return head("Платежи из сообщений банка", back=True) + info + read + sect("Настройка") + setup


def paywall():
    feats = [("account_balance_wallet", "Любое число счетов"), ("grid_view", "Выбор подкатегорий в записях"), ("palette", "Все цвета и чёрный режим"),
             ("pie_chart", "Графики и обзор года"), ("calendar_month", "Больше бюджетов, платежей, целей, долгов и кредитов"), ("search", "Поиск по сумме"),
             ("auto_fix_high", "Бюджет по вашим тратам"), ("photo_library", "300 МБ для фото"), ("table_chart", "Выгрузка в CSV")]
    rows = "".join(f'<div class="feat">{mi(i, 20, "var(--a)")}<span>{t}</span></div>' for i, t in feats)
    return (head("Подписка Плюс", back=True) + f'<div class="paytop">{brand(84)}<h1>Плюс</h1></div>' + card(rows)
            + '<p class="note c">Уведомления, валюты, страховочные копии и резервная копия данных остаются бесплатными. Если подписка закончится, ничего не удалится: просто нельзя будет добавлять новое сверх лимита.</p>'
            + '<p class="note c">Цены подписки пока не загрузились. Проверьте интернет и попробуйте позже.</p><div class="fine">Не сейчас</div>')


def splash():
    return f'<div style="height:760px;display:grid;place-items:center">{brand(132)}</div>'


def intro():
    return (f'<div class="art">{brand(150)}</div><div class="ob"><h1>Hamyon</h1><p>Личные финансы без лишнего: счета, траты и планы в одном месте. Всё хранится у вас на устройстве.</p>'
            '<div class="dots"><i class="on"></i>' + "<i></i>" * 8 + '</div></div><div class="cta">Дальше</div><p class="fine">Пропустить</p>')


def onboard():
    cur = "".join(f'<div class="cur{" on" if i == 0 else ""}"><b>{c}</b><small>{n}</small></div>' for i, (c, n) in enumerate(
        [("TJS · смн", "Таджикский сомони"), ("USD · $", "Доллар США"), ("RUB · ₽", "Российский рубль"), ("EUR · €", "Евро")]))
    return (f'<div style="text-align:center;margin:18px 0">{brand(84)}<h1 style="margin-top:12px">Hamyon</h1></div>'
            '<p class="note c">Все счета, траты и планы в одном месте. Данные хранятся только на этом устройстве, а при желании — в вашем Google Диске.</p>'
            + card('<b class="h">Основная валюта</b><small class="note">В ней считаются общий баланс, статистика и бюджеты. Её можно сменить позже в «Настройки → Валюты», там же добавляются другие валюты.</small>'
                   f'<div class="curs">{cur}</div>') + '<div class="cta">Начать</div><div class="fine">Загрузить резервную копию…</div>')


# ---------- формы ----------
def form(title, body):
    return f'<div class="head sm"><span class="cancel">Отмена</span><div class="ttl"><h1>{title}</h1></div><span class="textbtn">Сохранить</span></div>' + body


def field(label, value="", hint=False):
    return f'<small>{label}</small><div class="input txt{" hint" if hint else ""}">{value}</div>'


def pick(label, value):
    return f'<div class="frow"><span>{label}</span><em>{value}</em>{mi("chevron_right", 20)}</div>'


def account_form():
    cs = [GREEN, ORANGE, SLATE, VIOLET, GOLD, RED, TEAL, PINK, OLIVE, BLUE, BROWN, GRAY]
    sw = '<div class="sws six">' + "".join(f'<span class="sw{" on" if i == 0 else ""}" style="background:{c}"></span>' for i, c in enumerate(cs)) + "</div>"
    return form("Новый счёт", card(field("Название", "Например, «Карта Алиф»", True) + pick("Тип", "Наличные") + pick("Валюта", "TJS · Таджикский сомони"))
                + sect("Сколько было на счёте до первой записи") + card(field("Начальный баланс", "0", True) + '<div class="switch"><span>Баланс отрицательный (долг по карте)</span><i class="off"></i></div>')
                + sect("Цвет") + card(sw))


def budget_form():
    cats = [("shopping_cart", GREEN, "Продукты"), ("restaurant", ORANGE, "Кафе и рестораны"), ("home", BLUE, "Жильё"), ("directions_bus", VIOLET, "Транспорт"), ("shopping_bag", RED, "Покупки")]
    rows = "".join(f'<div class="row s">{badge(i, c, 30)}<div class="m"><b>{n}</b></div>{mi("radio_button_unchecked", 22, "var(--mute)")}</div>' for i, c, n in cats)
    return form("Новый бюджет", card(field("Название", "Например, «Еда и кафе»", True) + field("Лимит", "0", True)
                + f'<div class="hint-row">{mi("lightbulb", 18)}<span>Обычно около 7 619,58 смн в месяц</span><b>Подставить</b></div>' + pick("Период", "Месяц")
                + f'<div class="frow"><span>Предупредить с 80 %</span><em></em>{mi("remove", 22, "var(--a)")}{mi("add", 22, "var(--a)")}</div>')
                + sect("Категории") + card(rows, "list"))


def goal_form():
    return form("Новая цель", card(field("Название", "Например, «Отпуск»", True) + field("Нужно собрать", "0", True) + field("Уже есть", "0", True)
                + '<div class="switch"><span>Желаемая дата</span><i class="off"></i></div>') + card(pick("Значок", mi("flag", 22, BLUE))))


def debt_form():
    return form("Новый долг", card(seg(["Мне должны", "Я должен"], 1) + field("Кто", "Имя или название", True) + field("Сумма долга", "0", True)
                + pick("С какого счёта", "Наличные") + pick("Дата", "10 дек. 2026") + '<div class="switch"><span>Срок возврата</span><i class="off"></i></div>' + field("Заметка")))

CSS = """
*{box-sizing:border-box;margin:0;padding:0}
body{background:#DDE2E8;font:14px/1.3 -apple-system,'SF Pro Text',Inter,Roboto,sans-serif;padding:24px;width:1720px}
.sheet{display:flex;gap:24px}
.wrap{width:400px}
.cap{font-weight:700;font-size:19px;color:#1b2432;margin:0 0 12px 8px}
.phone{--bg:#F3F5F8;--surf:#fff;--ink:#0E1726;--mute:#737E8F;--line:#EBEEF2;--a:#0F9D96;--soft:#E3F4F2;--glass:rgba(255,255,255,.88);
 width:400px;height:866px;background:var(--bg);color:var(--ink);border-radius:46px;overflow:hidden;position:relative;padding:0 18px;border:5px solid #11161d}
.phone.dark{--bg:#0C1117;--surf:#171F29;--ink:#F1F4F8;--mute:#8C97A8;--line:#232D3A;--a:#2DD4BF;--soft:#14312F;--glass:rgba(30,40,52,.9)}
svg{display:block;flex:none}
.status{display:flex;justify-content:space-between;align-items:center;height:46px;padding:4px 8px 0;font-size:15px}
.sig{display:flex;gap:2px;align-items:flex-end}.sig i{width:3px;background:var(--ink);border-radius:1px}.sig em{width:24px;height:12px;border-radius:4px;background:var(--ink);margin-left:6px}
.head{display:flex;align-items:center;gap:12px;margin:6px 0 14px}.ttl{flex:1}.head h1{font-size:30px;letter-spacing:-.8px}
.head.sm h1{font-size:21px;letter-spacing:-.3px}.ttl small{color:var(--mute)}
.acts{display:flex;gap:8px}.round{width:42px;height:42px;border-radius:50%;background:var(--surf);display:grid;place-items:center;box-shadow:0 2px 10px rgba(20,35,60,.07)}
.hero{background:linear-gradient(140deg,#0A6F6B 0%,#0F9D96 55%,#3FD1BC 100%);color:#fff;border-radius:30px;padding:20px 22px;margin-bottom:12px;box-shadow:0 14px 30px -12px rgba(15,157,150,.6)}
.hero>small{opacity:.8}.big{font-size:42px;font-weight:750;letter-spacing:-1.6px;margin:2px 0}.big span{font-size:20px;font-weight:600;opacity:.75;letter-spacing:0}
.chip{display:inline-block;background:rgba(255,255,255,.2);border-radius:20px;padding:4px 11px;font-size:12px;font-weight:600}
.spark{margin:6px 0 4px}.io{display:flex;gap:8px;margin-top:10px}.io div{flex:1;background:rgba(255,255,255,.16);border-radius:16px;padding:9px 11px}.io small{opacity:.8;font-size:11px;display:block}.io b{font-size:16px}
.hero .prog{background:rgba(255,255,255,.25);margin:10px 0 2px}
.card{background:var(--surf);border-radius:26px;padding:16px 18px;margin-bottom:11px;box-shadow:0 4px 18px -6px rgba(20,35,60,.09)}
.card.list{padding:6px 16px}.card.slim{padding:11px 16px 14px;margin-bottom:8px;border-radius:22px}.card.slim .row{padding:0 0 8px}.card.warn{border:1.5px solid #E0604C55}
.card small{color:var(--mute);font-size:12px}.card.center{display:flex;flex-direction:column;align-items:center}
.sect{display:flex;justify-content:space-between;align-items:baseline;margin:14px 6px 9px}.sect b{font-size:17px}.sect span{color:var(--a);font-weight:600;font-size:13px}
.grid2{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:10px}
.tile{background:var(--surf);border-radius:22px;padding:12px 14px;display:grid;grid-template-columns:36px 1fr;column-gap:9px;align-items:center;box-shadow:0 4px 18px -6px rgba(20,35,60,.09)}
.tile small{color:var(--mute);font-size:12px}.tile>b{grid-column:1/-1;font-size:19px;margin-top:8px;letter-spacing:-.4px}
.tile.tall{display:block;padding:15px 16px}.tile.tall>b{display:block;font-size:16px;margin:12px 0 2px}.tile.tall small{display:block}
.badge{display:grid;place-items:center;border-radius:15px;flex:none}
.row{display:flex;align-items:center;gap:12px;padding:10px 0}.row+.row{border-top:1px solid var(--line)}.row.s{padding:8px 0}
.row .m{flex:1;min-width:0}.row .m b{display:block;font-size:15px;font-weight:600;white-space:nowrap}.row small{display:block;color:var(--mute);font-size:12px;margin-top:1px;white-space:nowrap}
.r{text-align:right}.r b{font-size:15px;white-space:nowrap}.line{display:flex;justify-content:space-between;align-items:baseline}
.pos{color:#23996A!important}.neg{color:#DC5845!important}
.prog{height:7px;border-radius:7px;background:var(--line);margin:7px 0 3px;overflow:hidden}.prog i{display:block;height:100%;border-radius:7px}
.seg{display:flex;background:var(--line);border-radius:18px;padding:4px;margin-bottom:11px}.seg span{flex:1;text-align:center;padding:8px 0;border-radius:14px;font-weight:600;font-size:13px;color:var(--mute)}
.seg span.on{background:var(--surf);color:var(--ink);box-shadow:0 2px 8px rgba(20,35,60,.12)}
.card .seg{margin:10px 0}.phone.dark .seg span.on{background:#3A4757}
.search{display:flex;gap:10px;align-items:center;background:var(--surf);border-radius:18px;padding:13px 16px;color:var(--mute);margin-bottom:6px}
.month{display:flex;justify-content:space-between;align-items:center;padding:8px 10px 12px;color:var(--mute)}.month b{color:var(--ink);display:flex;gap:4px;align-items:center;font-size:15px}
.three{display:flex;justify-content:space-between}.three div:last-child{text-align:right}.three b{display:block;font-size:18px;margin-top:2px}
.fade{position:absolute;left:0;right:0;bottom:0;height:120px;background:linear-gradient(transparent,var(--bg) 75%)}
.bar{position:absolute;left:16px;right:16px;bottom:18px;display:flex;gap:10px}
.pill{flex:1;display:flex;background:var(--glass);border-radius:34px;padding:6px;box-shadow:0 10px 30px -8px rgba(20,35,60,.28),inset 0 0 0 1px rgba(255,255,255,.12)}
.tab{flex:1;display:flex;flex-direction:column;align-items:center;gap:2px;padding:7px 0;border-radius:28px;color:var(--mute);font-size:10.5px;font-weight:600}.tab.on{background:var(--soft);color:var(--a)}
.fab{width:64px;height:64px;border-radius:26px;background:linear-gradient(140deg,#0F9D96,#35C9B5);display:grid;place-items:center;box-shadow:0 10px 24px -6px rgba(15,157,150,.65)}
.grab{width:40px;height:5px;border-radius:4px;background:#C9D0D9;margin:50px auto 10px}
.sheethead{display:flex;justify-content:space-between;margin:0 4px 14px;color:var(--mute);font-weight:600}.sheethead b{color:var(--ink);font-size:16px}.acc{color:var(--a)}
.amount{text-align:center;font-size:58px;font-weight:750;letter-spacing:-2.4px;margin:8px 0 12px}.amount span{font-size:24px;color:var(--mute);letter-spacing:0}
.cats{display:flex;justify-content:space-between;margin-bottom:12px}.cat{text-align:center;padding:7px 3px;border-radius:20px;width:68px;border:2px solid transparent}.cat .badge{margin:0 auto 5px;border-radius:18px}.cat small{font-size:11px;font-weight:600}.cat.on{background:var(--surf);border-color:#2E9E6B}
.keys{display:grid;grid-template-columns:repeat(4,1fr);gap:7px;margin-bottom:10px}.keys span{background:var(--surf);border-radius:17px;height:48px;display:grid;place-items:center;font-size:22px;font-weight:600}.keys span.op{background:var(--soft);color:var(--a)}
.cta{background:linear-gradient(120deg,#0C8A84,#27BBA8);color:#fff;text-align:center;font-weight:700;font-size:16px;padding:16px;border-radius:22px;box-shadow:0 10px 22px -8px rgba(15,157,150,.65)}.cta.small{padding:12px;margin-top:8px;border-radius:16px;font-size:14px}
.quicks{display:flex;justify-content:space-around;margin:4px 0 0}.quick{text-align:center}.quick span{width:54px;height:54px;border-radius:20px;background:var(--surf);display:grid;place-items:center;margin:0 auto 5px;color:var(--a);box-shadow:0 4px 14px -6px rgba(20,35,60,.15)}.quick small{font-weight:600;font-size:12px}
.donut{position:relative}.donut div{position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center}.donut b{font-size:30px;letter-spacing:-1px}
.delta{margin-top:8px;background:#23996A1c;color:#23996A;border-radius:20px;padding:4px 12px;font-weight:600;font-size:12px}
.mid{font-size:32px;font-weight:750;letter-spacing:-1px;margin:2px 0 6px}.mid span{font-size:16px;color:var(--mute);letter-spacing:0}.mid.sm{font-size:24px;margin:0}
.axis{display:flex;justify-content:space-between;color:var(--mute);font-size:11px;margin-top:6px}
.kv{display:flex;justify-content:space-between;padding:5px 0;gap:10px}.kv span{color:var(--mute);flex:1}.kv b{font-weight:650}.table .kv{padding:9px 0}.table .kv b{width:76px;text-align:right}
.h{display:block;font-size:16px;margin-bottom:6px}hr{border:0;border-top:1px solid var(--line);margin:6px 0}
.save{display:flex;justify-content:space-between;align-items:center;background:#23996A17;border-radius:18px;padding:12px 15px}.save b{font-size:21px;color:#23996A}
.cols{display:flex;justify-content:space-between;height:150px;margin-top:16px}.col{display:flex;flex-direction:column;align-items:center;gap:4px}.col div{flex:1;display:flex;align-items:flex-end;gap:2px}.col i{width:8px;border-radius:5px;display:block}
.promo{display:flex;align-items:center;gap:10px;background:var(--soft);color:var(--a);border-radius:20px;padding:13px 16px;margin-bottom:10px}.promo b{flex:1}
.goal{display:flex;gap:14px;align-items:center}.goal .m{flex:1}.goal .m>b{display:block;font-size:15px}.goal em{font-style:normal;font-weight:750;font-size:17px}
.btns{display:flex;gap:8px;margin:10px 0 2px}.btns span{flex:1;text-align:center;padding:10px;border-radius:15px;background:var(--line);font-weight:650;font-size:13px}.btns span.tonal{background:var(--a);color:#fff}
.card.list .btns{margin:6px 0 10px}
.split{display:flex}.split>div{flex:1}.two{display:flex;gap:4px;height:9px;margin:12px 0 4px}.two i{border-radius:6px}
.chips{display:flex;gap:8px;margin-top:4px}.chips span{border:1px solid var(--line);border-radius:14px;padding:6px 12px;font-size:12px;font-weight:600}.chips span.on{background:var(--soft);border-color:transparent;color:var(--a)}
.sws{display:grid;grid-template-columns:repeat(4,1fr);gap:16px;justify-items:center}.sw{width:52px;height:52px;border-radius:19px;display:grid;place-items:center}.sw.on{box-shadow:0 0 0 3px var(--surf),0 0 0 5px var(--a)}
.modes{display:flex;justify-content:space-between}.mode{text-align:center}.mode>div{width:70px;height:96px;border-radius:16px;border:1px solid var(--line);padding:12px 8px;margin-bottom:7px}.mode>div i{display:block;height:15px;border-radius:6px;margin-bottom:7px}.mode.on>div{border:2.5px solid var(--a)}.mode small{font-weight:600;color:var(--ink)!important}
.x{text-align:right;font-size:20px;color:var(--mute);padding:4px 8px}.paytop{text-align:center;margin-bottom:22px}.paytop h1{font-size:30px;letter-spacing:-.8px}.paytop p{color:var(--mute);margin-top:4px}
.feat{display:flex;gap:12px;align-items:center;padding:8px 0;font-weight:600}.feat span{width:24px;height:24px;border-radius:9px;background:var(--a);display:grid;place-items:center}
.plan{display:flex;justify-content:space-between;align-items:center;background:var(--surf);border:2px solid transparent;border-radius:22px;padding:14px 18px;margin-bottom:10px}.plan b{font-size:17px}.plan small{display:block;color:var(--mute)}.plan.on{border-color:var(--a);background:var(--soft)}
.fine{text-align:center;color:var(--mute);margin-top:14px;font-size:13px;font-weight:600}
.art{height:440px;position:relative;display:grid;place-items:center}.blob{position:absolute;width:340px;height:340px;border-radius:50%;background:radial-gradient(circle,#3FD1BC55,transparent 68%)}
.fl{position:absolute;display:flex;align-items:center;gap:9px;background:var(--surf);padding:9px 15px 9px 9px;border-radius:20px;box-shadow:0 12px 30px -10px rgba(20,35,60,.2)}.fl.a{left:2px;top:80px}.fl.b{right:0;top:130px}.fl.c{left:36px;bottom:60px}
.ob{text-align:center;margin-bottom:30px}.ob h1{font-size:36px;line-height:1.1;letter-spacing:-1.2px}.ob p{color:var(--mute);margin:14px 20px;font-size:16px}.dots{display:flex;gap:6px;justify-content:center;margin-top:20px}.dots i{width:7px;height:7px;border-radius:4px;background:#C9D0D9}.dots i.on{width:22px;background:var(--a)}
.mi{font-family:'Material Icons Round';font-weight:normal;font-style:normal;line-height:1;display:inline-block;white-space:nowrap;direction:ltr;-webkit-font-feature-settings:'liga';flex:none}
.badge{border-radius:50%}
.actpill{display:flex;gap:18px;background:var(--surf);border-radius:30px;padding:11px 16px;box-shadow:0 2px 10px rgba(20,35,60,.07)}
.textbtn{color:var(--a);font-weight:700;background:var(--surf);border-radius:22px;padding:10px 16px;white-space:nowrap}
.cancel{color:var(--a);font-weight:600}
.hero .big{font-size:40px}
.tile{grid-template-columns:34px 1fr auto}.tile small{white-space:nowrap;overflow:hidden;font-size:12px}.tile>b{font-size:18px;margin-top:6px;grid-column:1/-1}
.tile.add{display:flex;flex-direction:column;justify-content:center;align-items:center;color:var(--a);background:var(--soft);border:1.5px solid var(--a);box-shadow:none}.tile.add>b{margin:2px 0 0;font-size:15px}
.grid2{gap:9px}
.trow{display:flex;justify-content:space-between;align-items:center;margin-bottom:6px}.trow>b{font-size:16px}.trow>span{color:var(--a);font-weight:600;font-size:13px}.grp{display:flex;gap:8px;align-items:center}
.hrow{display:flex;justify-content:space-between;align-items:flex-start}
.chg{border-radius:14px;padding:3px 9px;font-size:12px;font-weight:700;white-space:nowrap}.chg.good{background:#23996A1f;color:#23996A}.chg.bad{background:#DC584522;color:#DC5845}
.fc{color:#4C8FE0;font-weight:700;margin:6px 0 2px;font-size:14px}
.empty{display:flex;flex-direction:column;align-items:center;gap:6px;padding:12px 0;color:var(--mute)}.empty b{color:var(--ink)}
.tag{display:inline-block;margin-top:3px;font-size:11px;font-weight:700;color:#C48A1E;background:#C48A1E22;border-radius:8px;padding:2px 8px}
.row .m b,.row .m small{overflow:hidden;text-overflow:ellipsis}
.row .m small{max-width:200px}
.search span{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.bud+.bud{margin-top:10px}.bud .row{padding:4px 0 0}.card.tight{padding:12px 16px;margin-bottom:9px;border-radius:22px}
.pct{font-size:16px;color:var(--a)}.p{font-style:normal;color:var(--mute);font-size:12px;width:34px;text-align:right}
.loan{color:#C48A1E!important}.free{color:#4C8FE0!important}
.card>small{display:block}.note{display:block;color:var(--mute);font-size:12px;margin:8px 0 0;line-height:1.4}p.note{margin:0 8px 12px}.c{text-align:center}
.donut{margin:6px auto 0;width:180px;height:180px}.donut b{font-size:17px;letter-spacing:0}
.rrow{display:flex;align-items:center;gap:9px;padding:5px 0}.rrow>span:nth-child(2){flex:1;white-space:nowrap;overflow:hidden}.rrow>b{font-weight:600;white-space:nowrap}
.promo div{flex:1}.promo b{display:block}.promo small{display:block;opacity:.8}
.btns span{display:flex;justify-content:center;align-items:center;gap:5px}.btns.left span{flex:0 0 auto;padding:9px 20px}
.cta{display:flex;justify-content:center;align-items:center;gap:6px}.link{display:flex;justify-content:center;align-items:center;gap:6px;color:var(--a);font-weight:700;padding:9px 0 2px}
.acchead{display:flex;align-items:center;gap:10px;margin-bottom:10px;font-weight:700}.acchead .badge{background:rgba(255,255,255,.2)!important}
.fab.solo{position:absolute;right:20px;bottom:24px}
.sch{display:flex;justify-content:space-between;align-items:center;gap:10px;padding:7px 0}.sch b{white-space:nowrap}.sch small{display:block;font-size:11px}
.frow{display:flex;align-items:center;gap:10px;padding:10px 0;font-weight:600}.frow>span{white-space:nowrap}.frow em{flex:1;text-align:right;font-style:normal;font-weight:500;color:var(--mute);white-space:nowrap;overflow:hidden}
.input{display:flex;justify-content:center;align-items:center;gap:8px;background:var(--line);border-radius:15px;font-size:26px;font-weight:700;padding:9px;margin:5px 0 8px}.input i{font-style:normal;font-size:15px;color:var(--mute)}
.input.txt{justify-content:flex-start;font-size:15px;font-weight:600;padding:13px 14px;min-height:45px}.input.hint{color:var(--mute);font-weight:500}
.padbox{position:absolute;left:0;right:0;bottom:0;background:var(--surf);padding:10px 14px 18px;border-radius:26px 26px 0 0;box-shadow:0 -8px 24px -12px rgba(20,35,60,.2)}
.keys.three-k{grid-template-columns:repeat(3,1fr)}.keys.three-k span{background:var(--line);height:42px}
.sws{row-gap:14px}.swc{text-align:center}.swc .sw{margin:0 auto 5px}.swc small{font-size:11px}.sws.six{grid-template-columns:repeat(6,1fr);gap:10px}.sws.six .sw{width:38px;height:38px;border-radius:50%}
.step{display:flex;gap:10px;align-items:center;padding:7px 0;font-weight:600}
.switch{display:flex;justify-content:space-between;align-items:center;gap:12px;padding:6px 0;font-weight:600}.switch i{width:46px;height:28px;border-radius:16px;background:var(--a);position:relative;flex:none}.switch i:after{content:"";position:absolute;width:22px;height:22px;border-radius:50%;background:#fff;right:3px;top:3px}.switch i.off{background:var(--line)}.switch i.off:after{right:auto;left:3px}
.feat{padding:6px 0}.feat span{width:auto;height:auto;background:none;display:block;font-weight:600}
.paytop{margin-bottom:12px}.paytop h1{margin-top:8px}
.art{height:330px}.dots i{width:7px}
.curs{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:12px}.cur{border-radius:16px;padding:11px;background:var(--line);border:2px solid transparent}.cur small{display:block}.cur.on{border-color:var(--a);background:var(--soft)}
.btns span .mi,.btns.left span .mi,.card.list .btns .mi{flex:none;padding:0;background:none;border-radius:0}.hint-row{display:flex;align-items:center;gap:8px;color:var(--mute);font-size:12px;padding:2px 0 6px}.hint-row span:not(.mi){flex:1}.hint-row b{color:var(--a);font-size:13px}
.three b{font-size:15px;white-space:nowrap}.head h1{white-space:nowrap}.head.sm h1{white-space:normal}
"""

SHEETS = [
    ("01-glavnaya", [("Главная", home), ("Главная · ниже", home2), ("Главная · ещё ниже", home3), ("Записи", records)]),
    ("02-statistika", [("Баланс", balance), ("Баланс · ниже", savings), ("Расходы", spending), ("Обзор", overview)]),
    ("03-otchet-plany", [("Отчёт", report), ("Планы", plans), ("Бюджеты", budgets), ("Бюджет", budget_detail)]),
    ("04-razdely", [("Плановые платежи", planned), ("Цели", goals), ("Долги", debts), ("Кредиты", loans)]),
    ("05-kredit-nastroyki", [("Кредит", loan), ("Счёт", account), ("Уведомления", notifications), ("Настройки", settings)]),
    ("06-tema-plus", [("Тема", theme), ("Платежи из сообщений", sms), ("Подписка Плюс", paywall), ("Экран запуска", splash)]),
    ("07-nachalo", [("Приветствие", intro), ("Выбор валюты", onboard), ("Новая запись", new_record), ("Новый счёт", account_form)]),
    ("08-formy", [("Новый бюджет", budget_form), ("Новая цель", goal_form), ("Новый долг", debt_form)]),
]


# ---------- новое: бенто, пошаговое добавление, быстрый доступ, удаление свайпом ----------
def bento():
    def tile(cls, body):
        return f'<div class="bt {cls}">{body}</div>'
    dots = "".join(f'<i style="background:{c}"></i>' for c in ["#0F9D96", "#4E9A66", "#3B7DD8", "#7C5CD6", "#D4588A", "#E07A2F", "#000"])
    cols = "".join(f'<i style="height:{h}%"></i>' for h in [40, 62, 48, 75, 55, 88, 66, 100])
    g = (tile("accounts", f'<em>∞</em><b>Любое число счетов</b>')
         + tile("photo", f'<em>300<span> МБ</span></em><b>300 МБ для фото</b>')
         + tile("charts w2", f'<div class="cols-mini">{cols}</div><b>Графики и обзор года</b>')
         + tile("colors w2", f'<div class="dots-row">{dots}</div><b>Все цвета и чёрный режим</b>')
         + tile("smart w2", f'{mi("auto_fix_high", 38)}<b>Бюджет по вашим тратам</b>')
         + tile("plans w2", '<div class="icorow">' + "".join(badge(i, c, 38) for i, c in [("speed", "#2DD4BF"), ("calendar_month", SLATE), ("flag", BLUE), ("swap_horiz", GOLD), ("percent", RED)])
                + '</div><b>Больше бюджетов, платежей, целей, долгов и кредитов</b>')
         + tile("s3", f'{mi("grid_view", 28, "var(--a)")}<b>Выбор подкатегорий в записях</b>')
         + tile("s3", f'{mi("search", 28, "var(--a)")}<b>Поиск по сумме</b>')
         + tile("s3", f'{mi("table_chart", 28, "var(--a)")}<b>Выгрузка в CSV</b>'))
    return (head("Подписка Плюс", back=True) + f'<div class="plushead">{brand(48)}<h1>Плюс</h1></div><div class="bento">{g}</div>'
            + '<p class="note c tiny">Уведомления, валюты, страховочные копии и резервная копия данных остаются бесплатными. Если подписка закончится, ничего не удалится: просто нельзя будет добавлять новое сверх лимита.</p>'
            + '<p class="note c tiny">Цены подписки пока не загрузились. Проверьте интернет и попробуйте позже.</p><div class="fine">Не сейчас</div>')


def wiz(title, step, body, cta="Далее", summary=""):
    left = f'<span class="round">{mi("arrow_back", 20)}</span>' if step > 1 else '<span class="cancel">Отмена</span>'
    prog = "".join(f'<i class="{"on" if i < step else ""}"></i>' for i in range(3))
    sm = f'<div class="sum">{summary}</div>' if summary else ""
    return f'<div class="head sm">{left}<div class="ttl"><h1>{title}</h1></div></div><div class="steps">{prog}</div>{sm}{body}<div class="wizcta"><div class="cta">{cta}</div></div>'


def amount_step(kind):
    keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9", ",", "0", "⌫"]
    pad = "".join(f'<span>{mi("backspace", 24) if k == "⌫" else k}</span>' for k in keys)
    names = ["Расход", "Доход", "Перевод"]
    val = ["245<span>,50 смн</span>", "13 500<span> смн</span>", "500<span> смн</span>"][kind]
    body = (seg(names, kind) + f'<div class="amount big-a">{val}</div><div class="chips mid-c"><span>{mi("currency_exchange", 15)} TJS</span><span>{mi("content_copy", 15)} Из шаблона</span></div>'
            + f'<div class="keys three-k tall">{pad}</div>')
    return wiz(names[kind], 1, body)


def cats(title, items, on, step, summary, cta="Далее", extra=""):
    g = "".join(f'<div class="cg{" on" if i == on else ""}">{badge(ic, c, 46)}<small>{n}</small></div>' for i, (ic, c, n) in enumerate(items))
    return wiz(title, step, f'<div class="q">Категория</div><div class="cgrid">{g}</div>{extra}', cta, summary)


EXP = [("shopping_cart", GREEN, "Продукты"), ("restaurant", ORANGE, "Кафе и рестораны"), ("home", BLUE, "Жильё"),
       ("directions_bus", VIOLET, "Транспорт"), ("directions_car", GOLD, "Автомобиль"), ("shopping_bag", RED, "Покупки"),
       ("wifi", TEAL, "Связь и интернет"), ("medical_services", PINK, "Здоровье"), ("sports_esports", OLIVE, "Отдых"),
       ("family_restroom", SLATE, "Семья и дети"), ("account_balance", BROWN, "Финансовые расходы"), ("swap_horiz", GRAY, "Долги и займы"),
       ("grid_view", TEAL, "Прочее")]
INC = [("work", GREEN, "Зарплата"), ("handyman", VIOLET, "Подработка"), ("redeem", RED, "Подарки и помощь"),
       ("percent", BROWN, "Проценты и кешбэк"), ("undo", TEAL, "Возвраты"), ("swap_horiz", GRAY, "Долги и займы")]

ACCS = [("payments", GREEN, "Наличные", "9 351,90 смн"), ("credit_card", BLUE, "Карта Алиф", "13 622,94 смн"), ("savings", RED, "Сбережения", "21 420 смн"),
        ("payments", GOLD, "Доллары", "925,69 $"), ("credit_card", PINK, "Карта в рублях", "20 212 ₽"), ("show_chart", OLIVE, "Инвестиции", "2 000 $")]


def acc_grid(on, off=-1):
    return '<div class="agrid">' + "".join(
        f'<div class="at{" on" if i == on else ""}{" off" if i == off else ""}"><div>{badge(ic, c, 30)}<small>{n}</small></div><b>{v}</b></div>'
        for i, (ic, c, n, v) in enumerate(ACCS)) + "</div>"


DETAILS = card(f'<div class="frow"><span>Дата и время</span><em>Сегодня, 22:04</em>{mi("chevron_right", 20)}</div>'
               f'<div class="frow"><span>Подробности</span><em>Заметка, метки, фото</em>{mi("chevron_right", 20)}</div>', "tight")


def e1():
    return amount_step(0)


def e2():
    return cats("Расход", EXP, 0, 2, "<b>245,50 смн</b>",
                extra=f'<div class="chips sub"><span class="on">Все продукты</span><span>Магазин у дома</span><span>Рынок</span></div>')


def e3():
    return wiz("Расход", 3, '<div class="q">Откуда</div>' + acc_grid(0) + DETAILS, "Сохранить", f'<b>245,50 смн</b>{badge("shopping_cart", GREEN, 24)}Продукты')


def i1():
    return amount_step(1)


def i2():
    return wiz("Доход", 2, '<div class="q">На какой счёт</div>' + acc_grid(1), "Далее", "<b>13 500 смн</b>")


def i3():
    return cats("Доход", INC, 0, 3, f'<b>13 500 смн</b>{badge("credit_card", BLUE, 24)}Карта Алиф', "Сохранить", DETAILS)


def t1():
    return amount_step(2)


def t2():
    return wiz("Перевод", 2, '<div class="q">Откуда</div>' + acc_grid(1), "Далее", "<b>500 смн</b>")


def t3():
    return wiz("Перевод", 3, '<div class="q">Куда</div>' + acc_grid(2, off=1) + DETAILS, "Сохранить",
               f'<b>500 смн</b>{badge("credit_card", BLUE, 24)}Карта Алиф {mi("arrow_forward", 16)}')


def fan(items, numbers=False):
    out = ""
    for k, (x, y, ic, label) in enumerate(items):
        n = f'<i>{k + 1}</i>' if numbers else ""
        out += f'<div class="fanb" style="left:{x}px;top:{y}px"><span>{mi(ic, 28)}{n}</span><small>{label}</small></div>'
    return out


def hold():
    return (home() + '<div class="dim"></div>'
            + fan([(294, 586, "swap_horiz", "Перевод"), (196, 628, "south_west", "Доход"), (140, 718, "handshake", "Долг")])
            + f'<div class="fab pressed">{mi("close", 30, "#fff")}</div>')


def settings_new():
    return settings().replace(srow("palette", "#0F9D96", "Тема", "Бирюзовый"),
                              srow("palette", "#0F9D96", "Тема", "Бирюзовый") + '<div class="newrow">' + srow("bolt", GOLD, "Быстрый доступ", "3 кнопки") + "</div>")


def quick():
    mini = ('<div class="demo">' + fan([(238, 20, "swap_horiz", "Перевод"), (140, 62, "south_west", "Доход"), (88, 146, "handshake", "Долг")], True)
            + f'<div class="demofab">{mi("add", 30, "#fff")}</div></div>')

    def slot(n, ic, c, name):
        return f'<div class="row s"><em class="num">{n}</em>{badge(ic, c, 34)}<div class="m"><b>{name}</b></div><div class="r"><small>Изменить</small></div>{mi("chevron_right", 18, "var(--mute)")}</div>'
    return (head("Быстрый доступ", back=True) + card(mini + '<p class="note c">Зажмите «+» — появятся три кнопки. Обычное нажатие по-прежнему открывает расход.</p>')
            + sect("Кнопки") + card(slot(1, "swap_horiz", VIOLET, "Перевод") + slot(2, "south_west", GREEN, "Доход") + slot(3, "handshake", GOLD, "Новый долг"), "list")
            + card('<div class="link">Вернуть рекомендуемые</div>', "tight"))


def picker():
    acts = [("south_east", RED, "Расход", ""), ("south_west", GREEN, "Доход", "реком."), ("swap_horiz", VIOLET, "Перевод", "реком."),
            ("handshake", GOLD, "Новый долг", "реком."), ("speed", "#2DD4BF", "Новый бюджет", ""), ("event_repeat", SLATE, "Плановый платёж", ""),
            ("flag", BLUE, "Новая цель", ""), ("percent", RED, "Новый кредит", ""), ("account_balance_wallet", GREEN, "Новый счёт", ""), ("content_copy", TEAL, "Запись из шаблона", "")]
    rows = "".join(f'<div class="row s">{badge(ic, c, 30)}<div class="m"><b>{n}</b></div>' + (f'<span class="tag">{t}</span>' if t else "")
                   + mi("radio_button_checked" if n == "Перевод" else "radio_button_unchecked", 22, "var(--a)" if n == "Перевод" else "var(--mute)") + "</div>"
                   for ic, c, n, t in acts)
    return '<div class="grab"></div><div class="q">Кнопка 1</div>' + card(rows, "list")


def swiped(body):
    return f'<div class="swipe"><div class="del">{mi("delete", 24, "#fff")}<span>Удалить</span></div><div class="front">{body}</div></div>'


def del_budgets():
    return (head("Бюджеты", ["add"], back=True) + card(budget_row("local_cafe", ORANGE, "Кофе на неделю", "0 смн", "90 смн", 0, "Осталось 90 смн"), "tight")
            + swiped(card(budget_row("checkroom", RED, "Одежда на год", "7 498 смн", "7 000 смн", 107, "Превышено на 498 смн", True), "tight"))
            + card(budget_row("speed", TEAL, "Отпуск", "3 931 смн", "5 000 смн", 79, "Осталось 1 069 смн"), "tight")
            + card(budget_row("payments", GREEN, "Наличные", "0 смн", "2 000 смн", 0, "Осталось 2 000 смн"), "tight")
            + '<p class="note c">Смахните карточку справа налево</p>')


def del_debts():
    def d(name, sub, amount, of):
        return card(row("swap_horiz", GOLD, name, sub, amount, of), "list")
    return (head("Долги", ["add"], back=True) + sect("Мне должны") + swiped(d("Фаррух", "Вернуть до 3 дек. 2026", "600 смн", "из 1 000 смн"))
            + d("Бахтиёр", "Вернуть до 3 нояб. 2026", "100 $", "из 100 $") + sect("Я должен") + d("Брат", "Вернуть до 28 дек. 2026", "2 000 смн", "из 2 000 смн"))


def del_pays():
    def p(ic, name, date, amount):
        return card(f'<div class="row">{badge(ic, SLATE)}<div class="m"><b>{name}</b><small class="neg">{date}</small></div><div class="r"><b class="neg">{amount}</b></div></div>'
                    f'<small>по подтверждению</small><div class="btns"><span class="tonal">{mi("check", 17)} Записать</span><span>Пропустить</span></div>', "tight")
    return (head("Платежи", ["add"], back=True) + sect("Предстоящие") + p("vpn_key", "Аренда квартиры", "чт, 15 октября", "−2 500 смн")
            + swiped(p("redeem", "Подарок на свадьбу", "ср, 4 ноября", "−1 000 смн")) + p("school", "Кружок по рисованию", "чт, 5 ноября", "−80 смн"))


def confirm():
    return (del_budgets() + '<div class="dim"></div><div class="dialog"><b>Удалить бюджет «Одежда на год»?</b><p>Записи останутся.</p>'
            '<div><span>Отмена</span><span class="neg">Удалить</span></div></div>')


NEW_CSS = """
.chips span .mi{border:0;padding:0;background:none}.cgrid{margin-bottom:10px}.demo+p.note{margin-top:12px}
.bento{display:grid;grid-template-columns:repeat(6,1fr);gap:8px;grid-auto-flow:row}
.bt{grid-column:span 3;background:var(--surf);border-radius:22px;padding:11px 13px;display:flex;flex-direction:column;justify-content:flex-end;gap:6px;min-height:84px;overflow:hidden}
.bt b{font-size:13px;line-height:1.2}.bt.s3{grid-column:span 2;min-height:92px;padding:10px}.bt.s3 b{font-size:11.5px}
.bt.w2{grid-column:span 6;min-height:0}.bt.charts{grid-column:span 3}.bt.colors{grid-column:span 3}
.bt em{font-style:normal;font-size:38px;font-weight:800;letter-spacing:-1.5px;line-height:1;color:var(--a)}.bt em span{font-size:15px;letter-spacing:0}
.bt.accounts{background:linear-gradient(140deg,#0A6F6B,#3FD1BC);color:#fff}.bt.accounts em{color:#fff;font-size:48px}
.bt.smart{background:linear-gradient(120deg,#4F46A8,#8B6CE0 60%,#C45FA0);color:#fff;flex-direction:row;align-items:center;justify-content:flex-start;gap:12px;min-height:60px}.bt.smart b{font-size:16px}
.cols-mini{display:flex;gap:5px;align-items:flex-end;height:36px}.cols-mini i{flex:1;background:var(--a);border-radius:4px}
.dots-row{display:flex;flex-wrap:wrap;gap:5px;height:36px;align-content:center}.dots-row i{width:15px;height:15px;border-radius:50%;box-shadow:0 0 0 1px var(--line)}
.icorow{display:flex;justify-content:space-between}
.plushead{display:flex;align-items:center;justify-content:center;gap:12px;margin:-4px 0 10px}.plushead h1{font-size:30px}
p.note.tiny{font-size:10.5px;margin:7px 4px 0}.bento+p+p+.fine{margin-top:7px}
.steps{display:flex;gap:6px;margin:-4px 2px 12px}.steps i{flex:1;height:4px;border-radius:4px;background:var(--line)}.steps i.on{background:var(--a)}
.sum{display:flex;align-items:center;gap:8px;background:var(--surf);border-radius:18px;padding:10px 14px;margin-bottom:10px;color:var(--mute);font-weight:600}.sum b{color:var(--ink);font-size:18px;margin-right:auto}
.q{font-size:20px;font-weight:750;margin:4px 6px 10px}
.wizcta{position:absolute;left:18px;right:18px;bottom:22px}
.amount.big-a{font-size:60px;margin:26px 0 14px}
.mid-c{justify-content:center}.chips span{display:flex;align-items:center;gap:5px}
.keys.three-k.tall{position:absolute;left:18px;right:18px;bottom:90px}.keys.three-k.tall span{height:62px;background:var(--surf);font-size:26px}
.cgrid{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}.cg{background:var(--surf);border:2px solid transparent;border-radius:22px;padding:8px 4px;height:90px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:5px;text-align:center}.cg small{font-size:11px;font-weight:600;line-height:1.15}.cg.on{border-color:var(--a);background:var(--soft)}
.chips.sub{margin-top:9px;gap:6px}.chips.sub span{padding:6px 10px}
.agrid{display:grid;grid-template-columns:1fr 1fr;gap:9px;margin-bottom:10px}.at{background:var(--surf);border:2px solid transparent;border-radius:20px;padding:11px 12px}.at>div{display:flex;align-items:center;gap:8px}.at small{color:var(--mute);font-weight:600;font-size:12px;white-space:nowrap}.at>b{display:block;font-size:16px;margin-top:7px}.at.on{border-color:var(--a);background:var(--soft)}.at.off{opacity:.35}
.card+.wizcta{bottom:22px}
.dim{position:absolute;inset:0;background:rgba(3,6,10,.72);z-index:3}
.fanb{position:absolute;z-index:4;display:flex;flex-direction:column;align-items:center;width:84px;margin-left:-14px;color:#fff}.fanb>span{position:relative;width:60px;height:60px;border-radius:50%;background:#2A3645;display:grid;place-items:center;box-shadow:0 10px 24px -6px rgba(0,0,0,.6),inset 0 0 0 1px rgba(255,255,255,.14)}.fanb small{font-weight:700;margin-top:4px;font-size:12px}
.fanb i{position:absolute;top:-4px;right:-4px;width:21px;height:21px;border-radius:50%;background:var(--a);color:#06201d;font-style:normal;font-weight:800;font-size:12px;display:grid;place-items:center}
.fab.pressed{position:absolute;right:16px;bottom:18px;z-index:4}
.holdhint{position:absolute;z-index:4;left:20px;bottom:34px;width:112px;color:#C8D1DC;font-size:12px;font-weight:600}
.newrow{border:2px solid var(--a);border-radius:16px;margin:2px -8px;padding:0 6px;background:var(--soft)}
.demo{position:relative;height:250px;border-radius:18px;background:var(--bg);overflow:hidden}.demofab{position:absolute;right:20px;bottom:18px;width:64px;height:64px;border-radius:26px;background:linear-gradient(140deg,#0F9D96,#35C9B5);display:grid;place-items:center}
.demo .fanb{color:var(--ink)}.demo .fanb>span{color:#fff}
.num{font-style:normal;width:22px;height:22px;border-radius:50%;background:var(--soft);color:var(--a);font-weight:800;font-size:12px;display:grid;place-items:center;flex:none}
.row.s .tag{margin:0}
.swipe{position:relative;margin-bottom:9px}.swipe .front{transform:translateX(-96px)}.swipe .front .card{margin:0}.swipe .del{position:absolute;right:0;top:0;bottom:0;width:86px;border-radius:22px;background:#DC5845;color:#fff;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;font-weight:700;font-size:12px}
.dialog{position:absolute;z-index:4;left:34px;right:34px;top:330px;background:var(--surf);border-radius:28px;padding:22px}.dialog b{font-size:18px;display:block}.dialog p{color:var(--mute);margin:10px 0 18px}.dialog div{display:flex;justify-content:flex-end;gap:26px;font-weight:700}.dialog div span:first-child{color:var(--a)}
"""

NEW_SHEETS = [
    ("09-plus-bento", [("Подписка Плюс · бенто", bento)]),
    ("10-rashod", [("1 · Сумма", e1), ("2 · Категория", e2), ("3 · Откуда", e3)]),
    ("11-dohod", [("1 · Сумма", i1), ("2 · На какой счёт", i2), ("3 · Категория", i3)]),
    ("12-perevod", [("1 · Сумма", t1), ("2 · Откуда", t2), ("3 · Куда", t3)]),
    ("13-bystryj-dostup", [("Долгое нажатие на «+»", hold), ("Настройки", settings_new), ("Быстрый доступ", quick), ("Выбор действия", picker)]),
    ("14-udalenie", [("Бюджеты", del_budgets), ("Долги", del_debts), ("Платежи", del_pays), ("Подтверждение", confirm)]),
]

FONT = '<link href="https://fonts.googleapis.com/icon?family=Material+Icons+Round" rel="stylesheet">'

for DARK in (False, True):
    for name, screens in SHEETS + NEW_SHEETS:
        body = "".join(f'<div class="wrap"><div class="cap">{title}</div><div class="phone{" dark" if DARK else ""}">{status()}{fn()}</div></div>'
                       for title, fn in screens)
        name += "-temnaya" if DARK else ""
        page = "body{background:#05070A}.cap{color:#E8ECF2}" if DARK else ""
        (OUT / f"{name}.html").write_text(f'<!doctype html><meta charset="utf-8">{FONT}<style>{CSS}{NEW_CSS}body{{width:{len(screens) * 424 + 24}px}}{page}</style><body><div class="sheet">{body}</div>')
        print(name)
