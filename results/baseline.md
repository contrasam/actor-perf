# Results of 2026-12-28 16:48 UTC

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, JDK 25.0.5.1. cajun ac25cf5f3c, korvai e88044a748, graalvm GraalVM Runtime Environment Oracle GraalVM 25.0.4+7.1 (build 25.0.4+7-LTS-jvmci-b01).
3 processes for each number, each with 8 s of warm-up and 3 s of measuring.

## Operations per second

The median of the processes, and how far the furthest one is from it. Higher is better.

| Workload | Operation | cajun-linked | cajun-mpsc | korvai | korvai-native |
| --- | ---: | ---: | ---: | ---: | ---: |
| tell | message | 7.99M ±43% | 13.6M ±6% | 680k ±9% | 324k ±19% |
| fan-in | message | 6.29M ±24% | 5.85M ±18% | 591k ±6% | 321k ±7% |
| pipeline | item | 2.73M ±3% | 3.19M ±9% | 181k ±9% | 142k ±8% |
| ping-pong | round trip | 59.1k ±6% | 676 ±3% | 97.8k ±6% | 33.6k ±7% |
| ping-pong-many | round trip | 1.14M ±12% | 51.9k ±2% | 251k ±14% | 200k ±3% |
| ask | request | 134k ±26% | 855 ±2% | 25.8k ±8% | 18.3k ±3% |
| scatter-gather | job | 428k ±14% | 7.37k ±4% | 169k ±2% | 127k ±3% |
| compute | job | 133k ±1% | 51.2k ±1% | 118k ±2% | 90.8k ±10% |
| spawn | actor | 2.11k ±24% | 1.8k ±18% | 41.9k ±1% | 32.3k ±8% |
| blocking | 10 ms sleep | 94.5k ±0% | 94.8k ±0% | 88k ±0% | 84.9k ±1% |

### Not steady

These changed while they were measured, so the number depends on how long that took.

- **fan-in, cajun-linked**: ended 1.3 times as fast as it began
- **pipeline, cajun-linked**: ended 1.3 times as slow as it began
- **spawn, cajun-mpsc**: ended 1.3 times as fast as it began

## Latency of `ask`

That many of the requests took at most this long. Lower is better.

|  | cajun-linked | cajun-mpsc | korvai | korvai-native |
| --- | ---: | ---: | ---: | ---: |
| 50% | 4.77 µs | 1.18 ms | 33.9 µs | 41 µs |
| 99% | 43.4 µs | 1.33 ms | 71.5 µs | 88.4 µs |
| 99.9% | 81.7 µs | 1.7 ms | 137 µs | 128 µs |

## 10,000 idle actors

Lower is better.

|  | cajun-linked | cajun-mpsc | korvai | korvai-native |
| --- | ---: | ---: | ---: | ---: |
| Heap for each actor | 3,327 bytes | 4,231 bytes | 5,434 bytes | 2,569 bytes |
| Processor cores kept busy | 3.95 | 3.94 | 0.00 | 0.00 |
