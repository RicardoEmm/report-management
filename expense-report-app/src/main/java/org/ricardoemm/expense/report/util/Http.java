package org.ricardoemm.expense.report.util;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.ricardoemm.expense.report.dto.ErrorResponse;

import java.util.List;
import java.util.Map;

public class Http {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private Http() {}

    public static APIGatewayV2HTTPResponse json(int status, Object body) {
        try {
            return APIGatewayV2HTTPResponse.builder()
                    .withStatusCode(status)
                    .withHeaders(Map.of("Content-Type", "application/json"))
                    .withBody(MAPPER.writeValueAsString(body))
                    .build();
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("couldn't generate JSON");
        }
    }

    public static APIGatewayV2HTTPResponse error(
            int status,
            String code,
            String message,
            String requestId,
            List<ErrorResponse.Detail> details
    ) {
        return json(status, new ErrorResponse(code, message, requestId, details));
    }
}
