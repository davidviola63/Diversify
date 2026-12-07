package it.unisa.diversifybe.Benchmark.JMH;

import it.unisa.diversifybe.Model.Paese;
import it.unisa.diversifybe.Repository.PaeseRepository;
import it.unisa.diversifybe.Service.PaeseService;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Threads;
import org.openjdk.jmh.annotations.Warmup;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode({Mode.AverageTime, Mode.Throughput})
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 10, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(3)
@Threads(1)
public class FindPaesiByBenchmarkTestJMH {

    @Param({"SMALL", "MEDIUM", "LARGE"})
    public String datasetSize;

    /** ID cercato: presente in 1 paese ogni 10, in posizione variabile nella lista dei benchmark. */
    private static final String TARGET_ID = "BENCH-TARGET";

    private PaeseService service;
    private String idBenchmark;     // non final: evita il constant folding
    private List<Paese> expected;   // usato solo nel setup

    /**
     * Mock "version-agnostic": lo stesso benchmark gira sia con il Service BEFORE
     * (che chiama findAll()) sia con quello AFTER (che chiama la query mirata).
     * La risposta e' una lookup su liste precalcolate: nessun filtraggio viene
     * eseguito dal mock durante la misura e l'overhead dell'Answer e' simmetrico.
     */
    private static final class RepositoryAnswer implements Answer<Object> {
        private final List<Paese> all;
        private final List<Paese> byBenchmark;

        RepositoryAnswer(List<Paese> all, List<Paese> byBenchmark) {
            this.all = all;
            this.byBenchmark = byBenchmark;
        }

        @Override
        public Object answer(InvocationOnMock invocation) {
            String name = invocation.getMethod().getName();
            switch (name) {
                case "findAll":
                    return all;
                case "findByBenchmarkIdBenchmark":
                    return byBenchmark;
                default:
                    throw new IllegalStateException("Invocazione repository non prevista: " + name);
            }
        }
    }

    @Setup(Level.Trial)
    public void setUp() {
        final int paesiCount;
        final int benchmarkPerPaese;
        switch (datasetSize) {
            case "SMALL":
                paesiCount = 50;
                benchmarkPerPaese = 3;
                break;
            case "MEDIUM":
                paesiCount = 1_000;
                benchmarkPerPaese = 5;
                break;
            case "LARGE":
                paesiCount = 10_000;
                benchmarkPerPaese = 10;
                break;
            default:
                throw new IllegalArgumentException("datasetSize non valido: " + datasetSize);
        }

        // Dataset deterministico (nessun Random)
        List<Paese> all = new ArrayList<>(paesiCount);
        for (int p = 0; p < paesiCount; p++) {
            Paese paese = new Paese();
            paese.set_id("oid-" + p);
            paese.setIdPaese("PAESE-" + p);
            paese.setNome("Paese " + p);

            if (p % 25 == 7) {
                paese.setBenchmark(null);                            // caso lista nulla
            } else if (p % 25 == 8) {
                paese.setBenchmark(new ArrayList<>());               // caso lista vuota
            } else {
                boolean hasTarget = (p % 10 == 0);
                int targetPos = p % benchmarkPerPaese;               // posizione variabile
                List<it.unisa.diversifybe.Model.Benchmark> benchmarks = new ArrayList<>(benchmarkPerPaese);
                for (int b = 0; b < benchmarkPerPaese; b++) {
                    it.unisa.diversifybe.Model.Benchmark bm = new it.unisa.diversifybe.Model.Benchmark();
                    bm.setIdBenchmark((hasTarget && b == targetPos) ? TARGET_ID : "BENCH-" + p + "-" + b);
                    benchmarks.add(bm);
                }
                paese.setBenchmark(benchmarks);
            }
            all.add(paese);
        }

        // Risultato atteso calcolato con cicli semplici, indipendenti dal Service
        List<Paese> matching = new ArrayList<>();
        for (Paese paese : all) {
            List<it.unisa.diversifybe.Model.Benchmark> benchmarks = paese.getBenchmark();
            if (benchmarks == null) continue;
            for (it.unisa.diversifybe.Model.Benchmark bm : benchmarks) {
                if (TARGET_ID.equals(bm.getIdBenchmark())) {
                    matching.add(paese);
                    break;
                }
            }
        }
        this.expected = matching;
        this.idBenchmark = TARGET_ID;

        PaeseRepository repository = Mockito.mock(
                PaeseRepository.class,
                Mockito.withSettings().stubOnly().defaultAnswer(new RepositoryAnswer(all, matching)));

        service = new PaeseService();
        ReflectionTestUtils.setField(service, "paeseRepository", repository);

        // Verifica di correttezza FUORI dal codice temporizzato
        if (expected.isEmpty()) {
            throw new IllegalStateException("Dataset degenere: nessun paese corrisponde.");
        }
        List<Paese> actual = service.findPaesiByBenchmark(idBenchmark);
        if (actual.size() != expected.size()) {
            throw new IllegalStateException("Risultato errato: attesi " + expected.size()
                    + " paesi, ottenuti " + actual.size());
        }
        for (int i = 0; i < expected.size(); i++) {
            if (actual.get(i) != expected.get(i)) {
                throw new IllegalStateException("Risultato errato alla posizione " + i);
            }
        }
    }

    @TearDown(Level.Trial)
    public void tearDown() {
        service = null;
        expected = null;
    }

    @Benchmark
    public List<Paese> findPaesiByBenchmark() {
        return service.findPaesiByBenchmark(idBenchmark);
    }
}