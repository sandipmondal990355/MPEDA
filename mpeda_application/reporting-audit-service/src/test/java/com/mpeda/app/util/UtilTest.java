package com.mpeda.app.util;

import com.mpeda.app.dto.ReportFormat;
import com.mpeda.app.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UtilTest {

    @Test
    void jsonWritesNestedStructuresAndEscapes() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("a", 1);
        m.put("b", "he said \"hi\"\n");
        m.put("c", List.of(1.5, true, "x"));
        m.put("d", Map.of("e", new BigDecimal("10.500")));
        m.put("f", null);
        assertEquals("{\"a\":1,\"b\":\"he said \\\"hi\\\"\\n\",\"c\":[1.5,true,\"x\"],\"d\":{\"e\":10.500},\"f\":null}",
                JsonPayload.toJson(m));
    }

    @Test
    void jsonNonFiniteNumbersBecomeNull() {
        assertEquals("[null]", JsonPayload.toJson(List.of(Double.NaN)));
    }

    @Test
    void csvQuotesSpecialCharacters() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("a", "x,y");
        row.put("b", "say \"hi\"");
        row.put("c", new BigDecimal("1.50"));
        row.put("d", null);
        String csv = Csv.write(List.of("a", "b", "c", "d"), List.of(row));
        assertEquals("a,b,c,d\r\n\"x,y\",\"say \"\"hi\"\"\",1.50,\r\n", csv);
    }

    @Test
    void dateRangeIsInclusiveOfDateTo() {
        DateRange r = DateRange.required(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        assertEquals("2026-01-01T00:00Z", r.from().toString());
        assertEquals("2026-02-01T00:00Z", r.toExclusive().toString());
    }

    @Test
    void dateRangeValidation() {
        assertThrows(BadRequestException.class, () -> DateRange.required(null, LocalDate.now()));
        assertThrows(BadRequestException.class, () -> DateRange.required(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1)));
        DateRange d = DateRange.optionalWithDefaults(null, LocalDate.of(2026, 3, 30));
        assertEquals(LocalDate.of(2026, 3, 1), d.dateFrom());
    }

    @Test
    void ipValidation() {
        assertEquals("10.0.0.1", IpAddresses.normalize("10.0.0.1"));
        assertEquals("0:0:0:0:0:0:0:1", IpAddresses.normalize("::1"));
        assertNull(IpAddresses.normalize("  "));
        assertThrows(IllegalArgumentException.class, () -> IpAddresses.normalize("300.1.1.1"));
        assertThrows(IllegalArgumentException.class, () -> IpAddresses.normalize("example.com"));
        assertThrows(IllegalArgumentException.class, () -> IpAddresses.normalize("1.2.3.4.5"));
    }

    @Test
    void reportFormatParsing() {
        assertEquals(ReportFormat.JSON, ReportFormat.parse(null));
        assertEquals(ReportFormat.CSV, ReportFormat.parse(" csv "));
        assertThrows(BadRequestException.class, () -> ReportFormat.parse("pdf"));
    }
}
