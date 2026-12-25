package com.panamamatrix.hpc.memory;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * Contiguous off-heap 2D matrix backed by a 64-byte aligned Panama MemorySegment.
 */
public final class FinancialMatrix implements AutoCloseable {

    private final int rows;
    private final int cols;
    private final OffHeapMemoryManager memory;

    public FinancialMatrix(int rows, int cols, boolean shared) {
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("Matrix dimensions must be positive.");
        }
        this.rows = rows;
        this.cols = cols;
        long totalElements = Math.multiplyExact((long) rows, (long) cols);
        long totalBytes = Math.multiplyExact(totalElements, (long) Double.BYTES);
        this.memory = shared
                ? OffHeapMemoryManager.allocateShared(totalBytes)
                : OffHeapMemoryManager.allocateConfined(totalBytes);
    }

    public int rows() { return rows; }
    public int cols() { return cols; }
    public MemorySegment segment() { return memory.segment(); }

    public void set(int row, int col, double value) {
        long idx = index(row, col);
        memory.setDouble(idx, value);
    }

    public double get(int row, int col) {
        long idx = index(row, col);
        return memory.getDouble(idx);
    }

    public void setFloat(int row, int col, float value) {
        long idx = index(row, col);
        long offset = Math.multiplyExact(idx, (long) Float.BYTES);
        memory.segment().set(ValueLayout.JAVA_FLOAT, offset, value);
    }

    private long index(int row, int col) {
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            throw new IndexOutOfBoundsException("Index (" + row + "," + col + ") out of bounds for " + rows + "x" + cols);
        }
        return Math.multiplyExact((long) row, (long) cols) + col;
    }

    @Override
    public void close() {
        memory.close();
    }
}
