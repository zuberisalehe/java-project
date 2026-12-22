package com.eventplanner.shared.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Pure {@link BigDecimal} monetary utility functions for budget calculations and formatting.
 * Floating-point types ({@code float}/{@code double}) are strictly prohibited.
 */
public final class MoneyUtil {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private MoneyUtil() {
    }

    /**
     * Immutable result of a budget calculation.
     *
     * @param totalBudget total configured budget
     * @param totalSpent  total sum of expenses
     * @param remaining   {@code totalBudget - totalSpent}
     * @param percentUsed percentage used rounded to 2 decimal places ({@code HALF_UP})
     * @param overBudget  true when {@code totalSpent > totalBudget}
     */
    public record BudgetCalculation(
            BigDecimal totalBudget,
            BigDecimal totalSpent,
            BigDecimal remaining,
            BigDecimal percentUsed,
            boolean overBudget
    ) {
    }

    /**
     * Normalizes a nullable monetary value to scale 2 with {@link RoundingMode#HALF_UP}.
     *
     * @param amount nullable monetary input
     * @return scaled non-null {@link BigDecimal}
     */
    public static BigDecimal normalize(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        }
        return amount.setScale(SCALE, ROUNDING);
    }

    /**
     * Computes total spent, remaining budget, percentage used, and over-budget flag.
     * Per PRD rule BUD-02: if {@code totalBudget == 0} and {@code totalSpent > 0},
     * {@code percentUsed = 100.00} and {@code overBudget = true}.
     *
     * @param totalBudget total event budget
     * @param totalSpent  accumulated expense amount
     * @return calculated {@link BudgetCalculation}
     */
    public static BudgetCalculation summarize(BigDecimal totalBudget, BigDecimal totalSpent) {
        BigDecimal safeBudget = normalize(totalBudget);
        BigDecimal safeSpent = normalize(totalSpent);
        BigDecimal remaining = safeBudget.subtract(safeSpent).setScale(SCALE, ROUNDING);

        BigDecimal percent;
        if (safeBudget.signum() == 0) {
            percent = safeSpent.signum() > 0
                    ? ONE_HUNDRED.setScale(SCALE, ROUNDING)
                    : BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        } else {
            percent = safeSpent.multiply(ONE_HUNDRED)
                    .divide(safeBudget, SCALE, ROUNDING);
        }

        boolean overBudget = safeSpent.compareTo(safeBudget) > 0;
        return new BudgetCalculation(safeBudget, safeSpent, remaining, percent, overBudget);
    }

    /**
     * Computes the percentage share of a category relative to total spent.
     *
     * @param categoryTotal category spend
     * @param totalSpent    total spend across all categories
     * @return percentage rounded to 2 decimal places ({@code HALF_UP}), or {@code 0.00} if totalSpent is zero
     */
    public static BigDecimal categoryPercent(BigDecimal categoryTotal, BigDecimal totalSpent) {
        BigDecimal safeCategory = normalize(categoryTotal);
        BigDecimal safeTotal = normalize(totalSpent);
        if (safeTotal.signum() <= 0) {
            return BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        }
        return safeCategory.multiply(ONE_HUNDRED).divide(safeTotal, SCALE, ROUNDING);
    }

    /**
     * Formats a monetary amount in Tanzanian Shillings for UI and report messages.
     *
     * @param amount amount to format
     * @return formatted string such as {@code TZS 1,500,000.00}
     */
    public static String formatTzs(BigDecimal amount) {
        BigDecimal normalized = normalize(amount);
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return "TZS " + nf.format(normalized);
    }
}
