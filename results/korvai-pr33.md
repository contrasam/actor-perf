# Results of 2026-12-28 17:21 UTC

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, JDK 25.0.5.1. cajun ac25cf5f3c, korvai 6d7e2323ff, graalvm GraalVM Runtime Environment Oracle GraalVM 25.0.4+7.1 (build 25.0.4+7-LTS-jvmci-b01).
3 processes for each number, each with 8 s of warm-up and 3 s of measuring.

## Operations per second

The median of the processes, and how far the furthest one is from it. Higher is better.

| Workload | Operation | korvai | korvai-native |
| --- | ---: | ---: | ---: |
| tell | message | 9.1M ±8% | 7.68M ±11% |
| fan-in | message | 5.16M ±6% | 4.53M ±6% |
| pipeline | item | 3.14M ±10% | 2.75M ±4% |
| ping-pong | round trip | 330k ±6% | 243k ±1% |
| ping-pong-many | round trip | 963k ±3% | 623k ±4% |
| ask | request | 12.9k ±9% | 8.8k ±9% |
| scatter-gather | job | 287k ±5% | 208k ±12% |
| compute | job | 126k ±6% | 123k ±4% |
| spawn | actor | 87k ±4% | 61.1k ±10% |
| blocking | 10 ms sleep | 91k ±1% | 89.8k ±1% |

### Not steady

These changed while they were measured, so the number depends on how long that took.

- **ping-pong, korvai**: ended 1.3 times as fast as it began

## Latency of `ask`

That many of the requests took at most this long. Lower is better.

|  | korvai | korvai-native |
| --- | ---: | ---: |
| 50% | 39.4 µs | 50.6 µs |
| 99% | 91.2 µs | 108 µs |
| 99.9% | 151 µs | 174 µs |

## 10,000 idle actors

Lower is better.

|  | korvai | korvai-native |
| --- | ---: | ---: |
| Heap for each actor | 5,722 bytes | 2,726 bytes |
| Processor cores kept busy | 0.00 | 0.00 |
