import { defineStore } from 'pinia'
import { ref } from 'vue'

/**
 * STEP1 페이지 → 전역 분석 스낵바로 진행 중 끼니를 넘기는 얇은 트리거.
 * POST /meals는 페이지에서 이미 완료됐으므로 meal_id·status만 운반한다(File 미보유 · persist 안 함).
 */
export interface PendingAnalysis {
  id: number
  status: string
}

export const useCaptureStore = defineStore('capture', () => {
  const pending = ref<PendingAnalysis | null>(null)
  // 진행 중(업로드~폴링) 단일 분석 여부 — 호스트가 갱신, STEP1이 중복 제출(이전 작업 유실)을 막는다.
  const analyzing = ref(false)
  // 분석 완료 신호 카운터 — 값이 증가할 때마다 구독자(useHome 등)가 refetch한다(이슈 #29 버그 #2).
  const analysisDoneTick = ref(0)

  function enqueue(p: PendingAnalysis) {
    pending.value = p
  }
  function clear() {
    pending.value = null
  }
  function setAnalyzing(v: boolean) {
    analyzing.value = v
  }
  function markAnalysisDone() {
    analysisDoneTick.value++
  }

  return { pending, analyzing, analysisDoneTick, enqueue, clear, setAnalyzing, markAnalysisDone }
})
