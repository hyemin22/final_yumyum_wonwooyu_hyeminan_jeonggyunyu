<script setup lang="ts">
/**
 * 카카오 OAuth 콜백 — kauth 동의 후 ?code= 수신 → POST /auth/kakao 교환
 * 라우트: /auth/kakao/callback
 * 다음: /onboard (온보딩 미완료) / /home (완료) / 에러 시 잔류
 */
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import snapeatMark from '@/assets/brand/snapeat-mark.png'
import { authService } from '@/features/auth/api'
import {
  consumeKakaoState,
  getKakaoRedirectUri,
  redirectToKakaoAuthorize,
} from '@/features/auth/kakao'
import { useAuthStore } from '@/features/auth/store'
import { Button } from '@/shared/design-system'
import type { AuthResponse } from '@/shared/types/api'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const errorMessage = ref<string>()

onMounted(async () => {
  const { code, error, state } = route.query
  if (error === 'access_denied') {
    errorMessage.value = '카카오 로그인이 취소되었습니다.'
    return
  }
  // state 대조: 이 탭에서 시작한 authorize 응답이 아니면(외부 주입 콜백 URL — login CSRF) 교환 거부
  const expectedState = consumeKakaoState()
  if (
    error ||
    typeof code !== 'string' ||
    !code ||
    typeof state !== 'string' ||
    !expectedState ||
    state !== expectedState
  ) {
    errorMessage.value = '잘못된 접근입니다. 처음 화면에서 다시 시도해주세요.'
    return
  }
  // 1회용 code가 URL에 남아 교환 중 새로고침 시 재제출되지 않도록 교환 전에 제거
  window.history.replaceState(window.history.state, '', route.path)
  let data: AuthResponse
  try {
    data = await authService.postKakaoLogin({
      code,
      redirect_uri: getKakaoRedirectUri(),
    })
  } catch {
    errorMessage.value = '카카오 로그인에 실패했습니다. 잠시 후 다시 시도해주세요.'
    return
  }
  // 토큰 저장 이후의 내비게이션 실패가 "로그인 실패"로 표시되지 않도록 try 밖에서 수행 —
  // replace로 콜백 URL을 히스토리에 남기지 않아 뒤로가기 재진입(→401)도 막는다
  auth.login(data, true) // 소셜 로그인 항상 localStorage 영속 (회귀 방지: MR #95 리뷰 #1)
  await router.replace(data.is_onboarded ? '/home' : '/onboard')
})
</script>

<template>
  <main
    class="mx-auto flex min-h-dvh max-w-screen-md flex-col items-center justify-center gap-6 px-6"
  >
    <template v-if="!errorMessage">
      <!-- 로딩 원: 로고를 원형 컨테이너 정중앙에 배치 -->
      <div class="grid size-24 place-items-center rounded-full bg-[var(--color-brand-tint)] shadow-[var(--shadow-brand)]">
        <img
          :src="snapeatMark"
          alt=""
          aria-hidden="true"
          class="size-12 rounded-[var(--radius-sm)]"
        />
      </div>
      <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
        카카오 로그인 중…
      </p>
    </template>
    <template v-else>
      <p class="text-[length:var(--font-size-body)] font-semibold text-[color:var(--color-text)]">
        {{ errorMessage }}
      </p>
      <section class="flex w-full max-w-sm flex-col gap-3">
        <Button size="lg" variant="primary" @click="redirectToKakaoAuthorize()">다시 시도</Button>
        <button
          type="button"
          class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)] underline-offset-4 hover:underline"
          @click="router.replace('/')"
        >
          처음으로
        </button>
      </section>
    </template>
  </main>
</template>
