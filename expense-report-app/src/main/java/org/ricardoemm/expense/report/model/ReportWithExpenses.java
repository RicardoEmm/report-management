package org.ricardoemm.expense.report.model;

import java.util.List;

public record ReportWithExpenses(Report report, List<Expense> expenses) {
}
