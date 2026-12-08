package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.catchlot.CatchLotResponse;
import com.mpeda.app.dto.catchlot.CreateCatchLotRequest;
import com.mpeda.app.dto.catchlot.TripCatchLotsResponse;
import com.mpeda.app.entity.CatchLot;
import com.mpeda.app.enums.LotStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.mapper.CatchLotMapper;
import com.mpeda.app.repository.CatchLotRepository;
import com.mpeda.app.repository.ProcurementRepository;
import com.mpeda.app.sevice.CatchLotService;
import com.mpeda.app.sevice.SpeciesLookupService;
import com.mpeda.app.sevice.VesselTripLookupService;
import com.mpeda.app.utils.QuantityUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
public class CatchLotServiceImpl implements CatchLotService {

    private static final DateTimeFormatter LOT_DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private final CatchLotRepository catchLotRepository;
    private final ProcurementRepository procurementRepository;
    private final CatchLotMapper catchLotMapper;
    private final SpeciesLookupService speciesLookupService;
    private final VesselTripLookupService vesselTripLookupService;
    private final Clock clock;

    @Autowired
    public CatchLotServiceImpl(CatchLotRepository catchLotRepository,
                               ProcurementRepository procurementRepository,
                               CatchLotMapper catchLotMapper,
                               SpeciesLookupService speciesLookupService,
                               VesselTripLookupService vesselTripLookupService) {
        this(catchLotRepository, procurementRepository, catchLotMapper,
                speciesLookupService, vesselTripLookupService, Clock.systemUTC());
    }

