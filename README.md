# actor-perf

The same actor workloads for [Cajun](https://github.com/CajunSystems/cajun) and [Korvai](https://github.com/CajunSystems/korvai), measured in the same way.

| Results | Of |
| --- | --- |
| [`results/baseline.md`](results/baseline.md) | Cajun and Korvai, the commits in `versions.json`, and Korvai's new runtime |
| [`results/before-rewrite.md`](results/before-rewrite.md) | Cajun `ac25cf5` and Korvai `295a61f`, before Korvai's new runtime |
| [`results/before-pr37.md`](results/before-pr37.md) | The same Cajun with Korvai `4dc4cbe`, before PR 37 made `ask` faster |
| [`results/before-pr33.md`](results/before-pr33.md) | The same Cajun with Korvai `e88044a`, before PR 33 |
| [`results/korvai-pr33.md`](results/korvai-pr33.md) | [Korvai PR 33](https://github.com/CajunSystems/korvai/pull/33) at `6d7e232`, without a lock for sending and receiving |

**Do not use `ask` in the results of PR 33.** The workload read the clock inside a handler then, where a call of Java takes some 15 µs since
Korvai `b23c9cc`. That is fixed in `bench.krv`, but not measured again in full. In two short runs each the PR took 36 µs for a request, and `b23c9cc` 42 to 45 µs.
Korvai `e88044a` did not have that cost, and `4dc4cbe` no longer has it.

```bash
./bench build
```

```bash
./bench run
```

`build` clones the commits in [`versions.json`](versions.json) and builds them. `run` takes some 35 minutes and writes
`results/latest.md` and `.json`. For a first look, or for part of it:

```bash
./bench run --quick
```

```bash
./bench run --targets korvai,cajun-linked --workloads tell,ask --forks 5
```

**To measure a change** of Cajun or Korvai, point `CAJUN_HOME` or `KORVAI_HOME` at your checkout, then build and run with an `--out` of its own:

```bash
KORVAI_HOME=~/korvai ./bench build --targets korvai && ./bench run --targets korvai --out results/my-change
```

Korvai has to be `4c5dde4` or later, as `bench.krv` uses its effect `Blocking`. For an older one, check out `432f0a2` of this repository.

**Needs** Python 3.9, git, JDK 25.0.3 or later (runs everything), JDK 21 (only for Cajun's Gradle) and, for
`korvai-native`, [GraalVM](https://www.graalvm.org/downloads/) for JDK 25.0.3 or later. They are found through `JAVA25_HOME`, `JAVA21_HOME` and `GRAALVM_HOME`.
Without GraalVM, use `--targets cajun-linked,cajun-mpsc,korvai,korvai-rt`.

## Targets

| Target | What it is |
| --- | --- |
| `cajun-linked` | Cajun's default `LinkedMailbox`, without its limit of 10,000 messages |
| `cajun-mpsc` | Cajun with `MpscMailbox`, which it recommends for throughput |
| `cajun-stock` | `new ActorSystem()` as it comes. Not run by default: it loses messages, so `tell` and the like fail |
| `korvai` | `korvai build`, run on the same JVM as Cajun |
| `korvai-native` | `korvai build --native`. Its garbage collector is native-image's default, not G1 |
| `korvai-rt` | Korvai's new runtime, [`korvai.rt`](https://github.com/CajunSystems/korvai/blob/main/docs/runtime-rewrite.md), on the same JVM. `korvai build` does not use it yet, so [`korvai/Launch.java`](korvai/Launch.java) compiles and runs the program in one process |

## Workloads

| Workload | What happens | From Cajun's benchmarks |
| --- | --- | --- |
| `tell` | One sender, one receiver, 100,000 messages | `messageThroughput`, `messageBurst` |
| `fan-in` | 8 actors send 100,000 messages to one | `mpscTest` |
| `pipeline` | 20,000 items go through 4 actors in a row | `pipeline` |
| `ping-pong` | 2 actors, one message at a time: the cost of waking an actor | `pingPongLatency` |
| `ping-pong-many` | 64 such pairs at once: does it use all the cores? | `multiActorConcurrency` |
| `ask` | Requests from outside, one after the other, with percentiles | `requestReply` |
| `scatter-gather` | One actor asks 10 workers and waits for all | `scatterGather` |
| `compute` | The same with 100 workers and some 30 µs of arithmetic each: what is left of the overhead with real work? | `batchProcessing` |
| `spawn` | Start an actor, send it one message, let it end | `createAndDestroyBatchActors` |
| `blocking` | 1,000 actors sleep 10 ms for each of 5 messages. 100,000 a second is the most there can be | `parallelIo` |
| `idle` | 10,000 actors with nothing to do: memory, and processor time | |

Left out: the comparisons with threads and structured concurrency, the queues on their own, persistence, and clusters.

## What makes it fair

- **Same JVM**, same heap and garbage collector, in fresh processes. The targets take turns, so a slow spell of the machine hits all of them.
- **Same actors and messages.** [`cajun/Bench.java`](cajun/Bench.java) and [`korvai/bench.krv`](korvai/bench.krv) mirror each other. Each is written as one would in that language:
  a Cajun actor keeps its state in fields, a Korvai actor in its arguments.
- **Processing counts, not sending.** An iteration ends when the last message has been handled.
- **Every iteration is checked.** Its answer has to be the known sum. A lost message makes the number `failed`.
- **Actors are started before the clock**, except in `spawn`.
- **What does not hold still is marked.** The report lists what got faster or slower while it was measured.

This is why it does not reuse Cajun's JMH benchmarks, which cannot run Korvai and in part measure something else:

- `messageThroughput`, `statefulUpdates` and `messageBurst` time `tell` alone, which drops the message once 10,000 wait. The faster the sender, the more it drops.
- `pingPongLatency` sends from outside of any actor. So there is no sender to answer, and no ball ever comes back.
- `actorCreation` and `createSingleActor` keep every actor alive, so each measurement runs with more actors than the one before.

## Adding a workload or a target

A target is a program that reads `bench.workload`, `bench.n`, `bench.actors`, `bench.work`, `bench.warmup` and `bench.measure` (system properties) and prints:

| Line | Meaning |
| --- | --- |
| `W <ns> <answer>` | An iteration of the warm-up |
| `M <ns> <answer>` | A measured iteration |
| `L [<ns>, ...]` | Latencies of the single operations of that iteration |
| `HEAP <bytes>`, `IDLE-BEGIN`, `IDLE-END` | Only `idle`: the memory of its actors, and the time in which `bench` looks at the processor |

Add it to `TARGETS`, `build` and `command` in [`bench`](bench). A workload goes into both programs, `WORKLOADS` and `expected`.

## Limits

- Differences below the `±` of the report mean nothing. Shared cloud machines are noisy: use a quiet one, with the same power settings, for numbers that matter.
- The number of cores decides much, above all in `fan-in`, `ping-pong-many` and `compute`. Compare only results of one machine.
- `ask` reads the clock around each request. Korvai does that by calling Java, which adds some microseconds.
- The processor time of `idle` is measured on Linux only.
