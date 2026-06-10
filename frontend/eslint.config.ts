import { globalIgnores } from 'eslint/config'
import { defineConfigWithVueTs, vueTsConfigs } from '@vue/eslint-config-typescript'
import pluginVue from 'eslint-plugin-vue'
import pluginVueA11y from 'eslint-plugin-vuejs-accessibility'
import pluginVitest from '@vitest/eslint-plugin'
import pluginOxlint from 'eslint-plugin-oxlint'
import skipFormatting from 'eslint-config-prettier/flat'

// To allow more languages other than `ts` in `.vue` files, uncomment the following lines:
// import { configureVueProject } from '@vue/eslint-config-typescript'
// configureVueProject({ scriptLangs: ['ts', 'tsx'] })
// More info at https://github.com/vuejs/eslint-config-typescript/#advanced-setup

export default defineConfigWithVueTs(
  {
    name: 'app/files-to-lint',
    files: ['**/*.{vue,ts,mts,tsx}'],
  },

  globalIgnores(['**/dist/**', '**/dist-ssr/**', '**/coverage/**']),

  ...pluginVue.configs['flat/essential'],
  vueTsConfigs.recommended,

  ...pluginVueA11y.configs['flat/recommended'],

  {
    ...pluginVitest.configs.recommended,
    files: ['src/**/__tests__/*'],
  },

  ...pluginOxlint.buildFromOxlintConfigFile('.oxlintrc.json'),

  // 디자인 토큰 게이트 — tokens.css 상단 (b) 실용 정책 참조.
  // oxlint 스프레드가 중복 룰을 끄므로 그 뒤에 둔다.
  {
    name: 'app/design-token-gate',
    rules: {
      // XSS 방어선: v-html 금지 (B5-1)
      'vue/no-v-html': 'error',
      'vue/no-restricted-class': [
        'error',
        // 토큰 충돌 표준 클래스 금지 — f5-* 유틸리티 또는 2차 var()로 대체
        '/^(text-(base|sm|lg|xl|2xl|3xl)|rounded(-(sm|md|lg|xl|2xl))?)$/',
        // 1차 primitive 직접 참조 금지 — 2차 semantic 토큰만 참조
        '/var\\(--color-(brand|accent|ink|warm)-(50|100|200|300|500|600|700)\\)/',
      ],
    },
  },

  skipFormatting,
)
