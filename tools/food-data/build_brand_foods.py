#!/usr/bin/env python3
"""把 brands/ 裡各品牌的營養資料整理成 App 內建的 foods_brand.csv。

用法：python3 tools/food-data/build_brand_foods.py
更新某個品牌：改 brands/ 對應的檔案（每個檔案開頭寫了來源與查詢日期），重跑這支，
再把 FoodRepository.kt 的 DATA_VERSION 加一。

輸出的營養素是「一份」的量。沒有公布重量的品項 serving_g 留白、id 以 BP 開頭，App 只讓使用者選幾份；
其他品牌品項的 id 以 BW 開頭。
"""
import csv
import hashlib
import re
from pathlib import Path
from statistics import median

HERE = Path(__file__).parent
SRC = HERE / "brands"
OUT = HERE.parent.parent / "app/src/main/assets/foods_brand.csv"
HEADER = "id,name_zh,alias,category,unit,serving_g,kcal,protein_g,fat_g,carb_g,sugar_g,fiber_g,sodium_mg,tags".split(",")
TAG_ORDER = "奶 蛋 花生 堅果 芝麻 豆 麩 蝦蟹 軟體 魚 芒果 牛 豬 禽 羊 酒".split()

rows = []
ids = set()


def read(name):
    """讀 brands/ 的檔案；以 # 開頭的最後一行是欄位名稱。"""
    head, body = None, []
    with open(SRC / name, newline="", encoding="utf-8") as f:
        for r in csv.reader(f):
            if r and r[0].startswith("#"):
                head = [r[0].lstrip("# "), *r[1:]]
            elif r:
                body.append(dict(zip(head, r)))
    return body


def num(text):
    return float(text) if text not in ("", None) else None


def show(value, digits=1):
    return "" if value is None else f"{round(value, digits):g}"


def add(brand, group, name, *, kcal, unit="份", grams=None, protein=None, fat=None, carb=None,
        sugar=None, fiber=None, sodium=None, tags=(), alias="", key=None):
    prefix = {"摩斯漢堡": "摩斯", "包裝食品": ""}.get(brand, brand)
    # 品名本來就有品牌的（摩斯鱈魚堡）不再重複。
    full = name if not prefix or name.startswith(prefix) else f"{prefix} {name}"
    key = key or hashlib.md5(full.encode()).hexdigest()[:8]
    fid = ("BW" if grams else "BP") + key
    if any(r["name_zh"] == full for r in rows):
        return
    assert fid not in ids, fid
    ids.add(fid)
    rows.append(dict(
        id=fid, name_zh=full, alias=alias, category=f"{brand}・{group}", unit=unit, serving_g=show(grams, 2),
        kcal=show(kcal), protein_g=show(protein), fat_g=show(fat), carb_g=show(carb), sugar_g=show(sugar),
        fiber_g=show(fiber), sodium_mg=show(sodium, 0),
        tags=";".join(t for t in TAG_ORDER if t in set(tags)),
    ))


