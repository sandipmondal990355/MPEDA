package com.mpeda.app.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.dto.procurement.AgentDailyLotItemResponse;
import com.mpeda.app.dto.procurement.AgentDailyLotsResponse;
import com.mpeda.app.dto.procurement.CancelProcurementRequest;
import com.mpeda.app.dto.procurement.CancelProcurementResponse;
import com.mpeda.app.dto.procurement.CatchLotItemResponse;
import com.mpeda.app.dto.procurement.CatchLotsSummaryResponse;
import com.mpeda.app.dto.procurement.CreateProcurementRequest;
import com.mpeda.app.dto.procurement.LotDetailsResponse;
import com.mpeda.app.dto.procurement.ProcurementCancellationResponse;
import com.mpeda.app.dto.procurement.ProcurementResponse;
import com.mpeda.app.dto.procurement.VesselTripProcurementsResponse;
import com.mpeda.app.exception.GlobalExceptionHandler;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.sevice.ProcurementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProcurementControllerTest {

    @Mock
    private ProcurementService procurementService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        mockMvc = MockMvcBuilders.standaloneSetup(new ProcurementController(procurementService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createProcurement_returnsCreatedWithRoleReservedStatusAndReasonsList() throws Exception {
        UUID procurementId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 7, 12, 0, 0, 0, ZoneOffset.UTC);

        ProcurementResponse response = ProcurementResponse.builder()
                .id(procurementId)
                .buyerId(buyerId)
                .sellerId(sellerId)
                .speciesId(speciesId)
                .speciesName("Yellowfin Tuna")
                .vesselId(vesselId)
                .tripId(tripId)
                .catchId(catchId)
                .estimatedWeightByCaptain(new BigDecimal("1000.000"))
                .actualWeight(new BigDecimal("824.500"))
                .variance(new BigDecimal("-175.500"))
                .availableQuantity(new BigDecimal("175.500"))
                .reasons(List.of("Moisture / ice loss", "Sorting trim"))
                .status("AGENT_RESERVED")
                .locked(true)
                .lockedAt(now)
                .lockedUntil(now.plusMinutes(30))
                .build();

        when(procurementService.createProcurement(any(CreateProcurementRequest.class))).thenReturn(response);

        CreateProcurementRequest request = CreateProcurementRequest.builder()
                .buyerId(buyerId)
                .sellerId(sellerId)
                .speciesId(speciesId)
                .vesselId(vesselId)
                .tripId(tripId)
                .catchId(catchId)
                .estimatedWeightByCaptain(new BigDecimal("1000.000"))
                .actualWeight(new BigDecimal("824.500"))
                .availableQuantity(new BigDecimal("175.500"))
                .reasons(List.of("Moisture / ice loss", "Sorting trim"))
                .build();

        mockMvc.perform(post("/api/v1/procurements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(procurementId.toString()))
                .andExpect(jsonPath("$.speciesName").value("Yellowfin Tuna"))
                .andExpect(jsonPath("$.status").value("AGENT_RESERVED"))
                .andExpect(jsonPath("$.locked").value(true))
                .andExpect(jsonPath("$.variance").value(-175.5))
                .andExpect(jsonPath("$.reasons[0]").value("Moisture / ice loss"))
                .andExpect(jsonPath("$.reasons[1]").value("Sorting trim"))
                .andExpect(jsonPath("$.remarks").doesNotExist())
                .andExpect(jsonPath("$.supportingEvidence").doesNotExist());
    }

    @Test
    void createProcurement_missingRequiredFields_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/procurements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    void confirmProcurements_acceptsQueryParamArrayAndReturnsConfirmedList() throws Exception {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 8, 12, 30, 0, 0, ZoneOffset.UTC);

        List<ProcurementResponse> responses = List.of(
                ProcurementResponse.builder()
                        .id(id1)
                        .status("AGENT_CONFIRMED")
                        .locked(false)
                        .confirmedAt(now)
                        .build(),
                ProcurementResponse.builder()
                        .id(id2)
                        .status("AGENT_CONFIRMED")
                        .locked(false)
                        .confirmedAt(now)
                        .build()
        );

        when(procurementService.confirmProcurements(List.of(id1, id2))).thenReturn(responses);

        mockMvc.perform(post("/api/v1/procurements/confirm")
                        .param("procurementIds", id1.toString(), id2.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(id1.toString()))
                .andExpect(jsonPath("$[0].status").value("AGENT_CONFIRMED"))
                .andExpect(jsonPath("$[0].locked").value(false))
                .andExpect(jsonPath("$[1].id").value(id2.toString()))
                .andExpect(jsonPath("$[1].status").value("AGENT_CONFIRMED"));

        verify(procurementService).confirmProcurements(List.of(id1, id2));

        mockMvc.perform(post("/api/v1/procurements/confirm"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sendForPendingApproval_acceptsQueryParamArrayAndReturnsUpdatedList() throws Exception {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();

        List<ProcurementResponse> responses = List.of(
                ProcurementResponse.builder()
                        .id(id1)
                        .status("VESSEL_OWNER_PENDING_APPROVAL")
                        .locked(false)
                        .build(),
                ProcurementResponse.builder()
                        .id(id2)
                        .status("AGENT_PENDING_APPROVAL")
                        .locked(false)
                        .build()
        );

        when(procurementService.sendForPendingApproval(List.of(id1, id2))).thenReturn(responses);

        mockMvc.perform(post("/api/v1/procurements/pending-approval")
                        .param("procurementIds", id1.toString(), id2.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(id1.toString()))
                .andExpect(jsonPath("$[0].status").value("VESSEL_OWNER_PENDING_APPROVAL"))
                .andExpect(jsonPath("$[0].locked").value(false))
                .andExpect(jsonPath("$[1].status").value("AGENT_PENDING_APPROVAL"));

        verify(procurementService).sendForPendingApproval(List.of(id1, id2));

        mockMvc.perform(post("/api/v1/procurements/pending-approval"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAllPendingApprovals_returnsPendingApprovalRecords() throws Exception {
        UUID id1 = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID captainId = UUID.randomUUID();

        when(procurementService.getAllPendingApprovals("VESSEL_OWNER_PENDING_APPROVAL", sellerId, null, null, null))
                .thenReturn(List.of(ProcurementResponse.builder()
                        .id(id1)
                        .sellerId(sellerId)
                        .captainId(captainId)
                        .status("VESSEL_OWNER_PENDING_APPROVAL")
                        .locked(false)
                        .build()));

        mockMvc.perform(get("/api/v1/procurements/pending-approval")
                        .param("status", "VESSEL_OWNER_PENDING_APPROVAL")
                        .param("sellerId", sellerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id1.toString()))
                .andExpect(jsonPath("$[0].captainId").value(captainId.toString()))
                .andExpect(jsonPath("$[0].status").value("VESSEL_OWNER_PENDING_APPROVAL"));

        verify(procurementService).getAllPendingApprovals("VESSEL_OWNER_PENDING_APPROVAL", sellerId, null, null, null);

        when(procurementService.getAllPendingApprovals(null, null, captainId, null, null, null))
                .thenReturn(List.of(ProcurementResponse.builder()
                        .id(id1)
                        .sellerId(sellerId)
                        .captainId(captainId)
                        .status("VESSEL_OWNER_PENDING_APPROVAL")
                        .locked(false)
                        .build()));

        mockMvc.perform(get("/api/v1/procurements/pending-approval")
                        .param("captainId", captainId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].captainId").value(captainId.toString()));

        verify(procurementService).getAllPendingApprovals(null, null, captainId, null, null, null);
    }

    @Test
    void getProcurementsByVesselAndTrip_returnsAggregatedList() throws Exception {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID procurementId = UUID.randomUUID();

        VesselTripProcurementsResponse response = VesselTripProcurementsResponse.builder()
                .vesselId(vesselId)
                .tripId(tripId)
                .totalRecords(1)
                .totalEstimatedWeight(new BigDecimal("1000.000"))
                .totalActualWeight(new BigDecimal("950.000"))
                .totalVariance(new BigDecimal("-50.000"))
                .procurements(List.of(ProcurementResponse.builder()
                        .id(procurementId)
                        .vesselId(vesselId)
                        .tripId(tripId)
                        .buyerId(buyerId)
                        .status("AGENT_RESERVED")
                        .locked(true)
                        .build()))
                .build();

        when(procurementService.getProcurementsByVesselAndTrip(vesselId, tripId, "AGENT_RESERVED", buyerId))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/procurements/vessel/{vesselId}/trip/{tripId}", vesselId, tripId)
                        .param("status", "AGENT_RESERVED")
                        .param("buyerId", buyerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vesselId").value(vesselId.toString()))
                .andExpect(jsonPath("$.tripId").value(tripId.toString()))
                .andExpect(jsonPath("$.totalRecords").value(1))
                .andExpect(jsonPath("$.totalVariance").value(-50.0))
                .andExpect(jsonPath("$.procurements[0].id").value(procurementId.toString()))
                .andExpect(jsonPath("$.procurements[0].status").value("AGENT_RESERVED"));

        verify(procurementService).getProcurementsByVesselAndTrip(vesselId, tripId, "AGENT_RESERVED", buyerId);
    }

    @Test
    void getProcurementByTripVesselAndId_returnsRecordOr404() throws Exception {
        UUID tripId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID procurementId = UUID.randomUUID();

        ProcurementResponse response = ProcurementResponse.builder()
                .id(procurementId)
                .tripId(tripId)
                .vesselId(vesselId)
                .status("AGENT_CONFIRMED")
                .locked(false)
                .build();

        when(procurementService.getProcurementByTripVesselAndId(tripId, vesselId, procurementId))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/procurements/trip/{tripId}/vessel/{vesselId}/{procurementId}",
                        tripId, vesselId, procurementId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(procurementId.toString()))
                .andExpect(jsonPath("$.status").value("AGENT_CONFIRMED"))
                .andExpect(jsonPath("$.locked").value(false));

        UUID missingId = UUID.randomUUID();
        when(procurementService.getProcurementByTripVesselAndId(tripId, vesselId, missingId))
                .thenThrow(new ResourceNotFoundException("Procurement not found"));

        mockMvc.perform(get("/api/v1/procurements/trip/{tripId}/vessel/{vesselId}/{procurementId}",
                        tripId, vesselId, missingId))
                .andExpect(status().isNotFound());
    }

    @Test
    void getProcurementByTripVesselAndId_invalidUuid_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/procurements/trip/{tripId}/vessel/{vesselId}/{procurementId}",
                        "bad-uuid", UUID.randomUUID(), UUID.randomUUID()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cancelProcurement_returnsRolledBackSummaryAndValidatesReason() throws Exception {
        UUID procurementId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 8, 11, 30, 0, 0, ZoneOffset.UTC);

        CancelProcurementResponse response = CancelProcurementResponse.builder()
                .procurementId(procurementId)
                .status("CANCELLED")
                .cancelledReason("Buyer backed out")
                .reasons(List.of("Moisture / ice loss"))
                .cancelledAt(now)
                .catchId(catchId)
                .vesselId(vesselId)
                .tripId(tripId)
                .estimatedWeightByCaptain(new BigDecimal("1000.000"))
                .actualWeight(new BigDecimal("200.000"))
                .variance(new BigDecimal("-800.000"))
                .availableQuantity(new BigDecimal("800.000"))
                .build();

        when(procurementService.cancelProcurement(eq(procurementId), any(CancelProcurementRequest.class)))
                .thenReturn(response);

        CancelProcurementRequest request = CancelProcurementRequest.builder()
                .cancelledReason("Buyer backed out")
                .reasons(List.of("Moisture / ice loss"))
                .build();

        mockMvc.perform(post("/api/v1/procurements/{procurementId}/cancel", procurementId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.procurementId").value(procurementId.toString()))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledReason").value("Buyer backed out"))
                .andExpect(jsonPath("$.reasons[0]").value("Moisture / ice loss"))
                .andExpect(jsonPath("$.actualWeight").value(200.0))
                .andExpect(jsonPath("$.availableQuantity").value(800.0));

        mockMvc.perform(post("/api/v1/procurements/{procurementId}/cancel", procurementId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelledReason\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cancelProcurements_acceptsQueryParamsWithMandatoryReasonAndReturnsCancelledList() throws Exception {
        UUID procurementId = UUID.randomUUID();
        UUID catchId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID captainId = UUID.randomUUID();
        UUID canceledBy = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.of(2026, 12, 10, 7, 30, 0, 0, ZoneOffset.UTC);

        CancelProcurementResponse response = CancelProcurementResponse.builder()
                .procurementId(procurementId)
                .status("CANCELLED")
                .cancelledReason("Buyer cancelled order")
                .reasons(List.of("Moisture / ice loss"))
                .cancelledAt(now)
                .catchId(catchId)
                .vesselId(vesselId)
                .tripId(tripId)
                .captainId(captainId)
                .canceledBy(canceledBy)
                .estimatedWeightByCaptain(new BigDecimal("1000.000"))
                .actualWeight(new BigDecimal("0.000"))
                .variance(new BigDecimal("0.000"))
                .availableQuantity(new BigDecimal("1000.000"))
                .build();

        when(procurementService.cancelProcurements(List.of(procurementId), "Buyer cancelled order"))
                .thenReturn(List.of(response));

        mockMvc.perform(post("/api/v1/procurements/cancellations")
                        .param("procurementIds", procurementId.toString())
                        .param("cancelledReason", "Buyer cancelled order"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].procurementId").value(procurementId.toString()))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[0].cancelledReason").value("Buyer cancelled order"))
                .andExpect(jsonPath("$[0].captainId").value(captainId.toString()))
                .andExpect(jsonPath("$[0].canceledBy").value(canceledBy.toString()));

        verify(procurementService).cancelProcurements(List.of(procurementId), "Buyer cancelled order");

        // Missing or blank cancelledReason -> 400 Bad Request
        mockMvc.perform(post("/api/v1/procurements/cancellations")
                        .param("procurementIds", procurementId.toString()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/procurements/cancellations")
                        .param("procurementIds", procurementId.toString())
                        .param("cancelledReason", "   "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getCancellations_returnsArchivedRecords() throws Exception {
        UUID procurementId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        ProcurementCancellationResponse cancellation = ProcurementCancellationResponse.builder()
                .id(UUID.randomUUID())
                .procurementId(procurementId)
                .vesselId(vesselId)
                .actualWeight(new BigDecimal("300.000"))
                .status("CANCELLED")
                .cancelledReason("Cancelled due to 30 minutes lock")
                .reasons(List.of("Moisture / ice loss"))
                .cancelledAt(OffsetDateTime.of(2026, 12, 8, 11, 30, 0, 0, ZoneOffset.UTC))
                .build();

        when(procurementService.getCancellations(procurementId)).thenReturn(List.of(cancellation));

        mockMvc.perform(get("/api/v1/procurements/cancellations")
                        .param("procurementId", procurementId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].procurementId").value(procurementId.toString()))
                .andExpect(jsonPath("$[0].vesselId").value(vesselId.toString()))
                .andExpect(jsonPath("$[0].actualWeight").value(300.0))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[0].cancelledReason").value("Cancelled due to 30 minutes lock"))
                .andExpect(jsonPath("$[0].reasons[0]").value("Moisture / ice loss"));
    }

    @Test
    void generateLotsForVesselAndTrip_returnsUpdatedProcurementsWithLotIds() throws Exception {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        UUID procurementId = UUID.randomUUID();

        ProcurementResponse item = ProcurementResponse.builder()
                .id(procurementId)
                .vesselId(vesselId)
                .tripId(tripId)
                .buyerId(buyerId)
                .sellerId(sellerId)
                .speciesId(speciesId)
                .speciesName("Yellowfin Tuna")
                .actualWeight(new BigDecimal("824.500"))
                .status("AGENT_RESERVED")
                .locked(true)
                .lotId("LOT-20261208-A1B2C3D4")
                .build();

        VesselTripProcurementsResponse response = VesselTripProcurementsResponse.builder()
                .vesselId(vesselId)
                .tripId(tripId)
                .totalRecords(1)
                .totalActualWeight(new BigDecimal("824.500"))
                .procurements(List.of(item))
                .build();

        when(procurementService.generateLotsForVesselAndTrip(vesselId, tripId, buyerId, sellerId, List.of(speciesId)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/procurements/vessel/{vesselId}/trip/{tripId}/generate-lots", vesselId, tripId)
                        .param("buyerId", buyerId.toString())
                        .param("sellerId", sellerId.toString())
                        .param("speciesIds", speciesId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vesselId").value(vesselId.toString()))
                .andExpect(jsonPath("$.tripId").value(tripId.toString()))
                .andExpect(jsonPath("$.totalRecords").value(1))
                .andExpect(jsonPath("$.procurements[0].lotId").value("LOT-20261208-A1B2C3D4"))
                .andExpect(jsonPath("$.procurements[0].status").value("AGENT_RESERVED"))
                .andExpect(jsonPath("$.procurements[0].locked").value(true));

        // Missing mandatory buyerId, sellerId, or speciesIds -> 400 Bad Request
        mockMvc.perform(post("/api/v1/procurements/vessel/{vesselId}/trip/{tripId}/generate-lots", vesselId, tripId)
                        .param("sellerId", sellerId.toString())
                        .param("speciesIds", speciesId.toString()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/procurements/vessel/{vesselId}/trip/{tripId}/generate-lots", vesselId, tripId)
                        .param("buyerId", buyerId.toString())
                        .param("speciesIds", speciesId.toString()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/procurements/vessel/{vesselId}/trip/{tripId}/generate-lots", vesselId, tripId)
                        .param("buyerId", buyerId.toString())
                        .param("sellerId", sellerId.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getLotsByVesselTripAndBuyer_returnsEnrichedSummary() throws Exception {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();

        CatchLotItemResponse lot = CatchLotItemResponse.builder()
                .procurementId(UUID.randomUUID())
                .lotId("LOT-20261208-A1B2C3D4")
                .speciesName("Indian mackerel")
                .actualWeight(new BigDecimal("240.000"))
                .sellerId(sellerId)
                .seller(Map.of("fullName", "Akash Kamble"))
                .catchRecord(Map.of("catchNo", "CAT-20261203-DBF498"))
                .build();

        CatchLotsSummaryResponse summary = CatchLotsSummaryResponse.builder()
                .vesselId(vesselId)
                .vessel(Map.of("name", "FV Sagar Jyoti"))
                .tripId(tripId)
                .trip(Map.of("tripNo", "TRP-20261204-620BD7"))
                .buyerId(buyerId)
                .buyer(Map.of("fullName", "Agent One"))
                .totalLots(1)
                .totalActualWeight(new BigDecimal("240.000"))
                .lots(List.of(lot))
                .build();

        when(procurementService.getLotsByVesselTripAndBuyer(vesselId, tripId, buyerId)).thenReturn(summary);

        mockMvc.perform(get("/api/v1/procurements/vessel/{vesselId}/trip/{tripId}/buyer/{buyerId}/lots",
                        vesselId, tripId, buyerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vessel.name").value("FV Sagar Jyoti"))
                .andExpect(jsonPath("$.trip.tripNo").value("TRP-20261204-620BD7"))
                .andExpect(jsonPath("$.buyer.fullName").value("Agent One"))
                .andExpect(jsonPath("$.totalLots").value(1))
                .andExpect(jsonPath("$.lots[0].lotId").value("LOT-20261208-A1B2C3D4"))
                .andExpect(jsonPath("$.lots[0].speciesName").value("Indian mackerel"))
                .andExpect(jsonPath("$.lots[0].seller.fullName").value("Akash Kamble"))
                .andExpect(jsonPath("$.lots[0].catchRecord.catchNo").value("CAT-20261203-DBF498"));
    }

    @Test
    void getByLotId_returnsEnrichedLotDetailsOr404() throws Exception {
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID speciesId = UUID.randomUUID();
        String lotId = "LOT-20261208-A1B2C3D4";

        LotDetailsResponse response = LotDetailsResponse.builder()
                .lotId(lotId)
                .vesselId(vesselId)
                .vesselName("FV Sagar Jyoti")
                .vessel(Map.of("name", "FV Sagar Jyoti", "registrationNo", "IND-KL-01"))
                .tripId(tripId)
                .tripNo("TRP-20261204-620BD7")
                .trip(Map.of("tripNo", "TRP-20261204-620BD7", "captainName", "R. Menon"))
                .buyerId(buyerId)
                .buyer(Map.of("fullName", "Agent One"))
                .sellerId(sellerId)
                .seller(Map.of("fullName", "Akash Kamble"))
                .speciesId(speciesId)
                .speciesName("Indian mackerel")
                .species(Map.of("faoCode", "RAG", "commonName", "Indian mackerel"))
                .totalRecords(1)
                .totalEstimatedWeight(new BigDecimal("250.000"))
                .totalActualWeight(new BigDecimal("240.000"))
                .totalVariance(new BigDecimal("-10.000"))
                .totalAvailableQuantity(new BigDecimal("10.000"))
                .procurements(List.of(CatchLotItemResponse.builder()
                        .procurementId(UUID.randomUUID())
                        .lotId(lotId)
                        .speciesId(speciesId)
                        .speciesName("Indian mackerel")
                        .actualWeight(new BigDecimal("240.000"))
                        .build()))
                .build();

        when(procurementService.getByLotId(lotId)).thenReturn(response);

        mockMvc.perform(get("/api/v1/procurements/lot/{lotId}", lotId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lotId").value(lotId))
                .andExpect(jsonPath("$.vesselName").value("FV Sagar Jyoti"))
                .andExpect(jsonPath("$.vessel.registrationNo").value("IND-KL-01"))
                .andExpect(jsonPath("$.tripNo").value("TRP-20261204-620BD7"))
                .andExpect(jsonPath("$.trip.captainName").value("R. Menon"))
                .andExpect(jsonPath("$.buyer.fullName").value("Agent One"))
                .andExpect(jsonPath("$.seller.fullName").value("Akash Kamble"))
                .andExpect(jsonPath("$.speciesName").value("Indian mackerel"))
                .andExpect(jsonPath("$.species.faoCode").value("RAG"))
                .andExpect(jsonPath("$.totalRecords").value(1))
                .andExpect(jsonPath("$.totalActualWeight").value(240.0))
                .andExpect(jsonPath("$.procurements[0].lotId").value(lotId));

        when(procurementService.getByLotId("LOT-MISSING"))
                .thenThrow(new ResourceNotFoundException("Procurement lot not found"));

        mockMvc.perform(get("/api/v1/procurements/lot/{lotId}", "LOT-MISSING"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getTodayLotsByAgent_returnsEnrichedNonCancelledLots() throws Exception {
        UUID agentId = UUID.randomUUID();
        UUID vesselId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();

        AgentDailyLotItemResponse item = AgentDailyLotItemResponse.builder()
                .procurementId(UUID.randomUUID())
                .lotId("LOT-20261209-A1B2C3D4")
                .vesselId(vesselId)
                .vessel(Map.of("name", "FV Sagar Jyoti"))
                .tripId(tripId)
                .trip(Map.of("tripNo", "TRP-20261204-620BD7"))
                .speciesName("Yellowfin Tuna")
                .sellerId(sellerId)
                .seller(Map.of("fullName", "Akash Kamble"))
                .catchRecord(Map.of("catchNo", "CAT-20261203-DBF498"))
                .actualWeight(new BigDecimal("824.500"))
                .status("AGENT_RESERVED")
                .build();

        AgentDailyLotsResponse response = AgentDailyLotsResponse.builder()
                .agentId(agentId)
                .agent(Map.of("fullName", "Agent One"))
                .date(LocalDate.of(2026, 12, 9))
                .totalLots(1)
                .totalActualWeight(new BigDecimal("824.500"))
                .lots(List.of(item))
                .build();

        when(procurementService.getTodayLotsByAgent(agentId, null)).thenReturn(response);

        mockMvc.perform(get("/api/v1/procurements/agent/{agentId}/lots/today", agentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agentId").value(agentId.toString()))
                .andExpect(jsonPath("$.agent.fullName").value("Agent One"))
                .andExpect(jsonPath("$.totalLots").value(1))
                .andExpect(jsonPath("$.lots[0].lotId").value("LOT-20261209-A1B2C3D4"))
                .andExpect(jsonPath("$.lots[0].vessel.name").value("FV Sagar Jyoti"))
                .andExpect(jsonPath("$.lots[0].trip.tripNo").value("TRP-20261204-620BD7"))
                .andExpect(jsonPath("$.lots[0].seller.fullName").value("Akash Kamble"))
                .andExpect(jsonPath("$.lots[0].speciesName").value("Yellowfin Tuna"));
    }
}
