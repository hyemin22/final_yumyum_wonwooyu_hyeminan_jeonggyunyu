package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.analyzer.EstimatedFoodItem;
import com.yumyum.backend.meal.analyzer.MealAnalysisResult;
import com.yumyum.backend.meal.analyzer.MealAnalyzer;
import com.yumyum.backend.meal.analyzer.TransientGmsException;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.recommendation.service.InsightService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MealAnalysisServiceTest {

    @Mock MealEntryMapper mealEntryMapper;
    @Mock MealAnalyzer mealAnalyzer;
    @Mock PhotoStorage photoStorage;
    @Mock MealAnalysisResultWriter resultWriter;
    @Mock FoodMatchService foodMatchService;
    @Mock InsightService insightService;
    @InjectMocks MealAnalysisService mealAnalysisService;

    private MealEntry mealEntry(long id, String photoKey) {
        MealEntry entry = new MealEntry();
        entry.setId(id);
        entry.setUserId(100L);
        entry.setPhotoUrl(photoKey);
        entry.setStatus("analyzing");
        return entry;
    }

    @Test
    @DisplayName("분석 성공 — AI 분석 결과를 resultWriter에 위임")
    void analyze_성공() {
        MealEntry entry = mealEntry(1L, "meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(photoStorage.toUrl("meals/1/abc.jpg")).thenReturn("https://s3.example.com/meals/1/abc.jpg");

        EstimatedFoodItem estimated = new EstimatedFoodItem("김치찌개", 300f, 350, 20f, 15f, 10f);
        MealAnalysisResult result = new MealAnalysisResult(350, 20f, 15f, 10f, List.of(estimated));
        when(mealAnalyzer.analyze(1L, "https://s3.example.com/meals/1/abc.jpg")).thenReturn(result);
        List<Long> matched = List.of(42L);
        when(foodMatchService.matchAll(result.getItems())).thenReturn(matched);

        mealAnalysisService.analyze(1L);

        verify(resultWriter).saveResult(1L, result, matched);
        verify(resultWriter, never()).markFailed(any());
        verify(insightService).regenerateDaily(100L);
    }

    // daily 인사이트 재생성(GMS 호출)이 실패해도 끼니 분석은 이미 done으로 끝났으므로 예외가 전파되지 않는다.
    @Test
    @DisplayName("daily 인사이트 재생성 실패 — 베스트 에포트로 삼키고 분석 결과는 그대로 유지")
    void analyze_성공_인사이트재생성실패_삼킴() {
        MealEntry entry = mealEntry(1L, "meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(photoStorage.toUrl("meals/1/abc.jpg")).thenReturn("https://s3.example.com/meals/1/abc.jpg");

        EstimatedFoodItem estimated = new EstimatedFoodItem("김치찌개", 300f, 350, 20f, 15f, 10f);
        MealAnalysisResult result = new MealAnalysisResult(350, 20f, 15f, 10f, List.of(estimated));
        when(mealAnalyzer.analyze(1L, "https://s3.example.com/meals/1/abc.jpg")).thenReturn(result);
        List<Long> matched = List.of(42L);
        when(foodMatchService.matchAll(result.getItems())).thenReturn(matched);
        doThrow(new RuntimeException("GMS 실패")).when(insightService).regenerateDaily(100L);

        mealAnalysisService.analyze(1L);

        verify(resultWriter).saveResult(1L, result, matched);
        verify(resultWriter, never()).markFailed(any());
    }

    @Test
    @DisplayName("끼니 없음 — 아무 작업도 하지 않음")
    void analyze_끼니없음() {
        when(mealEntryMapper.findById(99L)).thenReturn(null);

        mealAnalysisService.analyze(99L);

        verify(mealAnalyzer, never()).analyze(any(), any());
        verify(resultWriter, never()).saveResult(any(), any(), any());
        verify(resultWriter, never()).markFailed(any());
    }

    @Test
    @DisplayName("분석 실패 — resultWriter에 실패 기록 위임 후 예외 재발생")
    void analyze_실패_상태기록후예외재발생() {
        MealEntry entry = mealEntry(1L, "meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(photoStorage.toUrl("meals/1/abc.jpg")).thenReturn("https://s3.example.com/meals/1/abc.jpg");
        when(mealAnalyzer.analyze(any(), any())).thenThrow(new RuntimeException("분석 서버 오류"));

        assertThatThrownBy(() -> mealAnalysisService.analyze(1L))
                .isInstanceOf(IllegalStateException.class);

        verify(resultWriter).markFailed(1L);
        verify(resultWriter, never()).saveResult(any(), any(), any());
    }

    // GMS 5xx 등 일시적 실패는 같은 요청을 다시 시도하면 성공할 수 있으므로 재시도한다.
    @Test
    @DisplayName("일시적 실패 후 재시도 성공 — resultWriter에 결과 위임")
    void analyze_일시적실패후재시도성공() {
        MealEntry entry = mealEntry(1L, "meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(photoStorage.toUrl("meals/1/abc.jpg")).thenReturn("https://s3.example.com/meals/1/abc.jpg");

        EstimatedFoodItem estimated = new EstimatedFoodItem("김치찌개", 300f, 350, 20f, 15f, 10f);
        MealAnalysisResult result = new MealAnalysisResult(350, 20f, 15f, 10f, List.of(estimated));
        when(mealAnalyzer.analyze(any(), any()))
                .thenThrow(new TransientGmsException(new RuntimeException("일시적 오류")))
                .thenReturn(result);
        List<Long> matched = List.of(42L);
        when(foodMatchService.matchAll(result.getItems())).thenReturn(matched);

        mealAnalysisService.analyze(1L);

        verify(mealAnalyzer, times(2)).analyze(any(), any());
        verify(resultWriter).saveResult(1L, result, matched);
        verify(resultWriter, never()).markFailed(any());
        verify(insightService).regenerateDaily(100L);
    }

    // 재시도 횟수를 모두 소진하면 더 이상 시도하지 않고 실패로 기록한다.
    @Test
    @DisplayName("일시적 실패 재시도 소진 — resultWriter에 실패 기록 위임 후 예외 재발생")
    void analyze_일시적실패재시도소진() {
        MealEntry entry = mealEntry(1L, "meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(photoStorage.toUrl("meals/1/abc.jpg")).thenReturn("https://s3.example.com/meals/1/abc.jpg");
        when(mealAnalyzer.analyze(any(), any()))
                .thenThrow(new TransientGmsException(new RuntimeException("일시적 오류")));

        assertThatThrownBy(() -> mealAnalysisService.analyze(1L))
                .isInstanceOf(IllegalStateException.class);

        verify(mealAnalyzer, times(3)).analyze(any(), any());
        verify(resultWriter).markFailed(1L);
        verify(resultWriter, never()).saveResult(any(), any(), any());
    }
}
