# Research on Java Off-Heap Memory

## 1. Introduction

Java memory management is the process of allocating, using and releasing memory while a Java application runs. Java uses different memory areas to store objects, method calls and other data.

Off-Heap Memory is memory allocated outside the JVM-managed Java Heap. It is useful when applications need to handle large amounts of data or manage memory directly.

## 2. JVM Memory

JVM (Java Virtual Machine) is responsible for executing Java programs and managing their memory.

Important memory areas include:

- Heap: Stores Java objects and arrays.
- Stack: Stores method calls, local variables and references used by each thread.
- Method Area: Stores class-related information and runtime constants.

## 3. Heap Memory

Heap memory is the main memory area where Java objects are created.

Features:
- Managed by the JVM.
- Garbage Collector automatically reclaims eligible objects.
- Easy to use.
- Suitable for normal Java applications.

## 4. Stack Memory

Stack memory is used during method execution.

Features:
- Each thread has its own stack.
- Stores method call information and local variables.
- Memory is automatically managed as methods enter and exit.

## 5. Garbage Collection

Garbage Collection (GC) is a process performed by the JVM to reclaim Heap memory occupied by objects that are no longer reachable.

Benefits:
- Reduces manual memory management.
- Helps prevent many memory leaks.
- Automatically reclaims eligible objects.

## 6. Off-Heap Memory

Off-Heap Memory is memory allocated outside the Java Heap. It is generally managed through native memory APIs rather than ordinary Java object allocation.

Features:
- Located outside the JVM-managed Heap.
- Can be useful for large data processing.
- Requires careful allocation and cleanup.
- Is not automatically reclaimed by ordinary Java object garbage collection.

## 7. Heap vs Off-Heap Memory

|             Heap Memory         |            Off-Heap Memory              |
|---                              |---                                      |
| Managed by JVM                  | Managed through native memory APIs      |
| Objects are garbage collected   | Requires explicit lifecycle management  |
| Easier to use                   | Requires more care                      |
| Suitable for general objects    | Useful for certain large-data workloads |

## 8. Advantages of Off-Heap Memory

1. Reduces pressure on the Java Heap.
2. Can help handle large data structures.
3. Provides more direct control over memory allocation.
4. Can be useful in performance-sensitive applications.

## 9. Disadvantages of Off-Heap Memory

1. Requires careful memory cleanup.
2. Incorrect handling can cause memory leaks.
3. Access and lifecycle management are more complex.
4. It is not automatically faster than Heap memory.

## 10. Java FFM API

Java provides the Foreign Function and Memory (FFM) API to work with native memory and interact with memory outside the Java Heap.

The FFM API provides a structured way to allocate, access and manage off-heap memory.

Important concepts:

- **MemorySegment:** Represents a specific region of memory.
- **Arena:** Controls the lifetime of allocated memory and manages its cleanup.
- **MemoryLayout:** Describes the structure and arrangement of memory.
- **ValueLayout:** Describes the representation of primitive values such as integers and long values.

**Java Version Used:**

Our project uses **JDK 26**, which supports the finalized Foreign Function and Memory API. Therefore, preview features and preview compiler options are not required to use this API.

## 11. Conclusion

Off-Heap Memory is useful when an application requires more control over memory management and aims to reduce pressure on the Java Heap.

In our **Off-Heap Quantitative Pricing Engine**, we use Java 26 and its Foreign Function and Memory (FFM) API to explore off-heap memory allocation, data handling, memory cleanup and performance evaluation.

The project helps us understand how native memory can be managed using concepts such as MemorySegment and Arena. Any performance improvement will be evaluated through practical testing rather than assumed.
