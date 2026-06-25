<script setup lang="ts">
import { onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import MyProfileTabs from '@/features/me/components/MyProfileTabs.vue'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
import { useMeStore } from '@/features/me/store'

const meStore = useMeStore()
const { sidebarStats } = storeToRefs(meStore)

onMounted(async () => {
  if (!meStore.hydrated) {
    try {
      await meStore.hydrate()
    } catch {
      // Sidebar renders with defaults if profile fails to load.
    }
  }
  void meStore.loadSummary()
})
</script>

<template>
  <main class="min-h-[calc(100dvh-3.5rem)] bg-[var(--color-bg)] md:min-h-[calc(100dvh-4rem)]">
    <!-- Mobile: profile header + tab strip. MyProfileTabs root is a fragment so needs a wrapper. -->
    <div class="px-5 pt-6 md:hidden">
      <MyProfileTabs />
    </div>

    <div class="mx-auto md:grid md:max-w-screen-xl md:grid-cols-[220px_minmax(0,1fr)] md:gap-6">
      <MyHubSidebar :stats="sidebarStats" class="hidden md:flex md:self-start transform-gpu" />

      <section class="px-5 pt-4 pb-4 md:px-8 md:py-8">
        <RouterView />
      </section>
    </div>
  </main>
</template>
