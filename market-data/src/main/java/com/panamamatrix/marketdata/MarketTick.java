package com.panamamatrix.marketdata;

/**
 * Preallocated mutable LMAX Disruptor event representing a simulated market tick.
 */
public final class MarketTick {
    public int instrumentId;
    public long sequenceNumber;
    public long timestampNanos;
    public float stockPrice;
    public float volatility;
    public float interestRate;
    public boolean simulated = true;

    public void set(
            int instrumentId,
            long sequenceNumber,
            long timestampNanos,
            float stockPrice,
            float volatility,
            float interestRate) {
        this.instrumentId = instrumentId;
        this.sequenceNumber = sequenceNumber;
        this.timestampNanos = timestampNanos;
        this.stockPrice = stockPrice;
        this.volatility = volatility;
        this.interestRate = interestRate;
        this.simulated = true;
    }
}