# ---- 麥當勞 ----
MCD_NAMES = {
    "200021": "玉米湯（小）", "200022": "玉米湯（大）", "200063": "可口可樂（小）", "200064": "可口可樂（中）", "200065": "可口可樂（大）",
    "200066": "可口可樂 zero（小）", "200067": "可口可樂 zero（中）", "200068": "可口可樂 zero（大）",
    "200069": "雪碧（小）", "200070": "雪碧（中）", "200071": "雪碧（大）",
    "200098": "冰無糖紅茶（小）", "200099": "冰無糖紅茶（中）", "200100": "冰無糖紅茶（大）",
    "200101": "冰無糖綠茶（小）", "200102": "冰無糖綠茶（中）", "200103": "冰無糖綠茶（大）",
    "200104": "冰檸檬風味紅茶（小）", "200105": "冰檸檬風味紅茶（中）", "200106": "冰檸檬風味紅茶（大）",
    "200110": "冰奶茶", "200057": "熱奶茶", "200055": "熱紅茶", "200266": "冰蜂蜜奶茶", "200275": "熱蜂蜜奶茶", "200245": "冰蜂蜜紅茶",
    "200108": "冰經典那堤（中）", "200143": "冰經典那堤（大）", "200059": "熱經典那堤（中）", "200128": "熱經典那堤（大）",
    "200123": "熱經典卡布奇諾（中）", "200129": "熱經典卡布奇諾（大）", "200279": "冰經典卡布奇諾",
    "200072": "冰經典美式咖啡", "200058": "熱經典美式咖啡", "200335": "冰金選那堤", "200334": "冰金選美式咖啡（中）",
    "200332": "熱金選美式咖啡", "200339": "冰金選美式咖啡（大）", "200333": "熱金選那堤",
    "200182": "原味麥脆雞腿（棒腿）", "200181": "辣味麥脆雞腿（棒腿）",
}
MCD_ALIAS = {
    "200008": "Big Mac", "200076": "小薯", "200078": "中薯", "200079": "大薯", "200016": "雞塊,麥克雞塊", "200015": "雞塊,麥克雞塊",
    "200170": "雞塊,麥克雞塊", "200017": "勁辣雞堡", "200012": "魚堡", "200007": "雙層吉士堡,雙吉", "200005": "吉士漢堡",
    "200021": "玉米濃湯", "200022": "玉米濃湯", "200063": "可樂", "200064": "可樂", "200065": "可樂",
    "200108": "冰拿鐵", "200143": "冰拿鐵", "200059": "熱拿鐵", "200128": "熱拿鐵", "200335": "冰拿鐵", "200333": "熱拿鐵",
}
MCD_SKIP = {"200340", "200317", "200288"}  # 早餐時段重複的品項、礦泉水
# 官網列的食材 → 成分標示。只標看得出來的。
MCD_PARTS = [
    ("麵包|鬆餅$|可頌|肉桂捲|雞塊|麥脆雞|雞翅|勁辣雞腿排|勁脆雞腿排|麥香雞排|麥香魚片|餅乾|酥杯|蛋捲杯|蘋果派", "麩"),
    ("牛肉餅", "牛"), ("吉事片|牛奶|奶水|奶漿|奶昔|鮮乳|奶油|可頌|蕈菇醬", "奶"), ("液體蛋|洗選蛋|蛋捲杯", "蛋"),
    ("鮮肉餅|洋火腿|培根", "豬"), ("雞塊|雞腿|雞翅|雞排", "禽"), ("魚片", "魚"), ("榛果", "堅果"), ("毛豆", "豆"),
]


def mcd_group(name):
    if re.search("滿福|焙果|鬆餅|蛋堡|薯餅|大早餐", name):
        return "早餐"
    if re.search("堡|大麥克|麥香魚|麥香雞", name):
        return "漢堡"
    if re.search("雞塊|雞翅|麥脆雞|薯條", name):
        return "炸雞薯條"
    if re.search("可樂|雪碧|茶|咖啡|那堤|卡布奇諾|鮮乳|柳丁汁", name) and "冰炫風" not in name:
        return "飲料"
    return "點心沙拉"


for r in read("mcdonalds.csv"):
    if r["編號"] in MCD_SKIP:
        continue
    name = MCD_NAMES.get(r["編號"], r["品名"].replace("(", "（").replace(")", "）"))
    group = mcd_group(name)
    unit = {"漢堡": "個", "飲料": "杯"}.get(group, "份")
    parts = r["食材"].split("/")
    add("麥當勞", group, name, key=r["編號"], unit=unit, alias=MCD_ALIAS.get(r["編號"], ""), kcal=num(r["熱量"]),
        # 玉米湯只寫了粉的重量，不是整碗。
        grams=None if "玉米湯" in name else num(r["重量"]),
        protein=num(r["蛋白質"]), fat=num(r["脂肪"]), carb=num(r["碳水"]), sugar=num(r["糖"]), fiber=num(r["膳食纖維"]), sodium=num(r["鈉"]),
        tags=[t for p, t in MCD_PARTS if any(re.search(p, x) for x in parts)])

shares = {"麥當勞": [(r["品名"], 4 * num(r["蛋白質"]) / num(r["熱量"]), 9 * num(r["脂肪"]) / num(r["熱量"]), 4 * num(r["碳水"]) / num(r["熱量"]))
                 for r in read("mcdonalds.csv") if "冰淇淋" in r["品名"]]}

# ---- 肯德基、摩斯、漢堡王 ----
FRIES = [("（大）", "大薯"), ("（中）", "中薯"), ("（小）", "小薯")]


