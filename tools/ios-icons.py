#!/usr/bin/env python3
"""Каталог значков категорий из iPhone-версии: tools/ios-icons.py
Переписывает (руками эти файлы не править):
  logic/.../CategoryIconsData.kt   темы, имена SF Symbols, русские и английские слова для подбора
  app/.../ui/format/IconTitles.kt  имя значка и темы -> строка подписи
  app/src/main/res/values*/strings_icons.xml  подписи на русском и английском"""
import json, pathlib, re

ROOT = pathlib.Path(__file__).resolve().parents[1]
IOS = ROOT.parent / "Hamyon"
if not (IOS / "Hamyon").exists():
    IOS = pathlib.Path.home() / "Documents/replika/Hamyon"

swift = (IOS / "Hamyon/Model/CategoryIcons.swift").read_text()
words_en = json.loads((IOS / "Hamyon/IconWords.xcstrings").read_text())["strings"]
texts = json.loads((IOS / "Hamyon/Localizable.xcstrings").read_text())["strings"]

groups = []
for block in swift.split('Group(title: "')[1:]:
    icons = re.findall(r'Icon\("([^"]+)", "([^"]+)", "([^"]*)"\)', block)
    groups.append((block[: block.index('"')], icons))

def english(text):
    # Без перевода (имя собственное) остаётся как есть.
    return texts[text].get("localizations", {}).get("en", {}).get("stringUnit", {}).get("value", text)

def words(symbol):
    entry = words_en.get(symbol, {}).get("localizations", {}).get("en")
    return entry["stringUnit"]["value"] if entry else ""

def resource(symbol):
    return "icon_" + symbol.replace(".", "_")

def quoted(text):
    return '"' + text.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'

def xml(text):
    return text.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')

data = ["// Сделано из iPhone-версии: tools/ios-icons.py. Руками не править.", "package com.azizov.hamyon.logic", "",
        "internal fun categoryIconGroups(): List<CategoryIcons.Group> = listOf("]
data += [f"    CategoryIcons.Group({quoted(title)}, group{i}())," for i, (title, _) in enumerate(groups, 1)]
data += [")"]
for i, (_, icons) in enumerate(groups, 1):
    data += ["", f"private fun group{i}() = listOf("]
    data += [f"    CategoryIcons.Icon({quoted(s)}, {quoted(w)}, {quoted(words(s))})," for s, _, w in icons]
    data += [")"]
(ROOT / "logic/src/main/kotlin/com/azizov/hamyon/logic/CategoryIconsData.kt").write_text("\n".join(data) + "\n")

titles = ["// Сделано из iPhone-версии: tools/ios-icons.py. Руками не править.", "package com.azizov.hamyon.ui.format", "",
          "import com.azizov.hamyon.R", "", "/** Подпись значка (для TalkBack) по имени SF Symbol; для незнакомого — «Значок». */",
          "fun iconTitle(symbol: String): Int = when (symbol) {"]
titles += [f"    {quoted(s)} -> R.string.{resource(s)}" for _, icons in groups for s, _, _ in icons]
titles += ["    else -> R.string.category_icon", "}", "", "/** Название темы значков; тема задана русским названием из каталога. */",
           "fun iconGroupTitle(group: String): Int = when (group) {"]
titles += [f"    {quoted(title)} -> R.string.icon_group_{i}" for i, (title, _) in enumerate(groups, 1)]
titles += ["    else -> R.string.category_icon", "}"]
(ROOT / "app/src/main/java/com/azizov/hamyon/ui/format/IconTitles.kt").write_text("\n".join(titles) + "\n")

for folder, say in (("values", lambda t: t), ("values-en", english)):
    out = ['<?xml version="1.0" encoding="utf-8"?>', "<!-- Сделано из iPhone-версии: tools/ios-icons.py. Руками не править. -->", "<resources>"]
    out += [f'    <string name="icon_group_{i}">{xml(say(title))}</string>' for i, (title, _) in enumerate(groups, 1)]
    out += [f'    <string name="{resource(s)}">{xml(say(t))}</string>' for _, icons in groups for s, t, _ in icons]
    out += ["</resources>"]
    path = ROOT / f"app/src/main/res/{folder}/strings_icons.xml"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("\n".join(out) + "\n")

print(len(groups), "тем,", sum(len(i) for _, i in groups), "значков")
