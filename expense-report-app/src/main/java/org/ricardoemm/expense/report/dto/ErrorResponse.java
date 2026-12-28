package org.ricardoemm.expense.report.dto;

import java.util.List;

public record ErrorResponse(String code, String message, String requestId, List<Detail> details) {
    public record Detail(String field, String error) {}
}
