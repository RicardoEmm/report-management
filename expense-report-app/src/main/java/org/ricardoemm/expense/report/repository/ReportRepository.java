package org.ricardoemm.expense.report.repository;

import org.ricardoemm.expense.report.exception.ConflictException;
import org.ricardoemm.expense.report.exception.NotFoundException;
import org.ricardoemm.expense.report.model.Expense;
import org.ricardoemm.expense.report.model.Report;
import org.ricardoemm.expense.report.model.ReportSummary;
import org.ricardoemm.expense.report.model.ReportWithExpenses;
import org.ricardoemm.expense.report.util.DateFormatter;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

import java.math.BigDecimal;
import java.time.Instant;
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

    public Optional<Report> findReport(String reportId) {
        var response = client.getItem(g -> g.tableName(TABLE_NAME)
                .key(Map.of("PK", text("REPORT#" + reportId), "SK", text("META")))
                .consistentRead(true));
        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(toReport(response.item()));
    }

    public Report update(String reportId, String title) {
        try {
            var response = client.updateItem(u -> u.tableName(TABLE_NAME)
                    .key(Map.of("PK", text("REPORT#" + reportId), "SK", text("META")))
                    .updateExpression("SET title = :title, updatedAt = :now ADD #version :one")
                    .conditionExpression("attribute_exists(PK)")
                    .expressionAttributeNames(Map.of("#version", "version"))
                    .expressionAttributeValues(Map.of(
                            ":title", text(title),
                            ":now", text(DateFormatter.DATE.format(Instant.now())),
                            ":one", number("1")))
                    .returnValues(ReturnValue.ALL_NEW));
            return toReport(response.attributes());
        } catch (ConditionalCheckFailedException e) {
            throw new NotFoundException("report not found");
        }
    }

    public void delete(String reportId) {
        String pk = "REPORT#" + reportId;

        try {
            client.deleteItem(d -> d.tableName(TABLE_NAME)
                    .key(Map.of("PK", text(pk), "SK", text("META")))
                    .conditionExpression("attribute_exists(PK)"));
        } catch (ConditionalCheckFailedException e) {
            throw new NotFoundException("report not found");
        }

        List<WriteRequest> deletes = client.queryPaginator(q -> q.tableName(TABLE_NAME)
                .keyConditionExpression("PK = :pk")
                .expressionAttributeValues(Map.of(":pk", text(pk)))
                .projectionExpression("PK, SK")
                .consistentRead(true))
                .items()
                .stream()
                .map(key -> WriteRequest.builder()
                        .deleteRequest(r -> r.key(key))
                        .build())
                .toList();

        for (int i = 0; i < deletes.size(); i+= 25) {
            deleteBatch(deletes.subList(i, Math.min(i + 25, deletes.size())));
        }
    }

    private void deleteBatch(List<WriteRequest> batch) {
        List<WriteRequest> pending = batch;

        for (int attempt = 1; attempt <= 5; attempt++) {
            var requests = Map.of(TABLE_NAME, pending);
            pending = client.batchWriteItem(b -> b.requestItems(requests))
                    .unprocessedItems()
                    .getOrDefault(TABLE_NAME, List.of());
            if (pending.isEmpty()) {
                return;
            }
            try {
                Thread.sleep(100L * attempt);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new IllegalStateException("cannot delete all expenses");
    }

    public void saveFileKey(String reportId, String fileKey, String readUpdatedAt) {
        try {
            client.updateItem(u -> u.tableName(TABLE_NAME)
                     .key(Map.of("PK", text("REPORT#" + reportId), "SK", text("META")))
                    .updateExpression("SET fileKey = :key")
                    .conditionExpression("updatedAt = :read")
                    .expressionAttributeValues(Map.of(
                            ":key", text(fileKey),
                            ":read", text(readUpdatedAt))));
        } catch (ConditionalCheckFailedException e) {
            throw new ConflictException("report change, generate the file again");
        }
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
