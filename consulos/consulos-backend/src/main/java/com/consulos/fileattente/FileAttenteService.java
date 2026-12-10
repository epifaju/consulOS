package com.consulos.fileattente;

import com.consulos.audit.Auditable;
import com.consulos.common.BusinessException;
import com.consulos.fileattente.dto.FileTicketCreateDTO;
import com.consulos.fileattente.dto.FileTicketDTO;
import com.consulos.fileattente.dto.FileTicketPrioriteUpdateDTO;
import com.consulos.notification.NotificationService;
import com.consulos.rendezvous.RendezvousRepository;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileAttenteService {

    public static final String EVENT_CREATED = "CREATED";
    public static final String EVENT_APPELE = "APPELE";
    public static final String EVENT_EN_SERVICE = "EN_SERVICE";
    public static final String EVENT_TERMINE = "TERMINE";
    public static final String EVENT_ANNULE = "ANNULE";
    public static final String EVENT_NO_SHOW = "NO_SHOW";
    public static final String EVENT_PRIORITE = "PRIORITE";

    private static final String TYPE_FILE_APPEL = "FILE_APPEL";

    private final FileTicketRepository fileTicketRepository;
    private final FileTicketMapper fileTicketMapper;
    private final FileTicketStatutEngine statutEngine;
    private final UsagerRepository usagerRepository;
    private final RendezvousRepository rendezvousRepository;
    private final FileAttenteRealtimePublisher realtimePublisher;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public List<FileTicketDTO> list(UUID organisationId, LocalDate date, FileTicketStatut statut) {
        LocalDate dateFile = date != null ? date : LocalDate.now();
        return fileTicketRepository.findFileDuJour(organisationId, dateFile, statut).stream()
                .map(fileTicketMapper::toDto)
                .toList();
    }

    @Transactional
    @Auditable(action = "FILE_TICKET_CREATE", entiteType = "FILE_TICKET")
    public FileTicketDTO create(FileTicketCreateDTO dto, UUID organisationId, UUID actorUserId) {
        String typeService = resolveTypeService(dto);
        if (dto.usagerId() != null) {
            requireUsager(dto.usagerId(), organisationId);
        }
        if (dto.rdvId() != null) {
            requireRdv(dto.rdvId(), organisationId);
        }

        LocalDate dateFile = LocalDate.now();
        int nextNumero = fileTicketRepository.findMaxNumeroJour(organisationId, dateFile) + 1;

        FileTicketEntity entity = new FileTicketEntity();
        entity.setOrganisationId(organisationId);
        entity.setNumeroJour(nextNumero);
        entity.setDateFile(dateFile);
        entity.setStatut(FileTicketStatut.EN_ATTENTE);
        entity.setUsagerId(dto.usagerId());
        entity.setRdvId(dto.rdvId());
        entity.setTypeService(typeService);
        entity.setPriorite(dto.priorite() != null ? dto.priorite() : 0);
        entity.setGuichet(blankToNull(dto.guichetCible()));
        entity.setNomAffiche(blankToNull(dto.nomAffiche()));
        entity.setCreatedBy(actorUserId);
        entity.setUpdatedBy(actorUserId);

        FileTicketEntity saved = fileTicketRepository.save(entity);
        FileTicketDTO result = fileTicketMapper.toDto(saved);
        realtimePublisher.publish(organisationId, EVENT_CREATED, result);
        log.info("Ticket file créé: id={} numero={} org={}", saved.getId(), saved.getNumeroJour(), organisationId);
        return result;
    }

    @Transactional
    @Auditable(action = "FILE_TICKET_APPELER", entiteType = "FILE_TICKET")
    public FileTicketDTO appeler(UUID ticketId, UUID organisationId, UUID actorUserId) {
        FileTicketEntity entity = loadTicket(ticketId, organisationId);
        statutEngine.validateTransition(entity.getStatut(), FileTicketStatut.APPELE);

        entity.setStatut(FileTicketStatut.APPELE);
        entity.setAgentId(actorUserId);
        entity.setAppeleAt(LocalDateTime.now());
        entity.setUpdatedBy(actorUserId);

        FileTicketEntity saved = fileTicketRepository.save(entity);
        FileTicketDTO result = fileTicketMapper.toDto(saved);
        realtimePublisher.publish(organisationId, EVENT_APPELE, result);
        notifyFileAppel(organisationId, actorUserId, result);
        log.info("Ticket file appelé: id={} numero={} org={}", saved.getId(), saved.getNumeroJour(), organisationId);
        return result;
    }

    @Transactional
    @Auditable(action = "FILE_TICKET_PRENDRE", entiteType = "FILE_TICKET")
    public FileTicketDTO prendre(UUID ticketId, UUID organisationId, UUID actorUserId) {
        FileTicketEntity entity = loadTicket(ticketId, organisationId);
        statutEngine.validateTransition(entity.getStatut(), FileTicketStatut.EN_SERVICE);

        entity.setStatut(FileTicketStatut.EN_SERVICE);
        entity.setAgentId(actorUserId);
        entity.setUpdatedBy(actorUserId);

        FileTicketEntity saved = fileTicketRepository.save(entity);
        FileTicketDTO result = fileTicketMapper.toDto(saved);
        realtimePublisher.publish(organisationId, EVENT_EN_SERVICE, result);
        log.info("Ticket file en service: id={} org={}", saved.getId(), organisationId);
        return result;
    }

    @Transactional
    @Auditable(action = "FILE_TICKET_TERMINER", entiteType = "FILE_TICKET")
    public FileTicketDTO terminer(UUID ticketId, UUID organisationId, UUID actorUserId) {
        FileTicketEntity entity = loadTicket(ticketId, organisationId);
        statutEngine.validateTransition(entity.getStatut(), FileTicketStatut.TERMINE);

        entity.setStatut(FileTicketStatut.TERMINE);
        entity.setTermineAt(LocalDateTime.now());
        entity.setUpdatedBy(actorUserId);

        FileTicketEntity saved = fileTicketRepository.save(entity);
        FileTicketDTO result = fileTicketMapper.toDto(saved);
        realtimePublisher.publish(organisationId, EVENT_TERMINE, result);
        log.info("Ticket file terminé: id={} org={}", saved.getId(), organisationId);
        return result;
    }

    @Transactional
    @Auditable(action = "FILE_TICKET_ANNULER", entiteType = "FILE_TICKET")
    public FileTicketDTO annuler(UUID ticketId, UUID organisationId, UUID actorUserId) {
        FileTicketEntity entity = loadTicket(ticketId, organisationId);
        statutEngine.validateTransition(entity.getStatut(), FileTicketStatut.ANNULE);

        entity.setStatut(FileTicketStatut.ANNULE);
        entity.setTermineAt(LocalDateTime.now());
        entity.setUpdatedBy(actorUserId);

        FileTicketEntity saved = fileTicketRepository.save(entity);
        FileTicketDTO result = fileTicketMapper.toDto(saved);
        realtimePublisher.publish(organisationId, EVENT_ANNULE, result);
        log.info("Ticket file annulé: id={} org={}", saved.getId(), organisationId);
        return result;
    }

    @Transactional
    @Auditable(action = "FILE_TICKET_NO_SHOW", entiteType = "FILE_TICKET")
    public FileTicketDTO noShow(UUID ticketId, UUID organisationId, UUID actorUserId) {
        FileTicketEntity entity = loadTicket(ticketId, organisationId);
        statutEngine.validateTransition(entity.getStatut(), FileTicketStatut.NO_SHOW);

        entity.setStatut(FileTicketStatut.NO_SHOW);
        entity.setTermineAt(LocalDateTime.now());
        entity.setUpdatedBy(actorUserId);

        FileTicketEntity saved = fileTicketRepository.save(entity);
        FileTicketDTO result = fileTicketMapper.toDto(saved);
        realtimePublisher.publish(organisationId, EVENT_NO_SHOW, result);
        log.info("Ticket file no-show: id={} org={}", saved.getId(), organisationId);
        return result;
    }

    @Transactional
    @Auditable(action = "FILE_TICKET_PRIORITE", entiteType = "FILE_TICKET")
    public FileTicketDTO updatePriorite(
            UUID ticketId,
            FileTicketPrioriteUpdateDTO dto,
            UUID organisationId,
            UUID actorUserId
    ) {
        FileTicketEntity entity = loadTicket(ticketId, organisationId);
        if (isTerminal(entity.getStatut())) {
            throw new BusinessException(
                    "FILE_INVALID_TRANSITION",
                    "Priorité non modifiable sur un ticket " + entity.getStatut(),
                    HttpStatus.CONFLICT
            );
        }

        entity.setPriorite(dto.priorite());
        entity.setUpdatedBy(actorUserId);

        FileTicketEntity saved = fileTicketRepository.save(entity);
        FileTicketDTO result = fileTicketMapper.toDto(saved);
        realtimePublisher.publish(organisationId, EVENT_PRIORITE, result);
        log.info("Ticket file priorité mise à jour: id={} priorite={} org={}",
                saved.getId(), saved.getPriorite(), organisationId);
        return result;
    }

    private void notifyFileAppel(UUID organisationId, UUID actorUserId, FileTicketDTO ticket) {
        try {
            notificationService.notifySupervisorsAndAgent(
                    organisationId,
                    actorUserId,
                    TYPE_FILE_APPEL,
                    "Ticket appelé",
                    "Ticket n°" + ticket.numeroJour() + " appelé",
                    "/accueil/file",
                    actorUserId
            );
        } catch (Exception ex) {
            log.debug("Notification FILE_APPEL ignorée: {}", ex.getMessage());
        }
    }

    private FileTicketEntity loadTicket(UUID ticketId, UUID organisationId) {
        return fileTicketRepository.findByIdAndOrganisationId(ticketId, organisationId)
                .orElseThrow(() -> new BusinessException(
                        "FILE_TICKET_NOT_FOUND",
                        "Ticket introuvable",
                        HttpStatus.NOT_FOUND
                ));
    }

    private void requireUsager(UUID usagerId, UUID organisationId) {
        UsagerEntity usager = usagerRepository.findById(usagerId)
                .orElseThrow(() -> new BusinessException(
                        "FILE_USAGER_NOT_FOUND",
                        "Usager introuvable",
                        HttpStatus.NOT_FOUND
                ));
        if (!organisationId.equals(usager.getOrganisationId())) {
            throw new BusinessException(
                    "FILE_USAGER_NOT_FOUND",
                    "Usager introuvable",
                    HttpStatus.NOT_FOUND
            );
        }
    }

    private void requireRdv(UUID rdvId, UUID organisationId) {
        rendezvousRepository.findByIdAndOrganisationId(rdvId, organisationId)
                .orElseThrow(() -> new BusinessException(
                        "FILE_RDV_NOT_FOUND",
                        "Rendez-vous introuvable",
                        HttpStatus.NOT_FOUND
                ));
    }

    private static String resolveTypeService(FileTicketCreateDTO dto) {
        if (StringUtils.hasText(dto.typeService())) {
            return dto.typeService().trim();
        }
        if (StringUtils.hasText(dto.motif())) {
            return dto.motif().trim();
        }
        throw new BusinessException(
                "VALIDATION_ERROR",
                "typeService ou motif requis",
                HttpStatus.BAD_REQUEST
        );
    }

    private static boolean isTerminal(FileTicketStatut statut) {
        return statut == FileTicketStatut.TERMINE
                || statut == FileTicketStatut.ANNULE
                || statut == FileTicketStatut.NO_SHOW;
    }

    private static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
