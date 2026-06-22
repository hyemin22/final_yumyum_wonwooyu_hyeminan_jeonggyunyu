<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { Button, Card, Input } from '@/shared/design-system'
import { useMeStore } from '@/features/me/store'
import UserAvatar from '@/features/me/components/UserAvatar.vue'
import SettingsPageShell from '@/features/me/components/SettingsPageShell.vue'

const meStore = useMeStore()
const { nickname: storeNickname, avatarUrl: storeAvatarUrl } = storeToRefs(meStore)

const ALLOWED_TYPES = ['image/jpeg', 'image/png']
const MAX_BYTES = 5 * 1024 * 1024

const nickname = ref(storeNickname.value ?? '남냠러')
const handle = ref('@nyamnyam_lover')
const email = ref('nyamnyam@email.com')
const phone = ref('010-1234-5678')
const birth = ref('1996-04-12')
const gender = ref<'female' | 'male' | 'private'>('female')
const photo = ref<File | null>(null)
const previewUrl = ref<string | null>(null)
const submitting = ref(false)
const fileError = ref<string>()
const formError = ref<string>()
const fileInput = ref<HTMLInputElement | null>(null)

const nicknameError = computed(() => {
  const value = nickname.value.trim()
  if (!value) return undefined
  if (value.length < 2 || value.length > 16) return '닉네임은 2~16자여야 합니다.'
  return undefined
})

const nicknameValid = computed(() => {
  const value = nickname.value.trim()
  return value.length >= 2 && value.length <= 16
})
const nicknameChanged = computed(() => nickname.value.trim() !== (storeNickname.value ?? ''))
const displayAvatar = computed(() => previewUrl.value ?? storeAvatarUrl.value)
const canSubmit = computed(
  () => nicknameValid.value && (nicknameChanged.value || photo.value !== null) && !submitting.value,
)

function pickPhoto() {
  fileInput.value?.click()
}

function revokePreview() {
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = null
  }
}

function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement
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
    fileError.value = '5MB 이하 사진만 올릴 수 있어요.'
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
    if (nicknameChanged.value) {
      await meStore.updateProfile({ nickname: nickname.value.trim() })
    }
    if (photo.value) {
      await meStore.uploadAvatar(photo.value)
    }
  } catch (error: unknown) {
    const detail = (error as { response?: { data?: { detail?: string } } })?.response?.data?.detail
    formError.value = detail ?? '저장에 실패했습니다. 다시 시도해주세요.'
  } finally {
    submitting.value = false
  }
}

onBeforeUnmount(revokePreview)
</script>

<template>
  <SettingsPageShell
    title="프로필 편집"
    subtitle="계정에 등록된 기본 정보예요. 변경 후 저장을 눌러주세요."
    crumb="마이 · 설정 · 프로필 편집"
  >
    <form class="pb-24 md:pb-0" novalidate @submit.prevent="onSubmit">
      <Card variant="surface" radius="md" class="overflow-hidden p-5 md:p-7">
        <div class="flex items-center gap-4 border-b border-[var(--color-border-soft)] pb-5">
          <UserAvatar :nickname="nickname || null" :avatar-url="displayAvatar" size="lg" />
          <div>
            <input
              ref="fileInput"
              type="file"
              accept="image/jpeg,image/png"
              class="hidden"
              @change="onFileChange"
            />
            <Button type="button" size="sm" variant="secondary" pill @click="pickPhoto">
              사진 변경
            </Button>
            <p class="mt-2 text-[length:var(--font-size-caption)] text-[color:var(--color-text-muted)]">
              JPG · PNG · 최대 5MB
            </p>
            <p v-if="fileError" class="mt-1 text-[length:var(--font-size-label)] text-red-500">
              {{ fileError }}
            </p>
          </div>
        </div>

        <div class="mt-5 grid gap-4 md:grid-cols-2">
          <Input v-model="nickname" label="닉네임" size="lg" :error="nicknameError" />
          <Input v-model="handle" label="아이디" size="lg" disabled />
          <Input
            v-model="email"
            label="이메일"
            size="lg"
            disabled
            helper="로그인에 사용돼요"
          />
          <Input v-model="phone" label="휴대폰" type="tel" size="lg" disabled />
          <Input v-model="birth" label="생년월일" size="lg" disabled />

          <fieldset class="flex flex-col gap-1">
            <legend class="text-[length:var(--font-size-label)] font-semibold text-[color:var(--color-text-soft)]">
              성별
            </legend>
            <div class="grid grid-cols-3 gap-2">
              <button
                v-for="item in [
                  { key: 'female', label: '여성' },
                  { key: 'male', label: '남성' },
                  { key: 'private', label: '비공개' },
                ]"
                :key="item.key"
                type="button"
                class="h-13 rounded-[var(--radius-md)] border text-[length:var(--font-size-label)] font-bold"
                :class="gender === item.key ? 'border-[var(--color-accent)] bg-[var(--color-accent-tint)] text-[color:var(--color-accent-hover)]' : 'border-[var(--color-border)] bg-white text-[color:var(--color-text-soft)]'"
                @click="gender = item.key as 'female' | 'male' | 'private'"
              >
                {{ item.label }}
              </button>
            </div>
          </fieldset>
        </div>

        <p v-if="formError" class="mt-4 text-[14px] text-red-500">{{ formError }}</p>
      </Card>

      <div class="fixed inset-x-0 bottom-0 z-10 grid grid-cols-[0.45fr_1fr] gap-2 border-t border-[var(--color-border-soft)] bg-white p-4 md:static md:mt-5 md:grid-cols-2 md:border-0 md:p-0">
        <Button type="button" size="lg" variant="secondary" @click="$router.back()">취소</Button>
        <Button type="submit" size="lg" variant="primary" :disabled="!canSubmit" :loading="submitting">
          저장
        </Button>
      </div>
    </form>
  </SettingsPageShell>
</template>
