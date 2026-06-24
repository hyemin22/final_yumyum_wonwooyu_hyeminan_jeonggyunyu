<script setup lang="ts">
import { RouterLink } from 'vue-router'

defineProps<{
  crumbs: { label: string; to?: string }[]
}>()
</script>

<template>
  <nav
    aria-label="브레드크럼"
    class="text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]"
  >
    <template v-for="(crumb, i) in crumbs" :key="i">
      <span v-if="i > 0" aria-hidden="true"> › </span>
      <RouterLink v-if="i < crumbs.length - 1" :to="crumb.to ?? '/'">{{ crumb.label }}</RouterLink>
      <span v-else aria-current="page">{{ crumb.label }}</span>
    </template>
  </nav>
</template>