def fries_alias(name):
    return next((a for s, a in FRIES if "薯" in name and "薯球" not in name and name.endswith(s)), "")


for r in read("kfc.csv"):
    name = r["品名"]
    tags = {"原味蛋撻": ["蛋", "奶", "麩"]}.get(name, [])
    if re.search("脆雞|嫩雞|無骨雞腿|雞塊|QQ球|蝦塊|鱈魚圈", name):
        tags = [*tags, "麩"]
    add("肯德基", r["分類"].replace("漢堡／飯", "漢堡飯類"), name, unit="杯" if r["分類"] == "飲料" else "份", alias=fries_alias(name),
        kcal=num(r["熱量"]), grams=num(r["重量"]), protein=num(r["蛋白質"]), fat=num(r["脂肪"]), carb=num(r["碳水"]), sugar=num(r["糖"]),
        sodium=num(r["鈉"]), tags=tags)

for r in read("mos.csv"):
    name, group = r["品名"], r["分類"]
    tags = []
    if group in ("漢堡", "米漢堡") and re.search("牛|摩斯(吉士)?漢堡", name) and "牛蒡" not in name:
        tags.append("牛")
    if re.search("堡|三明治|貝果|炸|雞塊|雞腿塊|可樂餅|派$", name) and not re.search("珍珠堡|摘鮮綠", name):
        tags.append("麩")
    if "薑燒" in name:
        tags.append("豬")
    if "燒肉" in name:
        tags.append("牛")
    if "海洋" in name:
        tags += ["蝦蟹", "軟體", "魚"]
    if re.search("火腿|培根|吉利", name):
        tags.append("豬")
    if re.search("吉士|起司", name):
        tags.append("奶")
    add("摩斯漢堡", group, name, unit={"漢堡": "個", "米漢堡": "個", "飲料": "杯"}.get(group, "份"), alias=fries_alias(name),
        kcal=num(r["熱量"]), protein=num(r["蛋白質"]), fat=num(r["脂肪"]), carb=num(r["碳水"]), sodium=num(r["鈉"]), tags=tags)

for r in read("burgerking.csv"):
    name, group = r["品名"], r["分類"].replace("／", "")
    tags = r["過敏原"].split(";") if r["過敏原"] else []
    if group == "牛肉堡":
        tags.append("牛")
    add("漢堡王", group, name, unit={"點心": "份", "飲料": "杯"}.get(group, "個"), alias=fries_alias(name),
        kcal=num(r["熱量"]), protein=num(r["蛋白質"]), fat=num(r["脂肪"]), carb=num(r["碳水"]), sugar=num(r["糖"]), sodium=num(r["鈉"]), tags=tags)

# ---- 全家與包裝食品 ----
FM_GROUP = {
    "燒烤食品": "炸物熱狗", "壽司手卷飯糰": "飯糰壽司", "三明治漢堡": "三明治", "主餐麵食": "便當麵食", "現煮鍋物": "關東煮小菜",
    "小菜、滷味、湯品": "關東煮小菜", "蒸箱食品": "關東煮小菜", "蛋品": "關東煮小菜", "麵包": "麵包", "蛋糕甜品": "甜點",
    "現做飲料": "咖啡飲料", "生鮮蔬果沙拉": "沙拉水果",
}
PACK_GROUP = {"一般飲料": "飲料", "乳製品": "乳品甜點", "點心零食": "零食", "冰品": "冰品", "冷凍食品": "冷凍食品", "加工食品": "其他"}
# 甜點櫃裡各通路都買得到的牌子。
PACK_DESSERT = re.compile("福樂|林鳳營|鮮乳坊|統一|義美|中華|三福|自然零|大粒果實|光泉|盛香珍|旺旺|質立|雙月|牧場直送")
# 調味料、生食材、保健食品、禮盒這類不會當一餐記的。
SKIP = re.compile(
    "酵素|錠|雞精|養氣|養蔘|好眠|舒眠|醬油|油膏|胡椒鹽|白胡椒|精鹽|海鹽$|碘鹽|砂|白醋|烏醋|香油|麻油$|調和油|味噌$|御膳XO醬|雞湯塊|"
    "樹薯粉|太白粉|果糖|辣椒醬|山葵醬|豆瓣|燒烤肉醬|蕃茄醬|蠔油|紅糖|冰糖|甜辣醬|油辣椒|豆腐乳|煉乳條|衛生冰塊|礦泉水|禮盒|"
    "扭蛋|冷藏|初卵|伊勢幸福|保力達|蠻牛維他命|大富飲料|200P|C片|燕窩|膠原蛋白飲|維生素C飲|玩偶|組合袋|魚肉起司熱狗禮|無鹽奶油|脂肪抹醬")


