package org.ricardoemm.expense.report.service;

import org.ricardoemm.expense.report.dto.CreateReportRequest;
import org.ricardoemm.expense.report.dto.ErrorResponse;
import org.ricardoemm.expense.report.dto.FileResponse;
import org.ricardoemm.expense.report.dto.UpdateReportRequest;
import org.ricardoemm.expense.report.exception.NotFoundException;
import org.ricardoemm.expense.report.exception.ValidationException;
import org.ricardoemm.expense.report.model.Report;
import org.ricardoemm.expense.report.model.ReportSummary;
import org.ricardoemm.expense.report.model.ReportWithExpenses;
import org.ricardoemm.expense.report.repository.ReportRepository;
import org.ricardoemm.expense.report.storage.FileStorage;
import org.ricardoemm.expense.report.util.Csv;
import org.ricardoemm.expense.report.util.DateFormatter;

import java.io.File;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReportService {

    private final ReportRepository repository;
    private final FileStorage storage;

    public ReportService(ReportRepository repository, FileStorage storage) {
        this.repository = repository;
        this.storage = storage;
    }

    public FileResponse generate(String reportId) {
        ReportWithExpenses data = repository.search(reportId)
                .orElseThrow(() -> new NotFoundException("report not found"));
        String key = FileStorage.keyFor(reportId);
        storage.upload(key, Csv.from(data.expenses()));
        repository.saveFileKey(reportId, key, data.report().updatedAt());
        return new FileResponse(reportId, key);
    }

    public Report create(CreateReportRequest request) {
        validate(request);
        String now = DateFormatter.DATE.format(Instant.now());
        Report report = new Report(
                UUID.randomUUID().toString(),
                request.title(),
                request.month(),
                BigDecimal.ZERO,
                0,
                null,
                now,
                now
        );
        repository.create(report);
        return report;
    }

    public ReportWithExpenses getById(String reportId) {
        return repository.search(reportId)
                .orElseThrow(() -> new NotFoundException("Report not found"));
    }

    public List<ReportSummary> listByMonth(String month) {
        if (month == null || !month.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new ValidationException(
                    List.of(new ErrorResponse.Detail("month", "must use the YYYY-MM format"))
            );
        }
        return repository.findByMonth(month);
    }

    public Report updateTitle(String reportId, UpdateReportRequest request) {
        String title = request.title();
        if (title == null || title.isBlank() || title.trim().length() > 100) {
            throw new ValidationException(
                    List.of(new ErrorResponse.Detail("title", "must be between 1 to 100 characters")));
        }
        return repository.update(reportId, title.trim());
    }

    public void delete(String reportId) {
        storage.delete(FileStorage.keyFor(reportId));
        repository.delete(reportId);
    }

    private void validate(CreateReportRequest request) {
        List<ErrorResponse.Detail> errorDetails = new ArrayList<>();
        String title = request.title();

        if (title == null || title.isBlank() || title.trim().length() > 100) {
            errorDetails.add(new ErrorResponse.Detail("title", "must be between 1 to 100 characters"));
        }
        if (request.month() == null || !request.month().matches("\\d{4}-(0[1-9]|1[0-2])")) {
            errorDetails.add(new ErrorResponse.Detail("momth", "must be in YYYY-MM format"));
        }
        if (!errorDetails.isEmpty()) {
            throw new ValidationException(errorDetails);
        }
    }
}
