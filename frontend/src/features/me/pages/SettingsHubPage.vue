<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { Card } from '@/shared/design-system'
import { authService } from '@/features/auth/api'
import { beginLogout, endLogout } from '@/shared/services/http'
import { useAuthStore } from '@/features/auth/store'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'

const router = useRouter()
const auth = useAuthStore()
const meStore = useMeStore()
const { nickname, avatarUrl, targetWeightKg } = storeToRefs(meStore)

const accountItems = computed(() => [
  { to: '/me/settings/account', label: '프로필 편집', meta: '' },
  { to: '/me/settings/password', label: '비밀번호 변경', meta: '' },
  { to: '/me/settings/linked', label: '연결된 계정', meta: '카카오' },
  { to: '/me/settings/goal', label: '목표 다시 설정', meta: targetWeightKg.value ? `${targetWeightKg.value - 65}kg` : '-3kg' },
])

const privacyItems = [
  { label: '공개 범위', meta: '친구만', disabled: true },
  { to: '/me/settings/export', label: '내 데이터 내보내기', meta: '' },
  { label: '기록 삭제', meta: '', danger: true, disabled: true },
]

const appItems = [
  { label: '버전', meta: 'v1.0.2', disabled: true },
  { to: '/me/settings/terms', label: '이용약관', meta: '' },
  { to: '/me/settings/privacy', label: '개인정보 처리방침', meta: '' },
]

async function onLogout() {
  // beginLogout 전 refresh를 fallback으로 확보: 진행 중 회전이 네트워크 오류/timeout/5xx로 실패하면
  // 실패 정리(http.ts logoutToIntro)가 store를 비워 폐기 대상이 사라진다. 그 경우 회전 전 값으로 폐기 시도.
  const fallbackRefresh = auth.refreshToken
  // 진행 중 refresh 회전을 끝내 최신 refresh를 확보하고, 이후 회전을 차단한다(세션 잔존 레이스 차단)
  await beginLogout()
  const refresh = auth.refreshToken ?? fallbackRefresh
  try {
    if (refresh) await authService.postLogout(refresh)
  } catch (err) {
    console.warn('[auth] logout error ignored', err)
  } finally {
    endLogout()
  }

  auth.logout()
  await router.push({ name: 'intro' })
}
</script>

<template>
  <SettingsPageShell title="설정" crumb="마이 · 설정">
    <div class="grid gap-5 lg:grid-cols-[1fr_1fr]">
      <Card variant="surface" radius="md" class="p-4 md:hidden">
        <div class="flex items-center gap-4">
          <UserAvatar :nickname="nickname" :avatar-url="avatarUrl" size="lg" />
          <div class="min-w-0">
            <p class="truncate font-extrabold text-[color:var(--color-text)]">{{ nickname ?? '남냠러' }}</p>
            <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              nyamnyam@email.com
            </p>
          </div>
          <RouterLink
            to="/me/settings/account"
            class="ml-auto rounded-[var(--radius-pill)] bg-[var(--color-brand-tint)] px-3 py-1.5 text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]"
          >
            편집
          </RouterLink>
        </div>
      </Card>

      <section>
        <p class="mb-2 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-muted)]">
          계정
        </p>
        <Card variant="surface" radius="md" class="overflow-hidden">
          <RouterLink
            v-for="item in accountItems"
            :key="item.label"
            :to="item.to"
            class="flex items-center justify-between border-b border-[var(--color-border-soft)] px-5 py-4 last:border-b-0 hover:bg-[var(--color-bg-muted)]"
          >
            <span class="font-bold text-[color:var(--color-text)]">{{ item.label }}</span>
            <span class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              {{ item.meta }} ›
            </span>
          </RouterLink>
        </Card>

        <p class="mb-2 mt-5 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-muted)]">
          데이터 · 개인정보
        </p>
        <Card variant="surface" radius="md" class="overflow-hidden">
          <component
            :is="item.to ? 'RouterLink' : 'button'"
            v-for="item in privacyItems"
            :key="item.label"
            :to="item.to"
            type="button"
            :disabled="item.disabled"
            class="flex w-full items-center justify-between border-b border-[var(--color-border-soft)] px-5 py-4 text-left last:border-b-0"
            :class="item.to ? 'hover:bg-[var(--color-bg-muted)]' : 'cursor-default'"
          >
            <span class="font-bold" :class="item.danger ? 'text-red-500' : 'text-[color:var(--color-text)]'">
              {{ item.label }}
            </span>
            <span class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              {{ item.meta }} <span v-if="item.to">›</span>
            </span>
          </component>
        </Card>
      </section>

      <section>
        <p class="mb-2 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-muted)]">
          알림
        </p>
        <Card variant="surface" radius="md" class="overflow-hidden">
          <div class="flex items-center justify-between border-b border-[var(--color-border-soft)] px-5 py-4">
            <div>
              <p class="font-bold text-[color:var(--color-text)]">식사 시간 리마인더</p>
              <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
                아침·점심·저녁 식사 시간에 알림
              </p>
            </div>
            <span class="h-7 w-12 rounded-full bg-[var(--color-brand)] p-1">
              <span class="ml-auto block size-5 rounded-full bg-white" />
            </span>
          </div>
          <div class="flex items-center justify-between px-5 py-4">
            <div>
              <p class="font-bold text-[color:var(--color-text)]">주간 리포트</p>
              <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
                매주 일요일 한 주 요약
              </p>
            </div>
            <span class="h-7 w-12 rounded-full bg-[var(--color-brand)] p-1">
              <span class="ml-auto block size-5 rounded-full bg-white" />
            </span>
          </div>
        </Card>

        <p class="mb-2 mt-5 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-muted)]">
          화면
        </p>
        <Card variant="surface" radius="md" class="flex items-center justify-between p-5">
          <span class="font-bold text-[color:var(--color-text)]">다크 모드</span>
          <span class="h-7 w-12 rounded-full bg-[var(--color-bg-muted)] p-1">
            <span class="block size-5 rounded-full bg-white shadow-sm" />
          </span>
        </Card>

        <p class="mb-2 mt-5 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-muted)]">
          앱 정보
        </p>
        <Card variant="surface" radius="md" class="overflow-hidden">
          <component
            :is="item.to ? 'RouterLink' : 'button'"
            v-for="item in appItems"
            :key="item.label"
            :to="item.to"
            type="button"
            :disabled="item.disabled"
            class="flex w-full items-center justify-between border-b border-[var(--color-border-soft)] px-5 py-4 text-left last:border-b-0"
            :class="item.to ? 'hover:bg-[var(--color-bg-muted)]' : 'cursor-default'"
          >
            <span class="font-bold text-[color:var(--color-text)]">{{ item.label }}</span>
            <span class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              {{ item.meta }} <span v-if="item.to">›</span>
            </span>
          </component>
        </Card>

        <p class="mb-2 mt-5 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-muted)]">
          계정 관리
        </p>
        <Card variant="surface" radius="md" class="overflow-hidden">
          <button
            type="button"
            class="flex w-full items-center justify-between border-b border-[var(--color-border-soft)] px-5 py-4 text-left font-bold text-[color:var(--color-text)] hover:bg-[var(--color-bg-muted)]"
            @click="onLogout"
          >
            로그아웃 <span class="text-[color:var(--color-text-muted)]">›</span>
          </button>
          <button
            type="button"
            disabled
            class="flex w-full cursor-default items-center justify-between px-5 py-4 text-left font-bold text-red-500"
          >
            회원 탈퇴 <span class="text-[color:var(--color-text-muted)]">›</span>
          </button>
        </Card>
      </section>
    </div>
  </SettingsPageShell>
</template>
