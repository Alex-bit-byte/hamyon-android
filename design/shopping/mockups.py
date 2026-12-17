#!/usr/bin/env python3
"""Макет «Списка покупок» в нынешнем тёмном стиле приложения. Только картинка."""
import pathlib, subprocess
OUT = pathlib.Path(__file__).parent
FONT = (OUT / "../../app/src/main/res/font/manrope.ttf").resolve().as_uri()
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

def i(n, s=22, c=""):
    return f'<span class="mi" style="font-size:{s}px;{"color:"+c if c else ""}">{n}</span>'

def badge(n, c, s=40):
    return f'<span class="dot" style="width:{s}px;height:{s}px;color:{c};background:{c}22">{i(n, int(s*.52))}</span>'

def phone(cap, body, bottom=""):
    return (f'<figure><figcaption>{cap}</figcaption><div class="phone"><div class="st"><b>9:41</b><span>{i("signal_cellular_alt",15)}{i("wifi",15)}{i("battery_full",15)}</span></div>'
            f'{body}{bottom}</div></figure>')

def tile(ic, c, t, s, new=False):
    return f'<div class="tile{" new" if new else ""}">{badge(ic,c)}<b>{t}</b><em>{s}</em></div>'

nav = ('<div class="nav"><div class="bar">' + "".join(f'<span class="{"on" if t=="Планы" else ""}">{i(ic)}<em>{t}</em></span>' for ic,t in
       (("home","Главная"),("receipt_long","Записи"),("pie_chart","Статистика"),("event","Планы"))) + f'</div><span class="fab">{i("add",30)}</span></div>')

plans = phone("1. Планы: плитка на пустом месте",
    f'<div class="title">Планы<span class="icons">{i("format_list_bulleted")}{i("settings")}</span></div><div class="grid">'
    + tile("speed","#6FA8FF","Бюджеты","Превышено: 2 из 8") + tile("calendar_month","#9DB0C3","Платежи",'<u>Просрочен: чт, 15 октября</u>')
    + tile("flag","#4C8DE8","Цели","Накоплено 15 100 смн") + tile("swap_horiz","#D1A12E","Долги","Открытых: 4")
    + tile("percent","#E5604E","Кредиты","Осталось 49 443 смн") + tile("shopping_cart","#2FB5B0","Список покупок","Осталось 4 из 7",True)
    + '</div>', nav)

def card(ic,c,name,sub,pct):
    return f'<div class="card"><div class="row">{badge(ic,c)}<div class="two"><b>{name}</b><em>{sub}</em></div>{i("chevron_right",22,"var(--mute)")}</div><div class="track"><i style="width:{pct}%;background:{c}"></i></div></div>'

lists = phone("2. Все списки",
    f'<div class="title">{i("arrow_back",24)}<span class="grow">Покупки</span></div>'
    + card("shopping_cart","#2FB5B0","Продукты","Осталось 4 из 7 · около 182 смн",43)
    + card("medication","#D96B93","Аптека","Осталось 2 из 2",0)
    + card("home","#4C8DE8","Для дома","Всё куплено",100),
    '<div class="btn">＋ Новый список</div>')

def item(name, qty, price="", done=False):
    return f'<div class="item{" done" if done else ""}"><span class="box">{i("check",18) if done else ""}</span><div class="two"><b>{name}</b><em>{qty}</em></div><span class="price">{price}</span></div>'

detail = phone("3. Внутри списка",
    f'<div class="title">{i("arrow_back",24)}<span class="grow">Продукты</span>{i("more_vert")}</div>'
    '<div class="list">' + item("Молоко","2 л","24") + item("Хлеб","1 шт","5") + item("Яйца","10 шт","18") + item("Рис","3 кг","49") + '</div>'
    '<div class="h">В корзине · 3</div><div class="list">' + item("Помидоры","1 кг","22",True) + item("Масло","1 л","28",True) + item("Курица","1,5 кг","36",True) + '</div>',
    '<div class="foot"><div class="chips"><span>+ Сахар</span><span>+ Чай</span><span>+ Лук</span><span>+ Картофель</span></div>'
    f'<div class="input"><span>Добавить товар</span>{i("add",22,"var(--a)")}</div><div class="btn">Записать расход · 86 смн</div></div>')

