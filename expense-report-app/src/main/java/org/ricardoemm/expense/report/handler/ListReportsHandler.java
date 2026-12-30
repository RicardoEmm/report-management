package org.ricardoemm.expense.report.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.ricardoemm.expense.report.dto.ListReportsResponse;
import org.ricardoemm.expense.report.exception.ValidationException;
import org.ricardoemm.expense.report.repository.ReportRepository;
import org.ricardoemm.expense.report.service.ReportService;
import org.ricardoemm.expense.report.storage.FileStorage;
import org.ricardoemm.expense.report.util.Http;

import java.util.List;
import java.util.Map;

public class ListReportsHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final ReportService service = new ReportService(new ReportRepository(), new FileStorage());
    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
        String requestId = event.getRequestContext().getRequestId();
        try {
            Map<String, String> params = event.getQueryStringParameters();
            String month = params == null ? null : params.get("month");
            return Http.json(200, new ListReportsResponse(service.listByMonth(month)));
        } catch (ValidationException e) {
            return Http.error(400, "VALIDATION_ERROR", e.getMessage(), requestId, e.errorDetails());
        } catch (Exception e) {
            context.getLogger().log("Unexpected error: " + e);
            return Http.error(500, "INTERNAL_ERROR", "internal error", requestId, List.of());
        }
    }
}
