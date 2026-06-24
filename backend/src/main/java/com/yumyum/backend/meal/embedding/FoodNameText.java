package com.yumyum.backend.meal.embedding;

// food.name은 "분류_메뉴명" 형식이라(예: "떡볶이_매콤 떡볶이") 임베딩에 분류 접두사가 노이즈로 낀다.
// 첫 '_' 뒤의 메뉴명만 임베딩 텍스트로 써서 자연어에 가깝게 만든다 → 짧은 한국어 질의의 시맨틱 품질↑.
// 질의 측(유저 입력·사진 분석 음식명)은 이미 접두사가 없으므로 정제 대상이 아니다 — 문서(이름) 측만 정제한다.
public final class FoodNameText {

    private FoodNameText() {
    }

    // '_'가 없으면 원본 그대로, 있으면 첫 '_' 뒤를 쓰되 메뉴명이 비면(예: "떡볶이_") 원본으로 폴백한다.
    public static String forEmbedding(String name) {
        if (name == null) {
            return null;
        }
        int idx = name.indexOf('_');
        if (idx < 0) {
            return name;
        }
        String menu = name.substring(idx + 1).trim();
        return menu.isEmpty() ? name : menu;
    }
}
