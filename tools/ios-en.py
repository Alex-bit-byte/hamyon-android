#!/usr/bin/env python3
"""Английский перевод из iPhone-версии по русскому тексту: tools/ios-en.py "Быстрый доступ" ["…" …]
Без точного совпадения показывает похожие ключи. -s "кусок": все ключи, где он встречается."""
import difflib, json, pathlib, sys

IOS = pathlib.Path(__file__).resolve().parents[1].parent / "Hamyon"
if not IOS.exists():
    IOS = pathlib.Path.home() / "Documents/replika/Hamyon"
FILES = ["Hamyon/Localizable.xcstrings", "HamyonWidgets/Localizable.xcstrings", "Hamyon/IconWords.xcstrings", "Hamyon/InfoPlist.xcstrings"]


def english(entry):
    en = entry.get("localizations", {}).get("en", {})
    if "stringUnit" in en:
        return en["stringUnit"]["value"]
    return json.dumps(en, ensure_ascii=False) if en else None


table = {}
for name in FILES:
    for key, entry in json.load(open(IOS / name))["strings"].items():
        table.setdefault(key, english(entry))

args = sys.argv[1:]
if args[:1] == ["-s"]:
    for key, value in table.items():
        if args[1].lower() in key.lower():
            print(f"{key!r} -> {value!r}")
    sys.exit()
for text in args:
    if text in table:
        print(f"{text!r} -> {table[text]!r}")
    else:
        print(f"{text!r}: точного нет, похожие:")
        for near in difflib.get_close_matches(text, table, n=4, cutoff=0.55):
            print(f"    {near!r} -> {table[near]!r}")
