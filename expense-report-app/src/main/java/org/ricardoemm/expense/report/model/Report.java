package org.ricardoemm.expense.report.model;

import java.math.BigDecimal;

public record Report(
        String reportId,
        String title,
        String month,
        BigDecimal total,
        int expenseNum,
        String keyFile,
        String createdAt,
        String updatedAt
) {}
