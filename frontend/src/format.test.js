import { describe, expect, it } from 'vitest'
import { formatPrice } from './format'

describe('formatPrice', () => {
  it('formats cents as USD', () => {
    expect(formatPrice(10000)).toBe('$100.00')
    expect(formatPrice(699)).toBe('$6.99')
    expect(formatPrice(0)).toBe('$0.00')
    expect(formatPrice(123456789)).toBe('$1,234,567.89')
  })
})
