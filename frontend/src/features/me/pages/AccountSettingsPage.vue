<script setup lang="ts">
/**
 * 설정 · 프로필 편집 (SettingsAccountV1 / WebSettingsAccount) — 라우트: /me/settings/account
 *
 * 닉네임(PATCH /me)·아바타(POST /me/avatar) 편집. 두 변경은 독립적으로 바뀐 것만 전송한다.
 * 아바타는 POST /me/avatar 한 번으로 영속화되며(후속 PATCH 없음), store에 presigned url 반영.
 *
 * 이메일(읽기) 필드는 생략한다 — GET /me/Me 응답에 email이 없고 프론트 어디에도 영속되지
 * 않는다(가입/로그인 시점에만 일시 존재). 위조하지 않기 위해 표시하지 않는다.
 */
import { ref, computed, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { Button, Input } from '@/shared/design-system'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'

const router = useRouter()
const meStore = useMeStore()
const { nickname: storeNickname, avatarUrl: storeAvatarUrl } = storeToRefs(meStore)

// 클라에서 동기로 거를 수 있는 기준만 검사 — JPEG/PNG, ≤10MB(CaptureStep1 동일 기준).
const ALLOWED_TYPES = ['image/jpeg', 'image/png']
const MAX_BYTES = 10 * 1024 * 1024

const nickname = ref(storeNickname.value ?? '')
const photo = ref<File | null>(null)
const previewUrl = ref<string | null>(null)
const submitting = ref(false)
const fileError = ref<string>()
const formError = ref<string>()
const fileInput = ref<HTMLInputElement | null>(null)

// ProfileStepPage와 동일한 닉네임 2~16자 규칙.
const nicknameError = computed(() => {
  const t = nickname.value.trim()
  if (!t) return undefined
  if (t.length < 2 || t.length > 16) return '닉네임은 2~16자여야 합니다.'
  return undefined
})

const nicknameValid = computed(() => {
  const t = nickname.value.trim()
  return t.length >= 2 && t.length <= 16
})

const nicknameChanged = computed(() => nickname.value.trim() !== (storeNickname.value ?? ''))

// 변경된 것이 하나라도 있고, 닉네임이 유효할 때만 저장 가능.
const canSubmit = computed(
  () => nicknameValid.value && (nicknameChanged.value || photo.value !== null) && !submitting.value,
)

// 미리보기: 선택한 파일이 있으면 object URL, 없으면 store의 현재 아바타.
const displayAvatar = computed(() => previewUrl.value ?? storeAvatarUrl.value)

function pickPhoto() {
  fileInput.value?.click()
}

function revokePreview() {
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = null
  }
}

function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  fileError.value = undefined
  formError.value = undefined
  revokePreview()
  photo.value = null
  if (!ALLOWED_TYPES.includes(file.type)) {
    fileError.value = 'JPG 또는 PNG 사진만 올릴 수 있어요.'
    return
  }
  if (file.size > MAX_BYTES) {
    fileError.value = '10MB 이하 사진만 올릴 수 있어요.'
    return
  }
  photo.value = file
  previewUrl.value = URL.createObjectURL(file)
}

async function onSubmit() {
  if (!canSubmit.value) return
  formError.value = undefined
  submitting.value = true
  try {
    // 두 변경은 독립 — 바뀐 것만 전송. 아바타 업로드를 PATCH /me에 엮지 않는다.
    if (nicknameChanged.value) {
      await meStore.updateProfile({ nickname: nickname.value.trim() })
    }
    if (photo.value) {
      await meStore.uploadAvatar(photo.value)
    }
    router.back()
  } catch (e: unknown) {
    const detail = (e as { response?: { data?: { detail?: string } } })?.response?.data?.detail
    formError.value = detail ?? '저장에 실패했습니다. 다시 시도해주세요.'
  } finally {
    submitting.value = false
  }
}

onBeforeUnmount(revokePreview)
</script>

<template>
  <main class="mx-auto flex min-h-dvh max-w-screen-sm flex-col px-6 pt-8 pb-10">
    <form class="flex flex-1 flex-col gap-6" novalidate @submit.prevent="onSubmit">
      <!-- 아바타: 미리보기 + 파일 선택 -->
      <div class="flex flex-col items-center gap-3">
        <UserAvatar :nickname="nickname || null" :avatar-url="displayAvatar" size="lg" />
        <input
          ref="fileInput"
          type="file"
          accept="image/jpeg,image/png"
          class="hidden"
          @change="onFileChange"
        />
        <Button type="button" size="sm" variant="ghost" pill @click="pickPhoto">
          사진 변경
        </Button>
        <p
          v-if="fileError"
          role="alert"
          class="text-[length:var(--font-size-caption)] font-semibold text-[color:var(--color-accent-hover)]"
        >
          {{ fileError }}
        </p>
      </div>

      <Input
        v-model="nickname"
        label="닉네임"
        placeholder="2~16자"
        size="lg"
        :error="nicknameError"
      />

      <p v-if="formError" class="text-[14px] text-red-500">{{ formError }}</p>

      <div class="mt-auto">
        <Button
          type="submit"
          size="lg"
          variant="primary"
          pill
          :disabled="!canSubmit"
          :loading="submitting"
          class="w-full"
        >
          저장
        </Button>
      </div>
    </form>
  </main>
</template>
