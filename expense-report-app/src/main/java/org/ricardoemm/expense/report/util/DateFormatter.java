package org.ricardoemm.expense.report.util;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public class DateFormatter {
    public static final DateTimeFormatter DATE = DateTimeFormatter
            .ofPattern("yyyy-MM--dd'T'HH:mm:ss.SSS'Z'")
            .withZone(ZoneOffset.UTC);
}
