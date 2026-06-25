<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import MyHubSidebar from '@/features/me/components/MyHubSidebar.vue'
import MyBreadcrumb from '@/features/me/components/MyBreadcrumb.vue'
import { useMeStore } from '@/features/me/store'

const props = defineProps<{
  title: string
  subtitle?: string
  leaf?: string
  narrow?: boolean
}>()

const crumbs = computed(() => {
  const base = [{ label: '마이', to: '/me' }]
  if (props.leaf) {
    return [...base, { label: '설정', to: '/me/settings' }, { label: props.leaf }]
  }
  return [...base, { label: '설정' }]
})

const router = useRouter()
const meStore = useMeStore()
const { sidebarStats } = storeToRefs(meStore)

onMounted(() => {
  void meStore.loadSummary()
})
</script>

<template>
  <main class="min-h-[calc(100dvh-56px)] bg-[var(--color-bg)] md:min-h-[calc(100dvh-64px)] md:bg-white">
    <div class="mx-auto md:grid md:max-w-screen-xl md:grid-cols-[220px_minmax(0,1fr)] md:gap-6">
      <MyHubSidebar
        active="stats"
        :stats="sidebarStats"
        settings-active
        class="hidden md:flex"
      />

      <section class="px-5 py-5 md:px-8 md:py-8">
        <div :class="narrow ? 'max-w-[900px]' : 'max-w-[960px]'">
          <MyBreadcrumb :crumbs="crumbs" class="hidden mb-3 md:block" />
          <header class="mb-4 flex items-start gap-3 md:mb-5">
            <button
              type="button"
              aria-label="뒤로가기"
              class="grid size-9 shrink-0 place-items-center rounded-[var(--radius-sm)] text-[20px] text-[color:var(--color-text-soft)] md:border md:border-[var(--color-border)]"
              @click="router.back()"
            >
              ←
            </button>
            <div>
              <h1 class="text-[length:var(--font-size-h1)] font-extrabold text-[color:var(--color-text)] md:text-[26px]">
                {{ title }}
              </h1>
              <p
                v-if="subtitle"
                class="mt-1 text-[length:var(--font-size-label)] text-[color:var(--color-text-muted)]"
              >
                {{ subtitle }}
              </p>
            </div>
          </header>

          <slot />
        </div>
      </section>
    </div>
  </main>
</template>
