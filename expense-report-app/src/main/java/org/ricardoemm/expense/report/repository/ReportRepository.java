package org.ricardoemm.expense.report.repository;

import org.ricardoemm.expense.report.model.Expense;
import org.ricardoemm.expense.report.model.Report;
import org.ricardoemm.expense.report.model.ReportSummary;
import org.ricardoemm.expense.report.model.ReportWithExpenses;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.math.BigDecimal;
import java.util.*;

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

    public Optional<ReportWithExpenses> search(String reportId) {
        Report report = null;
        List<Expense> expenses = new ArrayList<>();

        var items = client.queryPaginator(q -> q.tableName(TABLE_NAME)
                .keyConditionExpression("PK = :pk")
                .expressionAttributeValues(Map.of(":pk", text("REPORT#" + reportId)))
                .consistentRead(true))
                .items();

        for (Map<String, AttributeValue> item : items) {
            if (item.get("SK").s().equals("META")) {
                report = toReport(item);
            } else {
                expenses.add(toExpense(item));
            }
        }
        if (report == null) {
            return Optional.empty();
        }
        expenses.sort(Comparator.comparing(Expense::date));
        return Optional.of(new ReportWithExpenses(report, expenses));
    }

    public List<ReportSummary> findByMonth(String month) {
        return client.queryPaginator(q -> q.tableName(TABLE_NAME)
                .indexName("GSI1")
                .keyConditionExpression("GSI1PK = :pk")
                .expressionAttributeValues(Map.of(":pk", text("MONTH#" + month)))
                .scanIndexForward(false))
                .items()
                .stream()
                .map(ReportRepository::toSummary)
                .toList();
    }

    private AttributeValue text(String value) {
        return AttributeValue.fromS(value);
    }

    private AttributeValue number(String value) {
        return AttributeValue.fromN(value);
    }

    private static Report toReport(Map<String, AttributeValue> i) {
        String fileKey = i.containsKey("fileKey") ? i.get("fileKey").s() : null;
        return new Report(
                i.get("reportId").s(),
                i.get("title").s(),
                i.get("month").s(),
                new BigDecimal(i.get("total").n()),
                Integer.parseInt(i.get("expenseNum").n()),
                fileKey,
                i.get("createdAt").s(),
                i.get("updatedAt").s()
        );
    }

    private static Expense toExpense(Map<String, AttributeValue> i) {
        return new Expense(
                i.get("expenseId").s(),
                i.get("date").s(),
                i.get("description").s(),
                i.get("category").s(),
                new BigDecimal(i.get("amount").n())

        );
    }

    private static ReportSummary toSummary(Map<String, AttributeValue> i) {
        return new ReportSummary(
                i.get("reportId").s(),
                i.get("title").s(),
                i.get("month").s(),
                new BigDecimal(i.get("total").n()),
                Integer.parseInt(i.get("expenseNum").n()),
                i.containsKey("fileKey"),
                i.get("createdAt").s()
        );
    }
}
