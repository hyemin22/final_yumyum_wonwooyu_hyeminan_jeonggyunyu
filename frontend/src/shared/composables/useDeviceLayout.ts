import { useMediaQuery } from '@vueuse/core'

export function useDeviceLayout() {
  const isDesktop = useMediaQuery('(min-width: 768px)')
  return { isDesktop }
}
