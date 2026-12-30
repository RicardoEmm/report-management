package org.ricardoemm.expense.report.util;

import org.ricardoemm.expense.report.model.Expense;

import java.util.List;

public class Csv {
    private Csv() {}

    public static String from(List<Expense> expenses) {
        StringBuilder csv = new StringBuilder("\uFEFFdate,description,category,amount\r\n");

        for (Expense e : expenses) {
            csv.append(e.date()).append(',')
                    .append(escape(e.description())).append(',')
                    .append(e.category()).append(',')
                    .append(e.amount().toPlainString()).append("\r\n");
        }
        return csv.toString();
    }

    private static String escape(String value) {
        if (value.matches("(?s)^[=+\\-@].*")) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
