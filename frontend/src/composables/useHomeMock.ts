/**
 * Home 화면 mock 데이터 composable.
 *
 * 후속 PR에서 useHome()(실 API)로 교체 예정.
 * 인터페이스 시그니처(반환 키·Ref 형태)는 같음 —
 * 내부만 GET /summaries/daily + /meals?date= + /summaries/weekly fetch로 교체.
 * API.md §3·§4 응답 매핑은 교체 시 composable 내부에서 처리.
 */
import { computed, ref } from 'vue'

interface Macro {
  key: string
  label: string
  value: number
  goal: number
}

interface DailyTotal {
  kcal: number
  goalKcal: number
  macros: Macro[]
}

interface Meal {
  time: string
  slot: string
  name: string
  kcal: number
  macros: { carb: number; protein: number; fat: number }
}

interface RecentEntry {
  kcal: number
  name: string
  date: string
}

interface Recommendation {
  name: string
  meta: string
}

export function useHomeMock() {
  const today = ref(new Date())

  const headerLabel = computed(() =>
    new Intl.DateTimeFormat('ko-KR', {
      month: 'long',
      day: 'numeric',
      weekday: 'long',
    }).format(today.value),
  )

  const nowLabel = computed(() => {
    const h = String(today.value.getHours()).padStart(2, '0')
    const m = String(today.value.getMinutes()).padStart(2, '0')
    return `${h}:${m}`
  })

  const todayTotal = ref<DailyTotal>({
    kcal: 1220,
    goalKcal: 1800,
    macros: [
      { key: 'carb', label: '탄수', value: 142, goal: 220 },
      { key: 'protein', label: '단백', value: 64, goal: 110 },
      { key: 'fat', label: '지방', value: 42, goal: 60 },
    ],
  })

  const meals = ref<Meal[]>([
    {
      time: '08:20',
      slot: '아침',
      name: '아보카도 토스트 & 라떼',
      kcal: 320,
      macros: { carb: 38, protein: 12, fat: 14 },
    },
    {
      time: '12:45',
      slot: '점심',
      name: '연어 포케 보울',
      kcal: 720,
      macros: { carb: 74, protein: 38, fat: 22 },
    },
  ])

  // 지난 7일치 6건. 2개씩 오늘 -1, -2, -3일로 슬라이딩.
  const recent = computed<RecentEntry[]>(() => {
    const entries: { kcal: number; name: string }[] = [
      { kcal: 320, name: '아보카도 토스트' },
      { kcal: 540, name: '연어 포케 보울' },
      { kcal: 480, name: '닭가슴살 덮밥' },
      { kcal: 310, name: '두부 스테이크' },
      { kcal: 420, name: '에그 인 헬' },
      { kcal: 610, name: '토마토 파스타' },
    ]
    return entries.map((e, i) => {
      const d = new Date(today.value)
      d.setDate(d.getDate() - Math.floor(i / 2) - 1)
      return { ...e, date: `${d.getMonth() + 1}/${d.getDate()}` }
    })
  })

  const dinnerSuggestion = ref<Recommendation>({
    name: '닭가슴살 데리야끼 덮밥',
    meta: '4:32 · 480kcal · 단백 ↑',
  })

  const dinnerSuggestionWeb = ref<Recommendation[]>([
    { name: '닭가슴살 데리야끼 덮밥', meta: '4:32 · 480kcal · 단백 ↑' },
    { name: '두부 스테이크', meta: '6:12 · 310kcal · 단백 ↑' },
  ])

  return {
    today,
    headerLabel,
    nowLabel,
    todayTotal,
    meals,
    recent,
    dinnerSuggestion,
    dinnerSuggestionWeb,
  }
}
