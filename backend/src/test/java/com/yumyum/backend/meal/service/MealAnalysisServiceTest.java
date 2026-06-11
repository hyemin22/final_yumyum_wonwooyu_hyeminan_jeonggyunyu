package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.analyzer.EstimatedFoodItem;
import com.yumyum.backend.meal.analyzer.MealAnalysisResult;
import com.yumyum.backend.meal.analyzer.MealAnalyzer;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.meal.mapper.MealFoodItemMapper;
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
    @Mock MealFoodItemMapper mealFoodItemMapper;
    @Mock MealAnalyzer mealAnalyzer;
    @Mock PhotoStorage photoStorage;
    @Mock MealAnalysisStatusHelper mealAnalysisStatusHelper;
    @InjectMocks MealAnalysisService mealAnalysisService;

    private MealEntry mealEntry(long id, String photoKey) {
        MealEntry entry = new MealEntry();
        entry.setId(id);
        entry.setPhotoUrl(photoKey);
        entry.setStatus("analyzing");
        return entry;
    }

    @Test
    @DisplayName("분석 성공 — 추정 항목 저장 후 status=done, 영양 합계 반영")
    void analyze_성공() {
        MealEntry entry = mealEntry(1L, "meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(photoStorage.toUrl("meals/1/abc.jpg")).thenReturn("https://s3.example.com/meals/1/abc.jpg");

        EstimatedFoodItem estimated = new EstimatedFoodItem("김치찌개", 300f, 350, 20f, 15f, 10f);
        when(mealAnalyzer.analyze("https://s3.example.com/meals/1/abc.jpg"))
                .thenReturn(new MealAnalysisResult(350, 20f, 15f, 10f, List.of(estimated)));

        mealAnalysisService.analyze(1L);

        verify(mealFoodItemMapper).insert(any());
        verify(mealEntryMapper).updateAnalysisResult(entry);
        assertThat(entry.getStatus()).isEqualTo("done");
        assertThat(entry.getKcal()).isEqualTo(350);
    }

    @Test
    @DisplayName("끼니 없음 — 아무 작업도 하지 않음")
    void analyze_끼니없음() {
        when(mealEntryMapper.findById(99L)).thenReturn(null);

        mealAnalysisService.analyze(99L);

        verify(mealAnalyzer, never()).analyze(any());
        verify(mealEntryMapper, never()).updateStatus(any(), any());
    }

    @Test
    @DisplayName("분석 실패 — status=failed로 기록하고 트랜잭션 롤백을 위해 예외 재발생")
    void analyze_실패_상태기록후예외재발생() {
        MealEntry entry = mealEntry(1L, "meals/1/abc.jpg");
        when(mealEntryMapper.findById(1L)).thenReturn(entry);
        when(photoStorage.toUrl("meals/1/abc.jpg")).thenReturn("https://s3.example.com/meals/1/abc.jpg");
        when(mealAnalyzer.analyze(any())).thenThrow(new RuntimeException("분석 서버 오류"));

        assertThatThrownBy(() -> mealAnalysisService.analyze(1L))
                .isInstanceOf(IllegalStateException.class);

        verify(mealAnalysisStatusHelper).markFailed(1L);
        verify(mealEntryMapper, never()).updateAnalysisResult(any());
    }
}
