package org.ricardoemm.expense.report.exception;

import org.ricardoemm.expense.report.dto.ErrorResponse;

import java.util.List;

public class ValidationException extends RuntimeException {

    private final transient List<ErrorResponse.Detail> errorDetails;

    public ValidationException(List<ErrorResponse.Detail> errorDetails) {
        super("Invalid fields");
        this.errorDetails = errorDetails;
    }

    public List<ErrorResponse.Detail> errorDetails() {
        return errorDetails;
    }
}
