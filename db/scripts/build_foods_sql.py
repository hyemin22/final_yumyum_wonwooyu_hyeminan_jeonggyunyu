#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""식약처 통합 영양성분 CSV → food 테이블 INSERT SQL 생성기.

용도: db/20251229_음식DB 19495건.csv 같은 식약처 통합DB CSV를 우리 `food`
스키마(food_code, name, maker, category, kcal, carb_g, protein_g, fat_g, source)에
맞춰 멱등(INSERT IGNORE) SQL로 변환한다. 실 식약처 코드는 dev 시드의 'DEV-####'와
충돌하지 않으므로(uk_food_code UNIQUE) seed-foods.sql과 공존한다.

사용:
    python db/scripts/build_foods_sql.py \
        --csv "db/20251229_음식DB 19495건.csv" \
        --out db/seed-foods-full.sql

CSV는 식약처 통합DB 표준 컬럼 순서를 가정한다(BOM 포함 UTF-8):
    0 식품코드 · 1 식품명 · 7 식품대분류명 · 17 에너지(kcal) ·
    19 단백질(g) · 20 지방(g) · 22 탄수화물(g) · 155 업체명
컬럼 순서가 다른 CSV면 아래 IDX 상수만 고치면 된다.
"""
import argparse
import csv
import sys

# ── CSV 컬럼 인덱스(식약처 통합DB 표준 순서) ─────────────────────────────────
IDX = {
    "food_code": 0,    # 식품코드
    "name": 1,         # 식품명
    "category": 7,     # 식품대분류명 (밥류, 음료 및 차류, …)
    "kcal": 17,        # 에너지(kcal)
    "protein_g": 19,   # 단백질(g)
    "fat_g": 20,       # 지방(g)
    "carb_g": 22,      # 탄수화물(g)
    "maker": 155,      # 업체명 (가공식품 브랜드; 음식은 '해당없음')
}

# NULL로 치환할 자리표시자(업체명/수치 공통)
NULLISH = {"", "-", "해당없음", "N/A", "null", "NULL"}

BATCH = 1000  # INSERT 한 문장당 행 수


def cell(row, key):
    """행에서 키 컬럼을 안전하게 꺼내 trim. 컬럼 부족 시 ''."""
    i = IDX[key]
    return row[i].strip() if i < len(row) else ""


def sql_str(v):
    """문자열 → MySQL 리터럴(NULL 또는 'escaped'). 백슬래시·작은따옴표 이스케이프."""
    if v is None or v in NULLISH:
        return "NULL"
    v = v.replace("\\", "\\\\").replace("'", "''")
    return f"'{v}'"


def sql_int(v):
    if v in NULLISH:
        return "NULL"
    try:
        return str(int(round(float(v))))
    except ValueError:
        return "NULL"


def sql_float(v):
    if v in NULLISH:
        return "NULL"
    try:
        return repr(float(v))
    except ValueError:
        return "NULL"


def build(csv_path, out_path):
    with open(csv_path, encoding="utf-8-sig", newline="") as f:
        reader = csv.reader(f)
        next(reader, None)  # 헤더 스킵
        rows = list(reader)

    seen = set()
    values = []
    skipped_dup = 0
    skipped_bad = 0
    for row in rows:
        code = cell(row, "food_code")
        name = cell(row, "name")
        if not code or not name:
            skipped_bad += 1
            continue
        if code in seen:           # CSV 내부 중복 방어(멱등 키 충돌 예방)
            skipped_dup += 1
            continue
        seen.add(code)
        values.append(
            "({},{},{},{},{},{},{},{},'normal')".format(
                sql_str(code),
                sql_str(name),
                sql_str(cell(row, "maker")),
                sql_str(cell(row, "category")),
                sql_int(cell(row, "kcal")),
                sql_float(cell(row, "carb_g")),
                sql_float(cell(row, "protein_g")),
                sql_float(cell(row, "fat_g")),
            )
        )

    with open(out_path, "w", encoding="utf-8", newline="\n") as out:
        out.write(
            "-- ============================================================================\n"
            "-- 식약처 통합 영양성분 DB → food 마스터 (자동 생성: db/scripts/build_foods_sql.py)\n"
            f"-- 원본: {csv_path}\n"
            f"-- 적재 행: {len(values)}  (CSV 중복 {skipped_dup} · 무효 {skipped_bad} 제외)\n"
            "--\n"
            "-- * 멱등: food.food_code UNIQUE(uk_food_code) → INSERT IGNORE(재실행 no-op).\n"
            "-- * 실 식약처 코드라 dev 시드(seed-foods.sql)의 'DEV-####'와 충돌하지 않음(공존).\n"
            "-- * source는 전부 'normal'(원본 식품군구분명=음식). 가공식품DB 적재 시 분기 필요.\n"
            "-- * 탄수/지방 빈값은 원본 미측정 → NULL(스키마 허용).\n"
            "-- ============================================================================\n\n"
            "SET NAMES utf8mb4;\n"
            "START TRANSACTION;\n\n"
        )
        cols = "(food_code, name, maker, category, kcal, carb_g, protein_g, fat_g, source)"
        for i in range(0, len(values), BATCH):
            chunk = values[i:i + BATCH]
            out.write(f"INSERT IGNORE INTO food {cols} VALUES\n")
            out.write(",\n".join("  " + v for v in chunk))
            out.write(";\n\n")
        out.write("COMMIT;\n")

    print(f"wrote {out_path}: {len(values)} rows "
          f"({len(values)//BATCH + 1} INSERT stmts, dup={skipped_dup}, bad={skipped_bad})")


def main(argv=None):
    ap = argparse.ArgumentParser(description="식약처 음식 CSV → food INSERT SQL")
    ap.add_argument("--csv", required=True, help="입력 CSV 경로(UTF-8/BOM)")
    ap.add_argument("--out", required=True, help="출력 SQL 경로")
    args = ap.parse_args(argv)
    build(args.csv, args.out)


if __name__ == "__main__":
    sys.exit(main())
