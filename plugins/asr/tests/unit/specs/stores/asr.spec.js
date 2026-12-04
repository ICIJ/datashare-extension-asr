import { describe, it, expect, vi, beforeEach } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { isEligibleForAsr, useAsrStore } from '@/stores/asr'

const sendAction = vi.fn()

vi.mock('@/composables/useApi', () => ({
  useApi: () => ({ sendAction })
}))

describe('isEligibleForAsr', () => {
  it('returns true for a supported content type', () => {
    expect(isEligibleForAsr('audio/mpeg')).toBe(true)
  })

  it('returns false for an unsupported content type', () => {
    expect(isEligibleForAsr('application/pdf')).toBe(false)
  })
})

describe('useAsrStore', () => {
  let store

  beforeEach(() => {
    sendAction.mockReset()
    sendAction.mockResolvedValue({})
    setActivePinia(createPinia())
    store = useAsrStore()
  })

  it('transcribeBatch sends a PUT to the generic task route', async () => {
    store.selectedLanguage = 'ENGLISH'
    await store.transcribeBatch('p1', ['d1', 'd2'], { model: 'parakeet' })

    const [url, options] = sendAction.mock.calls[0]
    expect(url).toMatch(/^\/api\/task\/asr\.transcription-[0-9a-f-]{36}$/)
    expect(options.method).toBe('PUT')
    expect(options.data.id).toBe(url.replace('/api/task/', ''))
    expect(options.data.name).toBe('asr.transcription')
    expect(options.data.args).toEqual({
      project: 'p1',
      docs: ['d1', 'd2'],
      model: 'parakeet',
      language: 'ENGLISH',
      batch_size: 2
    })
  })

  it('transcribeBatch sends the query as docs', async () => {
    await store.transcribeBatch('p1', ['d1'], { query: 'q' })

    expect(sendAction.mock.calls[0][1].data.args.docs).toBe('q')
  })

  it('transcribe sends one document', async () => {
    await store.transcribe('p1', 'd1')

    expect(sendAction.mock.calls[0][1].data.args.docs).toEqual(['d1'])
  })
})
