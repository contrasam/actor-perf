import com.cajunsystems.ActorContext;
import com.cajunsystems.ActorSystem;
import com.cajunsystems.Pid;
import com.cajunsystems.config.MailboxConfig;
import com.cajunsystems.config.ThreadPoolFactory;
import com.cajunsystems.handler.Handler;
import com.cajunsystems.mailbox.LinkedMailbox;
import com.cajunsystems.mailbox.MpscMailbox;
import com.cajunsystems.mailbox.config.MailboxProvider;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLongArray;

/**
 * The workloads for Cajun. Keep in step with korvai/bench.krv: same actors, same messages, same checks.
 * README.md describes them, and what is printed.
 */
public class Bench {
    // ---- Messages ----

    record Start(long count, CompletableFuture<Long> done) {}
    record Add(long n) {}
    record Ping(long left, Pid replyTo) {}
    record Pong(long left) {}
    record Item(long n) {}
    record Job(long seed, long work, Pid replyTo) {}
    record Result(long value) {}
    record Get(long n) {}
    record Nap(long millis, Pid replyTo) {}
    record Produce(long count, Pid to) {}
    record Once(long n, Pid to) {}

    // ---- Actors ----

    /** Adds up `count` numbers and reports the sum. */
    static final class Sink implements Handler<Object> {
        long left, sum;
        CompletableFuture<Long> done;

        public void receive(Object m, ActorContext ctx) {
            switch (m) {
                case Add a -> {
                    sum += a.n();
                    if (--left == 0) done.complete(sum);
                }
                case Start s -> { left = s.count(); sum = 0; done = s.done(); }
                default -> throw new IllegalStateException();
            }
        }
    }

    static final class Producer implements Handler<Produce> {
        public void receive(Produce m, ActorContext ctx) {
            for (long i = 0; i < m.count(); i++) m.to().tell(new Add(i));
        }
    }

    static final class Echo implements Handler<Ping> {
        public void receive(Ping m, ActorContext ctx) { m.replyTo().tell(new Pong(m.left())); }
    }

    static final class Pinger implements Handler<Object> {
        final Pid echo;
        long seen;
        CompletableFuture<Long> done;

        Pinger(Pid echo) { this.echo = echo; }

        public void receive(Object m, ActorContext ctx) {
            switch (m) {
                case Pong p -> {
                    seen++;
                    if (p.left() == 1) done.complete(seen);
                    else echo.tell(new Ping(p.left() - 1, ctx.self()));
                }
                case Start s -> { seen = 0; done = s.done(); echo.tell(new Ping(s.count(), ctx.self())); }
                default -> throw new IllegalStateException();
            }
        }
    }

    /** Passes items on; the last stage hands them to the sink. */
    static final class Stage implements Handler<Item> {
        final Pid next;
        final boolean last;

        Stage(Pid next, boolean last) { this.next = next; this.last = last; }

        public void receive(Item m, ActorContext ctx) {
            next.tell(last ? new Add(m.n() + 1) : new Item(m.n() + 1));
        }
    }

    static final class Worker implements Handler<Job> {
        public void receive(Job m, ActorContext ctx) { m.replyTo().tell(new Result(work(m.seed(), m.work()))); }
    }

    /** Gives each worker one job, waits for all the results, and starts over. */
    static final class Gatherer implements Handler<Object> {
        final Pid[] workers;
        final long work;
        long rounds, sum;
        int open;
        CompletableFuture<Long> done;

        Gatherer(Pid[] workers, long work) { this.workers = workers; this.work = work; }

        public void receive(Object m, ActorContext ctx) {
            switch (m) {
                case Result r -> {
                    sum += r.value();
                    if (--open == 0) {
                        if (--rounds == 0) done.complete(sum); else scatter(ctx);
                    }
                }
                case Start s -> { rounds = s.count(); sum = 0; done = s.done(); scatter(ctx); }
                default -> throw new IllegalStateException();
            }
        }

