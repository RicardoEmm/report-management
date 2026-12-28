package org.ricardoemm.expense.report.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import org.ricardoemm.expense.report.dto.HealthResponse;
import org.ricardoemm.expense.report.util.DateFormatter;
import org.ricardoemm.expense.report.util.Http;

import java.time.Instant;
import java.util.List;

public class HealthHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
        try {
            return Http.json(200, new HealthResponse(
                    "ok",
                    "expense-report",
                    DateFormatter.DATE.format(Instant.now()))
            );
        } catch (Exception e) {
            context.getLogger().log("Unexpected error: " + e.getMessage());
            return Http.error(
                    500,
                    "INTERNAL_ERROR",
                    "intern error",
                    event.getRequestContext().getRequestId(),
                    List.of()
            );
        }
    }
}
