package com.eventplanner.guest.dto;

import java.util.List;

/**
 * Summary of a bulk CSV guest import operation.
 *
 * @param imported count of guests saved
 * @param skipped  count of rows rejected or skipped due to duplicate phone
 * @param errors   per-row rejection details
 */
public record CsvImportResultResponse(
        int imported,
        int skipped,
        List<CsvImportError> errors
) {
}
