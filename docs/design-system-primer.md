# Design System Primer — 코드로 만드는 최소 디자인 시스템

> 이 문서는 UI 배경 지식이 없는 팀원이 **코드 기반 design system이 무엇이며 최소 무엇을 갖춰야 하는지**를 1차 출처 인용으로 이해하기 위한 입문 문서다. 냠냠 프로젝트(Vue 3 + Tailwind v4)에 적용할 수 있는 형태로 마지막 장에서 실전 코드를 함께 다룬다.

---

## 1. 왜 design system이 필요한가

같은 "버튼"을 다섯 명이 다섯 PR에서 만들면 색·둥근 정도·여백·hover 동작이 전부 미묘하게 달라진다. 한 명이 통일해도 다음 PR에서 다시 어긋난다. 이것이 **디자인 결정이 코드 안에 직접 박혀 있을 때** 필연적으로 발생하는 비용이다.

"design tokens"라는 용어는 Salesforce의 Jina Anne이 2014년경 정확히 이 문제를 풀기 위해 만들었다. 그는 안드로이드·iOS·Java·PHP·React로 흩어진 팀에 같은 디자인 결정을 일관되게 전달해야 했고, 다음과 같이 회고한다.

> "this was a way to store our visual information as data and then, in an automated way, generate the variables or the XML data you needed or the JSON data."
>
> — Jina Anne, [Smashing Podcast Ep.3](https://www.smashingmagazine.com/2019/11/smashing-podcast-episode-3/)

즉 design system은 도구 모음이나 컴포넌트 라이브러리가 아니라, **디자인 결정을 한 곳에 저장하고 코드로 자동 전파하는 체계**다. 이 한 줄을 이 문서 전체의 정의로 삼는다.

---

## 2. 최소 design system의 정의

가장 작은 단위는 **두 층**이다.

1. **Token 층** — 결정값 (색·간격·타이포)
2. **Component 층** — 그 값들을 조합한 재사용 가능한 UI 단위 (Button + Input 두 개로 충분)

다크모드, 모션 토큰, Storybook, Figma 동기화, 접근성 자동 검사, 8개짜리 컴포넌트 세트 — 모두 **이 두 층의 확장**이다. 본 문서는 이 확장을 다루지 않는다. 확장은 두 층이 자리잡은 다음에 추가하는 것이지, 처음부터 같이 만드는 것이 아니다.

이 두 층만 갖춰도 design system이라 부를 수 있는 근거는 세 갈래로 정리된다.

| 출처 | 발언 | 함의 |
|---|---|---|
| Brad Frost (Atomic Design) | "build systems, not pages" — [Ch.1 Designing Systems](https://atomicdesign.bradfrost.com/chapter-1/) | 페이지가 아니라 가장 작은 UI 요소(atom)부터 짓는 발상 전환 자체가 출발점 |
| Nathan Curtis (EightShapes) | "a design system isn't a project, it's a product." — [Starting a Design System](https://medium.com/eightshapes-llc/starting-a-design-system-6b909a578325) | 12~16개 컴포넌트는 1.0 목표이지 최소가 아니다. 더 작게 시작하라 |
| IBM Carbon | "Start with one modal" — [IBM Commerce Platform 사례](https://v11.carbondesignsystem.com/case-studies/ibm-commerce-platform) | 거대한 일괄 도입 대신 작은 자족 단위로 시작 |

> 처음부터 8개 컴포넌트를 만들지 않는 이유: 토큰 계층 설계가 잘못된 채로 8개를 만들면 8개를 모두 다시 만들어야 한다. 토큰 + Button + Input 세 단위에서 설계 실수를 잡아내고, 그다음 확장한다.

---

## 3. Token: 결정값을 코드 밖으로 꺼내기

### 3.1 토큰이란 무엇인가

W3C Design Tokens Community Group의 공식 정의:

> "information associated with a human readable name, at minimum a name/value pair."
>
> — [designtokens.org](https://www.designtokens.org/)

예: `color-text-primary: #000000`, `font-size-heading-level-1: 44px`. 이름과 값이 한 쌍. 끝이다.

W3C 표준은 2025년 10월 첫 stable 버전(2025.10)을 냈다. 즉 "design tokens"는 이제 한 회사의 패턴이 아니라 **벤더 중립의 공식 포맷**을 가진 개념이다.

### 3.2 토큰을 그냥 CSS 변수와 구분짓는 것

Jina Anne의 강한 표현이 핵심을 짚는다.

> "Design Tokens are a methodology. ... limiting them to variables is like saying responsive design is just media queries."
>
> — Jina Anne, [Design Systems Collective: Incomplete History of Design Tokens](https://www.designsystemscollective.com/the-incomplete-history-of-design-tokens-61581c573e5d)

CSS 변수는 "CSS 안에서의 변수"다. 토큰은 **플랫폼 비종속 단일 진실 소스**다. 같은 토큰이 CSS 변수로도, iOS Swift 상수로도, Android XML 리소스로도 변환된다. 우리 프로젝트는 웹만 있으므로 결과적으로 CSS 변수로 나타나지만, **개념상 토큰은 변수보다 한 계층 위**라는 점을 잡고 가야 다음 절의 3계층 구조가 이해된다.

### 3.3 토큰의 3계층 — 운영 시스템과 이론가가 합의한 구조

세 운영 design system과 Nathan Curtis가 거의 동일한 3계층을 쓴다. 표로 정렬하면 다음과 같다.

| 계층 | Material 3 | Polaris | Carbon | Curtis |
|---|---|---|---|---|
| 1차(raw) | Reference | Primitive | Core (raw) | Primitive |
| 2차(semantic) | System | Semantic | Core (role) | Semantic / Alias |
| 3차(component) | Component | Specialty | Component | Component |

출처: [Material 3 Design tokens](https://m3.material.io/foundations/design-tokens), [Polaris Color Tokens](https://polaris-react.shopify.com/design/colors/color-tokens), [Carbon Color Tokens](https://carbondesignsystem.com/elements/color/tokens/), [Curtis — Naming Tokens](https://medium.com/eightshapes-llc/naming-tokens-in-design-systems-9e86c7444676).

각 계층은 **다른 질문에 답한다**. 입문자에게 이 질문 프레임이 가장 명확하다.

- **1차(raw)** — "이 색은 어떤 회색인가?" → `gray-700: #404040`
- **2차(semantic)** — "이 회색은 무엇으로 쓰이는가?" → `text-primary: gray-700`
- **3차(component)** — "이 컴포넌트의 이 부위는?" → `button-label-color: text-primary`

이 분리가 가져오는 실제 이득은 Carbon이 직설적으로 설명한다.

> "tokens not only allow for more efficient color updates within a theme, but also enable any UI (or portion of a UI) built with Carbon to easily switch between different themes."
>
> — [Carbon Color overview](https://v10.carbondesignsystem.com/guidelines/color/overview/)

즉 다크모드는 1차값(`gray-700`의 hex)을 바꾸거나 2차 매핑(`text-primary → gray-100`)을 바꾸기만 하면 되고, **컴포넌트 코드는 한 줄도 손대지 않는다**. 이 결과가 토큰 계층 분리의 핵심 정당화다.

Nathan Curtis는 한 가지 실전 주의를 더 준다.

> "keep tooltip-specific tokens local to that component, and reference them later as work on popover or menu starts. This can avoid annoyingly subjective debates and polluting a global namespace prematurely."
>
> — [Curtis — Naming Tokens](https://medium.com/eightshapes-llc/naming-tokens-in-design-systems-9e86c7444676)

즉 처음부터 3차(component) 토큰을 글로벌에 끼워넣지 말고, 컴포넌트 안에 두고 재사용 욕구가 생기면 그때 2차로 승격하라. 우리 출발 단계에서는 1·2차만 만들어도 충분하다.

### 3.4 최소 토큰 카테고리

세 운영 시스템이 공통으로 정의하는 카테고리에서 출발 단계의 공통 분모는 셋이다.

- **Color** (필수)
- **Spacing** (필수, 4px 기반 스케일이 사실상 표준 — Polaris `--p-space-*`, Carbon spacing 모두 4px 베이스)
- **Typography** (필수, role 기반: display / heading / body / label)

motion, shape(둥글기), elevation(그림자/z), breakpoint, z-index는 **나중에**. 이들이 빠지면 화면이 안 그려지는 것은 아니다. 색·간격·타입 세 가지를 코드에 직접 박지 않는 것 — 이것이 토큰의 최소 진입 비용이다.

> "Tokens are a method of applying color in a consistent and meaningful way ... They provide a layer of abstraction from the hex values themselves, making it easy to implement large scale changes."
>
> — [Polaris Color Tokens](https://polaris-react.shopify.com/design/colors/color-tokens)

"hex from values"를 코드에서 떼어내는 것 — 이 한 줄이 토큰 도입의 본질이고, 그 외는 모두 부가다.

---

## 4. Component: 토큰을 결합한 재사용 단위

### 4.1 무엇이 "design system component"인가

Brad Frost는 가장 작은 UI 요소를 atom으로 정의한다.

> "UI elements that can't be broken down any further and serve as the elemental building blocks of an interface."
>
> — Brad Frost, [Atomic Design Ch.2](https://atomicdesign.bradfrost.com/chapter-2/)

Button과 Input이 정확히 여기 해당한다. Frost는 atom 둘 이상을 묶은 단위를 molecule로 정의한다.

> "Collections of atoms that form relatively simple UI components."
>
> — Brad Frost, [Atomic Design Ch.2](https://atomicdesign.bradfrost.com/chapter-2/)

검색 폼(label + input + button)이 그 전형이다. 즉 **Button + Input만 만들어도 atom과 그 합성으로서의 molecule을 모두 갖춘다**. 이것이 두 컴포넌트를 최소로 잡는 근거다.

세 운영 시스템과 Curtis를 교차하면, 컴포넌트가 갖춰야 할 최소 구성 요소는 다섯이다.

| 요소 | 출처 |
|---|---|
| **Anatomy** — 컴포넌트의 부위 구성 | [Curtis — Components as Data](https://medium.com/@nathanacurtis/components-as-data-2be178777f21) |
| **Props / Variants** — 무엇을 바꿀 수 있는가 | [Polaris Contributing](https://polaris-react.shopify.com/contributing/components) — boolean 조합 대신 `variant` 단일 prop 권장 |
| **States** — default / hover / focus / active / disabled / loading | [Material 3 States](https://m3.material.io/foundations/interaction/states/overview) |
| **Accessibility** — ARIA · 키보드 · 스크린리더 | [Carbon Component checklist](https://carbondesignsystem.com/contributing/component-checklist/) |
| **Usage doc** — 언제 쓰고 언제 쓰지 말 것 | [Carbon Component checklist](https://carbondesignsystem.com/contributing/component-checklist/) |

이 다섯이 채워져 있을 때 비로소 **재사용 가능한 컴포넌트**다. 코드만 있고 anatomy·states·a11y가 비어 있으면, 그것은 그저 `.vue` 파일이지 design system component가 아니다.

### 4.2 Button의 component contract

코드 한 줄도 쓰기 전에, Curtis의 "Components as Data" 관점에서 다음 표가 곧 구현 명세다.

```
name:     Button
anatomy:  [ container, label, (optional) icon-leading, (optional) icon-trailing ]
variants: primary | secondary | ghost
sizes:    sm | md | lg
states:   default | hover | focus | active | disabled | loading
props:
  - variant: enum
  - size:    enum
  - disabled, loading: boolean
  - onClick: handler
  - default slot: label/content
a11y:
  - 의미상 <button type="button">
  - disabled → aria-disabled="true"
  - loading  → aria-busy="true", 클릭 비활성
  - focus ring는 키보드 포커스 시에만 (:focus-visible)
usage:
  - 한 화면에 primary는 1개를 원칙
  - 폼 제출/주요 action은 primary, 보조 action은 secondary, 텍스트성은 ghost
```

이 표를 보고 Input.vue를 같은 형식으로 채울 수 있어야 한다(anatomy=container+label+field+helper+error, states에 error 상태 추가 등). 그것이 component contract가 "데이터"라는 말의 실전 의미다.

### 4.3 atomic 접근성 계약

- **Input** — `helper`와 `error`가 함께 있으면 `aria-describedby`가 두 ID를 모두 참조하며, helper 노드는 error 상태에서도 DOM에 유지해 참조가 끊기지 않게 한다.
- **Card** — `interactive`인 비-button 카드는 `role="button"`과 `tabindex="0"`을 가지며 Enter/Space로 기존 click 동작을 실행한다. `as="button"`은 브라우저의 기본 키보드 동작을 그대로 사용한다.
- **TabBar** — 화면 이동용 하단 바는 ARIA tabs가 아니라 `<nav>`로 표현하고, 현재 경로 링크에 `aria-current="page"`를 사용한다.

---

## 5. Vue 3 + Tailwind v4 적용

이제 위 두 층을 이 프로젝트에 어떻게 앉히는지를 본다.

### 5.1 Tailwind v4의 `@theme`이 토큰 1·2차 계층 역할을 한다

Tailwind v4는 JS 설정 파일(`tailwind.config.js`)을 버리고 CSS 안의 `@theme` 블록을 단일 진실 소스로 삼는다. 즉 **`@theme` 안에 적은 CSS 변수가 곧 토큰**이고, Tailwind 유틸리티 클래스(`bg-primary`, `p-4`)는 그 토큰의 소비자가 된다. 1차(primitive)와 2차(semantic)를 별도 `--*` 변수로 두 단계 정의하면 3.3절 표 그대로 매핑된다.

### 5.2 디렉터리 구조

```
frontend/src/
└── design-system/
    ├── tokens.css     # @theme 블록: 1차(primitive) + 2차(semantic)
    ├── Button.vue     # atom #1
    ├── Input.vue      # atom #2
    └── index.ts       # 외부 노출 (export { default as Button } from './Button.vue')
```

`design-system/` 디렉터리로 격리하는 이유: 토큰·컴포넌트 변경의 **영향 범위가 grep 한 번에 명확**해진다. 페이지 컴포넌트가 절대 `--color-gray-700` 같은 1차 토큰을 직접 참조하지 않게 하고, **반드시 2차 의미 토큰(`--color-text-primary`)이나 design-system 컴포넌트만 사용**하게 한다. 이 규칙이 깨지면 다크모드 도입 시 페이지 코드를 전부 다시 봐야 한다.

### 5.3 tokens.css 예 (1·2차만)

```css
@import "tailwindcss";

@theme {
  /* 1차 — primitive: 이름이 "무엇인지"만 말함 */
  --color-gray-50:  #f9fafb;
  --color-gray-100: #f3f4f6;
  --color-gray-700: #374151;
  --color-gray-900: #111827;
  --color-brand-500: #f97316;
  --color-brand-600: #ea580c;

  --spacing-1: 0.25rem;  /* 4px */
  --spacing-2: 0.5rem;
  --spacing-3: 0.75rem;
  --spacing-4: 1rem;

  --font-size-body:    1rem;
  --font-size-label:   0.875rem;
  --font-size-heading: 1.5rem;

  /* 2차 — semantic: 이름이 "무엇으로 쓰이는지"를 말함 */
  --color-text-primary:   var(--color-gray-900);
  --color-text-secondary: var(--color-gray-700);
  --color-bg-surface:     #ffffff;
  --color-bg-muted:       var(--color-gray-50);
  --color-action-primary:        var(--color-brand-500);
  --color-action-primary-hover:  var(--color-brand-600);
  --color-border-default: var(--color-gray-100);
}
```

페이지 컴포넌트는 `text-[color:var(--color-text-primary)]` 같은 형태로 **항상 2차만** 참조한다. 다크모드는 나중에 같은 파일 하단에 `[data-theme="dark"] { --color-text-primary: var(--color-gray-50); ... }`만 추가하면 끝난다 — 컴포넌트 코드는 안 건드린다. 이것이 3.3절 Carbon 인용이 약속한 결과다.

### 5.4 Button.vue 스켈레톤 (개념 검증용)

```vue
<script setup lang="ts">
type Variant = 'primary' | 'secondary' | 'ghost'
type Size = 'sm' | 'md' | 'lg'

const props = withDefaults(defineProps<{
  variant?: Variant
  size?: Size
  disabled?: boolean
  loading?: boolean
  type?: 'button' | 'submit' | 'reset'
}>(), {
  variant: 'primary',
  size: 'md',
  type: 'button',
})

const variantClass: Record<Variant, string> = {
  primary:   'bg-[var(--color-action-primary)] hover:bg-[var(--color-action-primary-hover)] text-white',
  secondary: 'bg-[var(--color-bg-muted)] text-[var(--color-text-primary)] border border-[var(--color-border-default)]',
  ghost:     'bg-transparent text-[var(--color-text-primary)] hover:bg-[var(--color-bg-muted)]',
}

const sizeClass: Record<Size, string> = {
  sm: 'h-8 px-3 text-[var(--font-size-label)]',
  md: 'h-10 px-4 text-[var(--font-size-body)]',
  lg: 'h-12 px-6 text-[var(--font-size-body)]',
}
</script>

<template>
  <button
    :type="type"
    :disabled="disabled || loading"
    :aria-disabled="disabled || undefined"
    :aria-busy="loading || undefined"
    :class="[
      'inline-flex items-center justify-center gap-2 rounded-md',
      'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[var(--color-action-primary)]',
      'disabled:opacity-50 disabled:cursor-not-allowed',
      variantClass[variant],
      sizeClass[size],
    ]"
  >
    <slot />
  </button>
</template>
```

이 스켈레톤이 보여주는 것은 셋이다.

1. **하드코딩된 색·여백·폰트 크기가 한 개도 없다.** 모두 2차 토큰 참조다.
2. **prop이 곧 contract.** `variant`/`size`/`disabled`/`loading`이 4.2절 표와 1:1이다.
3. **a11y 속성이 prop에서 자동 도출된다.** 사용자는 `<Button disabled loading>`만 적어도 ARIA가 채워진다.

### 5.5 다음 단계 (이 문서 범위 밖)

- **Storybook 도입**: 컴포넌트 3개 이상에서 검토. 1~2개에서는 도입 비용이 산출 가치를 초과한다.
- **다크 테마**: 5.3절 마지막 단락 참조. 1·2차 매핑만 바꾼다.
- **molecule 합성**: Button + Input + Label로 SearchForm 같은 molecule을 만들 시점에 별도 디렉터리(`design-system/forms/` 등) 분리 검토.
- **시각 회귀 테스트**, **Figma 토큰 동기화**, **W3C 토큰 JSON export** 등 인프라성 작업은 모두 위 기반이 안정된 다음에 검토.

---

## 6. 참고 자료 (모두 1차 출처)

**이론 / 원전**

- Brad Frost — Atomic Design [Ch.1 Designing Systems](https://atomicdesign.bradfrost.com/chapter-1/), [Ch.2 Atomic Design Methodology](https://atomicdesign.bradfrost.com/chapter-2/)
- Nathan Curtis (EightShapes) — [Naming Tokens in Design Systems](https://medium.com/eightshapes-llc/naming-tokens-in-design-systems-9e86c7444676), [Reimagining a Token Taxonomy](https://medium.com/eightshapes-llc/reimagining-a-token-taxonomy-462d35b2b033), [Components as Data](https://medium.com/@nathanacurtis/components-as-data-2be178777f21), [Starting a Design System](https://medium.com/eightshapes-llc/starting-a-design-system-6b909a578325)
- Jina Anne — [Smashing Podcast Ep.3: What Are Design Tokens?](https://www.smashingmagazine.com/2019/11/smashing-podcast-episode-3/), [Design Systems Collective: Incomplete History of Design Tokens](https://www.designsystemscollective.com/the-incomplete-history-of-design-tokens-61581c573e5d)

**표준**

- W3C Design Tokens Community Group — [designtokens.org](https://www.designtokens.org/), [W3C Community Group](https://www.w3.org/community/design-tokens/), [Format Module 2025.10 spec](https://www.designtokens.org/tr/drafts/format/)

**운영 design system**

- Material Design 3 — [Foundations](https://m3.material.io/foundations), [Design tokens](https://m3.material.io/foundations/design-tokens), [States](https://m3.material.io/foundations/interaction/states/overview)
- Shopify Polaris — [Color Tokens](https://polaris-react.shopify.com/design/colors/color-tokens), [Space Tokens](https://polaris-react.shopify.com/tokens/space), [Motion Tokens](https://polaris-react.shopify.com/tokens/motion), [Contributing Components](https://polaris-react.shopify.com/contributing/components)
- IBM Carbon — [Color Tokens](https://carbondesignsystem.com/elements/color/tokens/), [Spacing](https://carbondesignsystem.com/elements/spacing/overview/), [Component checklist](https://carbondesignsystem.com/contributing/component-checklist/), [Color overview (theme rationale)](https://v10.carbondesignsystem.com/guidelines/color/overview/), [IBM Commerce Platform case study](https://v11.carbondesignsystem.com/case-studies/ibm-commerce-platform)
