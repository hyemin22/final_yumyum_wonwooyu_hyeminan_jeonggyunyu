<script setup lang="ts">
import { Button, Card } from '@/shared/design-system'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'

const exportItems = [
  { label: '식사 기록', meta: '1,284개 · 2024.03 ~', checked: true },
  { label: '사진', meta: '96장 · 약 240MB', checked: true },
  { label: '내 영상 · 레시피', meta: '12편', checked: false },
  { label: '통계 · 리포트', meta: '월간 요약 14건', checked: true },
]

const formats = [
  { label: 'CSV', desc: '엑셀' },
  { label: 'JSON', desc: '백업용' },
  { label: 'ZIP', desc: '사진 포함' },
]
</script>

<template>
  <SettingsPageShell
    title="내 데이터 내보내기"
    subtitle="기록한 데이터를 파일로 내려받을 수 있어요. 준비되면 이메일로 링크를 보내드려요."
    crumb="마이 · 설정 · 내 데이터 내보내기"
  >
    <section class="pb-24 md:pb-0">
      <p class="mb-2 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
        내보낼 데이터
      </p>
      <Card variant="surface" radius="md" class="overflow-hidden">
        <article
          v-for="item in exportItems"
          :key="item.label"
          class="flex items-center gap-4 border-b border-[var(--color-border-soft)] px-5 py-4 last:border-b-0"
        >
          <span
            class="grid size-6 shrink-0 place-items-center rounded-[var(--radius-xs)] border text-[length:var(--font-size-caption)] font-bold"
            :class="item.checked ? 'border-[var(--color-accent)] bg-[var(--color-accent)] text-white' : 'border-[var(--color-border)] bg-white text-transparent'"
          >
            ✓
          </span>
          <div>
            <p class="font-bold text-[color:var(--color-text)]">{{ item.label }}</p>
            <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">{{ item.meta }}</p>
          </div>
        </article>
      </Card>

      <p class="mb-2 mt-5 text-[length:var(--font-size-label)] font-bold text-[color:var(--color-text-soft)]">
        파일 형식
      </p>
      <div class="grid grid-cols-3 gap-3">
        <button
          v-for="format in formats"
          :key="format.label"
          type="button"
          disabled
          class="rounded-[var(--radius-md)] border bg-white p-4 text-left"
          :class="format.label === 'ZIP' ? 'border-[var(--color-accent)] bg-[var(--color-accent-tint)]' : 'border-[var(--color-border)]'"
        >
          <p class="font-extrabold text-[color:var(--color-text)]">{{ format.label }}</p>
          <p class="mt-1 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
            {{ format.desc }}
          </p>
        </button>
      </div>

      <div class="mt-5 rounded-[var(--radius-md)] bg-[var(--color-brand-tint)] p-4 text-[length:var(--font-size-label)] leading-6 text-[color:var(--color-text-soft)]">
        데이터 준비에는 최대 24시간이 걸릴 수 있어요. 완료되면 nyamnyam@email.com 으로 다운로드 링크를 보내드려요.
      </div>

      <Button class="fixed inset-x-4 bottom-4 z-10 md:static md:mt-5 md:w-full" size="lg" variant="primary" disabled>
        내보내기 요청
      </Button>
    </section>
  </SettingsPageShell>
</template>
