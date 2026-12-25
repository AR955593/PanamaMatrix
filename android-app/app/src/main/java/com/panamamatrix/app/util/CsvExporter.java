package com.panamamatrix.app.util;

import com.panamamatrix.app.database.CalculationEntity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class CsvExporter {
    private CsvExporter() {}

    public static String toCsv(List<CalculationEntity> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("ID,Type,Mode,Currency,Precision,Timestamp,ExecutionTimeNs,Summary,Inputs,Outputs\n");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        for (CalculationEntity e : items) {
            sb.append(e.id).append(',')
                    .append(escape(e.calculationType)).append(',')
                    .append(escape(e.executionMode)).append(',')
                    .append(escape(e.currencyCode)).append(',')
                    .append(e.precisionDecimals).append(',')
                    .append(escape(sdf.format(new Date(e.timestampEpochMs)))).append(',')
                    .append(e.executionTimeNanos).append(',')
                    .append(escape(e.summaryText)).append(',')
                    .append(escape(e.inputsJson)).append(',')
                    .append(escape(e.outputsJson)).append('\n');
        }
        return sb.toString();
    }

    private static String escape(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
