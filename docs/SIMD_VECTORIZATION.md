# SIMD Vectorization (`jdk.incubator.vector`)

## Implementation
`SimdMathEngine`, `VectorBlackScholesEngine`, `VectorGreeksEngine`, and `VectorMonteCarloEngine` use `FloatVector.SPECIES_256` (8 x 32-bit floats per vector) and `DoubleVector.SPECIES_256` (4 x 64-bit doubles per vector).

## Vectorized Operations
- Arithmetic: `add`, `sub`, `mul`, `div`, `neg`, `abs`, `max`
- Transcendental: `VectorOperators.SQRT`, `VectorOperators.LOG`, `VectorOperators.EXP`
- Branchless Control Flow: `VectorMask` (`compare(VectorOperators.EQ, 1)` + `blend`) for Call vs Put selection and normal CDF sign handling
- Direct Off-Heap Loads/Stores: `FloatVector.fromMemorySegment(...)` and `intoMemorySegment(...)` using `ByteOrder.nativeOrder()`
- Tail Handling: `F256.loopBound(n)` processes full 8-lane chunks, followed by a scalar tail loop for `n % 8` elements.

## Important Caveat
Selecting `FloatVector.SPECIES_256` defines the **software vector shape**. Actual hardware AVX2 instruction emission depends on the C2 JIT compiler and CPU capabilities.