        private void scatter(ActorContext ctx) {
            open = workers.length;
            for (int i = 0; i < workers.length; i++) workers[i].tell(new Job(i, work, ctx.self()));
        }
    }

    static final class Answerer implements Handler<Get> {
        public void receive(Get m, ActorContext ctx) { ctx.getSender().orElseThrow().tell(m.n() + 1); }
    }

    static final class Napper implements Handler<Nap> {
        public void receive(Nap m, ActorContext ctx) {
            try { Thread.sleep(m.millis()); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            m.replyTo().tell(new Add(1));
        }
    }

    static final class OneShot implements Handler<Once> {
        public void receive(Once m, ActorContext ctx) {
            m.to().tell(new Add(m.n()));
            ctx.stop();
        }
    }

    static final class Idler implements Handler<Once> {
        public void receive(Once m, ActorContext ctx) { m.to().tell(new Add(m.n())); }
    }

    static long work(long seed, long steps) {
        long x = seed + 1;
        for (long i = 0; i < steps; i++) x = (x * 31 + 7) % 1000003;
        return x;
    }

    // ---- Workloads: each sets its actors up and gives what one iteration does ----

    interface Iteration { long run() throws Exception; }

    final ActorSystem system;
    final long n = Long.getLong("bench.n"), work = Long.getLong("bench.work");
    final int actors = Integer.getInteger("bench.actors");
    AtomicLongArray latencies;

    Bench(ActorSystem system) { this.system = system; }

    <M> Pid spawn(Handler<M> h) { return system.actorOf(h).spawn(); }

    static long await(CompletableFuture<Long> f) throws Exception { return f.get(20, TimeUnit.SECONDS); }

    Iteration iteration(String name) {
        switch (name) {
            case "tell": {
                Pid sink = spawn(new Sink());
                return () -> {
                    var done = new CompletableFuture<Long>();
                    sink.tell(new Start(n, done));
                    for (long i = 0; i < n; i++) sink.tell(new Add(i));
                    return await(done);
                };
            }
            case "fan-in": {
                Pid sink = spawn(new Sink());
                Pid[] producers = many(actors, i -> spawn(new Producer()));
                return () -> {
                    var done = new CompletableFuture<Long>();
                    sink.tell(new Start(n * actors, done));
                    for (Pid p : producers) p.tell(new Produce(n, sink));
                    return await(done);
                };
            }
            case "ping-pong": {
                Pid[] pingers = many(actors, i -> spawn(new Pinger(spawn(new Echo()))));
                return () -> {
                    var done = many(pingers);
                    long sum = 0;
                    for (var d : done) sum += await(d);
                    return sum;
                };
            }
            case "pipeline": {
                Pid sink = spawn(new Sink());
                Pid next = sink;
                for (int i = 0; i < actors; i++) next = spawn(new Stage(next, i == 0));
                Pid first = next;
                return () -> {
                    var done = new CompletableFuture<Long>();
                    sink.tell(new Start(n, done));
                    for (long i = 0; i < n; i++) first.tell(new Item(i));
                    return await(done);
                };
            }
            case "scatter-gather": {
                Pid gatherer = spawn(new Gatherer(many(actors, i -> spawn(new Worker())), work));
                return () -> {
                    var done = new CompletableFuture<Long>();
                    gatherer.tell(new Start(n, done));
                    return await(done);
                };
            }
            case "ask": {
                Pid answerer = spawn(new Answerer());
                latencies = new AtomicLongArray((int) n);
                return () -> {
                    long sum = 0;
                    for (long i = 0; i < n; i++) {
                        long t = System.nanoTime();
                        sum += answerer.<Get, Long>ask(new Get(i), Duration.ofSeconds(5)).get();
                        latencies.set((int) i, System.nanoTime() - t);
                    }
                    return sum;
                };
            }
            case "spawn": {
                Pid sink = spawn(new Sink());
                return () -> {
                    var done = new CompletableFuture<Long>();
                    sink.tell(new Start(n, done));
                    for (long i = 0; i < n; i++) spawn(new OneShot()).tell(new Once(i, sink));
                    return await(done);
                };
            }
            case "blocking": {
                Pid sink = spawn(new Sink());
                Pid[] nappers = many(actors, i -> spawn(new Napper()));
                return () -> {
                    var done = new CompletableFuture<Long>();
                    sink.tell(new Start(n * actors, done));
                    for (long i = 0; i < n; i++) for (Pid p : nappers) p.tell(new Nap(work, sink));
                    return await(done);
                };
            }
            default: throw new IllegalArgumentException("no workload " + name);
        }
    }

