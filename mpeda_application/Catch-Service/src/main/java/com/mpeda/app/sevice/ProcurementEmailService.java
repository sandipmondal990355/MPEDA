package com.mpeda.app.sevice;

import com.mpeda.app.dto.procurement.CatchLotItemResponse;
import com.mpeda.app.dto.procurement.LotDetailsResponse;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Sends HTML email notifications containing full lot & procurement variance details
 * when procurement records are submitted for seller pending approval.
 */
@Slf4j
@Service
public class ProcurementEmailService {

    private static final String SENDER_NAME = "MPEDA Catch & Procurement Portal";

    private final JavaMailSender mailSender;
    private final String fromEmail;

    @Autowired
    public ProcurementEmailService(
            @Autowired(required = false) JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String fromEmail) {
        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
    }

    public void sendPendingApprovalNotification(String toEmail, LotDetailsResponse lotDetails) {
        if (toEmail == null || toEmail.isBlank()) {
            log.warn("Skipping pending-approval email: recipient email is missing for lotId={}, sellerId={}, captainId={}",
                    lotDetails != null ? lotDetails.getLotId() : null,
                    lotDetails != null ? lotDetails.getSellerId() : null,
                    lotDetails != null ? lotDetails.getCaptainId() : null);
            return;
        }
        if (mailSender == null || fromEmail == null || fromEmail.isBlank()) {
            log.warn("Skipping pending-approval email to {}: JavaMailSender or spring.mail.username is not configured",
                    toEmail);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(fromEmail.trim(), SENDER_NAME);
            helper.setTo(toEmail.trim());
            String lotLabel = lotDetails.getLotId() != null && !lotDetails.getLotId().isBlank()
                    ? lotDetails.getLotId()
                    : "Procurement Approval Request";
            helper.setSubject("MPEDA Approval Required - " + lotLabel);
            helper.setText(buildHtmlBody(lotDetails), true);

            mailSender.send(message);
            log.info("Sent pending-approval email for lotId={} to recipient email={}",
                    lotDetails.getLotId(), toEmail.trim());
        } catch (Exception ex) {
            log.warn("Failed to send pending-approval email for lotId={} to {}: {}",
                    lotDetails != null ? lotDetails.getLotId() : null, toEmail, ex.getMessage());
        }
    }

    String buildHtmlBody(LotDetailsResponse lot) {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style=\"font-family:Arial,sans-serif;color:#1f2937;line-height:1.5;\">");
        sb.append("<h2 style=\"color:#0f4c81;\">MPEDA Procurement Pending Approval</h2>");
        sb.append("<p>The following catch procurement variance details have been submitted for your approval:</p>");

        sb.append("<h3>Lot Summary</h3>");
        sb.append("<table border=\"1\" cellpadding=\"6\" cellspacing=\"0\" style=\"border-collapse:collapse;width:100%;max-width:760px;\">");
        appendRow(sb, "Lot ID", lot.getLotId());
        appendRow(sb, "Total Records", String.valueOf(lot.getTotalRecords()));
        appendRow(sb, "Total Estimated Weight (KG)", fmtDecimal(lot.getTotalEstimatedWeight()));
        appendRow(sb, "Total Actual Weight (KG)", fmtDecimal(lot.getTotalActualWeight()));
        appendRow(sb, "Total Variance (KG)", fmtDecimal(lot.getTotalVariance()));
        appendRow(sb, "Total Available Quantity (KG)", fmtDecimal(lot.getTotalAvailableQuantity()));
        if (lot.getApprovedBy() != null) {
            appendRow(sb, "Approved By", str(lot.getApprovedBy()));
        }
        sb.append("</table>");

        appendMapSection(sb, "Vessel Details", lot.getVessel(),
                Map.entry("Vessel ID", str(lot.getVesselId())),
                Map.entry("Vessel Name", lot.getVesselName()));

        appendMapSection(sb, "Trip Details", lot.getTrip(),
                Map.entry("Trip ID", str(lot.getTripId())),
                Map.entry("Trip No", lot.getTripNo()));

        appendMapSection(sb, "Buyer Details", lot.getBuyer(),
                Map.entry("Buyer ID", str(lot.getBuyerId())));

