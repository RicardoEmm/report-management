package org.ricardoemm.expense.report.model;

import java.math.BigDecimal;
import java.util.List;

public record ReportDetailResponse(
        String reportId,
        String title,
        String month,
        BigDecimal total,
        int expenseNum,
        boolean hasFile,
        String createdAt,
        String updatedAt,
        List<Expense> expenses
) {
    public static ReportDetailResponse from(ReportWithExpenses data) {
        Report r = data.report();
        return new ReportDetailResponse(
                r.reportId(),
                r.title(),
                r.month(),
                r.total(),
                r.expenseNum(),
                r.keyFile() != null,
                r.createdAt(),
                r.updatedAt(),
                data.expenses()
        );
    }
}
