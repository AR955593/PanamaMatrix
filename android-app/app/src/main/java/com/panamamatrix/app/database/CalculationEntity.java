package com.panamamatrix.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "calculations")
public class CalculationEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String calculationType; // BLACK_SCHOLES, GREEKS, MONTE_CARLO

    @NonNull
    public String inputsJson;

    @NonNull
    public String outputsJson;

    @NonNull
    public String summaryText;

    public long executionTimeNanos;

    public long timestampEpochMs;

    @NonNull
    public String executionMode; // LOCAL or SERVER

    @NonNull
    public String ownerId; // GUEST or authenticated user email

    @NonNull
    public String currencyCode; // Original ISO 4217 denomination at calculation time

    public int precisionDecimals; // Analytical precision used when saved

    public CalculationEntity(
            @NonNull String calculationType,
            @NonNull String inputsJson,
            @NonNull String outputsJson,
            @NonNull String summaryText,
            long executionTimeNanos,
            long timestampEpochMs,
            @NonNull String executionMode,
            @NonNull String ownerId,
            @NonNull String currencyCode,
            int precisionDecimals) {
        this.calculationType = calculationType;
        this.inputsJson = inputsJson;
        this.outputsJson = outputsJson;
        this.summaryText = summaryText;
        this.executionTimeNanos = executionTimeNanos;
        this.timestampEpochMs = timestampEpochMs;
        this.executionMode = executionMode;
        this.ownerId = ownerId;
        this.currencyCode = currencyCode;
        this.precisionDecimals = precisionDecimals;
    }
}
