# Results of 2026-12-28 19:12 UTC

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, JDK 25.0.5.1. cajun ac25cf5f3c, korvai 295a61fb4f, graalvm GraalVM Runtime Environment Oracle GraalVM 25.0.4+7.1 (build 25.0.4+7-LTS-jvmci-b01).
3 processes for each number, each with 8 s of warm-up and 3 s of measuring.

## Operations per second

The median of the processes, and how far the furthest one is from it. Higher is better.

| Workload | Operation | cajun-linked | cajun-mpsc | korvai | korvai-native |
| --- | ---: | ---: | ---: | ---: | ---: |
| tell | message | 8.56M ±43% | 13.1M ±5% | 9.85M ±5% | 8.48M ±22% |
| fan-in | message | 4.3M ±20% | 6.65M ±9% | 4.95M ±9% | 4.7M ±3% |
| pipeline | item | 2.56M ±8% | 3.11M ±39% | 3.55M ±6% | 2.82M ±10% |
| ping-pong | round trip | 66.9k ±10% | 678 ±2% | 381k ±6% | 271k ±3% |
| ping-pong-many | round trip | 1.02M ±33% | 53.4k ±1% | 995k ±3% | 649k ±3% |
| ask | request | 136k ±5% | 865 ±1% | 73.1k ±5% | 27.2k ±1% |
| scatter-gather | job | 421k ±4% | 7.62k ±14% | 552k ±4% | 301k ±1% |
| compute | job | 133k ±3% | 53.2k ±2% | 129k ±5% | 126k ±4% |
| spawn | actor | 2.07k ±5% | 1.92k ±6% | 137k ±5% | 65.1k ±0% |
| blocking | 10 ms sleep | 94.4k ±0% | 95k ±1% | 91.1k ±0% | 89.9k ±1% |

### Not steady

These changed while they were measured, so the number depends on how long that took.

- **fan-in, cajun-linked**: ended 1.5 times as fast as it began
- **spawn, cajun-mpsc**: ended 1.3 times as slow as it began

## Latency of `ask`

That many of the requests took at most this long. Lower is better.

|  | cajun-linked | cajun-mpsc | korvai | korvai-native |
| --- | ---: | ---: | ---: | ---: |
| 50% | 4.6 µs | 1.17 ms | 10.4 µs | 31.7 µs |
| 99% | 41.5 µs | 1.3 ms | 41.7 µs | 56.7 µs |
| 99.9% | 73.5 µs | 1.46 ms | 80 µs | 84.6 µs |

## 10,000 idle actors

Lower is better.

|  | cajun-linked | cajun-mpsc | korvai | korvai-native |
| --- | ---: | ---: | ---: | ---: |
| Heap for each actor | 3,380 bytes | 4,140 bytes | 5,860 bytes | 2,726 bytes |
| Processor cores kept busy | 3.96 | 3.95 | 0.00 | 0.00 |
