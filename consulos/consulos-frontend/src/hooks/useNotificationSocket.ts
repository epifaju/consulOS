import { useEffect } from 'react'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { useQueryClient } from '@tanstack/react-query'
import { toast } from '@/hooks/use-toast'
import { fileAttenteKeys } from '@/hooks/useFileAttente'
import { notificationKeys } from '@/hooks/useNotifications'
import { useAuthStore } from '@/stores/authStore'
import { parseFileTicketWsEvent } from '@/types/fileAttente'
import type { NotificationItem } from '@/types/notification'
import { canViewFileAttente } from '@/utils/rolePermissions'

/**
 * Maintient une connexion STOMP (/api/v1/ws) tant que l'utilisateur est authentifié.
 * S'abonne aux notifications perso ; au topic file d'attente org seulement si file:read.
 */
export function useNotificationSocket(enabled: boolean): void {
  const queryClient = useQueryClient()
  const accessToken = useAuthStore((s) => s.accessToken)
  const organisationId = useAuthStore((s) => s.user?.organisationId)
  const role = useAuthStore((s) => s.user?.role)
  const canSubscribeFile = canViewFileAttente(role)

  useEffect(() => {
    if (!enabled || !accessToken) {
      return
    }

    const client = new Client({
      webSocketFactory: () => new SockJS('/api/v1/ws'),
      connectHeaders: {
        Authorization: `Bearer ${accessToken}`,
      },
      reconnectDelay: 5_000,
      heartbeatIncoming: 10_000,
      heartbeatOutgoing: 10_000,
      onConnect: () => {
        client.subscribe('/user/queue/notifications', (frame) => {
          try {
            const payload = JSON.parse(frame.body) as NotificationItem
            void queryClient.invalidateQueries({ queryKey: notificationKeys.all })
            toast({
              title: payload.titre,
              description: payload.message,
            })
          } catch {
            void queryClient.invalidateQueries({ queryKey: notificationKeys.unread })
          }
        })

        if (organisationId && canSubscribeFile) {
          client.subscribe(`/topic/file.${organisationId}`, (frame) => {
            // Contrat minimal : ticketId + eventType. Ne jamais lire nomAffiche / PII ici.
            void parseFileTicketWsEvent(frame.body)
            void queryClient.invalidateQueries({ queryKey: fileAttenteKeys.all })
          })
        }
      },
    })

    client.activate()

    return () => {
      void client.deactivate()
    }
  }, [accessToken, canSubscribeFile, enabled, organisationId, queryClient])
}
