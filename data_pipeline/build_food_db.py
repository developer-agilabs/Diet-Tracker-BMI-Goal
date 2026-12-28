#!/usr/bin/env python3
"""
Build the offline pre-populated SQLite food database (food_database.db)
for the NutriLocal Android app by combining:
  1. Anuvaad Indian Nutrient Databank (INDB 2024) — CC BY Open Access
     (includes ICMR-NIN IFCT 2017/2004, UK CoFID, and 1,014 cooked Indian recipes)
  2. USDA FoodData Central SR Legacy (2018-04) — CC0 1.0 Public Domain
  3. USDA FoodData Central Foundation Foods (2025-04-24) — CC0 1.0 Public Domain

Output:
  app/src/main/assets/food_database.db
"""

import json
import os
import re
import sqlite3
import zipfile
from datetime import datetime, timezone

import openpyxl

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW_DIR = os.path.join(ROOT, "data_pipeline", "raw")
OUT_DB = os.path.join(ROOT, "app", "src", "main", "assets", "food_database.db")

INDB_PATH = os.path.join(RAW_DIR, "ANUVAAD_INDB_2024.xlsx")
USDA_SR_ZIP = os.path.join(RAW_DIR, "FoodData_Central_sr_legacy_food_json_2018-04.zip")
USDA_FOUND_ZIP = os.path.join(RAW_DIR, "FoodData_Central_foundation_food_json_2025-04-24.zip")

SCHEMA_SQL = """
CREATE TABLE IF NOT EXISTS db_meta (
    key TEXT PRIMARY KEY,
    value TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS foods (
    id INTEGER PRIMARY KEY,
    code TEXT UNIQUE NOT NULL,
    name TEXT NOT NULL,
    category TEXT NOT NULL,
    cuisine TEXT NOT NULL,
    source TEXT NOT NULL,
    is_recipe INTEGER NOT NULL DEFAULT 0,
    kcal REAL NOT NULL,
    protein_g REAL NOT NULL,
    carbs_g REAL NOT NULL,
    fat_g REAL NOT NULL,
    fiber_g REAL,
    sugar_g REAL,
    sat_fat_g REAL,
    mufa_g REAL,
    pufa_g REAL,
    cholesterol_mg REAL,
    sodium_mg REAL,
    potassium_mg REAL,
    calcium_mg REAL,
    iron_mg REAL,
    magnesium_mg REAL,
    phosphorus_mg REAL,
    zinc_mg REAL,
    copper_mg REAL,
    manganese_mg REAL,
    selenium_ug REAL,
    vit_a_ug REAL,
    vit_c_mg REAL,
    vit_d_ug REAL,
    vit_e_mg REAL,
    vit_k_ug REAL,
    vit_b1_mg REAL,
    vit_b2_mg REAL,
    vit_b3_mg REAL,
    vit_b5_mg REAL,
    vit_b6_mg REAL,
    folate_ug REAL,
    vit_b12_ug REAL,
    default_serving_label TEXT NOT NULL,
    default_serving_grams REAL NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_foods_category ON foods(category);
CREATE INDEX IF NOT EXISTS idx_foods_cuisine ON foods(cuisine);
CREATE INDEX IF NOT EXISTS idx_foods_recipe ON foods(is_recipe);
CREATE INDEX IF NOT EXISTS idx_foods_name ON foods(name);

CREATE TABLE IF NOT EXISTS food_portions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    food_id INTEGER NOT NULL,
    label TEXT NOT NULL,
    grams REAL NOT NULL,
    FOREIGN KEY(food_id) REFERENCES foods(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_portions_food ON food_portions(food_id);
"""


def to_float(v):
    if v is None or v == "" or v == "-":
        return None
    try:
        x = float(v)
        if x != x or x < 0:  # NaN or negative
            return None
        return round(x, 3)
    except (ValueError, TypeError):
        return None


