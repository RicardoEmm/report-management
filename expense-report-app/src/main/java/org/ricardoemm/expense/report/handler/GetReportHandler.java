package org.ricardoemm.expense.report.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.ricardoemm.expense.report.exception.NotFoundException;
import org.ricardoemm.expense.report.model.ReportDetailResponse;
import org.ricardoemm.expense.report.repository.ReportRepository;
import org.ricardoemm.expense.report.service.ReportService;
import org.ricardoemm.expense.report.storage.FileStorage;
import org.ricardoemm.expense.report.util.Http;

import java.util.List;

public class GetReportHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final ReportService service = new ReportService(new ReportRepository(), new FileStorage());

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
        String requestId = event.getRequestContext().getRequestId();
        try {
            String id = event.getPathParameters().get("id");
            return Http.json(200, ReportDetailResponse.from(service.getById(id)));
        } catch (NotFoundException e) {
            return Http.error(400, "NOT_FOUND", e.getMessage(), requestId, List.of());
        } catch (Exception e) {
            context.getLogger().log("Unexpected error: " + e.getMessage());
            return Http.error(500, "INTERNAL_ERROR", "internal error", requestId, List.of());
        }
    }
}
