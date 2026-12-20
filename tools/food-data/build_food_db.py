#!/usr/bin/env python3
"""把食藥署「食品營養成分資料集」轉成 App 使用的精簡 CSV。

來源：https://data.gov.tw/dataset/8543（政府資料開放授權條款第 1 版）
原始資料為長格式：每個食物 × 每個分析項一列。
輸出為寬格式：每個食物一列，營養素皆為每 100 公克含量。

用法：python3 build_food_db.py <原始 CSV> <輸出 CSV>
"""
import csv
import os
import sys
from collections import Counter, OrderedDict

# 分析項名稱 → 輸出欄位。同一欄位列出多個候選名稱時，以前面的優先。
NUTRIENTS = OrderedDict([
    ("kcal", ["修正熱量", "熱量"]),
    ("protein_g", ["粗蛋白"]),
    ("fat_g", ["粗脂肪"]),
    ("carb_g", ["總碳水化合物"]),
    ("sugar_g", ["糖質總量"]),
    ("fiber_g", ["膳食纖維"]),
    ("sodium_mg", ["鈉"]),
])

OUT_FIELDS = ["id", "name_zh", "alias", "name_en", "category"] + list(NUTRIENTS.keys())


def pick(row, *names):
    for n in names:
        if n in row and row[n] is not None:
            return row[n].strip()
    return ""


def to_number(text):
    text = (text or "").strip().replace(",", "")
    if text in ("", "-", "—"):
        return None
    try:
        return float(text)
    except ValueError:
        return None


def detect_encoding(path):
    with open(path, "rb") as f:
        sample = f.read(200_000)
    for enc in ("utf-8-sig", "cp950", "big5hkscs"):
        try:
            sample.decode(enc)
            return enc
        except UnicodeDecodeError as e:
            # 取樣可能剛好切在多位元組字元中間
            if e.start >= len(sample) - 4:
                return enc
    return "utf-8-sig"


def main(src, dst):
    foods = OrderedDict()
    items = Counter()
    encoding = detect_encoding(src)
    print("編碼：", encoding)
    with open(src, encoding=encoding, newline="") as f:
        reader = csv.DictReader(f)
        print("欄位：", reader.fieldnames)
        for row in reader:
            food_id = pick(row, "整合編號")
            if not food_id:
                continue
            item = pick(row, "分析項")
            items[item] += 1
            food = foods.setdefault(food_id, {
                "id": food_id,
                "name_zh": pick(row, "樣品名稱"),
                "alias": pick(row, "俗名"),
                "name_en": pick(row, "樣品英文名稱"),
                "category": pick(row, "食品分類"),
                "_values": {},
            })
            value = to_number(pick(row, "每100克含量"))
            if value is not None:
                food["_values"][item] = value

    print("前 80 個分析項：")
    for name, count in items.most_common(80):
        print(f"  {name}\t{count}")

    written = 0
    missing = Counter()
    os.makedirs(os.path.dirname(dst) or ".", exist_ok=True)
    with open(dst, "w", encoding="utf-8", newline="") as f:
        writer = csv.writer(f, lineterminator="\n")
        writer.writerow(OUT_FIELDS)
        for food in foods.values():
            values = food["_values"]
            out = [food[k] for k in ("id", "name_zh", "alias", "name_en", "category")]
            for field, candidates in NUTRIENTS.items():
                v = next((values[c] for c in candidates if c in values), None)
                if v is None:
                    missing[field] += 1
                    out.append("")
                else:
                    out.append(str(round(v)) if field == "kcal" else f"{v:.1f}".rstrip("0").rstrip("."))
            if out[OUT_FIELDS.index("kcal")] == "":
                continue  # 沒有熱量的食物不收錄
            writer.writerow(out)
            written += 1

    print(f"食物總數 {len(foods)}，輸出 {written} 筆")
    print("缺值統計：", dict(missing))
    if written < 500:
        sys.exit("輸出筆數過少，可能是欄位名稱改變，請檢查上方的欄位與分析項。")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