css = f"""@font-face{{font-family:M;src:url('{FONT}')}}
:root{{--bg:#0D1117;--card:#19202A;--mute:#8B96A5;--a:#6FA8FF;--line:#2A3441}}
*{{box-sizing:border-box;margin:0;padding:0;font-style:normal;text-decoration:none}}
body{{background:#232528;font-family:M;color:#F1F4F8;padding:24px;display:flex;gap:28px}}
.mi{{font-family:'Material Icons Round';line-height:1;display:inline-block;white-space:nowrap;font-feature-settings:'liga'}}
figcaption{{font-size:15px;color:#C5CBD3;margin-bottom:10px}}
.phone{{width:384px;height:832px;background:var(--bg);border-radius:36px;padding:0 16px;position:relative;overflow:hidden}}
.st{{display:flex;justify-content:space-between;padding:14px 8px;font-size:13px}}
.title{{display:flex;align-items:center;justify-content:space-between;gap:12px;font-size:28px;font-weight:800;padding:14px 0 18px}}
.grow{{flex:1}} .icons{{display:flex;gap:22px;background:var(--card);padding:9px 14px;border-radius:30px}}
.grid{{display:grid;grid-template-columns:1fr 1fr;gap:12px}}
.tile{{background:var(--card);border-radius:20px;padding:16px;height:148px;display:flex;flex-direction:column;gap:9px}}
.tile b{{font-size:17px}} .tile em,.two em{{font-size:13px;color:var(--mute)}} .tile u{{color:#E5604E}}
.dot{{display:inline-flex;align-items:center;justify-content:center;border-radius:50%;flex:none}}
.card{{background:var(--card);border-radius:20px;padding:16px;margin-bottom:12px}} .row{{display:flex;align-items:center;gap:12px}}
.two{{flex:1;display:flex;flex-direction:column;gap:3px}} .two b{{font-size:16px}}
.track{{height:6px;background:var(--line);border-radius:3px;margin-top:14px;overflow:hidden}} .track i{{display:block;height:100%}}
.h{{font-size:13px;color:var(--mute);padding:14px 4px 8px}} .chips{{display:flex;gap:8px;overflow:hidden;white-space:nowrap}}
.chips span{{background:var(--card);border:1px solid var(--line);border-radius:30px;padding:8px 14px;font-size:13px}}
.list{{background:var(--card);border-radius:20px;padding:4px 14px}}
.item{{display:flex;align-items:center;gap:14px;padding:10px 0}} .box{{width:26px;height:26px;border-radius:50%;border:2px solid var(--mute);display:flex;align-items:center;justify-content:center;flex:none}}
.price{{font-size:15px;color:var(--mute)}} .done .box{{background:#2FB5B0;border-color:#2FB5B0;color:var(--bg)}} .done b{{color:var(--mute);text-decoration:line-through}}
.btn{{background:linear-gradient(90deg,#2F6BC4,#5390E6);border-radius:28px;text-align:center;padding:16px;font-size:16px;font-weight:700}}
.phone>.btn{{position:absolute;left:16px;right:16px;bottom:28px}}
.foot{{position:absolute;left:16px;right:16px;bottom:24px;display:flex;flex-direction:column;gap:10px}}
.input{{display:flex;justify-content:space-between;align-items:center;background:var(--card);border:1px solid var(--line);border-radius:12px;padding:14px;color:var(--mute);font-size:16px}}
.nav{{position:absolute;left:14px;right:14px;bottom:24px;display:flex;gap:8px}}
.bar{{flex:1;display:flex;justify-content:space-around;background:#1B2430;border:1px solid var(--line);border-radius:30px;padding:8px}}
.bar span{{display:flex;flex-direction:column;align-items:center;gap:2px;font-size:10px}} .bar .on{{color:var(--a)}}
.fab{{width:56px;height:56px;border-radius:20px;background:#5390E6;display:flex;align-items:center;justify-content:center}}"""
page = OUT / "spisok.html"
page.write_text('<meta charset="utf-8"><link href="https://fonts.googleapis.com/icon?family=Material+Icons+Round" rel="stylesheet">'
                f"<style>{css}</style>{plans}{lists}{detail}", encoding="utf-8")
subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", "--allow-file-access-from-files",
                "--virtual-time-budget=5000", "--window-size=1256,912", f"--screenshot={OUT / 'spisok.png'}", page.as_uri()], check=True, capture_output=True)
