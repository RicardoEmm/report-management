package org.ricardoemm.expense.report.repository;

import org.ricardoemm.expense.report.dto.ErrorResponse;
import org.ricardoemm.expense.report.exception.ConflictException;
import org.ricardoemm.expense.report.exception.NotFoundException;
import org.ricardoemm.expense.report.exception.ValidationException;
import org.ricardoemm.expense.report.model.Expense;
import org.ricardoemm.expense.report.util.DateFormatter;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ExpenseRepository {

    private final DynamoDbClient client = DynamoDbClient.builder()
            .httpClientBuilder(UrlConnectionHttpClient.builder())
            .build();

    private final String TABLE_NAME = System.getenv("TABLE_NAME");

    public void create(String reportId, Expense e) {
        String month = e.date().substring(0, 7);
        String pk = "REPORT#" + reportId;

        Map<String, AttributeValue> item = Map.of(
                "PK", text(pk),
                "SK", text("EXPENSE#" + e.expenseId()),
                "entity", text("EXPENSE"),
                "expenseId", text(e.expenseId()),
                "date", text(e.date()),
                "description", text(e.description()),
                "category", text(e.category()),
                "amount", number(e.amount().toPlainString())
        );

        TransactWriteItem putExpense = TransactWriteItem.builder()
                .put(p -> p.tableName(TABLE_NAME).item(item))
                .build();

        TransactWriteItem updateReport = TransactWriteItem.builder()
                .update(u -> u.tableName(TABLE_NAME)
                        .key(Map.of("PK", text(pk), "SK", text("META")))
                        .updateExpression("SET updatedAt = :now "
                                + "ADD #total :amount, expenseNum :one, #version :one "
                                + "REMOVE fileKey")
                        .conditionExpression(
                                "attribute_exists(PK) AND #month = :month AND expenseNum < :max")
                        .expressionAttributeNames(Map.of(
                                "#total", "total",
                                "#month", "month",
                                "#version", "version"))
                        .expressionAttributeValues(Map.of(
                                ":now", text(Instant.now().truncatedTo(ChronoUnit.MILLIS).toString()),
                                ":amount", number(e.amount().toPlainString()),
                                ":one", number("1"),
                                ":month", text(month),
                                ":max", number("100")))
                        .returnValuesOnConditionCheckFailure(
                                ReturnValuesOnConditionCheckFailure.ALL_OLD))
                .build();
        try {
            client.transactWriteItems(t -> t.transactItems(putExpense, updateReport));
        } catch (TransactionCanceledException ex) {
            throw translate(ex.cancellationReasons().get(1), month);
        }
    }

    public Optional<BigDecimal> findAmount(String reportId, String expenseId) {
        var response = client.getItem(g -> g.tableName(TABLE_NAME)
                .key(expenseKey(reportId, expenseId))
                .consistentRead(true));

        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new BigDecimal(response.item().get("amount").n()));
    }

    public void update(String reportId, Expense e, BigDecimal oldAmount) {
        String month = e.date().substring(0, 7);
        String pk = "REPORT#" + reportId;

        Map<String, AttributeValue> item = new HashMap<>(expenseKey(reportId, e.expenseId()));
        item.put("entity", text("EXPENSE"));
        item.put("expenseId", text(e.expenseId()));
        item.put("date", text(e.date()));
        item.put("description", text(e.description()));
        item.put("category", text(e.category()));
        item.put("amount", number(e.amount().toPlainString()));

        TransactWriteItem putExpense = TransactWriteItem.builder()
                .put(p -> p.tableName(TABLE_NAME)
                        .item(item)
                        .conditionExpression("#amount = :old")
                        .expressionAttributeNames(Map.of("#amount", "amount"))
                        .expressionAttributeValues(Map.of(":old", number(oldAmount.toPlainString())))
                        .returnValuesOnConditionCheckFailure(
                                ReturnValuesOnConditionCheckFailure.ALL_OLD))
                .build();

        TransactWriteItem updateReport = TransactWriteItem.builder()
                .update(u -> u.tableName(TABLE_NAME)
                        .key(Map.of("PK", text(pk), "SK", text("META")))
                        .updateExpression("SET updatedAt = :now "
                                + "ADD #total :diff, #version :one REMOVE fileKey")
                        .conditionExpression("attribute_exists(PK) AND #month = :month")
                        .expressionAttributeNames(Map.of(
                                "#total", "total",
                                "#month", "month",
                                "#version", "version"))
                        .expressionAttributeValues(Map.of(
                                ":now", text(DateFormatter.DATE.format(Instant.now())),
                                ":diff", number(e.amount().subtract(oldAmount).toPlainString()),
                                ":one", number("1"),
                                ":month", text(month)))
                        .returnValuesOnConditionCheckFailure(
                                ReturnValuesOnConditionCheckFailure.ALL_OLD))
                .build();
        try {
            client.transactWriteItems(t -> t.transactItems(putExpense, updateReport));
        } catch (TransactionCanceledException ex) {
            throw translateUpdate(ex.cancellationReasons(), month);
        }
    }

    public void delete(String reportId, String expenseId, BigDecimal amount) {
        String pk = "REPORT#" + reportId;

        TransactWriteItem deleteExpense = TransactWriteItem.builder()
                .delete(d -> d.tableName(TABLE_NAME)
                        .key(expenseKey(reportId, expenseId))
                        .conditionExpression("#amount = :old")
                        .expressionAttributeNames(Map.of("#amount", "amount"))
                        .expressionAttributeValues(Map.of(
                                ":old", number(amount.toPlainString())
                        )))
                .build();

        TransactWriteItem updateReport = TransactWriteItem.builder()
                .update(u -> u.tableName(TABLE_NAME)
                        .key(Map.of("PK", text(pk), "SK", text("META")))
                        .updateExpression("SET updatedAt = :now "
                                + "ADD #total :diff, expenseNum :minusOne, #version :one "
                                + "REMOVE fileKey")
                        .conditionExpression("attribute_exists(PK)")
                        .expressionAttributeNames(Map.of(
                                "#total", "total",
                                "#version", "version"))
                        .expressionAttributeValues(Map.of(
                                ":now", text(DateFormatter.DATE.format(Instant.now())),
                                ":diff", number(amount.negate().toPlainString()),
                                ":minusOne", number("-1"),
                                ":one", number("1"))))
                .build();

        try {
            client.transactWriteItems(t -> t.transactItems(deleteExpense, updateReport));
        } catch (TransactionCanceledException ex) {
            throw new ConflictException("amount change, try again");
        }
    }

    private RuntimeException translate(CancellationReason reason, String month) {
        if (!"ConditionalCheckFailed".equals(reason.code())) {
            return new ConflictException("couldn't store, try again");
        }
        if (!reason.hasItem() || reason.item().isEmpty()) {
            return new ConflictException("the report not exists");
        }
        if (!reason.item().get("month").s().equals(month)) {
            return new ValidationException(
                    List.of(new ErrorResponse.Detail("date", "Must fall within the report month"))
            );
        }
        return new ConflictException("the report already have 100 expenses");
    }

    private RuntimeException translateUpdate(List<CancellationReason> reasons, String month) {
        CancellationReason report = reasons.get(1);
        if ("ConditionalCheckFailed".equals(report.code())) {
            if (!report.hasItem() || report.item().isEmpty()) {
                return new NotFoundException("report not exists");
            }
            if (!report.item().get("month").s().equals(month)) {
                return new ValidationException(
                        List.of(new ErrorResponse.Detail("date", "Must fall within the report month"))
                );
            }
        }
        return new ConflictException("the report already have 100 expenses");
    }

    private static Map<String, AttributeValue> expenseKey(String reportId, String expenseId) {
        return Map.of(
                "PK", text("REPORT#" + reportId),
                "SK", text("EXPENSE#" + expenseId)
        );
    }

    private static AttributeValue text(String value) {
        return AttributeValue.fromS(value);
    }

    private static AttributeValue number(String value) {
        return AttributeValue.fromN(value);
    }
}
