package com.mpeda.app.sevice;

import com.mpeda.app.dto.procurement.CatchLotItemResponse;
import com.mpeda.app.dto.procurement.LotDetailsResponse;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProcurementEmailServiceTest {

    @Test
    void sendPendingApprovalNotification_buildsLotDetailsHtmlAndSendsViaMailSender() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        ProcurementEmailService service = new ProcurementEmailService(mailSender, "noreply@mpeda.gov.in");

        LotDetailsResponse lotDetails = LotDetailsResponse.builder()
                .lotId("LOT-20261209-AAAA1111")
                .vesselId(UUID.randomUUID())
                .vesselName("FV Sagar Jyoti")
                .vessel(Map.of("registrationNo", "IND-KL-01", "homePortName", "Kochi"))
                .tripId(UUID.randomUUID())
                .tripNo("TRP-01")
                .trip(Map.of("captainName", "R. Menon"))
                .buyerId(UUID.randomUUID())
                .buyer(Map.of("fullName", "Buyer One", "role", "AGENT"))
                .sellerId(UUID.randomUUID())
                .seller(Map.of("fullName", "Owner One", "role", "VESSEL_OWNER", "email", "owner@mpeda.in"))
                .captainId(UUID.randomUUID())
                .captain(Map.of("fullName", "Captain Suresh", "role", "CAPTAIN", "email", "captain@mpeda.in"))
                .approvedBy(UUID.randomUUID())
                .speciesId(UUID.randomUUID())
                .speciesName("Indian mackerel")
                .species(Map.of("faoCode", "RAG", "commonName", "Indian mackerel"))
                .totalRecords(1)
                .totalEstimatedWeight(new BigDecimal("250.000"))
                .totalActualWeight(new BigDecimal("240.000"))
                .totalVariance(new BigDecimal("-10.000"))
                .totalAvailableQuantity(new BigDecimal("10.000"))
                .procurements(List.of(CatchLotItemResponse.builder()
                        .procurementId(UUID.randomUUID())
                        .lotId("LOT-20261209-AAAA1111")
                        .status("VESSEL_OWNER_PENDING_APPROVAL")
                        .speciesName("Indian mackerel")
                        .catchRecord(Map.of("catchNo", "CAT-001"))
                        .estimatedWeightByCaptain(new BigDecimal("250.000"))
                        .actualWeight(new BigDecimal("240.000"))
                        .variance(new BigDecimal("-10.000"))
                        .availableQuantity(new BigDecimal("10.000"))
                        .reasons(List.of("Moisture / ice loss"))
                        .comment("Harbour bay 1")
                        .build()))
                .build();

        String html = service.buildHtmlBody(lotDetails);
        assertThat(html).contains("LOT-20261209-AAAA1111")
                .contains("FV Sagar Jyoti")
                .contains("TRP-01")
                .contains("Buyer One")
                .contains("Owner One")
                .contains("Captain Details")
                .contains("Captain Suresh")
                .contains("Approved By")
                .contains("Indian mackerel")
                .contains("VESSEL_OWNER_PENDING_APPROVAL")
                .contains("CAT-001")
                .contains("Moisture / ice loss");

        service.sendPendingApprovalNotification("owner@mpeda.in", lotDetails);
        verify(mailSender).send(mimeMessage);

        JavaMailSender blankEmailSender = mock(JavaMailSender.class);
        ProcurementEmailService noEmailService = new ProcurementEmailService(blankEmailSender, "noreply@mpeda.gov.in");
        noEmailService.sendPendingApprovalNotification("  ", lotDetails);
        verifyNoInteractions(blankEmailSender);
    }
}
