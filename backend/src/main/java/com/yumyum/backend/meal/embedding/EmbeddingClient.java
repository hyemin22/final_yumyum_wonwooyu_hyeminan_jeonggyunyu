package com.yumyum.backend.meal.embedding;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// GMS(SSAFY AI 게이트웨이, OpenAI 호환)의 /embeddings 엔드포인트로 텍스트 임베딩을 생성한다.
// GmsMealAnalyzer와 동일한 gmsRestClient 빈·Bearer 인증을 재사용하며, 차원(dimensions)을
// 줄여(기본 256) 저장·검색 비용을 낮춘다.
@Slf4j
@Component
public class EmbeddingClient {

    private final RestClient restClient;
    private final String model;
    private final int dimensions;

    public EmbeddingClient(RestClient gmsRestClient,
                           @Value("${gms.embedding-model}") String model,
                           @Value("${gms.embedding-dimensions}") int dimensions) {
        this.restClient = gmsRestClient;
        this.model = model;
        this.dimensions = dimensions;
    }

    public int dimensions() {
        return dimensions;
    }

    public String model() {
        return model;
    }

    // 단건 임베딩. 결과는 정규화 전 원본 float 벡터.
    public float[] embed(String text) {
        return embed(List.of(text)).get(0);
    }

    // 배치 임베딩. 입력 순서와 동일한 순서로 벡터 리스트를 반환한다(응답의 index로 정렬해 보장).
    @SuppressWarnings("unchecked")
    public List<float[]> embed(List<String> texts) {
        if (texts.isEmpty()) {
            return List.of();
        }

        Map<String, Object> response;
        try {
            response = restClient.post()
                    .uri("/embeddings")
                    .body(Map.of(
                            "model", model,
                            "dimensions", dimensions,
                            "input", texts))
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientException e) {
            log.error("임베딩 생성 호출 실패: count={}", texts.size(), e);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        if (response == null || !(response.get("data") instanceof List<?> data) || data.isEmpty()) {
            log.error("임베딩 응답에 data가 없습니다: {}", response);
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        // 응답이 입력 순서를 보장하지 않을 수 있어 index 기준으로 자리에 채운다.
        float[][] ordered = new float[texts.size()][];
        for (Object element : data) {
            Map<String, Object> item = (Map<String, Object>) element;
            int index = ((Number) item.get("index")).intValue();
            if (index < 0 || index >= ordered.length) {
                log.error("임베딩 응답 index 범위 초과: {}", index);
                throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
            }
            ordered[index] = toFloatArray((List<Number>) item.get("embedding"));
        }

        List<float[]> result = new ArrayList<>(ordered.length);
        for (float[] vector : ordered) {
            if (vector == null) {
                log.error("임베딩 응답에 누락된 항목이 있습니다: {}", response);
                throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
            }
            result.add(vector);
        }
        return result;
    }

    private float[] toFloatArray(List<Number> values) {
        float[] vector = new float[values.size()];
        for (int i = 0; i < vector.length; i++) {
            vector[i] = values.get(i).floatValue();
        }
        return vector;
    }
}
