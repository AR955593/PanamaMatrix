# Memory Cleanup and Testing Report

## 1. Objective

The objective of this testing is to verify Java Off-Heap Memory allocation, data handling, memory cleanup, and access restrictions after cleanup. It also includes a basic performance comparison between Heap and Off-Heap memory.

## 2. Testing Environment

- **Programming Language:** Java
- **Java Version:** JDK 26
- **IDE:** Eclipse
- **API:** Foreign Function and Memory (FFM) API
- **Memory Management:** Arena and MemorySegment
- **Benchmarking Method:** System.nanoTime()

## 3. Test Cases

| Test ID |              Description             |         Expected Result               |
|---      |---                                   |---                                    |
| TC01    | Allocate off-heap memory             | Allocation successful                 |
| TC02    | Write integer values                 | Values stored successfully            |
| TC03    | Read stored values                   | Correct values retrieved              |
| TC04    | Allocate and clean memory repeatedly | All cycles complete successfully      |
| TC05    | Check memory before cleanup          | Memory alive is true                  |
| TC06    | Check memory after cleanup           | Memory alive is false                 |
| TC07    | Access memory after cleanup          | IllegalStateException prevents access |

## 4. Observations

1. Off-heap memory was allocated successfully using the Java FFM API.
2. Integer values were written and retrieved correctly.
3. Repeated memory allocation and cleanup operations completed successfully.
4. Closing the Arena released the allocated memory.
5. Memory access after cleanup was prevented by an IllegalStateException.
6. The cleanup tests completed successfully, confirming the expected memory lifecycle behaviour.

## 5. Performance Evaluation

A basic Heap-versus-Off-Heap performance experiment was conducted using 100,000 integers.

The experiment included five warm-up rounds and ten measured rounds. Execution time was measured using `System.nanoTime()`.

### Benchmark Results

|   Memory Type   | Average Execution Time |
|---              |---                     |
| Heap Memory     |        0.387 ms        |
| Off-Heap Memory |        0.059 ms        |

**Observations:**

1. The Off-Heap implementation recorded a lower average execution time in this particular experiment.
2. The measured results are specific to the prototype and testing environment.
3. This basic experiment is not a formal benchmark and does not establish that Off-Heap memory is always faster than Heap memory.
4. A more reliable comparison would require controlled testing with identical workloads, multiple independent runs and a benchmarking framework such as JMH.

## 6. Final Conclusion

The prototype successfully demonstrated off-heap memory allocation, data writing, reading and cleanup using Java's Foreign Function and Memory (FFM) API. The cleanup tests verified that allocated memory was released when the Arena was closed and that further access to released memory was prevented.

A basic performance experiment also compared Heap and Off-Heap memory using 100,000 integers. The Off-Heap implementation showed a lower measured average execution time in this particular experiment. However, further controlled benchmarking is required before making general performance claims.

Overall, the implementation and testing successfully demonstrate the basic concepts of Java Off-Heap Memory Management, memory lifecycle control and performance evaluation.