import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { documentService } from '@/services/documentService'
import { documentVersionListSchema } from '@/types/document'
import type { DocumentListParams, DocumentUploadParams, StatutControleUpdate } from '@/types/document'

export function useDocumentsList(params: DocumentListParams) {
  return useQuery({
    queryKey: ['documents-list', params],
    queryFn: async () => {
      const response = await documentService.list(params)
      return response.data.data
    },
  })
}

export function useDossierDocuments(dossierId: string) {
  return useQuery({
    queryKey: ['dossier-documents', dossierId],
    queryFn: async () => {
      const response = await documentService.listByDossier(dossierId)
      return response.data.data
    },
    enabled: Boolean(dossierId),
  })
}

function invalidateDocumentQueries(queryClient: ReturnType<typeof useQueryClient>, dossierId?: string) {
  void queryClient.invalidateQueries({ queryKey: ['documents-list'] })
  void queryClient.invalidateQueries({ queryKey: ['usager-documents'] })
  if (dossierId) {
    void queryClient.invalidateQueries({ queryKey: ['dossier-documents', dossierId] })
  }
}

export function useDocumentVersions(documentId: string, enabled = true) {
  return useQuery({
    queryKey: ['document-versions', documentId],
    queryFn: async () => {
      const response = await documentService.listVersions(documentId)
      return documentVersionListSchema.parse(response.data.data)
    },
    enabled: Boolean(documentId) && enabled,
  })
}

export function useDownloadDocumentVersion() {
  return useMutation({
    mutationFn: async ({
      documentId,
      versionNumber,
    }: {
      documentId: string
      versionNumber: number
    }) => {
      const response = await documentService.getVersionDownloadUrl(documentId, versionNumber)
      return response.data.data
    },
  })
}

export function useRestoreDocumentVersion(dossierId?: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ documentId, versionNumber }: { documentId: string; versionNumber: number }) =>
      documentService.restoreVersion(documentId, versionNumber),
    onSuccess: (_response, variables) => {
      invalidateDocumentQueries(queryClient, dossierId)
      void queryClient.invalidateQueries({
        queryKey: ['document-versions', variables.documentId],
      })
    },
  })
}

export function useUploadDocument(dossierId?: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (params: DocumentUploadParams) => documentService.upload(params),
    onSuccess: () => {
      invalidateDocumentQueries(queryClient, dossierId)
    },
  })
}

export function useUpdateDocumentStatut(dossierId?: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, dto }: { id: string; dto: StatutControleUpdate }) =>
      documentService.updateStatut(id, dto),
    onSuccess: () => {
      invalidateDocumentQueries(queryClient, dossierId)
    },
  })
}

export function useReplaceDocumentFile(dossierId?: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, file }: { id: string; file: File }) => documentService.replaceFile(id, file),
    onSuccess: () => {
      invalidateDocumentQueries(queryClient, dossierId)
    },
  })
}

export function useDeleteDocument(dossierId?: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => documentService.delete(id),
    onSuccess: () => {
      invalidateDocumentQueries(queryClient, dossierId)
    },
  })
}
