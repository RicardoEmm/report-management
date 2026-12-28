package org.ricardoemm.expense.report.dto;

public record HealthResponse(
        String status,
        String service,
        String timestamp
) {}