def clean(name):
    name = re.sub(r"\((鈣含量|植覺生活|五辛素|全素|本|溫罐|膠囊|截切|即食|小農)[^)]*\)|（溫罐）|^選—", "", name).strip()
    return name.replace("(", "（").replace(")", "）")


def macros_ok(kcal, p, f, c):
    """三大營養素換算的熱量和標示的熱量差太多，表示原始資料有錯。"""
    if None in (kcal, p, f, c):
        return False
    return abs(4 * p + 9 * f + 4 * c - kcal) <= max(25, 0.25 * kcal)


for r in read("familymart.csv"):
    kcal, per = num(r["熱量"]), num(r["一份"]) or None  # 網站上寫 0 公克的是沒填
    if kcal is None or SKIP.search(r["品名"]):
        continue
    cat, name = r["分類"], clean(r["品名"])
    count = num(r["一包幾份"]) or 1
    p, f, c, s, na = (num(r[k]) for k in ("蛋白質", "脂肪", "碳水", "糖", "鈉"))
    tags = r["過敏原"].split(";") if r["過敏原"] else []
    if cat == "現做飲料" or (cat == "蛋糕甜品" and not PACK_DESSERT.search(name)) or (cat in FM_GROUP and cat != "蛋糕甜品"):
        brand, group = "全家", FM_GROUP[cat]
    else:
        brand, group = "包裝食品", PACK_GROUP.get(cat, "乳品甜點")
    if cat == "加工食品":
        group = "泡麵" if re.search("麵|拉麵|米粉|粉絲", name) and not re.search("土豆麵筋|麵線$|麵條|麵茶", name) else "其他"
    if cat == "現做飲料":
        # 網站沒有寫三大營養素時填 0，但有熱量，當作沒有資料。
        if not (p or f or c) and kcal > 0:
            p = f = c = None
            s = s or None
            na = na or None
        # 重量是空的，只有少數幾項寫了，但和杯子大小對不上。
        per = None
    elif not macros_ok(kcal, p, f, c):
        continue
    unit = "杯" if cat == "現做飲料" else "份"
    if per:
        total = per * count
        whole = {"飲料": 700, "乳品甜點": 600 if cat == "乳製品" else 200, "零食": 130, "冷凍食品": 500, "冰品": 260, "其他": 200, "泡麵": 260}.get(group, 220) \
            if brand == "包裝食品" else {"麵包": 260, "甜點": 160}.get(group, 0)
        # 口香糖、小顆巧克力這類一份只有幾公克的，一次不會吃一整包。
        if count > 1 and total <= whole and not (group == "零食" and per < 12) and not (cat == "蛋糕甜品" and per >= 85) and not (group == "其他" and count > 2.5):
            kcal, p, f, c, s, na = (None if x is None else x * count for x in (kcal, p, f, c, s, na))
            per, count = total, 1
        if count <= 1.05:
            unit = {"飲料": "瓶", "乳品甜點": "瓶" if cat == "乳製品" else "杯", "零食": "包", "冰品": "支" if "棒" in name else "個", "泡麵": "碗" if per > 50 else "包",
                    "飯糰壽司": "個", "三明治": "個", "麵包": "個"}.get(group, "份")
    if brand == "包裝食品" and count > 1.05:
        name = re.sub(r"\d+入$", "", name)
    add(brand, group, name, key=r["編號"], unit=unit, grams=per, kcal=kcal, protein=p, fat=f, carb=c, sugar=s, sodium=na, tags=tags)
    if kcal and None not in (p, f, c):
        shares.setdefault(cat, []).append((name, 4 * p / kcal, 9 * f / kcal, 4 * c / kcal))

