<script setup lang="ts">
import { Card } from '@/shared/design-system'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'
import TermsContent from '@/features/me/components/TermsContent.vue'
</script>

<template>
  <SettingsPageShell title="이용약관" leaf="이용약관">
    <Card variant="surface" radius="md" class="p-5 md:p-7">
      <TermsContent />
    </Card>
  </SettingsPageShell>
</template>
