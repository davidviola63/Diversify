package it.unisa.diversifybe.Benchmark.JMH;

import it.unisa.diversifybe.Model.CampagnaCrowdFunding;
import it.unisa.diversifybe.Model.Paese;
import it.unisa.diversifybe.Repository.PaeseRepository;
import it.unisa.diversifybe.Service.PaeseService;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.Level;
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
public class FindPaesiByCampagnaTestJMH {

    @Param({"SMALL", "MEDIUM", "LARGE"})
    public String datasetSize;

    /** ID cercato: presente in 1 paese ogni 10, in posizione variabile nella lista delle campagne. */
    private static final String TARGET_ID = "CAMP-TARGET";

    private PaeseService service;
    private String idCampagna;          // non final: evita il constant folding
    private List<Paese> expected;       // usato solo nel setup

    /**
     * Mock "version-agnostic": lo stesso benchmark compila e gira sia con il Service BEFORE
     * (che chiama findAll()) sia con quello AFTER (che chiama la query mirata).
     * La risposta e' una lookup su campi precalcolati, quindi l'overhead e' simmetrico
     * e nessun lavoro di filtraggio viene eseguito dal mock durante la misura.
     */
    private static final class RepositoryAnswer implements Answer<Object> {
        private final List<Paese> all;
        private final List<Paese> byCampagna;

        RepositoryAnswer(List<Paese> all, List<Paese> byCampagna) {
            this.all = all;
            this.byCampagna = byCampagna;
        }

        @Override
        public Object answer(InvocationOnMock invocation) {
            String name = invocation.getMethod().getName();
            switch (name) {
                case "findAll":
                    return all;
                case "findByCampagneCrowdfundingIdCampagna":
                    return byCampagna;
                default:
                    throw new IllegalStateException("Invocazione repository non prevista: " + name);
            }
        }
    }

    @Setup(Level.Trial)
    public void setUp() {
        final int paesiCount;
        final int campagnePerPaese;
        switch (datasetSize) {
            case "SMALL":
                paesiCount = 50;
                campagnePerPaese = 3;
                break;
            case "MEDIUM":
                paesiCount = 1_000;
                campagnePerPaese = 5;
                break;
            case "LARGE":
                paesiCount = 10_000;
                campagnePerPaese = 10;
                break;
            default:
                throw new IllegalArgumentException("datasetSize non valido: " + datasetSize);
        }

        // Dataset deterministico (nessun Random)
        List<Paese> all = new ArrayList<>(paesiCount);
        List<Paese> matching = new ArrayList<>();
        for (int p = 0; p < paesiCount; p++) {
            Paese paese = new Paese();
            paese.set_id("oid-" + p);
            paese.setIdPaese("PAESE-" + p);
            paese.setNome("Paese " + p);

            if (p % 25 == 7) {
                paese.setCampagneCrowdfunding(null);                 // caso lista nulla
            } else if (p % 25 == 8) {
                paese.setCampagneCrowdfunding(new ArrayList<>());    // caso lista vuota
            } else {
                boolean hasTarget = (p % 10 == 0);
                int targetPos = p % campagnePerPaese;                // posizione variabile
                List<CampagnaCrowdFunding> campagne = new ArrayList<>(campagnePerPaese);
                for (int c = 0; c < campagnePerPaese; c++) {
                    CampagnaCrowdFunding camp = new CampagnaCrowdFunding();
                    camp.setIdCampagna((hasTarget && c == targetPos) ? TARGET_ID : "CAMP-" + p + "-" + c);
                    campagne.add(camp);
                }
                paese.setCampagneCrowdfunding(campagne);
            }
            all.add(paese);
        }

        // Risultato atteso calcolato con cicli semplici, indipendenti dal Service
        for (Paese paese : all) {
            List<CampagnaCrowdFunding> campagne = paese.getCampagneCrowdfunding();
            if (campagne == null) continue;
            for (CampagnaCrowdFunding camp : campagne) {
                if (TARGET_ID.equals(camp.getIdCampagna())) {
                    matching.add(paese);
                    break;
                }
            }
        }
        this.expected = matching;
        this.idCampagna = TARGET_ID;

        PaeseRepository repository = Mockito.mock(
                PaeseRepository.class,
                Mockito.withSettings().stubOnly().defaultAnswer(new RepositoryAnswer(all, matching)));

        service = new PaeseService();
        ReflectionTestUtils.setField(service, "paeseRepository", repository);

        // Verifica di correttezza FUORI dal codice temporizzato
        List<Paese> actual = service.findPaesiByCampagna(idCampagna);
        if (actual.size() != expected.size()) {
            throw new IllegalStateException("Risultato errato: attesi " + expected.size()
                    + " paesi, ottenuti " + actual.size());
        }
        for (int i = 0; i < expected.size(); i++) {
            if (actual.get(i) != expected.get(i)) {
                throw new IllegalStateException("Risultato errato alla posizione " + i);
            }
        }
        if (expected.isEmpty()) {
            throw new IllegalStateException("Dataset degenere: nessun paese corrisponde.");
        }
    }

    @TearDown(Level.Trial)
    public void tearDown() {
        service = null;
        expected = null;
    }

    @Benchmark
    public List<Paese> findPaesiByCampagna() {
        return service.findPaesiByCampagna(idCampagna);
    }
}