package org.ricardoemm.expense.report.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.ricardoemm.expense.report.exception.NotFoundException;
import org.ricardoemm.expense.report.repository.ReportRepository;
import org.ricardoemm.expense.report.service.ReportService;
import org.ricardoemm.expense.report.storage.FileStorage;
import org.ricardoemm.expense.report.util.Http;

import java.util.List;

public class DeleteReportHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final ReportService service = new ReportService(new ReportRepository());
    private final FileStorage storage = new FileStorage();

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
        String requestId = event.getRequestContext().getRequestId();
        try {
            String id = event.getPathParameters().get("id");
            service.delete(id);
            storage.delete(FileStorage.keyFor(id));
            return APIGatewayV2HTTPResponse.builder().withStatusCode(204).build();
        } catch (NotFoundException e) {
            return Http.error(404, "NOT_FOUND", e.getMessage(), requestId, List.of());
        } catch (Exception e) {
            context.getLogger().log("Unexpected error: " + e.getMessage());
            return Http.error(500, "INTERNAL_ERROR", "internal error", requestId, List.of());
        }
    }
}
