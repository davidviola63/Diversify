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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode({Mode.AverageTime, Mode.Throughput})
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 10, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(3)
@Threads(1)
public class UpdateBenchmarkByPaeseTestJMH {

    @Param({"SMALL", "MEDIUM", "LARGE"})
    public String datasetSize;

    private static final String TARGET_NOME = "Paese Target";

    private PaeseService service;
    private String nomePaese;   // non final: evita il constant folding
    private List<it.unisa.diversifybe.Model.Benchmark> benchmarkA;
    private List<it.unisa.diversifybe.Model.Benchmark> benchmarkB;
    private boolean flip;

    /**
     * Mock "version-agnostic" usato nella misura: lo stesso benchmark gira con il Service BEFORE
     * (findByNome + save per ogni paese) e con quello AFTER (findByNome + updateBenchmarkByNome).
     * Le risposte sono lookup su campi precalcolati: nessuna logica viene eseguita durante la misura.
     * save() restituisce l'entita' ricevuta, come il Repository reale.
     */
    private static final class TimedAnswer implements Answer<Object> {
        private final List<Paese> matching;
        private final Long updatedCount;

        TimedAnswer(List<Paese> matching, Long updatedCount) {
            this.matching = matching;
            this.updatedCount = updatedCount;
        }

        @Override
        public Object answer(InvocationOnMock invocation) {
            switch (invocation.getMethod().getName()) {
                case "findByNome":
                    return matching;
                case "save":
                    return invocation.getArgument(0);
                case "updateBenchmarkByNome":
                    return updatedCount;
                default:
                    throw new IllegalStateException(
                            "Invocazione repository non prevista: " + invocation.getMethod().getName());
            }
        }
    }

    /**
     * Mock usato SOLO nel setup (fuori dal tempo misurato): simula la persistenza
     * per verificare che entrambe le implementazioni producano lo stesso stato persistito.
     */
    private static final class RecordingAnswer implements Answer<Object> {
        private final String nome;
        private final List<Paese> matching;
        final Map<String, List<it.unisa.diversifybe.Model.Benchmark>> persisted = new HashMap<>();
        int writeOps;

        RecordingAnswer(String nome, List<Paese> matching) {
            this.nome = nome;
            this.matching = matching;
        }

        @Override
        public Object answer(InvocationOnMock invocation) {
            switch (invocation.getMethod().getName()) {
                case "findByNome":
                    return nome.equals(invocation.getArgument(0)) ? matching : new ArrayList<Paese>();
                case "save": {
                    Paese p = invocation.getArgument(0);
                    persisted.put(p.get_id(), p.getBenchmark());
                    writeOps++;
                    return p;
                }
                case "updateBenchmarkByNome": {
                    if (!nome.equals(invocation.getArgument(0))) {
                        return 0L;
                    }
                    List<it.unisa.diversifybe.Model.Benchmark> b = invocation.getArgument(1);
                    for (Paese p : matching) {
                        persisted.put(p.get_id(), b);
                    }
                    writeOps++;
                    return (long) matching.size();
                }
                default:
                    throw new IllegalStateException(
                            "Invocazione repository non prevista: " + invocation.getMethod().getName());
            }
        }
    }

    private static PaeseService newService(Answer<Object> answer) {
        PaeseRepository repository = Mockito.mock(
                PaeseRepository.class,
                Mockito.withSettings().stubOnly().defaultAnswer(answer));
        PaeseService s = new PaeseService();
        ReflectionTestUtils.setField(s, "paeseRepository", repository);
        return s;
    }

    private static List<it.unisa.diversifybe.Model.Benchmark> buildBenchmarks(String prefix, int size) {
        List<it.unisa.diversifybe.Model.Benchmark> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            it.unisa.diversifybe.Model.Benchmark b = new it.unisa.diversifybe.Model.Benchmark();
            b.setIdBenchmark(prefix + "-" + i);
            b.setTipo("TIPO-" + (i % 4));
            b.setGravita("GRAVITA-" + (i % 3));
            b.setDescrizione("Descrizione " + prefix + " " + i);
            list.add(b);
        }
        return list;
    }

    private static List<Paese> buildPaesi(int count) {
        List<Paese> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Paese p = new Paese();
            p.set_id("oid-" + i);
            p.setIdPaese("PAESE-" + i);
            p.setNome(TARGET_NOME);
            p.setBenchmark(buildBenchmarks("OLD-" + i, 2));
            list.add(p);
        }
        return list;
    }

    @Setup(Level.Trial)
    public void setUp() {
        final int matchingCount;   // paesi con lo stesso nome restituiti da findByNome
        final int benchmarkSize;   // dimensione della lista di benchmark da impostare
        switch (datasetSize) {
            case "SMALL":
                matchingCount = 1;
                benchmarkSize = 3;
                break;
            case "MEDIUM":
                matchingCount = 10;
                benchmarkSize = 10;
                break;
            case "LARGE":
                matchingCount = 100;
                benchmarkSize = 50;
                break;
            default:
                throw new IllegalArgumentException("datasetSize non valido: " + datasetSize);
        }

        // Dataset deterministico (nessun Random)
        this.nomePaese = TARGET_NOME;
        this.benchmarkA = buildBenchmarks("NEW-A", benchmarkSize);
        this.benchmarkB = buildBenchmarks("NEW-B", benchmarkSize);

        // Verifica di correttezza FUORI dal codice temporizzato, su dati separati
        List<Paese> verifyPaesi = buildPaesi(matchingCount);
        RecordingAnswer recording = new RecordingAnswer(nomePaese, verifyPaesi);
        Paese result = newService(recording).updateBenchmarkByPaese(nomePaese, benchmarkA);
        if (result == null || result != verifyPaesi.get(verifyPaesi.size() - 1)) {
            throw new IllegalStateException("Il Service deve restituire l'ultimo paese trovato.");
        }
        if (result.getBenchmark() != benchmarkA) {
            throw new IllegalStateException("Il paese restituito non ha i benchmark aggiornati.");
        }
        if (recording.writeOps == 0) {
            throw new IllegalStateException("Nessuna scrittura eseguita sul Repository.");
        }
        for (Paese p : verifyPaesi) {
            if (recording.persisted.get(p.get_id()) != benchmarkA) {
                throw new IllegalStateException("Benchmark non persistiti per " + p.get_id());
            }
        }

        // Stato fresco per la misura: stesse condizioni iniziali per BEFORE e AFTER
        List<Paese> paesi = buildPaesi(matchingCount);
        this.service = newService(new TimedAnswer(paesi, Long.valueOf(paesi.size())));
        this.flip = false;
    }

    @TearDown(Level.Trial)
    public void tearDown() {
        service = null;
        benchmarkA = null;
        benchmarkB = null;
    }

    /**
     * Alterna due liste distinte (A/B) a ogni invocazione, cosi' ogni chiamata modifica davvero
     * lo stato dei Paese (niente setBenchmark con lo stesso riferimento) senza usare
     * @Setup(Level.Invocation). L'alternanza costa uguale in BEFORE e AFTER.
     */
    @Benchmark
    public Paese updateBenchmarkByPaese() {
        flip = !flip;
        return service.updateBenchmarkByPaese(nomePaese, flip ? benchmarkA : benchmarkB);
    }
}