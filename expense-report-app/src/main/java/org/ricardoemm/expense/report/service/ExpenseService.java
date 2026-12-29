package org.ricardoemm.expense.report.service;

import org.ricardoemm.expense.report.dto.CreateExpenseRequest;
import org.ricardoemm.expense.report.dto.ErrorResponse;
import org.ricardoemm.expense.report.exception.NotFoundException;
import org.ricardoemm.expense.report.exception.ValidationException;
import org.ricardoemm.expense.report.model.Expense;
import org.ricardoemm.expense.report.repository.ExpenseRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ExpenseService {

    private static final Set<String> CATEGORIES = Set.of("transport", "food", "lodging", "other");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");
    private final ExpenseRepository repository;

    public ExpenseService(ExpenseRepository repository) {
        this.repository = repository;
    }

    public Expense create(String reportId, CreateExpenseRequest request) {
        validate(request);
        Expense expense = new Expense(
                UUID.randomUUID().toString(),
                request.date(),
                request.description().trim(),
                request.category(),
                request.amount()
        );
        repository.create(reportId, expense);
        return expense;
    }

    public Expense update(String reportId, String expenseId, CreateExpenseRequest request) {
        validate(request);
        BigDecimal oldAmount = repository.findAmount(reportId, expenseId)
                .orElseThrow(() -> new NotFoundException("expense not found"));
        Expense expense = new Expense(
                expenseId,
                request.date(),
                request.description().trim(),
                request.category(),
                request.amount()
        );
        repository.update(reportId, expense, oldAmount);
        return expense;
    }

    public void delete(String reportId, String expenseId) {
        BigDecimal amount = repository.findAmount(reportId, expenseId)
                .orElseThrow(() -> new NotFoundException("expense not found"));
        repository.delete(reportId, expenseId, amount);
    }

    private void validate(CreateExpenseRequest r) {
        List<ErrorResponse.Detail> errorDetails = new ArrayList<>();
        if (!isDate(r.date())) {
            errorDetails.add(new ErrorResponse.Detail("date", "must use YYYY-MM-DD format"));
        }
        if (r.description() == null || r.description().isBlank() || r.description().trim().length() > 200) {
            errorDetails.add(new ErrorResponse.Detail("description", "Must be between 1 and 200 characters"));
        }
        if (r.category() == null || !CATEGORIES.contains(r.category())) {
            errorDetails.add(new ErrorResponse.Detail("category", "use transport, food, lodging or other"));
        }
        if (r.amount() == null || r.amount().signum() <= 0 || r.amount().compareTo(MAX_AMOUNT) > 0
                || r.amount().stripTrailingZeros().scale() > 2) {
            errorDetails.add(
                    new ErrorResponse.Detail("amount", "Must be greater than 0, with a maximum of 2 decimal places")
            );
        }
        if (!errorDetails.isEmpty()) {
            throw new ValidationException(errorDetails);
        }
    }

    private boolean isDate(String value) {
        if (value == null || !value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }
        try {
            LocalDate.parse(value);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
