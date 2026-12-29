package org.ricardoemm.expense.report.dto;

import java.math.BigDecimal;

public record CreateExpenseRequest(String date, String description, String category, BigDecimal amount) {
}
