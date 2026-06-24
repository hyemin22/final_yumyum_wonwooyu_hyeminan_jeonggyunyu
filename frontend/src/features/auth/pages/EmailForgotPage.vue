<script setup lang="ts">
/**
 * 비밀번호 찾기 (이메일) — 프로토타입: AuthForgotV1 / WebAuthForgotV1
 * 라우트: /auth/forgot
 * 다음: 인라인 "메일 확인" 안내(자동 라우팅 없음 — 토큰은 메일로만) / /auth/login
 * #42: 웹 split-hero 정합, 카카오 로그인 링크, 버튼 카피 수정
 */
import { computed, ref } from 'vue'
import { authService } from '@/features/auth/api'
import { redirectToKakaoAuthorize } from '@/features/auth/kakao'
import { Button, Input } from '@/shared/design-system'
import AuthSplitLayout from '../components/AuthSplitLayout.vue'

const email = ref('')
const submitting = ref(false)
const sent = ref(false)
const formError = ref<string>()

const canSubmit = computed(() => email.value.trim().length > 0)

async function onSubmit() {
  if (!canSubmit.value || submitting.value) return
  formError.value = undefined
  submitting.value = true
  try {
    // 이메일 미존재도 204(열거 방지 계약 — IMPROVE ②) — 성공/실패 분기 없이 항상 같은 안내로 수렴
    await authService.postPasswordForgot({ email: email.value })
    sent.value = true
  } catch {
    // ApiError(4xx/5xx)·네트워크 오류 모두 동일한 일반 에러로 처리(페이지 잔류)
    formError.value = '요청에 실패했습니다. 잠시 후 다시 시도해 주세요.'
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
        ACCOUNT · RECOVERY
      </p>
    </template>
    <template #hero-heading>비밀번호를<br />잊으셨나요?</template>
    <template #hero-body>
      가입에 사용한 이메일로 재설정 링크를 보내드려요.<br />카카오로 가입했다면 카카오로 로그인하세요.
    </template>

    <!-- ── 모바일 상단 (lg:hidden) ── -->
    <template #mobile-top>
      <div class="px-8 pt-12 pb-2">
        <p
          class="text-[length:var(--font-size-label)] font-bold tracking-widest text-[color:var(--color-brand-deep)]"
        >
          SnapEat
        </p>
        <h1
          class="mt-1 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
        >
          비밀번호를 잊으셨나요?
        </h1>
      </div>
    </template>

    <!-- ── 폼 패널 콘텐츠 ── -->
    <div class="flex flex-col gap-5">
      <!-- 웹 전용 헤딩 -->
      <div class="mb-2 hidden lg:block">
        <RouterLink
          :to="{ name: 'auth-login' }"
          class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)] hover:underline"
        >
          ← 로그인으로
        </RouterLink>
        <h1
          class="mt-3 text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)]"
        >
          비밀번호 찾기
        </h1>
        <p class="mt-1 text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
          가입할 때 사용한 이메일을 입력해주세요
        </p>
      </div>

      <!-- 성공 상태 -->
      <div v-if="sent" class="flex flex-col gap-6">
        <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)]">
          입력하신 이메일로 재설정 링크를 보냈습니다. 메일함을 확인해 주세요.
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
        <!-- 모바일 전용 body copy -->
        <p class="text-[length:var(--font-size-body)] text-[color:var(--color-text-soft)] lg:hidden">
          가입한 이메일을 입력하시면 비밀번호 재설정 링크를 보내드립니다.
        </p>

        <Input
          v-model="email"
          label="이메일"
          type="email"
          autocomplete="email"
          inputmode="email"
          placeholder="your@email.com"
          size="lg"
          :error="formError"
        />

        <Button
          type="submit"
          size="lg"
          variant="primary"
          :disabled="!canSubmit"
          :loading="submitting"
        >
          재설정 링크 받기
        </Button>

        <!-- 카카오 가입자 링크 (app+web — FUNCTIONAL 델타) -->
        <p class="text-center text-[length:var(--font-size-label)] text-[color:var(--color-text-soft)]">
          카카오로 가입했나요?
          <button
            type="button"
            class="font-semibold text-[color:var(--color-brand-deep)] hover:underline"
            @click="redirectToKakaoAuthorize()"
          >
            카카오로 로그인
          </button>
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