# ---- 7-ELEVEN：官網只有熱量，蛋白質、脂肪、碳水用全家同類食品（霜淇淋用麥當勞）的比例估 ----
SEVEN_GROUP = {
    "飯糰": "飯糰", "便當": "便當麵食", "麵": "便當麵食", "義大利麵": "便當麵食", "星級饗宴": "便當麵食", "關東煮": "熱狗關東煮", "熱狗": "熱狗關東煮",
    "熱食": "熱狗關東煮", "蒸煮點心": "熱狗關東煮", "三明治": "三明治", "熱壓吐司": "三明治", "麵包甜點": "麵包甜點", "霜淇淋": "霜淇淋",
    "沙拉輕食": "小食沙拉", "蔬食輕食": "小食沙拉", "素食": "小食沙拉", "小食": "小食沙拉",
}
# (7-ELEVEN 品名, 同類食品的分類, 品名)：依序找第一個符合的。找不到就不估。
SIMILAR = [
    ("霜淇淋", "麥當勞", "蛋捲冰淇淋"), ("飯糰|握便當|手卷|飯卷", "壽司手卷飯糰", "飯糰|手卷"), ("熱狗堡|大亨堡麵包", "三明治漢堡", "堡"),
    ("熱狗|香腸|新星腸", "燒烤食品", "熱狗|腸"), ("義大利麵|焗飯|焗烤|筆管麵|通心粉|細扁麵", "主餐麵食", "義大利麵|焗|燉飯|通心粉"),
    ("水餃|煎餃|鍋貼|水煎包", "小菜、滷味、湯品", "水餃|鍋貼|湯包"),
    ("雞胸", "小菜、滷味、湯品", "嫩雞胸"), ("炸雞|鹽酥雞|鹹酥雞|雞排$|雞柳條|雞塊|唐揚|炸雞球|香雞排", "燒烤食品", "雞排|炸雞|鹽酥雞|雞胸"),
    ("雞翅", "小菜、滷味、湯品", "翅"), ("沙拉$|沙拉三明治", "三明治漢堡", "三明治") , ("三明治", "三明治漢堡", "三明治"),
    ("^((?!拌).)*(飯|便當|丼|餐盒|時蔬餐|蛋白餐)", "主餐麵食", "飯|丼|便當"), ("麵(?!包)", "主餐麵食", "麵"),
    ("起司$|厚起司蛋|里肌肉蛋|烤雞$", "三明治漢堡", "起司|蛋|烤雞"),
    ("優格|優酪", "蛋糕甜品", "優格|優酪"), ("布丁(?!大福)", "蛋糕甜品", "布丁"), ("泡芙", "蛋糕甜品", "泡芙"), ("甜甜圈", "蛋糕甜品", "甜甜圈"),
    ("豆花|仙草|凍|愛玉|蒟蒻", "蛋糕甜品", "豆花|凍|愛玉"), ("蛋糕|戚風|生乳捲|塔$|千層|布朗尼|巴斯克|提拉米蘇", "蛋糕甜品", "蛋糕|捲|塔|提拉"),
    ("麵包|土司|吐司|可頌|貝果|菠蘿|生乳包|餐包|丹麥|鬆餅|派司|夾心|奶油捲|比薩", "麵包", "."),
    ("魚板|竹輪|黑輪|魚餅|魚丸|魚蛋|海鮮丸|花枝丸|章魚燒|魚豆腐|海鮮卷|魚肉起司球|蟹味棒", "現煮鍋物", "魚|蟹"),
    ("科學麵", "現煮鍋物", "王子麵"), ("玉米$|玉米棒", "現煮鍋物", "玉米$"),
]
SEVEN_HOT = "雙蔬鮪魚飯糰 御選肉鬆飯糰 鮪魚肉鬆雙手卷 炭火燒肉飯糰 哇沙米秋鮭飯糰 爆汁起司熱狗 爆汁美式熱狗 美式原味熱狗 三起司熱狗 原味香腸".split()


def estimate(name, kcal):
    for pattern, cat, like in SIMILAR:
        if re.search(pattern, name):
            near = [x[1:] for x in shares[cat] if re.search(like, x[0])]
            assert len(near) >= 1, name
            p, f, c = (median(x[i] for x in near) for i in range(3))
            k = kcal / (p + f + c)
            return dict(protein=float(round(k * p / 4)), fat=float(round(k * f / 9)), carb=float(round(k * c / 4)))
    return {}


