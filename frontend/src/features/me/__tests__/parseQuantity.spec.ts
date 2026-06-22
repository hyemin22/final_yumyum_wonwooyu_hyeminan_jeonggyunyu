import { describe, it, expect } from 'vitest'
import { parseQuantity, formatQuantity } from '../parseQuantity'

describe('parseQuantity', () => {
  it('선행 숫자를 amount, 나머지를 unit 으로 분리한다', () => {
    expect(parseQuantity('150g')).toEqual({ amount: 150, unit: 'g' })
    expect(parseQuantity('3큰술')).toEqual({ amount: 3, unit: '큰술' })
    expect(parseQuantity('1공기')).toEqual({ amount: 1, unit: '공기' })
    expect(parseQuantity('2.5컵')).toEqual({ amount: 2.5, unit: '컵' })
    expect(parseQuantity('150 g')).toEqual({ amount: 150, unit: 'g' })
  })

  it('a/b 분수를 소수 amount 로 변환한다', () => {
    expect(parseQuantity('1/2개')).toEqual({ amount: 0.5, unit: '개' })
    expect(parseQuantity('3/4컵')).toEqual({ amount: 0.75, unit: '컵' })
  })

  it('혼합 분수 "1 1/2컵" 을 1.5 로 분해한다(오분해 회귀)', () => {
    expect(parseQuantity('1 1/2컵')).toEqual({ amount: 1.5, unit: '컵' })
    expect(parseQuantity('2 3/4큰술')).toEqual({ amount: 2.75, unit: '큰술' })
    // 단순 "11/2컵" 로 다시 보이지 않아야 한다(BE 저장 의미 보존)
    expect(formatQuantity(1.5, '컵')).toBe('1.5컵')
  })

  it('숫자가 없으면 amount=null, 원문을 unit 으로 둔다', () => {
    expect(parseQuantity('약간')).toEqual({ amount: null, unit: '약간' })
    expect(parseQuantity('적당히')).toEqual({ amount: null, unit: '적당히' })
  })

  it('숫자만 있으면 unit=null', () => {
    expect(parseQuantity('100')).toEqual({ amount: 100, unit: null })
  })

  it('빈 문자열·공백은 모두 null', () => {
    expect(parseQuantity('')).toEqual({ amount: null, unit: null })
    expect(parseQuantity('   ')).toEqual({ amount: null, unit: null })
  })

  it('0 이하(@Positive 위반)는 amount 를 비우고 원문을 unit 으로', () => {
    expect(parseQuantity('0개')).toEqual({ amount: null, unit: '0개' })
    expect(parseQuantity('0/2컵')).toEqual({ amount: null, unit: '0/2컵' })
  })

  it('formatQuantity 는 표시 규약(amount===null?unit:`${amount}${unit}`)을 따른다', () => {
    expect(formatQuantity(150, 'g')).toBe('150g')
    expect(formatQuantity(0.5, '개')).toBe('0.5개')
    expect(formatQuantity(null, '약간')).toBe('약간')
    expect(formatQuantity(null, null)).toBe('')
    expect(formatQuantity(100, null)).toBe('100')
  })

  it('format→parse 라운드트립이 보존된다', () => {
    expect(parseQuantity(formatQuantity(150, 'g'))).toEqual({ amount: 150, unit: 'g' })
    expect(parseQuantity(formatQuantity(null, '약간'))).toEqual({ amount: null, unit: '약간' })
  })
})
