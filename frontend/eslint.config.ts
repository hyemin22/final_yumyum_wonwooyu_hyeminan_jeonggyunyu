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

  // public/mockServiceWorker.js: msw 생성 파일 — eslint --fix 가 eslint-disable 주석을 제거해 오염시킴
  globalIgnores(['**/dist/**', '**/dist-ssr/**', '**/coverage/**', 'public/mockServiceWorker.js']),

  ...pluginVue.configs['flat/essential'],
  vueTsConfigs.recommended,

  {
    // 디자인시스템 atom(Button·Card·Input·Fab)은 의도된 단일 단어 네이밍.
    // develop 기준 기존 빨강 — lint:oxlint 선행 실패(run-s)로 가려져 있었음.
    name: 'app/design-system-atoms',
    files: ['src/shared/design-system/*.vue'],
    rules: { 'vue/multi-word-component-names': 'off' },
  },

  ...pluginVueA11y.configs['flat/recommended'],

  {
    name: 'app/a11y-adjustments',
    rules: {
      // 디자인시스템 <Input> 래퍼를 native input으로 오인해 사용처 전건(21건) 오탐 —
      // 래퍼 내부에서 useId로 label↔input을 이미 연결하므로 off.
      // (룰에 제외 옵션 없음. raw <input> 직접 사용은 리뷰로 차단 — 프로젝트는 래퍼 사용이 규약)
      'vuejs-accessibility/form-control-has-label': 'off',
      // label 은 sibling + for/id 연결도 유효한 a11y 패턴 — 기본값(nesting AND id)을 some 으로 완화.
      'vuejs-accessibility/label-has-for': ['error', { required: { some: ['nesting', 'id'] } }],
    },
  },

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
