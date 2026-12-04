import { describe, it, expect, vi, afterEach } from 'vitest'
import { randomUuid } from '@/utils/uuid'

const UUID_V4 = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/

describe('randomUuid', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('uses crypto.randomUUID when available', () => {
    vi.stubGlobal('crypto', { randomUUID: () => 'native-uuid' })
    expect(randomUuid()).toBe('native-uuid')
  })

  it('builds a v4 uuid from getRandomValues when randomUUID is missing', () => {
    vi.stubGlobal('crypto', { getRandomValues: array => array.fill(255) })
    expect(randomUuid()).toMatch(UUID_V4)
  })

  it('sets the version and variant bits on zeroed bytes', () => {
    vi.stubGlobal('crypto', { getRandomValues: array => array.fill(0) })
    expect(randomUuid()).toBe('00000000-0000-4000-8000-000000000000')
  })
})