seven = [r for r in read("seven.csv") if "冷凍】" not in r["品名"]]
kcals = {r["品名"]: num(r["熱量"]) for r in seven}
bun, dog = kcals["大亨堡麵包"], kcals["美式原味熱狗"]
add("7-ELEVEN", "熱狗關東煮", "大亨堡（麵包＋美式原味熱狗）", unit="個", alias="熱狗堡", kcal=bun + dog, tags=["麩", "豬"], **estimate("熱狗堡", bun + dog))
for r in sorted(seven, key=lambda r: SEVEN_HOT.index(r["品名"]) if r["品名"] in SEVEN_HOT else 99):
    name = r["品名"].replace("(", "（").replace(")", "）")
    group = SEVEN_GROUP[r["分類"]]
    if "霜淇淋" in name:
        group = "霜淇淋" if "鬆餅" not in name else group
    kcal = num(r["熱量"])
    tags = []
    if group == "霜淇淋":
        tags = ["奶"]
    elif re.search("飯糰|三明治|土司|便當|熱狗", name) or group == "麵包甜點" and re.search("麵包|派|塔|可頌|菠蘿|泡芙", name):
        tags = ["麩"]
    if re.search("米血|豬血", name):
        tags.append("豬")
    add("7-ELEVEN", group, name, unit=r["單位"] or ("支" if group == "霜淇淋" or re.search("熱狗(?!堡)|香腸$", name) else "個" if group in ("飯糰", "三明治") else "份"),
        kcal=kcal, tags=tags, **estimate(name, kcal))

# ---- 超商現做飲料：官方只有熱量、糖量、咖啡因，三大營養素留白 ----
MILKY = re.compile("奶|乳|拿鐵|瑪奇朵|馥芮白|卡布奇諾|歐蕾|可可|巧克力|摩卡|布丁|冰淇淋|西米露|珍珠拿鐵")
# 可以選甜度的純茶。官方只標全糖；純茶本身幾乎沒有熱量（全家的無糖茶標 0），所以半糖算一半、無糖算 0。
PLAIN_TEA = {"梔子花青茶", "琥珀小葉紅茶"}


def cup_alias(size, temp, name):
    """大家會打的「大杯冰拿鐵」「冰拿鐵」。"""
    short = name.removeprefix("經典")
    return [f"{temp}{short}", f"{size}杯{temp}{short}"] if size and temp else [f"{size}杯{short}"] if size else []


def add_drink(brand, group, r, series=()):
    name, size, temp = r["品名"].replace("(", "（").replace(")", "）"), r["杯型"], r["冰熱"]
    base = re.sub("(美式|拿鐵|摩卡)咖啡", r"\1", name)
    if temp == "冰" and not base.startswith("冰淇淋"):
        base = base.removeprefix("冰")
    extra = base.startswith("加") or "剉冰" in base
    full = (f"{size}{temp}{base}" if temp else f"{size}杯{base}" if size else base)
    alias = [*cup_alias(size, temp, base.split("（")[0]), *series]
    tags = ["奶"] if MILKY.search(name) and not re.search("燕麥奶(?!拿鐵|青茶|茶)", name) else []
    if "開心果" in name or "榛果" in name:
        tags.append("堅果")
    kcal, sugar = num(r["熱量"]), num(r["糖"])
    add(brand, group, full, unit="份" if extra else "杯", alias=",".join(alias), kcal=kcal, sugar=sugar, tags=tags)
    if group == "現萃茶" and base in PLAIN_TEA:
        for sweet, part in (("半糖", 0.5), ("無糖", 0)):
            add(brand, group, f"{full}（{sweet}，估算）", unit="杯", alias=",".join(alias), kcal=kcal * part, sugar=sugar * part)


SERIES = {"CITY CAFE": ["CITY CAFE"], "精品咖啡": ["CITY PRIMA"], "珍珠冰沙": ["CITY PEARL"], "現萃茶": ["CITY TEA"], "不可思議": ["不可思議咖啡"]}
SEVEN_FIRST = ["美式咖啡", "拿鐵咖啡", "特選美式咖啡", "特選拿鐵咖啡", "濃萃美式咖啡", "濃萃拿鐵咖啡", "厚乳拿鐵", "燕麥拿鐵", "卡布奇諾",
               "珍珠奶茶", "黑糖珍珠撞奶", "梔子花青茶", "琥珀小葉紅茶", "梔子花奶青", "琥珀小葉奶茶"]