def clean_name(s):
    if not s:
        return ""
    s = re.sub(r"\s+", " ", str(s)).strip()
    return s


def normalize_indb_category(food_group, is_recipe, name):
    fg = (food_group or "").strip()
    if is_recipe:
        low = name.lower()
        if any(w in low for w in ["chutney", "pickle", "achaar", "sauce", "dip", "raita", "ketchup"]):
            return "Chutneys & Sides"
        if any(w in low for w in ["tea", "chai", "coffee", "lassi", "juice", "shake", "sharbat", "smoothie", "drink", "buttermilk"]):
            return "Beverages"
        if any(w in low for w in ["halwa", "kheer", "ladoo", "laddu", "barfi", "burfi", "gulab jamun", "cake", "cookie", "biscuit", "pudding", "ice cream", "sweet", "payasam", "jalebi", "rasgulla"]):
            return "Sweets & Desserts"
        if any(w in low for w in ["roti", "chapati", "paratha", "parantha", "naan", "poori", "puri", "bhatura", "bhakri", "thepla", "kulcha", "bread"]):
            return "Breads & Rotis"
        if any(w in low for w in ["dosa", "idli", "vada", "upma", "poha", "uttapam", "pongal", "cheela", "chilla", "dhokla", "sandwich", "omelette", "pancake"]):
            return "Breakfast & Tiffin"
        if any(w in low for w in ["rice", "pulao", "pulav", "biryani", "khichdi", "fried rice"]):
            return "Rice Dishes"
        if any(w in low for w in ["dal", "dahl", "sambar", "sambhar", "rasam", "kadhi", "rajma", "chole", "chana", "lentil"]):
            return "Dals & Curries"
        if any(w in low for w in ["soup", "shorba", "broth"]):
            return "Soups"
        if any(w in low for w in ["salad", "sprout", "kosambari"]):
            return "Salads"
        if any(w in low for w in ["pakora", "pakoda", "samosa", "cutlet", "tikki", "chaat", "bhel", "puff", "fritter", "roll", "namkeen"]):
            return "Snacks"
        return "Indian Dishes"

    mapping = {
        "cereals and millets": "Cereals & Millets",
        "grain legumes": "Pulses & Legumes",
        "green leafy vegetables": "Vegetables",
        "other vegetables": "Vegetables",
        "roots and tubers": "Vegetables",
        "fruits": "Fruits",
        "condiments and spices": "Spices & Herbs",
        "nuts and oil seeds": "Nuts & Seeds",
        "sugars": "Sweets & Desserts",
        "mushrooms": "Vegetables",
        "milk and milk products": "Dairy & Eggs",
        "egg and egg products": "Dairy & Eggs",
        "poultry": "Poultry & Meat",
        "animal meat": "Poultry & Meat",
        "marine fish": "Fish & Seafood",
        "freshwater fish and shellfish": "Fish & Seafood",
        "marine shellfish": "Fish & Seafood",
        "marine mollusks": "Fish & Seafood",
        "edible oils and fats": "Oils & Fats",
        "miscellaneous foods": "Other Foods",
    }
    return mapping.get(fg.lower(), fg if fg else "Ingredients")


def normalize_usda_category(cat):
    if not cat:
        return "Other Foods"
    c = cat.lower()
    if "vegetable" in c:
        return "Vegetables"
    if "fruit" in c:
        return "Fruits"
    if "dairy" in c or "egg" in c:
        return "Dairy & Eggs"
    if "poultry" in c or "beef" in c or "pork" in c or "lamb" in c or "veal" in c or "game" in c or "sausage" in c:
        return "Poultry & Meat"
    if "finfish" in c or "shellfish" in c or "fish" in c:
        return "Fish & Seafood"
    if "legume" in c:
        return "Pulses & Legumes"
    if "nut" in c or "seed" in c:
        return "Nuts & Seeds"
    if "cereal" in c or "grain" in c or "pasta" in c:
        return "Cereals & Millets"
    if "baked" in c:
        return "Breads & Baked"
    if "beverage" in c:
        return "Beverages"
    if "fat" in c or "oil" in c:
        return "Oils & Fats"
    if "spice" in c or "herb" in c:
        return "Spices & Herbs"
    if "sweet" in c:
        return "Sweets & Desserts"
    if "snack" in c:
        return "Snacks"
    if "soup" in c or "sauce" in c or "gravy" in c:
        return "Soups & Sauces"
    if "breakfast" in c:
        return "Breakfast & Tiffin"
    return "Other Foods"


