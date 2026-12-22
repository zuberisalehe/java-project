package com.eventplanner.guest.dto;

import java.util.List;

/**
 * Row-level rejection entry returned after bulk CSV guest import.
 *
 * @param row    1-based data row index in the CSV
 * @param reason rejection explanation
 */
public record CsvImportError(int row, String reason) {
}
