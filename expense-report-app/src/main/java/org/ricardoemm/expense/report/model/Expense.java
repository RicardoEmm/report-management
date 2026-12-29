package org.ricardoemm.expense.report.model;

import java.math.BigDecimal;

public record Expense(
        String expenseId,
        String date,
        String description,
        String category,
        BigDecimal amount
) {}
