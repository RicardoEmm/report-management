package org.ricardoemm.expense.report.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.ricardoemm.expense.report.dto.CreateExpenseRequest;
import org.ricardoemm.expense.report.dto.UpdateReportRequest;
import org.ricardoemm.expense.report.exception.ConflictException;
import org.ricardoemm.expense.report.exception.ValidationException;
import org.ricardoemm.expense.report.repository.ExpenseRepository;
import org.ricardoemm.expense.report.repository.ReportRepository;
import org.ricardoemm.expense.report.service.ExpenseService;
import org.ricardoemm.expense.report.service.ReportService;
import org.ricardoemm.expense.report.storage.FileStorage;
import org.ricardoemm.expense.report.util.Http;

import java.util.List;

public class UpdateReportHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final ReportService service = new ReportService(new ReportRepository(), new FileStorage());
    private static final int CODE_BAD_REQ = 400;
    private static final String INVALID_JSON = "INVALID_JSON";
    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
        String requestId = event.getRequestContext().getRequestId();
        try {
            String reportId = event.getPathParameters().get("id");
            if (event.getBody() == null || event.getBody().isBlank()) {
                return Http.error(CODE_BAD_REQ, INVALID_JSON, "body is required", requestId, List.of());
            }
            UpdateReportRequest req = Http.MAPPER.readValue(event.getBody(), UpdateReportRequest.class);
            if (req == null) {
                return Http.error(CODE_BAD_REQ, INVALID_JSON, "body is required", requestId, List.of());
            }
            return Http.json(200, service.updateTitle(reportId, req));
        } catch (JsonProcessingException e) {
            return Http.error(CODE_BAD_REQ, INVALID_JSON, "invalid JSON", requestId, List.of());
        } catch (ValidationException e) {
            return Http.error(CODE_BAD_REQ, "VALIDATION_ERROR", e.getMessage(), requestId, e.errorDetails());
        } catch (ConflictException e) {
            return Http.error(409, "CONFLICT", e.getMessage(), requestId, List.of());
        } catch (Exception e) {
            context.getLogger().log("Unexpected error: " + e.getMessage());
            return Http.error(500, "INTERNAL_ERROR", "internal error", requestId, List.of());
        }
    }
}
