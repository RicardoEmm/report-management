package org.ricardoemm.expense.report.repository;

import org.ricardoemm.expense.report.dto.ErrorResponse;
import org.ricardoemm.expense.report.exception.ConflictException;
import org.ricardoemm.expense.report.exception.ValidationException;
import org.ricardoemm.expense.report.model.Expense;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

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

    private static AttributeValue text(String value) {
        return AttributeValue.fromS(value);
    }

    private static AttributeValue number(String value) {
        return AttributeValue.fromN(value);
    }
}
