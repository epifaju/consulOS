package com.consulos.fileattente;

import com.consulos.fileattente.dto.FileTicketDTO;
import com.consulos.fileattente.dto.FileTicketEventDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FileAttenteRealtimePublisherTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private FileAttenteRealtimePublisher publisher;

    @Test
    void publish_sendsMinimalEventWithoutNomAffiche() {
        UUID organisationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID ticketId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        FileTicketDTO ticket = new FileTicketDTO(
                ticketId,
                7,
                LocalDate.now(),
                FileTicketStatut.EN_ATTENTE,
                null,
                null,
                "Passeport",
                1,
                "G1",
                null,
                null,
                null,
                "Martin Dupont",
                LocalDateTime.now()
        );

        publisher.publish(organisationId, FileAttenteService.EVENT_CREATED, ticket);

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/file." + organisationId), payloadCaptor.capture());

        assertThat(payloadCaptor.getValue()).isInstanceOf(FileTicketEventDTO.class);
        FileTicketEventDTO event = (FileTicketEventDTO) payloadCaptor.getValue();
        assertThat(event.eventType()).isEqualTo(FileAttenteService.EVENT_CREATED);
        assertThat(event.ticketId()).isEqualTo(ticketId);
        assertThat(event.numeroJour()).isEqualTo(7);
        assertThat(event.organisationId()).isEqualTo(organisationId);
        assertThat(event.statut()).isEqualTo(FileTicketStatut.EN_ATTENTE);
        assertThat(event.toString()).doesNotContain("Martin");
    }
}
