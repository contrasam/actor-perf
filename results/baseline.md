# Results of 2026-12-29 16:27 UTC

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, JDK 25.0.5.1. cajun 2a1a37b270, korvai 4c5dde4fab, graalvm GraalVM Runtime Environment Oracle GraalVM 25.0.4+7.1 (build 25.0.4+7-LTS-jvmci-b01).
3 processes for each number, each with 8 s of warm-up and 3 s of measuring.

## Operations per second

The median of the processes, and how far the furthest one is from it. Higher is better.

| Workload | Operation | cajun-linked | cajun-mpsc | korvai | korvai-native | korvai-rt |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| tell | message | 6.84M ±56% | 8.37M ±57% | 7.36M ±11% | 5.13M ±17% | 22.5M ±5% |
| fan-in | message | 4.76M ±20% | 5.72M ±17% | 3.34M ±5% | 3.09M ±13% | 6.78M ±22% |
| pipeline | item | 2.18M ±3% | 2.6M ±20% | 3.15M ±4% | 2.45M ±13% | 4.86M ±7% |
| ping-pong | round trip | 140k ±3% | 146k ±22% | 283k ±4% | 291k ±3% | 9.43M ±30% |
| ping-pong-many | round trip | 2.07M ±3% | 1.86M ±65% | 1.34M ±18% | 1.77M ±9% | 20.6M ±14% |
| ask | request | 118k ±12% | 110k ±5% | 156k ±5% | 91.8k ±3% | 2.41M ±6% |
| scatter-gather | job | 236k ±15% | 247k ±11% | 529k ±14% | 576k ±6% | 1.71M ±18% |
| compute | job | 161k ±2% | 163k ±5% | 131k ±3% | 137k ±4% | 179k ±7% |
| spawn | actor | 72.1k ±1% | 83.2k ±12% | 214k ±19% | 256k ±8% | 1.98M ±5% |
| blocking | 10 ms sleep | 93k ±1% | 93.4k ±1% | 89.5k ±2% | 89.3k ±1% | 90.1k ±1% |

### Not steady

These changed while they were measured, so the number depends on how long that took.

- **tell, cajun-linked**: ended 1.3 times as fast as it began
- **pipeline, cajun-mpsc**: ended 1.3 times as fast as it began
- **pipeline, korvai-rt**: ended 1.3 times as slow as it began
- **ask, cajun-linked**: ended 1.3 times as slow as it began
- **ask, cajun-mpsc**: ended 1.3 times as slow as it began

## Latency of `ask`

That many of the requests took at most this long. Lower is better.

|  | cajun-linked | cajun-mpsc | korvai | korvai-native | korvai-rt |
| --- | ---: | ---: | ---: | ---: | ---: |
| 50% | 5.88 µs | 6.17 µs | 5.38 µs | 5.89 µs | 290 ns |
| 99% | 43.5 µs | 47 µs | 28.9 µs | 37.5 µs | 514 ns |
| 99.9% | 78.4 µs | 90.7 µs | 54.7 µs | 67 µs | 2.06 µs |

## 10,000 idle actors

Lower is better.

|  | cajun-linked | cajun-mpsc | korvai | korvai-native | korvai-rt |
| --- | ---: | ---: | ---: | ---: | ---: |
| Heap for each actor | 3,887 bytes | 5,072 bytes | 5,966 bytes | 2,831 bytes | 568 bytes |
| Processor cores kept busy | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 |
