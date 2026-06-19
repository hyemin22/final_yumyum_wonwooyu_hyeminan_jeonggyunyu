package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.analyzer.EstimatedFoodItem;
import com.yumyum.backend.meal.analyzer.MealAnalysisResult;
import com.yumyum.backend.meal.analyzer.MealAnalyzer;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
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
    @InjectMocks MealAnalysisService mealAnalysisService;

    private MealEntry mealEntry(long id, String photoKey) {
        MealEntry entry = new MealEntry();
        entry.setId(id);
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

        mealAnalysisService.analyze(1L);

        verify(resultWriter).saveResult(1L, result);
        verify(resultWriter, never()).markFailed(any());
    }

    @Test
    @DisplayName("끼니 없음 — 아무 작업도 하지 않음")
    void analyze_끼니없음() {
        when(mealEntryMapper.findById(99L)).thenReturn(null);

        mealAnalysisService.analyze(99L);

        verify(mealAnalyzer, never()).analyze(any(), any());
        verify(resultWriter, never()).saveResult(any(), any());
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
        verify(resultWriter, never()).saveResult(any(), any());
    }
}
