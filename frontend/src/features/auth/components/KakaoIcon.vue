<template>
  <!--
    카카오톡 공식 말풍선 심볼.
    가로 타원 + 좌하단 꼬리 형태(KakaoTalk 아이콘 심볼 모양).
    색은 부모 context(카카오 버튼 내부)에서 --color-kakao-ink로 제어.
    size는 1em 상속.
  -->
  <svg
    xmlns="http://www.w3.org/2000/svg"
    viewBox="0 0 24 24"
    aria-hidden="true"
    class="inline-block shrink-0 align-middle"
    style="width: 1em; height: 1em; fill: var(--color-kakao-ink)"
  >
    <!-- KakaoTalk 심볼: 가로 타원형 말풍선 + 좌하단 꼬리 -->
    <path
      d="M12 3C6.48 3 2 6.36 2 10.5c0 2.64 1.56 4.97 3.94 6.38l-.96 3.54c-.1.36.32.65.62.44l4.54-3.01c.6.08 1.22.12 1.86.12 5.52 0 10-3.36 10-7.5S17.52 3 12 3z"
    />
  </svg>
</template>