for r in sorted(read("seven_drinks.csv"), key=lambda r: SEVEN_FIRST.index(r["品名"]) if r["品名"] in SEVEN_FIRST else 99):
    add_drink("7-ELEVEN", r["分組"], r, SERIES[r["分組"]])
for r in read("familymart_drinks.csv"):
    r["品名"] = {"經典拿鐵": "拿鐵"}.get(r["品名"], r["品名"])
    add_drink("全家", "咖啡飲料", r)
for r in read("hilife.csv"):
    coffee = re.search("美式|拿鐵|卡布奇諾|摩卡|濃縮", r["品名"]) and "茶" not in r["品名"]
    add_drink("萊爾富", "咖啡" if coffee else "茶飲冰沙", r, ["Hi Cafe"])
# 全家官網的品名是「大冰拿鐵」，補上「大杯冰拿鐵」這種打法。
for r in rows:
    m = re.fullmatch("全家 (特大|大|中|小)(冰|熱)(.+)", r["name_zh"])
    if m and not r["alias"]:
        r["alias"] = ",".join(cup_alias(*m.groups()))

# ---- 排序：每個品牌的分組照人常點的順序，組內維持原本順序 ----
ORDER = [
    "7-ELEVEN・飯糰", "7-ELEVEN・熱狗關東煮", "7-ELEVEN・CITY CAFE", "7-ELEVEN・現萃茶", "7-ELEVEN・珍珠冰沙", "7-ELEVEN・便當麵食", "7-ELEVEN・三明治", "7-ELEVEN・麵包甜點", "7-ELEVEN・小食沙拉", "7-ELEVEN・霜淇淋",
    "7-ELEVEN・精品咖啡", "7-ELEVEN・不可思議",
    "全家・飯糰壽司", "全家・炸物熱狗", "全家・便當麵食", "全家・三明治", "全家・麵包", "全家・咖啡飲料", "全家・關東煮小菜", "全家・沙拉水果", "全家・甜點",
    "萊爾富・咖啡", "萊爾富・茶飲冰沙",
    "麥當勞・漢堡", "麥當勞・炸雞薯條", "麥當勞・飲料", "麥當勞・早餐", "麥當勞・點心沙拉",
    "肯德基・炸雞", "肯德基・漢堡飯類", "肯德基・點心", "肯德基・早餐", "肯德基・飲料",
    "摩斯漢堡・漢堡", "摩斯漢堡・米漢堡", "摩斯漢堡・點心", "摩斯漢堡・早餐", "摩斯漢堡・飲料",
    "漢堡王・牛肉堡", "漢堡王・雞肉海鮮堡", "漢堡王・點心", "漢堡王・飲料",
    "包裝食品・飲料", "包裝食品・零食", "包裝食品・泡麵", "包裝食品・乳品甜點", "包裝食品・冰品", "包裝食品・冷凍食品", "包裝食品・其他",
]
HOT = ["大麥克", "麥香魚", "麥香雞", "勁辣雞腿堡", "雙層牛肉吉事堡", "薯條（大）", "薯條（中）", "薯條（小）", "麥克雞塊（4塊）", "麥克雞塊（6塊）", "麥克雞塊（10塊）",
       "可口可樂（中）", "全家 鮪魚飯糰", "全家 經典肉鬆飯糰", "全家 中熱拿鐵", "全家 大熱拿鐵", "全家 中冰拿鐵", "全家 大冰拿鐵", "全家 大冰經典美式", "全家 大熱經典美式"]


def rank(r):
    hot = next((i for i, h in enumerate(HOT) if r["name_zh"] == h or r["name_zh"].endswith(" " + h) and r["category"].startswith("麥當勞")), 99)
    return ORDER.index(r["category"]), hot


if __name__ == "__main__":
    rows.sort(key=rank)
    with open(OUT, "w", newline="", encoding="utf-8") as fh:
        w = csv.DictWriter(fh, HEADER, lineterminator="\n")
        w.writeheader()
        w.writerows(rows)
    print(f"{len(rows)} 筆 → {OUT}")
