package com.yumyum.backend.meal.embedding;

// 코사인 유사도 계산용 벡터 유틸. 인덱스는 벡터를 미리 L2 정규화해 저장하므로,
// 정규화된 두 벡터의 코사인 유사도는 곧 내적(dot)과 같다.
public final class VectorMath {

    private VectorMath() {
    }

    // L2 정규화한 새 배열을 반환한다. 0 벡터(노름 0)는 그대로 복사해 NaN을 피한다.
    public static float[] normalize(float[] vector) {
        double sumSq = 0.0;
        for (float v : vector) {
            sumSq += (double) v * v;
        }
        float[] out = new float[vector.length];
        if (sumSq == 0.0) {
            System.arraycopy(vector, 0, out, 0, vector.length);
            return out;
        }
        double norm = Math.sqrt(sumSq);
        for (int i = 0; i < vector.length; i++) {
            out[i] = (float) (vector[i] / norm);
        }
        return out;
    }

    // 두 벡터의 내적. 차원이 다르면 매칭 자체가 무의미하므로 예외로 막는다.
    public static double dot(float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException(
                    "벡터 차원 불일치: " + a.length + " vs " + b.length);
        }
        double sum = 0.0;
        for (int i = 0; i < a.length; i++) {
            sum += (double) a[i] * b[i];
        }
        return sum;
    }
}
