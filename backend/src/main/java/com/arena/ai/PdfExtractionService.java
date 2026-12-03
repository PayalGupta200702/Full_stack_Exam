package com.arena.ai;

import com.arena.common.dto.PitchDTO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PdfExtractionService {

    private static final Logger log = LoggerFactory.getLogger(PdfExtractionService.class);

    private static final Pattern NAME = Pattern.compile(
            "(?im)^\\s*(?:company(?:\\s+name)?|startup|name)\\s*[:\\-]\\s*(.+)$");
    private static final Pattern ASK = Pattern.compile(
            "(?i)(?:ask(?:ing)?|raising|seeking|funding)\\D{0,25}?\\$?\\s*([\\d,]+(?:\\.\\d+)?)\\s*(k|m|million|thousand)?");
    private static final Pattern EQUITY = Pattern.compile(
            "(?i)(?:equity|stake)\\D{0,20}?(\\d+(?:\\.\\d+)?)\\s*%|(\\d+(?:\\.\\d+)?)\\s*%\\s*(?:equity|stake)");
    private static final Pattern REVENUE = Pattern.compile(
            "(?i)(?:annual revenue|revenue|arr)\\D{0,25}?\\$?\\s*([\\d,]+(?:\\.\\d+)?)\\s*(k|m|million|thousand)?");

    public PitchDTO extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return fallback();
        }
        try (PDDocument doc = Loader.loadPDF(file.getBytes())) {
            String text = new PDFTextStripper().getText(doc);
            if (text == null || text.isBlank()) {
                return fallback();
            }
            return parse(text);
        } catch (Exception e) {
            log.warn("PDF parsing failed, using fallback: {}", e.getMessage());
            return fallback();
        }
    }

    PitchDTO parse(String text) {
        String name = firstGroup(NAME, text);
        if (name == null) {
            name = text.lines().map(String::trim).filter(l -> !l.isEmpty()).findFirst().orElse("Untitled Startup");
        }
        if (name.length() > 60) {
            name = name.substring(0, 60).trim();
        }

        BigDecimal ask = amount(ASK, text, new BigDecimal("100000"));
        BigDecimal revenue = amount(REVENUE, text, BigDecimal.ZERO);

        BigDecimal equity = new BigDecimal("10");
        Matcher m = EQUITY.matcher(text);
        if (m.find()) {
            String g = m.group(1) != null ? m.group(1) : m.group(2);
            equity = new BigDecimal(g);
        }

        String summary = text.replaceAll("\\s+", " ").trim();
        if (summary.length() > 400) {
            summary = summary.substring(0, 400) + "...";
        }
        return new PitchDTO(null, name, ask.setScale(2, RoundingMode.HALF_UP),
                equity.setScale(2, RoundingMode.HALF_UP), revenue.setScale(2, RoundingMode.HALF_UP), summary);
    }

    public PitchDTO fallback() {
        return new PitchDTO(null, "Demo Startup", new BigDecimal("100000.00"), new BigDecimal("10.00"),
                new BigDecimal("250000.00"),
                "Demo pitch used because the PDF could not be read. Edit these fields before starting.");
    }

    private String firstGroup(Pattern p, String text) {
        Matcher m = p.matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }

    private BigDecimal amount(Pattern p, String text, BigDecimal def) {
        Matcher m = p.matcher(text);
        if (!m.find()) {
            return def;
        }
        try {
            BigDecimal v = new BigDecimal(m.group(1).replace(",", ""));
            String s = m.group(2) == null ? "" : m.group(2).toLowerCase();
            return switch (s) {
                case "k", "thousand" -> v.multiply(new BigDecimal("1000"));
                case "m", "million" -> v.multiply(new BigDecimal("1000000"));
                default -> v;
            };
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
