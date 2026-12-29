package org.ricardoemm.expense.report.repository;

import org.ricardoemm.expense.report.model.Report;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.HashMap;
import java.util.Map;

public class ReportRepository {

    private final DynamoDbClient client = DynamoDbClient.builder()
            .httpClientBuilder(UrlConnectionHttpClient.builder())
            .build();
    private final String TABLE_NAME = System.getenv("TABLE_NAME");

    public void create(Report r) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("PK", text("REPORT#" + r.reportId()));
        item.put("SK", text("META"));
        item.put("GSI1PK", text("MONTH#" + r.month()));
        item.put("GSI1SK", text(r.createdAt() + "#" + r.reportId()));
        item.put("entity", text("REPORT"));
        item.put("reportId", text(r.reportId()));
        item.put("title", text(r.title()));
        item.put("month", text(r.month()));
        item.put("total", number(r.total().toPlainString()));
        item.put("expenseNum", number(String.valueOf(r.expenseNum())));
        item.put("version", number("1"));
        item.put("createdAt", text(r.createdAt()));
        item.put("updatedAt", text(r.updatedAt()));

        client.putItem(p -> p.tableName(TABLE_NAME)
                .item(item)
                .conditionExpression("attribute_not_exists(PK)")
        );
    }

    private AttributeValue text(String value) {
        return AttributeValue.fromS(value);
    }

    private AttributeValue number(String value) {
        return AttributeValue.fromN(value);
    }
}
