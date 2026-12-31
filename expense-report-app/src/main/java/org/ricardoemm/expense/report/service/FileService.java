package org.ricardoemm.expense.report.service;

import org.ricardoemm.expense.report.dto.DownloadUrlResponse;
import org.ricardoemm.expense.report.dto.FileResponse;
import org.ricardoemm.expense.report.exception.NotFoundException;
import org.ricardoemm.expense.report.model.Report;
import org.ricardoemm.expense.report.model.ReportWithExpenses;
import org.ricardoemm.expense.report.repository.ReportRepository;
import org.ricardoemm.expense.report.storage.FileStorage;
import org.ricardoemm.expense.report.util.Csv;

import java.time.Duration;

public class FileService {

    private final FileStorage storage;
    private final ReportRepository repository;

    public FileService(FileStorage storage, ReportRepository repository) {
        this.storage = storage;
        this.repository = repository;
    }

    public FileResponse generate(String reportId) {
        ReportWithExpenses data = repository.search(reportId)
                .orElseThrow(() -> new NotFoundException("report not found"));
        String key = FileStorage.keyFor(reportId);
        storage.upload(key, Csv.from(data.expenses()));
        repository.saveFileKey(reportId, key, data.report().updatedAt());
        return new FileResponse(reportId, key);
    }

    public DownloadUrlResponse downloadUrl(String reportId) {
        Report report = repository.findReport(reportId)
                .orElseThrow(() -> new NotFoundException("report not found"));

        if (report == null) {
            throw new NotFoundException("first generate the report file");
        }
        Duration duration = Duration.ofMinutes(5);
        return new DownloadUrlResponse(storage.downloadUrl(report.keyFile(), duration), duration.toSeconds());
    }
}
