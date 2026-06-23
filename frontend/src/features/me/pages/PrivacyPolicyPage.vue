<script setup lang="ts">
import { Card } from '@/shared/design-system'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'

const sections = [
  {
    title: '1. 수집하는 개인정보 항목',
    body: '필수 항목은 이메일, 비밀번호, 닉네임입니다. 선택 항목으로 프로필 사진, 신체정보, 식사 기록 및 사진, 자동수집 항목으로 접속 로그, 기기 정보, 서비스 이용 기록을 수집할 수 있습니다.',
  },
  {
    title: '2. 수집 및 이용 목적',
    body: '회원 식별 및 로그인, 식단 분석과 맞춤 레시피 추천, 통계 리포트 제공, 서비스 개선 및 고객 문의 응대를 위해 개인정보를 이용합니다.',
  },
  {
    title: '3. 보유 및 이용 기간',
    body: '회원 탈퇴 시 지체 없이 파기하는 것을 원칙으로 합니다. 다만 관계 법령에 따라 보존이 필요한 경우 해당 기간 동안 분리 보관합니다.',
  },
  {
    title: '4. 제3자 제공',
    body: '회사는 이용자의 동의 없이 개인정보를 외부에 제공하지 않습니다. 단, 법령에 근거하거나 수사기관의 적법한 요청이 있는 경우는 예외로 합니다.',
  },
  {
    title: '5. 이용자의 권리',
    body: '이용자는 언제든지 본인의 개인정보를 조회, 수정하거나 처리 정지 및 삭제를 요청할 수 있으며, 설정 내 데이터 내보내기를 통해 사본을 받을 수 있습니다.',
  },
  {
    title: '6. 안전성 확보 조치',
    body: '비밀번호 암호화 저장, 접근 권한 최소화, 전송 구간 암호화(HTTPS) 등 개인정보 보호를 위한 기술적, 관리적 조치를 시행합니다.',
  },
]
</script>

<template>
  <SettingsPageShell title="개인정보 처리방침" crumb="마이 · 설정 · 개인정보 처리방침">
    <Card variant="surface" radius="md" class="p-5 md:p-7">
      <p class="text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
        최종 업데이트 · 시행일: 2026년 3월 1일
      </p>
      <div class="mt-5 border-t border-[var(--color-border-soft)] pt-5">
        <p class="leading-7 text-[color:var(--color-text-soft)]">
          냠냠은 이용자의 개인정보를 소중히 다루며, 관련 법령에 따라 아래와 같이
          개인정보를 수집, 이용, 보관합니다.
        </p>
        <section v-for="section in sections" :key="section.title" class="mt-6">
          <h2 class="font-extrabold text-[color:var(--color-text)]">{{ section.title }}</h2>
          <p class="mt-2 leading-7 text-[color:var(--color-text-soft)]">{{ section.body }}</p>
        </section>
        <p class="mt-8 border-t border-[var(--color-border-soft)] pt-5 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]">
          문의: privacy@nyamnyam.app
        </p>
      </div>
    </Card>
  </SettingsPageShell>
</template>
