package org.ricardoemm.expense.report.model;

import java.math.BigDecimal;

public record Expense(
        String expenseId,
        String date,
        String concept,
        String category,
        BigDecimal amount
) {}
