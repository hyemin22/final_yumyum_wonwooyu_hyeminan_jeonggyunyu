<script setup lang="ts">
import { Card } from '@/shared/design-system'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'
import PrivacyContent from '@/features/me/components/PrivacyContent.vue'
</script>

<template>
  <SettingsPageShell title="개인정보 처리방침" leaf="개인정보 처리방침">
    <Card variant="surface" radius="md" class="p-5 md:p-7">
      <PrivacyContent />
    </Card>
  </SettingsPageShell>
</template>
