package com.yumyum.backend.meal.embedding;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class VectorMathTest {

    @Test
    @DisplayName("normalize — L2 노름이 1이 된다")
    void normalize_unitNorm() {
        float[] normalized = VectorMath.normalize(new float[]{3f, 4f});

        double norm = Math.sqrt(VectorMath.dot(normalized, normalized));
        assertThat(norm).isCloseTo(1.0, within(1e-6));
        assertThat(normalized[0]).isCloseTo(0.6f, within(1e-6f));
        assertThat(normalized[1]).isCloseTo(0.8f, within(1e-6f));
    }

    @Test
    @DisplayName("normalize — 0 벡터는 그대로 반환(NaN 방지)")
    void normalize_zeroVector() {
        float[] normalized = VectorMath.normalize(new float[]{0f, 0f});

        assertThat(normalized).containsExactly(0f, 0f);
    }

    @Test
    @DisplayName("dot — 같은 방향 단위벡터는 코사인 1, 직교는 0")
    void dot_cosine() {
        float[] a = VectorMath.normalize(new float[]{1f, 1f});
        float[] same = VectorMath.normalize(new float[]{2f, 2f});
        float[] orthogonal = VectorMath.normalize(new float[]{1f, -1f});

        assertThat(VectorMath.dot(a, same)).isCloseTo(1.0, within(1e-6));
        assertThat(VectorMath.dot(a, orthogonal)).isCloseTo(0.0, within(1e-6));
    }
}
