package com.eventplanner.shared.util;

import com.eventplanner.shared.exception.BusinessValidationException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * UTF-8 CSV parser for bulk guest list imports ({@code name,phone,email,party_size}).
 * Enforces the PRD 2 MB and 1,000-row limits and validates each row cleanly.
 */
public final class CsvUtil {

    public static final long MAX_FILE_SIZE_BYTES = 2L * 1024L * 1024L;
    public static final int MAX_ROWS = 1000;
    private static final Pattern SIMPLE_EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");

    private CsvUtil() {
    }

    /**
     * Parsed valid guest row ready for persistence.
     *
     * @param rowNumber 1-based data row index
     * @param fullName  guest full name
     * @param phone     normalized {@code +255...} phone or {@code null}
     * @param email     validated email or {@code null}
     * @param partySize validated party size between 1 and 20
     */
    public record ParsedGuestRow(
            int rowNumber,
            String fullName,
            String phone,
            String email,
            int partySize
    ) {
    }

    /**
     * Row-level validation error reported during CSV parsing.
     *
     * @param row    1-based row number in the CSV file
     * @param reason human-readable validation failure reason
     */
    public record RowError(int row, String reason) {
    }

    /**
     * Aggregated result of parsing a guest CSV stream.
     *
     * @param validRows successfully parsed guest rows
     * @param errors    rejected rows with reasons
     */
    public record CsvParseResult(
            List<ParsedGuestRow> validRows,
            List<RowError> errors
    ) {
    }

    /**
     * Parses a UTF-8 CSV stream with header {@code name,phone,email,party_size}.
     *
     * @param inputStream CSV input stream
     * @param fileSize    size in bytes
     * @return parsed valid rows and row-level errors
     */
    public static CsvParseResult parseGuests(InputStream inputStream, long fileSize) {
        if (fileSize <= 0) {
            throw new BusinessValidationException("file", "CSV file is empty");
        }
        if (fileSize > MAX_FILE_SIZE_BYTES) {
            throw new BusinessValidationException("file", "CSV file must not exceed 2 MB");
        }

        List<ParsedGuestRow> validRows = new ArrayList<>();
        List<RowError> errors = new ArrayList<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setTrim(true)
                .setIgnoreEmptyLines(true)
                .build();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
             CSVParser parser = format.parse(reader)) {

            if (!parser.getHeaderMap().containsKey("name")) {
                throw new BusinessValidationException("file", "CSV header must contain 'name' column");
            }

            int rowCount = 0;
            for (CSVRecord record : parser) {
                rowCount++;
                if (rowCount > MAX_ROWS) {
                    throw new BusinessValidationException("file", "CSV cannot contain more than 1,000 guest rows");
                }
                int rowNum = (int) record.getRecordNumber();
                parseSingleRecord(record, rowNum, validRows, errors);
            }
        } catch (BusinessValidationException ex) {
            throw ex;
        } catch (IOException | IllegalArgumentException ex) {
            throw new BusinessValidationException("file", "Unable to parse CSV file: " + ex.getMessage());
        }

        return new CsvParseResult(validRows, errors);
    }

    private static void parseSingleRecord(
            CSVRecord record,
            int rowNum,
            List<ParsedGuestRow> validRows,
            List<RowError> errors
    ) {
        String name = getColumn(record, "name");
        if (name == null || name.isBlank()) {
            errors.add(new RowError(rowNum, "Guest name is required"));
            return;
        }
        if (name.length() > 120) {
            errors.add(new RowError(rowNum, "Guest name exceeds 120 characters"));
            return;
        }

        String rawPhone = getColumn(record, "phone");
        String normalizedPhone;
        try {
            normalizedPhone = PhoneUtil.normalizeNullable(rawPhone);
        } catch (BusinessValidationException ex) {
            errors.add(new RowError(rowNum, ex.getMessage()));
            return;
        }

        String email = getColumn(record, "email");
        if (email != null && !email.isBlank()) {
            email = email.trim();
            if (email.length() > 150 || !SIMPLE_EMAIL_PATTERN.matcher(email).matches()) {
                errors.add(new RowError(rowNum, "Invalid email address: " + email));
                return;
            }
        } else {
            email = null;
        }

        String rawPartySize = getColumn(record, "party_size");
        int partySize = 1;
        if (rawPartySize != null && !rawPartySize.isBlank()) {
            try {
                partySize = Integer.parseInt(rawPartySize.trim());
            } catch (NumberFormatException ex) {
                errors.add(new RowError(rowNum, "Invalid party_size: " + rawPartySize));
                return;
            }
            if (partySize < 1 || partySize > 20) {
                errors.add(new RowError(rowNum, "party_size must be between 1 and 20"));
                return;
            }
        }

        validRows.add(new ParsedGuestRow(rowNum, name.trim(), normalizedPhone, email, partySize));
    }

    private static String getColumn(CSVRecord record, String column) {
        return record.isMapped(column) ? record.get(column) : null;
    }
}