    CatchLotServiceImpl(CatchLotRepository catchLotRepository,
                        ProcurementRepository procurementRepository,
                        CatchLotMapper catchLotMapper,
                        SpeciesLookupService speciesLookupService,
                        VesselTripLookupService vesselTripLookupService,
                        Clock clock) {
        this.catchLotRepository = catchLotRepository;
        this.procurementRepository = procurementRepository;
        this.catchLotMapper = catchLotMapper;
        this.speciesLookupService = speciesLookupService;
        this.vesselTripLookupService = vesselTripLookupService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public List<CatchLotResponse> generateCatchLots(List<CreateCatchLotRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("At least one catch lot item is required");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);

        Set<UUID> vesselIds = new LinkedHashSet<>();
        Set<UUID> tripIds = new LinkedHashSet<>();
        Set<UUID> speciesIds = new LinkedHashSet<>();
        Set<String> requestedLotNos = new HashSet<>();

        for (CreateCatchLotRequest req : requests) {
            vesselIds.add(req.getVesselId());
            tripIds.add(req.getTripId());
            speciesIds.add(req.getSpeciesId());
            if (req.getLotNo() != null && !req.getLotNo().isBlank()) {
                String normalized = req.getLotNo().trim();
                if (!requestedLotNos.add(normalized)) {
                    throw new BadRequestException("Duplicate lotNo in request: " + normalized);
                }
                if (catchLotRepository.existsByLotNo(normalized)) {
                    throw new ConflictException("Lot number already exists: " + normalized);
                }
            }
        }

        Map<UUID, VesselTripLookupService.VesselInfo> vessels = vesselTripLookupService.findVesselsByIds(vesselIds);
        Map<UUID, Map<String, Object>> trips = vesselTripLookupService.findTripsByIds(tripIds);

        List<CatchLot> entities = new ArrayList<>(requests.size());
        Set<ProcurementKey> procurementKeys = new LinkedHashSet<>();

        for (CreateCatchLotRequest req : requests) {
            VesselTripLookupService.VesselInfo vesselInfo = vessels.get(req.getVesselId());
            Map<String, Object> dbVesselData = vesselInfo != null ? vesselInfo.vesselData() : Map.of();
            Map<String, Object> mergedVesselData = mergeMaps(dbVesselData, req.getVesselData());

            Map<String, Object> dbTripData = trips.getOrDefault(req.getTripId(), Map.of());
            Map<String, Object> mergedTripData = mergeMaps(dbTripData, req.getTripData());

            String owner = (req.getVesselOwner() != null && !req.getVesselOwner().isBlank())
                    ? req.getVesselOwner().trim()
                    : (vesselInfo != null ? vesselInfo.vesselOwner() : null);

            String lotNo = (req.getLotNo() != null && !req.getLotNo().isBlank())
                    ? req.getLotNo().trim()
                    : generateLotNo(now);

            CatchLot lot = new CatchLot();
            lot.setLotNo(lotNo);
            lot.setVesselId(req.getVesselId());
            lot.setVesselData(mergedVesselData);
            lot.setTripId(req.getTripId());
            lot.setTripData(mergedTripData);
            lot.setSpeciesId(req.getSpeciesId());
            lot.setQuantity(QuantityUtils.qty(req.getQuantity()));
            lot.setUnit(QuantityUtils.normalizeUnit(req.getUnit()));
            lot.setBuyerId(req.getBuyerId());
            lot.setSellerId(req.getSellerId());
            lot.setVesselOwner(owner);
            lot.setLotDate(req.getDate() != null ? req.getDate() : now);
            lot.setStatus(LotStatus.CREATED);

            entities.add(lot);
            procurementKeys.add(new ProcurementKey(req.getVesselId(), req.getTripId(), req.getSpeciesId()));
        }

        List<CatchLot> saved = catchLotRepository.saveAll(entities);

        for (ProcurementKey key : procurementKeys) {
            int confirmed = procurementRepository.confirmReservedByVesselTripAndSpecies(
                    key.vesselId(), key.tripId(), key.speciesId(), now);
            if (confirmed > 0) {
                log.info("Confirmed {} RESERVED procurement(s) on catch lot generation for vessel={}, trip={}, species={}",
                        confirmed, key.vesselId(), key.tripId(), key.speciesId());
            }
        }

        Map<UUID, String> speciesNames = speciesLookupService.findSpeciesNamesByIds(speciesIds);
        return saved.stream()
                .map(lot -> catchLotMapper.toResponse(lot, speciesNames.get(lot.getSpeciesId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TripCatchLotsResponse getLotsByTripId(UUID tripId, UUID agentId) {
        List<CatchLot> lots = catchLotRepository.findByTripIdAndOptionalAgentId(tripId, agentId);
        Set<UUID> speciesIds = new LinkedHashSet<>();
        BigDecimal totalQuantity = BigDecimal.ZERO;

        for (CatchLot lot : lots) {
            speciesIds.add(lot.getSpeciesId());
            totalQuantity = totalQuantity.add(lot.getQuantity());
        }

        Map<UUID, String> speciesNames = speciesLookupService.findSpeciesNamesByIds(speciesIds);
        List<CatchLotResponse> responses = lots.stream()
                .map(lot -> catchLotMapper.toResponse(lot, speciesNames.get(lot.getSpeciesId())))
                .toList();

        return TripCatchLotsResponse.builder()
                .tripId(tripId)
                .agentId(agentId)
                .totalLots(responses.size())
                .totalQuantity(QuantityUtils.qty(totalQuantity))
                .lots(responses)
                .build();
    }

    private static Map<String, Object> mergeMaps(Map<String, Object> base, Map<String, Object> override) {
        Map<String, Object> merged = new LinkedHashMap<>();
        if (base != null && !base.isEmpty()) {
            merged.putAll(base);
        }
        if (override != null && !override.isEmpty()) {
            merged.putAll(override);
        }
        return merged;
    }

    private static String generateLotNo(OffsetDateTime now) {
        String datePart = LOT_DATE_FORMAT.format(now);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "CLOT-" + datePart + "-" + suffix;
    }

    private record ProcurementKey(UUID vesselId, UUID tripId, UUID speciesId) {}
}
