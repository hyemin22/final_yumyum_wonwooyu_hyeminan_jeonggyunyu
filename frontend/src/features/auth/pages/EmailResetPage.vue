<script setup lang="ts">
/**
 * 비밀번호 재설정 — 프로토타입: AuthForgotV2 / WebAuthResetV1
 * 라우트: /auth/reset?token=<reset_token> (토큰은 메일 링크로만 전달)
 * 다음: /auth/login (성공) / 잔류(토큰 무효·정책 미충족)
 * #42: 웹 split-hero 정합, 강도 미터, 재요청 링크, off-token 에러 스타일 수정
 */
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authService } from '@/features/auth/api'
import { Button, Input, PasswordStrength } from '@/shared/design-system'
import { isApiError } from '@/shared/services/http'
import AuthSplitLayout from '../components/AuthSplitLayout.vue'

const route = useRoute()
const router = useRouter()

// 토큰은 메일 링크의 query(?token=)로만 진입 — 없으면 유효하지 않은 접근
const resetToken = computed(() =>
  typeof route.query.token === 'string' ? route.query.token : '',
)
const hasToken = computed(() => resetToken.value.length > 0)

const password = ref('')
const passwordConfirm = ref('')
const submitting = ref(false)
const formError = ref<string>()

// 새 비번 정책 검증: ≥8자, 두 입력 일치
const passwordError = computed(() => {
  if (!password.value) return undefined
  if (password.value.length < 8) return '비밀번호는 8자 이상이어야 합니다.'
  return undefined
})
const passwordConfirmError = computed(() => {
  if (!passwordConfirm.value) return undefined
  if (password.value !== passwordConfirm.value) return '비밀번호가 일치하지 않습니다.'
  return undefined
})

const canSubmit = computed(
  () =>
    hasToken.value &&
    password.value.length >= 8 &&
    password.value === passwordConfirm.value,
)

async function onSubmit() {
  if (!canSubmit.value || submitting.value) return
  formError.value = undefined
  submitting.value = true
  try {
    await authService.postPasswordReset({
      reset_token: resetToken.value,
      new_password: password.value,
    })
    router.push({ name: 'auth-login' })
  } catch (e: unknown) {
    // 만료·불일치·사용됨을 백엔드가 단일 INVALID_RESET_TOKEN(400)으로 수렴 — 한 메시지로 처리
    if (isApiError(e) && e.code === 'INVALID_RESET_TOKEN')
      formError.value = '유효하지 않거나 만료된 링크입니다. 다시 요청해 주세요.'
    else formError.value = '재설정에 실패했습니다. 잠시 후 다시 시도해 주세요.'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AuthSplitLayout :thumbnails="false">
    <!-- ── 히어로 슬롯 ── -->
    <template #hero-eyebrow>
      <p
        class="text-[length:var(--font-size-label)] font-semibold tracking-widest text-[color:var(--color-text-on-hero-soft)]"
      >
        ACCOUNT · RESET
      </p>
    </template>
    <template #hero-heading>새 비밀번호를<br />설정해주세요</template>
    <template #hero-body>
      메일로 받은 링크를 통해 안전하게 비밀번호를 변경할 수 있어요.<br />이 링크는 30분 후 만료됩니다.
    </template>

    <!-- ── 모바일 상단 (lg:hidden) ── -->
    <template #mobile-top>
      <div class="px-8 pt-12 pb-2">
        <button
          type="button"
          class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]"
          @click="router.back()"
        >
          ← 뒤로
        </button>
        <h1
          class="mt-3 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
        >
          새 비밀번호 입력
        </h1>
      </div>
    </template>

    <!-- ── 폼 패널 콘텐츠 ── -->
    <div class="flex flex-col gap-5">
      <!-- 웹 전용 헤딩 -->
      <div class="mb-2 hidden lg:block">
        <h1
          class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
        >
          새 비밀번호 설정
        </h1>
        <p class="mt-1 text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
          계정의 비밀번호를 새로 설정합니다.
        </p>
      </div>

      <!-- 토큰 없음 상태 -->
      <div v-if="!hasToken" class="flex flex-col gap-6">
        <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
          유효하지 않은 접근입니다. 메일로 받은 재설정 링크를 통해 다시 들어와 주세요.
        </p>
        <RouterLink
          :to="{ name: 'auth-login' }"
          class="font-semibold text-[color:var(--color-brand-deep)] hover:underline text-[length:var(--font-size-label)]"
        >
          ← 로그인으로 돌아가기
        </RouterLink>
      </div>

      <!-- 폼 상태 -->
      <form v-else class="flex flex-col gap-5" novalidate @submit.prevent="onSubmit">
        <div class="flex flex-col gap-1">
          <Input
            v-model="password"
            label="새 비밀번호"
            type="password"
            autocomplete="new-password"
            size="lg"
            :error="passwordError"
            helper="8자 이상 · 영문/숫자/특수문자 조합"
          />
          <!-- 강도 미터 (authForgot2-web.png 캡처 일치) -->
          <PasswordStrength :password="password" />
        </div>

        <Input
          v-model="passwordConfirm"
          label="새 비밀번호 확인"
          type="password"
          autocomplete="new-password"
          size="lg"
          :error="passwordConfirmError"
        />

        <!-- 폼 레벨 에러 — 토큰 방식: 토큰 에러 스타일 사용 (off-token red-500 수정) -->
        <p
          v-if="formError"
          class="text-[length:var(--font-size-label)] text-[color:var(--color-accent-hover)]"
        >
          {{ formError }}
        </p>

        <Button
          type="submit"
          size="lg"
          variant="primary"
          :disabled="!canSubmit"
          :loading="submitting"
        >
          비밀번호 변경하기
        </Button>

        <!-- 링크 만료 재요청 (FUNCTIONAL 델타) -->
        <p class="text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          링크가 만료됐나요?
          <RouterLink
            :to="{ name: 'auth-forgot' }"
            class="font-semibold text-[color:var(--color-brand-deep)] hover:underline"
          >
            다시 요청하기
          </RouterLink>
        </p>

        <!-- 모바일 전용: 로그인으로 돌아가기 -->
        <RouterLink
          :to="{ name: 'auth-login' }"
          class="font-semibold text-[color:var(--color-text-soft)] hover:underline text-[length:var(--font-size-label)] lg:hidden"
        >
          ← 로그인으로 돌아가기
        </RouterLink>
      </form>
    </div>
  </AuthSplitLayout>
</template>
