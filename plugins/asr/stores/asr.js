import { ref, computed } from 'vue'
import { defineStore } from 'pinia'
import { useApi } from '@/composables/useApi'
import { randomUuid } from '@/utils/uuid'

const DEFAULT_BATCH_SIZE = 2

export const ASR_TASK_NAME = 'asr.transcription'
export const ASR_TASK_PREFIX = `${ASR_TASK_NAME}-`

export const SUPPORTED_CONTENT_TYPES = new Set([
  'audio/aac',
  'audio/aiff',
  'audio/mp4',
  'audio/mpeg',
  'audio/ogg',
  'audio/vnd.wave',
  'audio/wav',
  'audio/wave',
  'audio/x-wav',
  'audio/x-pn-wav',
  'video/mp4',
  'video/mpeg',
  'video/mov'
])

export const MODEL_LABELS = {
  'parakeet': 'Parakeet',
  'parakeet_trt': 'Parakeet TRT',
  'fireredasr2_aed': 'FireRedASR2'
}

export function isEligibleForAsr(contentType) {
  return SUPPORTED_CONTENT_TYPES.has(contentType)
}

export const useAsrStore = defineStore('asr', () => {
  const api = useApi()

  const availableModels = ref({})
  const selectedLanguage = ref(null)
  const panelOpen = ref(false)

  const settingsOrder = ref('desc')
  const settingsPerPage = ref(25)
  const settingsProperties = ref(['state', 'name', 'progress', 'category', 'language', 'model', 'project', 'user', 'launchedOn'])

  const transcription = ref(null)
  const transcriptionDocId = ref(null)
  const hasTranscription = computed(() => transcription.value !== null)
  const hasTranscripts = computed(() => transcription.value?.transcripts?.length > 0)
  const languages = computed(() => Object.keys(availableModels.value || {}).sort())

  async function fetchTranscription(project, docId) {
    try {
      transcription.value = await api.sendAction(`/api/asr/transcription/${project}/${docId}`)
      transcriptionDocId.value = docId
    }
    catch {
      transcription.value = null
      transcriptionDocId.value = null
    }
  }

  async function fetchModels() {
    try {
      availableModels.value = await api.sendAction('/api/asr/models')
    }
    catch {
      availableModels.value = {}
    }
  }

  async function transcribeBatch(project, docIds, { model, query } = {}) {
    const id = `${ASR_TASK_PREFIX}${randomUuid()}`
    const args = {
      project,
      docs: query ?? docIds,
      model,
      language: selectedLanguage.value,
      batch_size: DEFAULT_BATCH_SIZE
    }
    return api.sendAction(`/api/task/${id}`, { method: 'PUT', data: { id, name: ASR_TASK_NAME, args } })
  }

  async function transcribe(project, docId, { model } = {}) {
    return transcribeBatch(project, [docId], { model })
  }

  function openPanel() {
    panelOpen.value = true
  }

  function closePanel() {
    panelOpen.value = false
  }

  return {
    availableModels,
    selectedLanguage,
    panelOpen,
    transcription,
    transcriptionDocId,
    hasTranscription,
    hasTranscripts,
    languages,
    fetchTranscription,
    fetchModels,
    transcribe,
    transcribeBatch,
    openPanel,
    closePanel,
    settingsOrder,
    settingsPerPage,
    settingsProperties
  }
})
