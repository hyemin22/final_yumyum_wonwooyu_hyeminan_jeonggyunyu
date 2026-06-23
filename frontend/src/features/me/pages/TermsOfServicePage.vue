<script setup lang="ts">
import { Card } from '@/shared/design-system'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'

const sections = [
  {
    title: '제1조 (목적)',
    body: '이 약관은 회사가 제공하는 식사 기록 및 레시피 추천 서비스의 이용과 관련하여 회사와 회원의 권리, 의무, 책임사항을 규정함을 목적으로 합니다.',
  },
  {
    title: '제2조 (정의)',
    body: '회원은 약관에 동의하고 계정을 생성한 이용자를 말하며, 콘텐츠는 회원이 서비스에 등록한 사진, 영상, 기록 등 일체의 자료를 의미합니다.',
  },
  {
    title: '제3조 (약관의 효력 및 변경)',
    body: '회사는 관련 법령을 위배하지 않는 범위에서 약관을 변경할 수 있으며, 변경 시 적용일자와 사유를 명시하여 서비스 내에 공지합니다.',
  },
  {
    title: '제4조 (서비스의 제공)',
    body: '회사는 사진 기반 식단 분석, 영양정보 자동 정리, 레시피 영상 추천 기능을 제공합니다. 일부 기능은 운영상 필요에 따라 변경되거나 중단될 수 있습니다.',
  },
  {
    title: '제5조 (회원의 의무)',
    body: '회원은 타인의 정보를 도용하거나 서비스의 정상적인 운영을 방해하는 행위를 해서는 안 되며, 등록한 콘텐츠에 대한 관리와 책임은 회원 본인에게 있습니다.',
  },
  {
    title: '제6조 (콘텐츠의 저작권)',
    body: '회원이 등록한 콘텐츠와 저작권은 원칙적으로 회원에게 귀속됩니다. 다만 회사는 서비스 운영과 홍보를 위해 필요한 범위에서 이를 노출하거나 이용할 수 있습니다.',
  },
  {
    title: '제7조 (책임의 한계)',
    body: '서비스가 제공하는 칼로리, 영양정보, 참고 추천치이며 의학적 진단을 대체하지 않습니다. 회사는 이를 근거로 한 의사결정의 결과에 대해 책임지지 않습니다.',
  },
]
</script>

<template>
  <SettingsPageShell title="이용약관" crumb="마이 · 설정 · 이용약관">
    <Card variant="surface" radius="md" class="p-5 md:p-7">
      <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
        최종 업데이트 · 시행일: 2026년 3월 1일
      </p>
      <div class="mt-5 border-t border-[var(--color-border-soft)] pt-5">
        <p class="leading-7 text-[color:var(--color-text-soft)]">
          본 약관은 냠냠 서비스를 이용함에 있어 회사와 회원 간의 권리, 의무 및 책임사항,
          이용 조건과 절차를 규정합니다.
        </p>
        <section v-for="section in sections" :key="section.title" class="mt-6">
          <h2 class="font-extrabold text-[color:var(--color-text)]">{{ section.title }}</h2>
          <p class="mt-2 leading-7 text-[color:var(--color-text-soft)]">{{ section.body }}</p>
        </section>
      </div>
    </Card>
  </SettingsPageShell>
</template>