    CompletableFuture<Long>[] many(Pid[] pingers) {
        @SuppressWarnings("unchecked") CompletableFuture<Long>[] done = new CompletableFuture[pingers.length];
        for (int i = 0; i < done.length; i++) pingers[i].tell(new Start(n, done[i] = new CompletableFuture<>()));
        return done;
    }

    static Pid[] many(int count, java.util.function.IntFunction<Pid> make) {
        Pid[] all = new Pid[count];
        for (int i = 0; i < count; i++) all[i] = make.apply(i);
        return all;
    }

    // ---- Measuring ----

    void phase(String label, Iteration it, long nanos) throws Exception {
        long begin = System.nanoTime();
        for (int i = 0; i < 3 || System.nanoTime() - begin < nanos; i++) {
            long t = System.nanoTime();
            long check = it.run();
            long took = System.nanoTime() - t;
            System.out.println(label + " " + took + " " + check);
            if (latencies != null && label.equals("M")) System.out.println("L " + latencies);
        }
    }

    static long usedHeap() {
        System.gc();
        System.gc();
        return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
    }

    void idle() throws Exception {
        Pid sink = spawn(new Sink());
        long before = usedHeap();
        var done = new CompletableFuture<Long>();
        sink.tell(new Start(actors, done));
        Pid[] all = many(actors, i -> spawn(new Idler()));
        for (int i = 0; i < actors; i++) all[i].tell(new Once(i, sink));
        System.out.println("M 1 " + await(done));
        Thread.sleep(1000);
        System.out.println("HEAP " + (usedHeap() - before));
        System.out.println("IDLE-BEGIN");
        Thread.sleep(work);
        System.out.println("IDLE-END");
        all[0].tell(new Once(0, sink)); // Keeps them reachable until here.
    }

    static ActorSystem system(String variant) {
        return switch (variant) {
            // As it comes. `tell` silently drops messages once 10,000 are waiting.
            case "stock" -> new ActorSystem();
            // The same mailbox without that limit, so that nothing is lost. A provider sets it, because
            // `actorOf` ignores the capacity in the system's MailboxConfig.
            case "linked" -> system((config, hint) -> new LinkedMailbox<>(Integer.MAX_VALUE));
            case "mpsc" -> system((config, hint) -> new MpscMailbox<>(128));
            default -> throw new IllegalArgumentException("no variant " + variant);
        };
    }

    @SuppressWarnings("removal")
    static ActorSystem system(MailboxProvider<Object> mailboxes) {
        return new ActorSystem(new ThreadPoolFactory(), null, new MailboxConfig(), mailboxes);
    }

    public static void main(String[] args) throws Exception {
        var failure = new Throwable[1];
        // In a virtual thread, as Korvai's main is.
        Thread.ofVirtual().start(() -> {
            try {
                var bench = new Bench(system(System.getProperty("bench.variant")));
                String name = System.getProperty("bench.workload");
                if (name.equals("idle")) bench.idle();
                else {
                    Iteration it = bench.iteration(name);
                    bench.phase("W", it, Long.getLong("bench.warmup") * 1_000_000);
                    bench.phase("M", it, Long.getLong("bench.measure") * 1_000_000);
                }
            } catch (Throwable t) {
                failure[0] = t;
            }
        }).join();
        if (failure[0] != null) failure[0].printStackTrace();
        System.out.flush();
        // Without a shutdown, which is not what is measured.
        Runtime.getRuntime().halt(failure[0] == null ? 0 : 1);
    }
}
