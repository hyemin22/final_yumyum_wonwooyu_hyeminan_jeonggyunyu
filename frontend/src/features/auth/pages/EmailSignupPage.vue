<script setup lang="ts">
/**
 * 이메일 가입 STEP1 — 프로토타입: AuthV3 / WebSignupStep1V1
 * 라우트: /auth/signup
 * #42: 웹 헤더+진행바+카드 레이아웃, 실제 동의 체크박스, 카피 정합
 * Note: AuthSplitLayout 아님 — authSignup은 별도 헤더+진행바+카드 구성 (캡처 확인)
 */
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authService } from '@/features/auth/api'
import { useAuthStore } from '@/features/auth/store'
import { BottomSheet, Button, Checkbox, Input } from '@/shared/design-system'
import TermsContent from '@/features/me/components/TermsContent.vue'
import PrivacyContent from '@/features/me/components/PrivacyContent.vue'

const router = useRouter()
const auth = useAuthStore()
const email = ref('')
const password = ref('')
const passwordConfirm = ref('')
const agreeTerms = ref(false)
const submitting = ref(false)
const emailError = ref<string>()
const formError = ref<string>()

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
    email.value.length > 0 &&
    password.value.length >= 8 &&
    password.value === passwordConfirm.value &&
    agreeTerms.value,
)

// 약관/개인정보 모달
const showTerms = ref(false)
const showPrivacy = ref(false)

async function onSubmit() {
  if (!canSubmit.value || submitting.value) return
  emailError.value = undefined
  formError.value = undefined
  submitting.value = true
  try {
    const data = await authService.postEmailSignup({
      email: email.value,
      password: password.value,
      agree_terms: agreeTerms.value,
    })
    auth.login(data, true) // 가입 직후 항상 localStorage 영속 (회귀 방지: MR #95 리뷰 #1)
    router.push(data.is_onboarded ? '/home' : '/onboard')
  } catch (e: unknown) {
    const status = (e as { response?: { status?: number } })?.response?.status
    if (status === 409) emailError.value = '이미 사용 중인 이메일입니다.'
    else formError.value = '가입에 실패했습니다. 잠시 후 다시 시도해주세요.'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="min-h-dvh bg-[var(--color-bg)]">
    <!-- ── 웹 전용 상단 헤더바 (lg 이상) ── -->
    <header
      class="hidden lg:flex items-center justify-between border-b border-[var(--color-border)] bg-[var(--color-bg-surface)] px-10 py-4"
    >
      <p
        class="text-[length:var(--font-size-h2)] font-extrabold tracking-wide text-[color:var(--color-text)]"
      >
        SnapEat
      </p>
      <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
        이미 계정이 있나요?
        <RouterLink
          :to="{ name: 'auth-login' }"
          class="font-semibold text-[color:var(--color-brand-deep)] hover:underline"
        >
          로그인
        </RouterLink>
      </p>
    </header>

    <!-- ── 콘텐츠 영역 ── -->
    <div class="mx-auto max-w-lg px-6 lg:px-0">
      <!-- 모바일 전용 헤더 (뒤로가기 + 타이틀) -->
      <div class="pb-8 pt-12 lg:hidden">
        <button
          type="button"
          class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]"
          @click="router.back()"
        >
          ← 뒤로
        </button>
        <h1
          class="mt-4 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
        >
          이메일로 가입하기
        </h1>
        <p class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          가입 후 기본 정보(닉네임·목표)를 한 번만 더 입력해요.
        </p>
      </div>

      <!-- 웹 전용 진행 표시 + 헤딩 -->
      <div class="hidden py-8 lg:flex lg:flex-col lg:gap-2">
        <div class="flex flex-col gap-1">
          <p class="text-[length:var(--font-size-label)] font-semibold">
            <span class="text-[color:var(--color-accent)]">STEP 1 / 2</span>
            <span class="text-[color:var(--color-text-soft)]"> · 계정 만들기</span>
          </p>
          <div class="flex gap-1">
            <div class="h-1 flex-1 rounded-full bg-[var(--color-accent)]" aria-hidden="true" />
            <div class="h-1 flex-1 rounded-full bg-[var(--color-border)]" aria-hidden="true" />
          </div>
        </div>
        <h1
          class="mt-4 text-[length:var(--font-size-display)] font-extrabold text-[color:var(--color-text)]"
        >
          이메일로 시작하기
        </h1>
        <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
          가입에 사용할 이메일과 비밀번호를 입력해주세요
        </p>
      </div>

      <!-- 폼 -->
      <form class="flex flex-col gap-5" novalidate @submit.prevent="onSubmit">
        <!-- 웹에서 카드 스타일 -->
        <div
          class="flex flex-col gap-5 lg:rounded-[var(--radius-lg)] lg:border lg:border-[var(--color-border)] lg:bg-[var(--color-bg-surface)] lg:p-6 lg:shadow-[var(--shadow-sm)]"
        >
          <Input
            v-model="email"
            label="이메일"
            type="email"
            autocomplete="email"
            inputmode="email"
            placeholder="your@email.com"
            size="lg"
            :error="emailError"
          />
          <Input
            v-model="password"
            label="비밀번호"
            type="password"
            autocomplete="new-password"
            size="lg"
            :error="passwordError"
            helper="8자 이상 · 영문/숫자 조합"
          />
          <Input
            v-model="passwordConfirm"
            label="비밀번호 확인"
            type="password"
            autocomplete="new-password"
            size="lg"
            :error="passwordConfirmError"
          />

          <!-- 동의 체크박스 — 실제 동의 취득 (IMPROVE ⑧ 재검토 결정: 명시적 동의) -->
          <Checkbox v-model="agreeTerms">
            <span class="text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
              (필수)
              <button
                type="button"
                class="underline font-semibold text-[color:var(--color-brand-deep)]"
                @click.stop="showTerms = true"
              >서비스 이용약관</button>
              및
              <button
                type="button"
                class="underline font-semibold text-[color:var(--color-brand-deep)]"
                @click.stop="showPrivacy = true"
              >개인정보 처리방침</button>
              동의
            </span>
          </Checkbox>
        </div>

        <!-- 폼 레벨 에러 (토큰 에러 스타일로 통일) -->
        <p
          v-if="formError"
          class="text-[length:var(--font-size-label)] text-[color:var(--color-accent-hover)]"
        >
          {{ formError }}
        </p>

        <!-- 제출 버튼 -->
        <Button
          type="submit"
          size="lg"
          variant="primary"
          :disabled="!canSubmit"
          :loading="submitting"
        >
          <span class="lg:hidden">가입하고 시작하기 →</span>
          <span class="hidden lg:inline">다음 (개인정보 입력) →</span>
        </Button>
      </form>

      <div class="pb-10" />
    </div>
  </div>

  <!-- 약관 모달 -->
  <BottomSheet :open="showTerms" title="서비스 이용약관" size="lg" @close="showTerms = false">
    <TermsContent />
  </BottomSheet>

  <!-- 개인정보 처리방침 모달 -->
  <BottomSheet :open="showPrivacy" title="개인정보 처리방침" size="lg" @close="showPrivacy = false">
    <PrivacyContent />
  </BottomSheet>
</template>
