package com.yumyum.backend.meal.service;

import com.yumyum.backend.meal.analyzer.EstimatedFoodItem;
import com.yumyum.backend.meal.analyzer.MealAnalysisResult;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.domain.MealFoodItem;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.meal.mapper.MealFoodItemMapper;
import com.yumyum.backend.statistics.service.SummaryAggregationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MealAnalysisResultWriterTest {

    @Mock MealEntryMapper mealEntryMapper;
    @Mock MealFoodItemMapper mealFoodItemMapper;
    @Mock SummaryAggregationService summaryAggregationService;
    @InjectMocks MealAnalysisResultWriter resultWriter;

    // 분석 중인 테스트용 식사를 생성한다.
    private MealEntry mealEntry(long id) {
        MealEntry entry = new MealEntry();
        entry.setId(id);
        entry.setUserId(1L);
        entry.setEatenAt(LocalDateTime.of(2026, 6, 10, 12, 0));
        entry.setStatus("analyzing");
        return entry;
    }

    @Test
    @DisplayName("분석 결과 저장 — 추정 항목 저장 후 status=done, 영양 합계 반영")
    void saveResult_성공() {
        MealEntry entry = mealEntry(1L);
        when(mealEntryMapper.findById(1L)).thenReturn(entry);

        EstimatedFoodItem estimated = new EstimatedFoodItem("김치찌개", 300f, 350, 20f, 15f, 10f);
        MealAnalysisResult result = new MealAnalysisResult(350, 20f, 15f, 10f, List.of(estimated));

        // 임베딩 매칭으로 연결된 food_id가 항목에 반영되는지 확인한다.
        resultWriter.saveResult(1L, result, List.of(42L));

        ArgumentCaptor<MealFoodItem> captor = ArgumentCaptor.forClass(MealFoodItem.class);
        verify(mealFoodItemMapper).insert(captor.capture());
        assertThat(captor.getValue().getFoodId()).isEqualTo(42L);
        assertThat(captor.getValue().getIsAiEstimated()).isTrue();
        verify(mealEntryMapper).updateAnalysisResult(entry);
        verify(summaryAggregationService).recalculateForDate(
                1L, entry.getEatenAt().toLocalDate());
        assertThat(entry.getStatus()).isEqualTo("done");
        assertThat(entry.getKcal()).isEqualTo(350);
    }

    @Test
    @DisplayName("분석 결과 저장 — 매칭된 food_id가 없으면(null 리스트) food_id는 NULL")
    void saveResult_매칭없음_foodIdNull() {
        MealEntry entry = mealEntry(1L);
        when(mealEntryMapper.findById(1L)).thenReturn(entry);

        EstimatedFoodItem estimated = new EstimatedFoodItem("김치찌개", 300f, 350, 20f, 15f, 10f);
        MealAnalysisResult result = new MealAnalysisResult(350, 20f, 15f, 10f, List.of(estimated));

        resultWriter.saveResult(1L, result, java.util.Collections.singletonList(null));

        ArgumentCaptor<MealFoodItem> captor = ArgumentCaptor.forClass(MealFoodItem.class);
        verify(mealFoodItemMapper).insert(captor.capture());
        assertThat(captor.getValue().getFoodId()).isNull();
    }

    @Test
    @DisplayName("분석 결과 저장 — 끼니가 이미 삭제됐으면 아무 작업도 하지 않음")
    void saveResult_끼니없음() {
        when(mealEntryMapper.findById(1L)).thenReturn(null);

        MealAnalysisResult result = new MealAnalysisResult(350, 20f, 15f, 10f, List.of());

        resultWriter.saveResult(1L, result, List.of());

        verify(mealFoodItemMapper, never()).insert(any());
        verify(mealEntryMapper, never()).updateAnalysisResult(any());
        verifyNoInteractions(summaryAggregationService);
    }

    @Test
    @DisplayName("분석 실패 기록 — status=failed로 갱신")
    void markFailed_성공() {
        resultWriter.markFailed(1L);

        verify(mealEntryMapper).updateStatus(1L, "failed");
        verifyNoInteractions(summaryAggregationService);
    }
}
