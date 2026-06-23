<script setup lang="ts">
import { Button, Card } from '@/shared/design-system'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'

const accounts = [
  {
    id: 'kakao',
    mark: 'K',
    title: '카카오',
    desc: 'nyamnyam@kakao.com',
    connected: true,
    tone: 'bg-[#FEE500] text-[#3B1E1E]',
  },
  {
    id: 'google',
    mark: 'G',
    title: '구글',
    desc: '연결하면 구글로도 로그인할 수 있어요',
    connected: false,
    tone: 'bg-white text-[#4285F4]',
  },
  {
    id: 'apple',
    mark: '',
    title: '애플',
    desc: '연결하면 애플로도 로그인할 수 있어요',
    connected: false,
    tone: 'bg-black text-white',
  },
]
</script>

<template>
  <SettingsPageShell
    title="연결된 계정"
    subtitle="소셜 계정을 연결하면 더 빠르게 로그인할 수 있어요."
    crumb="마이 · 설정 · 연결된 계정"
    narrow
  >
    <Card variant="surface" radius="md" class="overflow-hidden">
      <article
        v-for="account in accounts"
        :key="account.id"
        class="flex items-center justify-between gap-4 border-b border-[var(--color-border-soft)] px-5 py-4 last:border-b-0"
      >
        <div class="flex min-w-0 items-center gap-4">
          <span
            class="grid size-10 shrink-0 place-items-center rounded-[var(--radius-sm)] text-[length:var(--font-size-label)] font-extrabold shadow-sm"
            :class="account.tone"
          >
            {{ account.mark }}
          </span>
          <div class="min-w-0">
            <div class="flex items-center gap-2">
              <p class="font-bold text-[color:var(--color-text)]">{{ account.title }}</p>
              <span
                v-if="account.connected"
                class="text-[length:var(--font-size-caption)] font-bold text-[color:var(--color-brand-deep)]"
              >
                연결됨
              </span>
            </div>
            <p class="truncate text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
              {{ account.desc }}
            </p>
          </div>
        </div>
        <Button size="sm" variant="secondary" pill disabled>
          {{ account.connected ? '해제' : '연결' }}
        </Button>
      </article>
    </Card>
    <p class="mt-4 text-[length:var(--font-size-label)] leading-6 text-[color:var(--color-text-muted)]">
      마지막 로그인 수단은 해제할 수 없어요. 먼저 비밀번호를 설정해주세요.
    </p>
  </SettingsPageShell>
</template>
