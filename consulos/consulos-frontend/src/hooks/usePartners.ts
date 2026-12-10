import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isFeatureUnavailable } from '@/lib/featureAvailability'
import { partnerService } from '@/services/partnerService'
import {
  dgfipConsultationSchema,
  ofpraConsultationSchema,
  partnerExchangeSchema,
  partnersStatusSchema,
  type DgfipConsultationRequest,
  type OfpraConsultationRequest,
  type PartnerExchangesPage,
  type PartnersStatus,
} from '@/types/partners'

const emptyPage: PartnerExchangesPage = {
  content: [],
  page: 0,
  size: 20,
  totalElements: 0,
  totalPages: 0,
}

export function usePartnersStatus(enabled = true) {
  return useQuery({
    queryKey: ['partners', 'status'],
    queryFn: async (): Promise<PartnersStatus | null> => {
      try {
        const response = await partnerService.getStatus()
        return partnersStatusSchema.parse(response.data.data)
      } catch (error) {
        if (isFeatureUnavailable(error)) {
          return null
        }
        throw error
      }
    },
    enabled,
    retry: false,
  })
}

export function useDossierPartnerExchanges(dossierId: string, enabled = true) {
  return useQuery({
    queryKey: ['partners', 'exchanges', dossierId],
    queryFn: async (): Promise<{ page: PartnerExchangesPage; unavailable: boolean }> => {
      try {
        const response = await partnerService.listDossierExchanges(dossierId)
        const data = response.data.data
        return {
          page: {
            content: data.content ?? [],
            page: data.page ?? 0,
            size: data.size ?? 20,
            totalElements: data.totalElements ?? 0,
            totalPages: data.totalPages ?? 0,
          },
          unavailable: false,
        }
      } catch (error) {
        if (isFeatureUnavailable(error)) {
          return { page: emptyPage, unavailable: true }
        }
        throw error
      }
    },
    enabled: enabled && Boolean(dossierId),
    retry: false,
  })
}

export function useOfpraConsultation(dossierId: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: async (body: OfpraConsultationRequest) => {
      const parsed = ofpraConsultationSchema.parse(body)
      const response = await partnerService.consultOfpra(parsed)
      return partnerExchangeSchema.parse(response.data.data)
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['partners', 'exchanges', dossierId] })
    },
  })
}

export function useDgfipConsultation(dossierId: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: async (body: DgfipConsultationRequest) => {
      const parsed = dgfipConsultationSchema.parse(body)
      const response = await partnerService.consultDgfip(parsed)
      return partnerExchangeSchema.parse(response.data.data)
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['partners', 'exchanges', dossierId] })
    },
  })
}