def load_indb(conn):
    wb = openpyxl.load_workbook(INDB_PATH, read_only=True, data_only=True)
    ws = wb["INDB"]
    rows = ws.iter_rows(values_only=True)
    hdr = [str(h).strip() if h is not None else "" for h in next(rows)]
    idx = {name: i for i, name in enumerate(hdr)}

    def g(row, key):
        i = idx.get(key)
        return row[i] if i is not None and i < len(row) else None

    src_labels = {
        "ifct2017": "INDB / IFCT 2017",
        "ifct2004": "INDB / IFCT 2004",
        "ukfct": "INDB / UK CoFID",
        "usda": "INDB / USDA",
        "asc_manual": "INDB Recipe",
        "bfp_manual": "INDB Recipe",
        "open_source_recipes": "INDB Recipe",
    }

    inserted = 0
    portions_added = 0
    skipped_outliers = 0
    source_counts = {}

    for row in rows:
        code = clean_name(g(row, "food_code"))
        name = clean_name(g(row, "food_name"))
        if not code or not name:
            continue

        psrc = clean_name(g(row, "primarysource")).lower()
        is_recipe = 1 if psrc in ("asc_manual", "bfp_manual", "open_source_recipes") else 0
        source = src_labels.get(psrc, "INDB")
        source_counts[source] = source_counts.get(source, 0) + 1

        kcal = to_float(g(row, "energy_kcal"))
        protein = to_float(g(row, "protein_g")) or 0.0
        carbs = to_float(g(row, "carb_g")) or 0.0
        fat = to_float(g(row, "fat_g")) or 0.0
        if kcal is None:
            kj = to_float(g(row, "energy_kj"))
            if kj is not None:
                kcal = round(kj / 4.184, 1)
            else:
                kcal = round(protein * 4 + carbs * 4 + fat * 9, 1)

        # Data hygiene: INDB cookbook recipes sometimes aggregate an entire pot of deep-frying oil
        # (e.g., "Masala vada" = 89g fat / 826 kcal per 100g). Exclude those physically unrealistic rows.
        if is_recipe and (fat > 42.0 or kcal > 550.0):
            skipped_outliers += 1
            continue

        # INDB stores sfa/mufa/pufa in mg per 100g -> convert to g per 100g
        sfa_mg = to_float(g(row, "sfa_mg"))
        mufa_mg = to_float(g(row, "mufa_mg"))
        pufa_mg = to_float(g(row, "pufa_mg"))
        sat_fat_g = round(sfa_mg / 1000.0, 3) if sfa_mg is not None else None
        mufa_g = round(mufa_mg / 1000.0, 3) if mufa_mg is not None else None
        pufa_g = round(pufa_mg / 1000.0, 3) if pufa_mg is not None else None

        vit_d2 = to_float(g(row, "vitd2_ug"))
        vit_d3 = to_float(g(row, "vitd3_ug"))
        vit_d = round((vit_d2 or 0.0) + (vit_d3 or 0.0), 3) if (vit_d2 is not None or vit_d3 is not None) else None

        vit_k1 = to_float(g(row, "vitk1_ug"))
        vit_k2 = to_float(g(row, "vitk2_ug"))
        vit_k = round((vit_k1 or 0.0) + (vit_k2 or 0.0), 3) if (vit_k1 is not None or vit_k2 is not None) else None

        folate = to_float(g(row, "folate_ug"))
        if folate is None:
            folate = to_float(g(row, "vitb9_ug"))

        category = normalize_indb_category(g(row, "food_group_nin"), is_recipe, name)

        # Serving unit derivation
        unit_name = clean_name(g(row, "servings_unit"))
        unit_kcal = to_float(g(row, "unit_serving_energy_kcal"))
        serving_grams = None
        if unit_name and unit_kcal and kcal and kcal > 1:
            est_g = round(100.0 * (unit_kcal / kcal), 1)
            if 5.0 <= est_g <= 500.0:
                serving_grams = est_g

        # Fallback sensible serving based on category
        default_label = "100 g"
        default_g = 100.0
        if serving_grams is not None and unit_name:
            ul = unit_name if unit_name.lower().startswith("1 ") else f"1 {unit_name}"
            default_label = f"{ul} ({int(round(serving_grams))}g)"
            default_g = serving_grams

        cur = conn.execute(
            """
            INSERT OR IGNORE INTO foods (
                code, name, category, cuisine, source, is_recipe,
                kcal, protein_g, carbs_g, fat_g, fiber_g, sugar_g, sat_fat_g, mufa_g, pufa_g,
                cholesterol_mg, sodium_mg, potassium_mg, calcium_mg, iron_mg, magnesium_mg,
                phosphorus_mg, zinc_mg, copper_mg, manganese_mg, selenium_ug,
                vit_a_ug, vit_c_mg, vit_d_ug, vit_e_mg, vit_k_ug,
                vit_b1_mg, vit_b2_mg, vit_b3_mg, vit_b5_mg, vit_b6_mg, folate_ug, vit_b12_ug,
                default_serving_label, default_serving_grams
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,
            (
                f"INDB_{code}", name, category, "Indian", source, is_recipe,
                round(kcal, 1), round(protein, 2), round(carbs, 2), round(fat, 2),
                to_float(g(row, "fibre_g")), to_float(g(row, "freesugar_g")),
                sat_fat_g, mufa_g, pufa_g,
                to_float(g(row, "cholesterol_mg")), to_float(g(row, "sodium_mg")),
                to_float(g(row, "potassium_mg")), to_float(g(row, "calcium_mg")),
                to_float(g(row, "iron_mg")), to_float(g(row, "magnesium_mg")),
                to_float(g(row, "phosphorus_mg")), to_float(g(row, "zinc_mg")),
                to_float(g(row, "copper_mg")), to_float(g(row, "manganese_mg")),
                to_float(g(row, "selenium_ug")),
                to_float(g(row, "vita_ug")), to_float(g(row, "vitc_mg")),
                vit_d, to_float(g(row, "vite_mg")), vit_k,
                to_float(g(row, "vitb1_mg")), to_float(g(row, "vitb2_mg")),
                to_float(g(row, "vitb3_mg")), to_float(g(row, "vitb5_mg")),
                to_float(g(row, "vitb6_mg")), folate, None,
                default_label, default_g,
            ),
        )
        if cur.rowcount:
            fid = cur.lastrowid
            inserted += 1
            if serving_grams is not None and unit_name:
                ul = unit_name if unit_name.lower().startswith("1 ") else f"1 {unit_name}"
                conn.execute(
                    "INSERT INTO food_portions (food_id, label, grams) VALUES (?,?,?)",
                    (fid, ul, serving_grams),
                )
                portions_added += 1
            # Always offer standard 100g & 1 katori (150g) for Indian dishes
            conn.execute(
                "INSERT INTO food_portions (food_id, label, grams) VALUES (?,?,?)",
                (fid, "100 g", 100.0),
            )
            portions_added += 1
            if is_recipe and category in ("Dals & Curries", "Rice Dishes", "Indian Dishes", "Soups", "Salads") and "bowl" not in default_label.lower():
                conn.execute(
                    "INSERT INTO food_portions (food_id, label, grams) VALUES (?,?,?)",
                    (fid, "1 katori / bowl (150g)", 150.0),
                )
                portions_added += 1

    wb.close()
    print(f"INDB loaded: {inserted} items (skipped {skipped_outliers} oil-outlier recipes), {portions_added} portions | {source_counts}")
    return inserted, source_counts


def load_usda_zip(conn, zip_path, prefix, source_label):
    with zipfile.ZipFile(zip_path) as z:
        data = json.loads(z.read(z.namelist()[0]))
    foods = data[list(data.keys())[0]]

    inserted = 0
    portions_added = 0

    for f in foods:
        fdc_id = f.get("fdcId")
        name = clean_name(f.get("description"))
        if not fdc_id or not name:
            continue

        nmap = {}
        for n in f.get("foodNutrients", []):
            nid = n.get("nutrient", {}).get("id")
            amt = n.get("amount")
            if nid is not None and amt is not None:
                val = to_float(amt)
                if val is not None:
                    nmap[nid] = val

        protein = nmap.get(1003, 0.0)
        fat = nmap.get(1004, 0.0)
        carbs = nmap.get(1005, 0.0)

        kcal = nmap.get(1008)
        if kcal is None:
            kcal = nmap.get(2047) or nmap.get(2048)
        if kcal is None:
            kj = nmap.get(1062)
            if kj is not None:
                kcal = round(kj / 4.184, 1)
            else:
                kcal = round(protein * 4 + carbs * 4 + fat * 9, 1)

        cat_obj = f.get("foodCategory") or {}
        raw_cat = cat_obj.get("description") if isinstance(cat_obj, dict) else str(cat_obj)
        category = normalize_usda_category(raw_cat)

        folate = nmap.get(1190)
        if folate is None:
            folate = nmap.get(1177)

        vit_k = nmap.get(1185)
        if vit_k is None:
            vit_k = nmap.get(1183)

        # Portions
        portions = []
        seen_labels = set()
        for p in sorted(f.get("foodPortions", []), key=lambda x: x.get("sequenceNumber") or 99):
            grams = to_float(p.get("gramWeight"))
            if not grams or grams <= 0 or grams > 2000:
                continue
            amt = p.get("amount")
            mod = clean_name(p.get("modifier"))
            mu = p.get("measureUnit") or {}
            mu_name = clean_name(mu.get("name"))
            if mu_name.lower() == "undetermined":
                mu_name = ""
            parts = []
            if amt is not None and amt > 0:
                amt_s = str(int(amt)) if amt == int(amt) else f"{amt:.2g}"
                parts.append(amt_s)
            if mu_name:
                parts.append(mu_name)
            if mod and mod.lower() != mu_name.lower():
                parts.append(mod)
            label = clean_name(" ".join(parts))
            if not label:
                label = "1 serving"
            key = (label.lower(), round(grams, 0))
            if key not in seen_labels:
                seen_labels.add(key)
                portions.append((label, round(grams, 1)))
            if len(portions) >= 4:
                break

        if portions:
            p0_label, p0_g = portions[0]
            default_label = f"{p0_label} ({int(round(p0_g))}g)"
            default_g = p0_g
        else:
            default_label = "100 g"
            default_g = 100.0

        cur = conn.execute(
            """
            INSERT OR IGNORE INTO foods (
                code, name, category, cuisine, source, is_recipe,
                kcal, protein_g, carbs_g, fat_g, fiber_g, sugar_g, sat_fat_g, mufa_g, pufa_g,
                cholesterol_mg, sodium_mg, potassium_mg, calcium_mg, iron_mg, magnesium_mg,
                phosphorus_mg, zinc_mg, copper_mg, manganese_mg, selenium_ug,
                vit_a_ug, vit_c_mg, vit_d_ug, vit_e_mg, vit_k_ug,
                vit_b1_mg, vit_b2_mg, vit_b3_mg, vit_b5_mg, vit_b6_mg, folate_ug, vit_b12_ug,
                default_serving_label, default_serving_grams
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,
            (
                f"{prefix}_{fdc_id}", name, category, "Global", source_label, 0,
                round(kcal, 1), round(protein, 2), round(carbs, 2), round(fat, 2),
                nmap.get(1079), nmap.get(2000),
                nmap.get(1258), nmap.get(1292), nmap.get(1293),
                nmap.get(1253), nmap.get(1093),
                nmap.get(1092), nmap.get(1087),
                nmap.get(1089), nmap.get(1090),
                nmap.get(1091), nmap.get(1095),
                nmap.get(1098), nmap.get(1101),
                nmap.get(1103),
                nmap.get(1106), nmap.get(1162),
                nmap.get(1114), nmap.get(1109), vit_k,
                nmap.get(1165), nmap.get(1166),
                nmap.get(1167), nmap.get(1170),
                nmap.get(1175), folate, nmap.get(1178),
                default_label, default_g,
            ),
        )
        if cur.rowcount:
            fid = cur.lastrowid
            inserted += 1
            for lbl, g in portions:
                conn.execute(
                    "INSERT INTO food_portions (food_id, label, grams) VALUES (?,?,?)",
                    (fid, lbl, g),
                )
                portions_added += 1
            conn.execute(
                "INSERT INTO food_portions (food_id, label, grams) VALUES (?,?,?)",
                (fid, "100 g", 100.0),
            )
            portions_added += 1

    print(f"{source_label} loaded: {inserted} items, {portions_added} portions")
    return inserted


def main():
    os.makedirs(os.path.dirname(OUT_DB), exist_ok=True)
    if os.path.exists(OUT_DB):
        os.remove(OUT_DB)

    conn = sqlite3.connect(OUT_DB)
    conn.execute("PRAGMA journal_mode=OFF")
    conn.execute("PRAGMA synchronous=OFF")
    conn.executescript(SCHEMA_SQL)

    indb_count, indb_sources = load_indb(conn)
    found_count = load_usda_zip(conn, USDA_FOUND_ZIP, "FD", "USDA Foundation")
    sr_count = load_usda_zip(conn, USDA_SR_ZIP, "SR", "USDA SR Legacy")

    total = indb_count + found_count + sr_count

    # Create FTS4 external content table for blazing-fast prefix search on Android SQLite
    conn.execute(
        "CREATE VIRTUAL TABLE foods_fts USING fts4(content='foods', name, category, cuisine, tokenize=unicode61)"
    )
    conn.execute("INSERT INTO foods_fts(foods_fts) VALUES('rebuild')")

    # Metadata & Attribution
    meta = {
        "schema_version": "1",
        "built_at": datetime.now(timezone.utc).isoformat(),
        "total_foods": str(total),
        "indb_count": str(indb_count),
        "usda_foundation_count": str(found_count),
        "usda_sr_legacy_count": str(sr_count),
        "attribution_indb": (
            "Indian Nutrient Databank (INDB 2024) — Anuvaad Solutions & collaborators "
            "(ICMR-NIN IFCT 2017/2004, UK CoFID, USDA, Indian recipes), Open Access (CC BY)."
        ),
        "attribution_usda": (
            "USDA FoodData Central — SR Legacy (2018-04) & Foundation Foods (2025-04-24), "
            "Public Domain (CC0 1.0)."
        ),
    }
    conn.executemany("INSERT INTO db_meta(key, value) VALUES(?,?)", list(meta.items()))

    conn.commit()
    conn.execute("VACUUM")
    conn.close()

    size_mb = os.path.getsize(OUT_DB) / (1024 * 1024)
    print(f"\nSUCCESS: {OUT_DB}")
    print(f"Total foods: {total} | Size: {size_mb:.2f} MB")


if __name__ == "__main__":
    main()
