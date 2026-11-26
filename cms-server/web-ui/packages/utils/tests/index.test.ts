import { describe, expect, it } from 'vitest'
import { multiply, sum } from '../src'

describe('utils', () => {
  it('should calculate sum correctly', () => {
    expect(sum(1, 2)).toBe(3)
  })

  it('should calculate multiply correctly', () => {
    expect(multiply(2, 3)).toBe(6)
  })
})
