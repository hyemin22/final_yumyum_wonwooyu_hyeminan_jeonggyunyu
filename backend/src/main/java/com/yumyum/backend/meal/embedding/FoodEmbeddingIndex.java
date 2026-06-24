package com.yumyum.backend.meal.embedding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.meal.mapper.FoodEmbeddingMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Comparator;

// 음식 임베딩을 메모리에 올려두고 코사인 유사도로 top-K를 찾는 인메모리 인덱스.
// MySQL 8.4에 벡터 인덱스가 없어 brute-force로 전체를 훑되, 벡터를 미리 L2 정규화해 저장하므로
// 한 건당 내적 한 번이면 충분하다(256차원 × ~2만 건 ≈ 수 ms).
//
// 스냅샷(ids+vectors)을 불변 객체로 교체(reload)해 읽기-쓰기 경쟁 없이 원자적으로 갱신한다.
@Slf4j
@Component
@RequiredArgsConstructor
public class FoodEmbeddingIndex {

    private final FoodEmbeddingMapper foodEmbeddingMapper;
    private final ObjectMapper objectMapper;

    // ids[i] 음식의 정규화 벡터가 vectors[i]. 항상 함께 교체된다.
    private record Snapshot(long[] ids, float[][] vectors) {
    }

    private volatile Snapshot snapshot = new Snapshot(new long[0], new float[0][]);

    // 컨텍스트 기동이 끝난 뒤 한 번 로드한다(빈 임베딩이면 빈 인덱스 → 검색은 prefix로만 동작).
    // 마이그레이션 미적용(테이블 없음) 등으로 로드가 실패해도 기동을 막지 않는다 — 인덱스는 비어 있고
    // 검색/매칭은 prefix·미매칭으로 graceful degradation 한다.
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        try {
            reload();
        } catch (Exception e) {
            log.warn("음식 임베딩 인덱스 초기 로드 실패, 빈 인덱스로 시작합니다(검색은 prefix로 동작)", e);
        }
    }

    // DB의 food_embedding 전체를 다시 읽어 인덱스를 교체한다(백필 직후 호출).
    public synchronized void reload() {
        List<FoodEmbeddingRow> rows = foodEmbeddingMapper.findAll();
        long[] ids = new long[rows.size()];
        float[][] vectors = new float[rows.size()][];
        int count = 0;
        for (FoodEmbeddingRow row : rows) {
            float[] vector = parse(row.getEmbedding());
            if (vector == null) {
                continue;
            }
            ids[count] = row.getFoodId();
            vectors[count] = VectorMath.normalize(vector);
            count++;
        }
        if (count != rows.size()) {
            ids = java.util.Arrays.copyOf(ids, count);
            vectors = java.util.Arrays.copyOf(vectors, count);
        }
        this.snapshot = new Snapshot(ids, vectors);
        log.info("음식 임베딩 인덱스 로드 완료: {}건", count);
    }

    public boolean isReady() {
        return snapshot.ids().length > 0;
    }

    public int size() {
        return snapshot.ids().length;
    }

    // 최고 유사도 1건(minScore 미만이면 비어 있음).
    public java.util.Optional<FoodMatch> best(float[] queryVector, double minScore) {
        List<FoodMatch> top = search(queryVector, 1, minScore);
        return top.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(top.get(0));
    }

    // 코사인 유사도 내림차순 top-K. minScore 미만은 제외한다.
    public List<FoodMatch> search(float[] queryVector, int topK, double minScore) {
        if (topK <= 0) {
            return List.of();
        }
        Snapshot current = this.snapshot;
        long[] ids = current.ids();
        float[][] vectors = current.vectors();
        if (ids.length == 0) {
            return List.of();
        }

        float[] query = VectorMath.normalize(queryVector);

        // 점수 오름차순 min-heap에 topK개만 유지한다(전체 정렬보다 싸다).
        PriorityQueue<FoodMatch> heap =
                new PriorityQueue<>(Comparator.comparingDouble(FoodMatch::score));
        for (int i = 0; i < ids.length; i++) {
            double score = VectorMath.dot(query, vectors[i]);
            if (score < minScore) {
                continue;
            }
            if (heap.size() < topK) {
                heap.offer(new FoodMatch(ids[i], score));
            } else if (score > heap.peek().score()) {
                heap.poll();
                heap.offer(new FoodMatch(ids[i], score));
            }
        }

        List<FoodMatch> result = new ArrayList<>(heap);
        result.sort(Comparator.comparingDouble(FoodMatch::score).reversed());
        return result;
    }

    private float[] parse(String json) {
        try {
            return objectMapper.readValue(json, float[].class);
        } catch (Exception e) {
            log.warn("음식 임베딩 JSON 파싱 실패, 건너뜀: {}", json, e);
            return null;
        }
    }
}
