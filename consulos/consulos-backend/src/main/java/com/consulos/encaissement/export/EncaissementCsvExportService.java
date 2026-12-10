package com.consulos.encaissement.export;

import com.consulos.common.BusinessException;
import com.consulos.common.PageResponse;
import com.consulos.encaissement.EncaissementDayBounds;
import com.consulos.encaissement.EncaissementService;
import com.consulos.encaissement.dto.EncaissementSummaryDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EncaissementCsvExportService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String SEPARATOR = ";";
    private static final String[] COLUMNS = {
            "N° reçu", "Date", "Usager", "Dossier", "Service", "Montant", "Perçu", "Devise", "Mode", "Statut"
    };
    private static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private final EncaissementService encaissementService;

    @Transactional(readOnly = true)
    public byte[] exportJournal(LocalDate dateDebut, LocalDate dateFin, UUID organisationId) {
        if (dateFin.isBefore(dateDebut)) {
            throw new BusinessException(
                    "INVALID_DATE_RANGE",
                    "La date de fin doit être postérieure ou égale à la date de début",
                    HttpStatus.BAD_REQUEST
            );
        }

        OffsetDateTime debut = EncaissementDayBounds.startOfDay(dateDebut);
        OffsetDateTime fin = EncaissementDayBounds.startOfNextDay(dateFin);

        PageResponse<EncaissementSummaryDTO> page = encaissementService.list(
                organisationId,
                null,
                null,
                null,
                debut,
                fin,
                Pageable.unpaged()
        );

        StringBuilder csv = new StringBuilder();
        appendRow(csv, COLUMNS);

        for (EncaissementSummaryDTO enc : page.content()) {
            String usager = ((enc.usagerPrenom() != null ? enc.usagerPrenom() : "") + " "
                    + (enc.usagerNom() != null ? enc.usagerNom() : "")).trim();
            appendRow(csv, new String[]{
                    nullToEmpty(enc.numeroRecu()),
                    enc.createdAt() != null ? enc.createdAt().format(DT) : "",
                    usager,
                    nullToEmpty(enc.dossierReference()),
                    nullToEmpty(enc.typeServiceLibelle()),
                    amount(enc.montantTotal()),
                    amount(enc.montantPercu()),
                    enc.devise() != null ? enc.devise() : "EUR",
                    enc.modePaiement() != null ? enc.modePaiement().name() : "",
                    enc.statut() != null ? enc.statut().name() : ""
            });
        }

        byte[] body = csv.toString().getBytes(StandardCharsets.UTF_8);
        byte[] withBom = new byte[UTF8_BOM.length + body.length];
        System.arraycopy(UTF8_BOM, 0, withBom, 0, UTF8_BOM.length);
        System.arraycopy(body, 0, withBom, UTF8_BOM.length, body.length);
        return withBom;
    }

    private static void appendRow(StringBuilder csv, String[] values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                csv.append(SEPARATOR);
            }
            csv.append(escapeCsv(values[i]));
        }
        csv.append('\n');
    }

    private static String amount(BigDecimal value) {
        return value != null ? value.toPlainString() : "0";
    }

    private static String nullToEmpty(String value) {
        return value != null ? value : "";
    }

    private static String escapeCsv(String value) {
        if (value.contains(SEPARATOR) || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
