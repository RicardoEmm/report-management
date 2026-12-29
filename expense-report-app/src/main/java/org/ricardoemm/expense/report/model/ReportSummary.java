package org.ricardoemm.expense.report.model;

import java.math.BigDecimal;

public record ReportSummary(
        String reportId,
        String title,
        String month,
        BigDecimal total,
        int expenseNum,
        boolean hasFile,
        String createdAt
) {
}
