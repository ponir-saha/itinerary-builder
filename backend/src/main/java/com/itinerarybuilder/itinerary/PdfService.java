package com.itinerarybuilder.itinerary;

import java.math.BigDecimal;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

import org.springframework.stereotype.Service;

@Service
public class PdfService {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US);
    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;

    public byte[] itineraryPdf(ItineraryVersion version) {
        return documentPdf(version, "ITINERARY", false, true);
    }

    public byte[] voucherPdf(ItineraryVersion version) {
        return documentPdf(version, "SERVICE VOUCHER", false, false);
    }

    public byte[] invoicePdf(ItineraryVersion version) {
        return documentPdf(version, "INVOICE", false, true);
    }

    private byte[] documentPdf(ItineraryVersion version, String documentTitle, boolean showSupplier, boolean showSelling) {
        Itinerary itinerary = version.getItinerary();
        Canvas canvas = new Canvas();
        String businessName = blank(itinerary.getAgent().getBusinessName()) ? "ITINERARY BUILDER" : itinerary.getAgent().getBusinessName();
        String businessPhone = blank(itinerary.getAgent().getBusinessPhone()) ? itinerary.getAgent().getEmail() : itinerary.getAgent().getBusinessPhone();
        String businessAddress = blank(itinerary.getAgent().getBusinessAddress()) ? "Travel service partner" : itinerary.getAgent().getBusinessAddress();
        LogoImage logo = logoImage(itinerary.getAgent().getCompanyLogoUrl());
        canvas.fill(0, 0, PAGE_WIDTH, PAGE_HEIGHT, "0.97 0.98 1");
        canvas.fill(0, 748, PAGE_WIDTH, 94, "0.06 0.46 0.43");
        canvas.fill(42, 775, 58, 42, "1 1 1");
        if (logo == null) {
            canvas.text(54, 799, 14, "F2", logoInitials(businessName), "0.06 0.46 0.43");
        } else {
            canvas.image(42, 775, 58, 42);
        }
        canvas.text(116, 812, 16, "F2", businessName, "1 1 1");
        canvas.text(116, 794, 8, "F1", businessPhone, "1 1 1");
        canvas.text(116, 780, 8, "F1", businessAddress, "1 1 1");
        canvas.text(410, 812, 10, "F1", "Version " + version.getVersionNumber(), "1 1 1");
        canvas.text(410, 792, 10, "F1", "Status " + itinerary.getStatus(), "1 1 1");
        canvas.text(410, 768, 20, "F2", documentTitle, "1 1 1");

        canvas.fill(36, 680, 523, 62, "1 1 1");
        canvas.stroke(36, 680, 523, 62, "0.82 0.86 0.91");
        canvas.text(54, 720, 14, "F2", itinerary.getTitle(), "0.08 0.13 0.18");
        canvas.text(54, 700, 10, "F1", "Client: " + itinerary.getClient().getFullName(), "0.31 0.37 0.45");
        canvas.text(54, 685, 10, "F1", "Travel: " + dateValue(itinerary.getTravelStartDate()) + " to " + dateValue(itinerary.getTravelEndDate()), "0.31 0.37 0.45");
        canvas.text(355, 700, 10, "F1", "Agent: " + itinerary.getAgent().getFullName(), "0.31 0.37 0.45");
        canvas.text(355, 685, 10, "F1", "Phone: " + businessPhone, "0.31 0.37 0.45");
        canvas.text(355, 670, 9, "F1", businessAddress, "0.31 0.37 0.45");

        int cardY = 610;
        if (showSupplier) {
            totalCard(canvas, 36, cardY, "SUPPLIER TOTAL", amount(version.getSupplierTotal()), "0.69 0.32 0.04");
        }
        if (showSelling) {
            totalCard(canvas, showSupplier ? 214 : 36, cardY, "CLIENT TOTAL", itinerary.getQuoteCurrency() + " " + amount(version.getSellingTotal()), "0.06 0.46 0.43");
        }
        if (showSupplier) {
            totalCard(canvas, showSelling ? 392 : 214, cardY, "MARGIN", amount(version.getAgentMarginPercent()) + "%", "0.08 0.13 0.18");
        }

        int y = 558;
        canvas.text(42, y, 13, "F2", "Services", "0.08 0.13 0.18");
        y -= 20;
        canvas.fill(36, y - 10, 523, 26, "0.91 0.94 0.97");
        canvas.text(44, y, 9, "F2", "DATE", "0.31 0.37 0.45");
        canvas.text(116, y, 9, "F2", "CITY / SERVICE", "0.31 0.37 0.45");
        canvas.text(380, y, 9, "F2", "QTY", "0.31 0.37 0.45");
        canvas.text(430, y, 9, "F2", showSelling ? "TOTAL" : "DETAIL", "0.31 0.37 0.45");
        y -= 28;

        List<ItineraryItem> items = version.getItems().stream()
                .sorted(Comparator.comparing(ItineraryItem::getServiceDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(ItineraryItem::getItemType))
                .toList();
        for (ItineraryItem item : items) {
            if (y < 92) {
                canvas.text(42, y, 9, "F1", "More services available in the system record.", "0.31 0.37 0.45");
                break;
            }
            canvas.strokeLine(36, y + 10, 559, y + 10, "0.90 0.92 0.95");
            canvas.text(44, y, 9, "F1", dateValue(item.getServiceDate()), "0.08 0.13 0.18");
            canvas.text(116, y, 9, "F2", item.getCityName() == null ? item.getItemType().name() : item.getCityName() + " - " + item.getItemType(), "0.08 0.13 0.18");
            canvas.text(380, y, 9, "F1", String.valueOf(item.getQuantity()), "0.08 0.13 0.18");
            canvas.text(430, y, 9, "F2", showSelling ? item.getQuoteCurrency() + " " + amount(item.getSellingTotal()) : item.getSupplierCurrency(), "0.08 0.13 0.18");
            y -= 14;
            for (String line : wrap(item.getDescription(), 62, 2)) {
                canvas.text(116, y, 8, "F1", line, "0.31 0.37 0.45");
                y -= 12;
            }
            if (showSupplier) {
                canvas.text(116, y, 8, "F1", "Supplier: " + item.getSupplierCurrency() + " " + amount(item.getSupplierTotal()), "0.31 0.37 0.45");
                y -= 12;
            }
            if (item.getCancellationPolicy() != null && !item.getCancellationPolicy().isBlank()) {
                for (String line : wrap("Policy: " + item.getCancellationPolicy(), 72, 2)) {
                    canvas.text(116, y, 8, "F1", line, "0.45 0.31 0.10");
                    y -= 12;
                }
            }
            y -= 8;
        }

        canvas.fill(36, 30, 523, 34, "0.08 0.13 0.18");
        canvas.text(48, 48, 8, "F1", "Generated by Itinerary Builder. Prices are snapshotted for this version.", "1 1 1");
        return simplePdf(canvas.commands(), logo);
    }

    private void totalCard(Canvas canvas, int x, int y, String label, String value, String color) {
        canvas.fill(x, y, 152, 54, "1 1 1");
        canvas.stroke(x, y, 152, 54, "0.82 0.86 0.91");
        canvas.text(x + 14, y + 34, 8, "F2", label, "0.45 0.31 0.10");
        canvas.text(x + 14, y + 15, 14, "F2", value, color);
    }

    private byte[] simplePdf(String content, LogoImage logo) {
        String resources = "<< /Font << /F1 4 0 R /F2 5 0 R >>"
                + (logo == null ? "" : " /XObject << /Im1 7 0 R >>")
                + " >>";
        List<byte[]> objects = new ArrayList<>();
        objects.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        objects.add(ascii("<< /Type /Pages /Kids [3 0 R] /Count 1 >>"));
        objects.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + PAGE_WIDTH + " " + PAGE_HEIGHT + "] /Resources " + resources + " /Contents 6 0 R >>"));
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"));
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>"));
        byte[] contentBytes = content.getBytes(StandardCharsets.US_ASCII);
        objects.add(ascii("<< /Length " + contentBytes.length + " >>\nstream\n" + content + "\nendstream"));
        if (logo != null) {
            ByteArrayOutputStream imageObject = new ByteArrayOutputStream();
            writeAscii(imageObject, "<< /Type /XObject /Subtype /Image /Width " + logo.width()
                    + " /Height " + logo.height()
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "
                    + logo.jpeg().length + " >>\nstream\n");
            imageObject.writeBytes(logo.jpeg());
            writeAscii(imageObject, "\nendstream");
            objects.add(imageObject.toByteArray());
        }

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        writeAscii(pdf, "%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            offsets.add(pdf.size());
            writeAscii(pdf, (i + 1) + " 0 obj\n");
            pdf.writeBytes(objects.get(i));
            writeAscii(pdf, "\nendobj\n");
        }
        int xref = pdf.size();
        writeAscii(pdf, "xref\n0 " + (objects.size() + 1) + "\n");
        writeAscii(pdf, "0000000000 65535 f \n");
        for (Integer offset : offsets) {
            writeAscii(pdf, String.format("%010d 00000 n \n", offset));
        }
        writeAscii(pdf, "trailer << /Size " + (objects.size() + 1) + " /Root 1 0 R >>\n");
        writeAscii(pdf, "startxref\n" + xref + "\n%%EOF");
        return pdf.toByteArray();
    }

    private byte[] ascii(String value) {
        return value.getBytes(StandardCharsets.US_ASCII);
    }

    private void writeAscii(ByteArrayOutputStream output, String value) {
        output.writeBytes(ascii(value));
    }

    private LogoImage logoImage(String dataUrl) {
        if (blank(dataUrl) || !dataUrl.startsWith("data:image/")) {
            return null;
        }
        int comma = dataUrl.indexOf(',');
        if (comma < 0) {
            return null;
        }
        try {
            byte[] raw = Base64.getDecoder().decode(dataUrl.substring(comma + 1));
            BufferedImage source = ImageIO.read(new java.io.ByteArrayInputStream(raw));
            if (source == null) {
                return null;
            }
            BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = rgb.createGraphics();
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
            graphics.drawImage(source, 0, 0, null);
            graphics.dispose();
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(rgb, "jpg", output);
            return new LogoImage(rgb.getWidth(), rgb.getHeight(), output.toByteArray());
        } catch (RuntimeException | java.io.IOException exception) {
            return null;
        }
    }

    private String escape(String value) {
        String cleaned = value == null ? "" : value.replace("\n", " ").replace("\r", " ");
        cleaned = cleaned.replaceAll("[^\\x20-\\x7E]", "?");
        return cleaned.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private List<String> wrap(String value, int limit, int maxLines) {
        String cleaned = value == null ? "" : value.trim();
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : cleaned.split("\\s+")) {
            if (current.length() + word.length() + 1 > limit && !current.isEmpty()) {
                lines.add(current.toString());
                current = new StringBuilder();
                if (lines.size() == maxLines) {
                    break;
                }
            }
            if (!current.isEmpty()) {
                current.append(' ');
            }
            current.append(word);
        }
        if (!current.isEmpty() && lines.size() < maxLines) {
            lines.add(current.toString());
        }
        return lines;
    }

    private String dateValue(Object value) {
        if (value instanceof java.time.LocalDate date) {
            return DATE_FORMAT.format(date);
        }
        return value == null ? "" : value.toString();
    }

    private String amount(BigDecimal value) {
        return value == null ? "0.00" : value.stripTrailingZeros().toPlainString();
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String logoInitials(String value) {
        String cleaned = blank(value) ? "IB" : value.trim();
        String[] parts = cleaned.split("\\s+");
        if (parts.length == 1) {
            return cleaned.substring(0, Math.min(2, cleaned.length())).toUpperCase(Locale.US);
        }
        return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase(Locale.US);
    }

    private final class Canvas {
        private final StringBuilder content = new StringBuilder();

        void text(int x, int y, int size, String font, String value, String color) {
            content.append(color).append(" rg BT /").append(font).append(' ').append(size).append(" Tf ")
                    .append(x).append(' ').append(y).append(" Td (").append(escape(value)).append(") Tj ET\n");
        }

        void fill(int x, int y, int width, int height, String color) {
            content.append("q ").append(color).append(" rg ")
                    .append(x).append(' ').append(y).append(' ').append(width).append(' ').append(height)
                    .append(" re f Q\n");
        }

        void stroke(int x, int y, int width, int height, String color) {
            content.append("q ").append(color).append(" RG ")
                    .append(x).append(' ').append(y).append(' ').append(width).append(' ').append(height)
                    .append(" re S Q\n");
        }

        void strokeLine(int x1, int y1, int x2, int y2, String color) {
            content.append("q ").append(color).append(" RG ")
                    .append(x1).append(' ').append(y1).append(" m ")
                    .append(x2).append(' ').append(y2).append(" l S Q\n");
        }

        void image(int x, int y, int width, int height) {
            content.append("q ")
                    .append(width).append(" 0 0 ").append(height).append(' ')
                    .append(x).append(' ').append(y)
                    .append(" cm /Im1 Do Q\n");
        }

        String commands() {
            return content.toString();
        }
    }

    private record LogoImage(int width, int height, byte[] jpeg) {
    }
}
