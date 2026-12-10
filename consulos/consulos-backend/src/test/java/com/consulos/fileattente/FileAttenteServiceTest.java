package com.consulos.fileattente;

import com.consulos.common.BusinessException;
import com.consulos.fileattente.dto.FileTicketCreateDTO;
import com.consulos.fileattente.dto.FileTicketDTO;
import com.consulos.fileattente.dto.FileTicketPrioriteUpdateDTO;
import com.consulos.notification.NotificationService;
import com.consulos.rendezvous.RendezvousEntity;
import com.consulos.rendezvous.RendezvousRepository;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileAttenteServiceTest {

    @Mock
    private FileTicketRepository fileTicketRepository;
    @Mock
    private FileTicketMapper fileTicketMapper;
    @Mock
    private FileTicketStatutEngine statutEngine;
    @Mock
    private UsagerRepository usagerRepository;
    @Mock
    private RendezvousRepository rendezvousRepository;
    @Mock
    private FileAttenteRealtimePublisher realtimePublisher;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private FileAttenteService service;

    private UUID organisationId;
    private UUID otherOrganisationId;
    private UUID actorUserId;
    private UUID ticketId;

    @BeforeEach
    void setUp() {
        organisationId = UUID.randomUUID();
        otherOrganisationId = UUID.randomUUID();
        actorUserId = UUID.randomUUID();
        ticketId = UUID.randomUUID();
    }

    @Test
    void create_ok_assignsNumeroAndPublishes() {
        FileTicketCreateDTO dto = new FileTicketCreateDTO(
                null, null, "Passeport", null, 2, "G1", "Dupont"
        );
        when(fileTicketRepository.findMaxNumeroJour(eq(organisationId), any(LocalDate.class))).thenReturn(3);
        when(fileTicketRepository.save(any(FileTicketEntity.class))).thenAnswer(inv -> {
            FileTicketEntity e = inv.getArgument(0);
            e.setId(ticketId);
            e.setCreatedAt(LocalDateTime.now());
            return e;
        });
        when(fileTicketMapper.toDto(any())).thenAnswer(inv -> toDto(inv.getArgument(0)));

        FileTicketDTO result = service.create(dto, organisationId, actorUserId);

        assertThat(result.numeroJour()).isEqualTo(4);
        assertThat(result.statut()).isEqualTo(FileTicketStatut.EN_ATTENTE);
        assertThat(result.typeService()).isEqualTo("Passeport");
        assertThat(result.priorite()).isEqualTo(2);
        assertThat(result.guichet()).isEqualTo("G1");

        ArgumentCaptor<FileTicketEntity> captor = ArgumentCaptor.forClass(FileTicketEntity.class);
        verify(fileTicketRepository).save(captor.capture());
        assertThat(captor.getValue().getOrganisationId()).isEqualTo(organisationId);
        verify(realtimePublisher).publish(eq(organisationId), eq(FileAttenteService.EVENT_CREATED), any());
    }

    @Test
    void create_withMotifOnly_ok() {
        FileTicketCreateDTO dto = new FileTicketCreateDTO(null, null, null, "Visa", null, null, null);
        when(fileTicketRepository.findMaxNumeroJour(eq(organisationId), any(LocalDate.class))).thenReturn(0);
        when(fileTicketRepository.save(any(FileTicketEntity.class))).thenAnswer(inv -> {
            FileTicketEntity e = inv.getArgument(0);
            e.setId(ticketId);
            return e;
        });
        when(fileTicketMapper.toDto(any())).thenAnswer(inv -> toDto(inv.getArgument(0)));

        FileTicketDTO result = service.create(dto, organisationId, actorUserId);

        assertThat(result.typeService()).isEqualTo("Visa");
    }

    @Test
    void create_missingTypeServiceAndMotif_throws400() {
        FileTicketCreateDTO dto = new FileTicketCreateDTO(null, null, "  ", null, null, null, null);

        assertThatThrownBy(() -> service.create(dto, organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("VALIDATION_ERROR");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                });

        verify(fileTicketRepository, never()).save(any());
    }

    @Test
    void create_usagerOtherOrg_throws404() {
        UUID usagerId = UUID.randomUUID();
        UsagerEntity usager = new UsagerEntity();
        usager.setId(usagerId);
        usager.setOrganisationId(otherOrganisationId);
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        FileTicketCreateDTO dto = new FileTicketCreateDTO(usagerId, null, "CNI", null, null, null, null);

        assertThatThrownBy(() -> service.create(dto, organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("FILE_USAGER_NOT_FOUND"));
    }

    @Test
    void create_rdvOtherOrg_throws404() {
        UUID rdvId = UUID.randomUUID();
        when(rendezvousRepository.findByIdAndOrganisationId(rdvId, organisationId)).thenReturn(Optional.empty());

        FileTicketCreateDTO dto = new FileTicketCreateDTO(null, rdvId, "CNI", null, null, null, null);

        assertThatThrownBy(() -> service.create(dto, organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("FILE_RDV_NOT_FOUND"));
    }

    @Test
    void appeler_ok_setsAgentAndPublishes() {
        FileTicketEntity entity = enAttenteTicket();
        when(fileTicketRepository.findByIdAndOrganisationId(ticketId, organisationId)).thenReturn(Optional.of(entity));
        when(fileTicketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(fileTicketMapper.toDto(any())).thenAnswer(inv -> toDto(inv.getArgument(0)));

        FileTicketDTO result = service.appeler(ticketId, organisationId, actorUserId);

        assertThat(result.statut()).isEqualTo(FileTicketStatut.APPELE);
        assertThat(result.agentId()).isEqualTo(actorUserId);
        assertThat(result.appeleAt()).isNotNull();
        verify(statutEngine).validateTransition(FileTicketStatut.EN_ATTENTE, FileTicketStatut.APPELE);
        verify(realtimePublisher).publish(eq(organisationId), eq(FileAttenteService.EVENT_APPELE), any());
        verify(notificationService).notifySupervisorsAndAgent(
                eq(organisationId),
                eq(actorUserId),
                eq("FILE_APPEL"),
                any(),
                any(),
                any(),
                eq(actorUserId)
        );
    }

    @Test
    void terminer_fromEnService_ok() {
        FileTicketEntity entity = enAttenteTicket();
        entity.setStatut(FileTicketStatut.EN_SERVICE);
        when(fileTicketRepository.findByIdAndOrganisationId(ticketId, organisationId)).thenReturn(Optional.of(entity));
        when(fileTicketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(fileTicketMapper.toDto(any())).thenAnswer(inv -> toDto(inv.getArgument(0)));

        FileTicketDTO result = service.terminer(ticketId, organisationId, actorUserId);

        assertThat(result.statut()).isEqualTo(FileTicketStatut.TERMINE);
        assertThat(result.termineAt()).isNotNull();
        verify(realtimePublisher).publish(eq(organisationId), eq(FileAttenteService.EVENT_TERMINE), any());
    }

    @Test
    void loadTicket_crossTenant_throws404() {
        when(fileTicketRepository.findByIdAndOrganisationId(ticketId, organisationId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.appeler(ticketId, organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("FILE_TICKET_NOT_FOUND");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                });
    }

    @Test
    void updatePriorite_onTermine_throwsConflict() {
        FileTicketEntity entity = enAttenteTicket();
        entity.setStatut(FileTicketStatut.TERMINE);
        when(fileTicketRepository.findByIdAndOrganisationId(ticketId, organisationId)).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.updatePriorite(
                ticketId, new FileTicketPrioriteUpdateDTO(10), organisationId, actorUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("FILE_INVALID_TRANSITION"));
    }

    @Test
    void list_defaultsToToday() {
        FileTicketEntity entity = enAttenteTicket();
        when(fileTicketRepository.findFileDuJour(eq(organisationId), eq(LocalDate.now()), isNull()))
                .thenReturn(List.of(entity));
        when(fileTicketMapper.toDto(entity)).thenReturn(toDto(entity));

        List<FileTicketDTO> result = service.list(organisationId, null, null);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().id()).isEqualTo(ticketId);
    }

    @Test
    void create_withValidRdv_ok() {
        UUID rdvId = UUID.randomUUID();
        RendezvousEntity rdv = new RendezvousEntity();
        rdv.setId(rdvId);
        rdv.setOrganisationId(organisationId);
        when(rendezvousRepository.findByIdAndOrganisationId(rdvId, organisationId)).thenReturn(Optional.of(rdv));
        when(fileTicketRepository.findMaxNumeroJour(eq(organisationId), any(LocalDate.class))).thenReturn(0);
        when(fileTicketRepository.save(any(FileTicketEntity.class))).thenAnswer(inv -> {
            FileTicketEntity e = inv.getArgument(0);
            e.setId(ticketId);
            return e;
        });
        when(fileTicketMapper.toDto(any())).thenAnswer(inv -> toDto(inv.getArgument(0)));

        FileTicketDTO result = service.create(
                new FileTicketCreateDTO(null, rdvId, "RDV", null, null, null, null),
                organisationId,
                actorUserId
        );

        assertThat(result.rdvId()).isEqualTo(rdvId);
    }

    private FileTicketEntity enAttenteTicket() {
        FileTicketEntity entity = new FileTicketEntity();
        entity.setId(ticketId);
        entity.setOrganisationId(organisationId);
        entity.setNumeroJour(1);
        entity.setDateFile(LocalDate.now());
        entity.setStatut(FileTicketStatut.EN_ATTENTE);
        entity.setTypeService("Passeport");
        entity.setPriorite(0);
        return entity;
    }

    private static FileTicketDTO toDto(FileTicketEntity e) {
        return new FileTicketDTO(
                e.getId(),
                e.getNumeroJour(),
                e.getDateFile(),
                e.getStatut(),
                e.getUsagerId(),
                e.getRdvId(),
                e.getTypeService(),
                e.getPriorite(),
                e.getGuichet(),
                e.getAgentId(),
                e.getAppeleAt(),
                e.getTermineAt(),
                e.getNomAffiche(),
                e.getCreatedAt()
        );
    }
}
