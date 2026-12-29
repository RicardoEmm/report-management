package org.ricardoemm.expense.report.dto;

import org.ricardoemm.expense.report.model.Report;

import java.math.BigDecimal;

public record ReportResponse(
        String reportId,
        String title,
        String month,
        BigDecimal total,
        int expenseNum,
        boolean hasFile,
        String createdAt,
        String updatedAt
) {
    public static ReportResponse from(Report r) {
        return new ReportResponse(
                r.reportId(),
                r.title(),
                r.month(),
                r.total(),
                r.expenseNum(),
                r.keyFile() != null,
                r.createdAt(),
                r.updatedAt()
        );
    }
}
