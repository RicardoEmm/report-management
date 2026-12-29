package org.ricardoemm.expense.report.dto;

import org.ricardoemm.expense.report.model.ReportSummary;

import java.util.List;

public record ListReportsResponse(List<ReportSummary> items) {
}
