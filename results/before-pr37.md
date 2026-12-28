# Results of 2026-12-28 18:23 UTC

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, JDK 25.0.5.1. cajun ac25cf5f3c, korvai 4dc4cbe884, graalvm GraalVM Runtime Environment Oracle GraalVM 25.0.4+7.1 (build 25.0.4+7-LTS-jvmci-b01).
3 processes for each number, each with 8 s of warm-up and 3 s of measuring.

## Operations per second

The median of the processes, and how far the furthest one is from it. Higher is better.

| Workload | Operation | cajun-linked | cajun-mpsc | korvai | korvai-native |
| --- | ---: | ---: | ---: | ---: | ---: |
| tell | message | 9.03M ±14% | 11.8M ±14% | 8.75M ±20% | 8.03M ±26% |
| fan-in | message | 5.88M ±18% | 6.08M ±17% | 4.48M ±3% | 4.76M ±10% |
| pipeline | item | 2.79M ±7% | 3.1M ±13% | 3.76M ±7% | 2.92M ±5% |
| ping-pong | round trip | 63.2k ±9% | 675 ±3% | 364k ±13% | 256k ±6% |
| ping-pong-many | round trip | 1.07M ±12% | 52.3k ±1% | 976k ±6% | 646k ±4% |
| ask | request | 142k ±6% | 848 ±2% | 54.5k ±8% | 29k ±14% |
| scatter-gather | job | 429k ±4% | 7.36k ±2% | 326k ±5% | 240k ±5% |
| compute | job | 136k ±3% | 50.9k ±3% | 131k ±2% | 121k ±4% |
| spawn | actor | 1.75k ±16% | 1.92k ±8% | 87.8k ±4% | 59.9k ±6% |
| blocking | 10 ms sleep | 94.1k ±1% | 94.9k ±2% | 91.5k ±1% | 89.9k ±1% |

### Not steady

These changed while they were measured, so the number depends on how long that took.

- **fan-in, cajun-linked**: ended 1.5 times as fast as it began

## Latency of `ask`

That many of the requests took at most this long. Lower is better.

|  | cajun-linked | cajun-mpsc | korvai | korvai-native |
| --- | ---: | ---: | ---: | ---: |
| 50% | 4.45 µs | 1.19 ms | 14 µs | 28.9 µs |
| 99% | 39.8 µs | 1.33 ms | 56.1 µs | 77.9 µs |
| 99.9% | 71.4 µs | 1.6 ms | 101 µs | 125 µs |

## 10,000 idle actors

Lower is better.

|  | cajun-linked | cajun-mpsc | korvai | korvai-native |
| --- | ---: | ---: | ---: | ---: |
| Heap for each actor | 3,280 bytes | 4,094 bytes | 5,737 bytes | 2,726 bytes |
| Processor cores kept busy | 3.96 | 3.95 | 0.00 | 0.00 |