        appendMapSection(sb, "Seller Details", lot.getSeller(),
                Map.entry("Seller ID", str(lot.getSellerId())));

        if (lot.getCaptainId() != null || (lot.getCaptain() != null && !lot.getCaptain().isEmpty())) {
            appendMapSection(sb, "Captain Details", lot.getCaptain(),
                    Map.entry("Captain ID", str(lot.getCaptainId())));
        }

        appendMapSection(sb, "Species Details", lot.getSpecies(),
                Map.entry("Species ID", str(lot.getSpeciesId())),
                Map.entry("Species Name", lot.getSpeciesName()));

        List<CatchLotItemResponse> items = lot.getProcurements();
        if (items != null && !items.isEmpty()) {
            sb.append("<h3>Procurement Records</h3>");
            sb.append("<table border=\"1\" cellpadding=\"6\" cellspacing=\"0\" style=\"border-collapse:collapse;width:100%;font-size:13px;\">");
            sb.append("<tr style=\"background:#f3f4f6;\">")
                    .append("<th>Procurement ID</th>")
                    .append("<th>Lot ID</th>")
                    .append("<th>Status</th>")
                    .append("<th>Species</th>")
                    .append("<th>Catch No</th>")
                    .append("<th>Est. Weight (KG)</th>")
                    .append("<th>Actual Weight (KG)</th>")
                    .append("<th>Variance (KG)</th>")
                    .append("<th>Available Qty (KG)</th>")
                    .append("<th>Reasons</th>")
                    .append("<th>Comment</th>")
                    .append("</tr>");
            for (CatchLotItemResponse item : items) {
                Object catchNo = item.getCatchRecord() != null ? item.getCatchRecord().get("catchNo") : null;
                String reasons = item.getReasons() != null ? String.join(", ", item.getReasons()) : "";
                sb.append("<tr>")
                        .append(td(str(item.getProcurementId())))
                        .append(td(item.getLotId()))
                        .append(td(item.getStatus()))
                        .append(td(item.getSpeciesName()))
                        .append(td(catchNo != null ? catchNo.toString() : ""))
                        .append(td(fmtDecimal(item.getEstimatedWeightByCaptain())))
                        .append(td(fmtDecimal(item.getActualWeight())))
                        .append(td(fmtDecimal(item.getVariance())))
                        .append(td(fmtDecimal(item.getAvailableQuantity())))
                        .append(td(reasons))
                        .append(td(item.getComment()))
                        .append("</tr>");
            }
            sb.append("</table>");
        }

        sb.append("<p style=\"margin-top:20px;font-size:12px;color:#6b7280;\">")
                .append("This is an automated notification from MPEDA Catch-Service.")
                .append("</p></body></html>");
        return sb.toString();
    }

    @SafeVarargs
    private static void appendMapSection(StringBuilder sb,
                                         String title,
                                         Map<String, Object> map,
                                         Map.Entry<String, String>... extraTopFields) {
        sb.append("<h3>").append(esc(title)).append("</h3>");
        sb.append("<table border=\"1\" cellpadding=\"6\" cellspacing=\"0\" style=\"border-collapse:collapse;width:100%;max-width:760px;\">");
        if (extraTopFields != null) {
            for (Map.Entry<String, String> entry : extraTopFields) {
                if (entry.getValue() != null && !entry.getValue().isBlank()) {
                    appendRow(sb, entry.getKey(), entry.getValue());
                }
            }
        }
        if (map != null && !map.isEmpty()) {
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                if (entry.getValue() != null) {
                    appendRow(sb, entry.getKey(), entry.getValue().toString());
                }
            }
        }
        sb.append("</table>");
    }

    private static void appendRow(StringBuilder sb, String key, String value) {
        sb.append("<tr><th align=\"left\" style=\"background:#f9fafb;width:240px;\">")
                .append(esc(key))
                .append("</th><td>")
                .append(esc(value))
                .append("</td></tr>");
    }

    private static String td(String value) {
        return "<td>" + esc(value) + "</td>";
    }

    private static String fmtDecimal(BigDecimal value) {
        return value != null ? value.toPlainString() : "";
    }

    private static String str(Object value) {
        return value != null ? value.toString() : "";
    }

    private static String esc(String value) {
        return value == null ? "" : HtmlUtils.htmlEscape(value);
    }
}
