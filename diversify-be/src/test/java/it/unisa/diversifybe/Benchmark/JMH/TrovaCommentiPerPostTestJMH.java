package it.unisa.diversifybe.Benchmark.JMH;

import it.unisa.diversifybe.Model.Commento;
import it.unisa.diversifybe.Repository.CommentoRepository;
import it.unisa.diversifybe.Repository.ForumRepository;
import it.unisa.diversifybe.Service.CommentoService;
import org.mockito.Mockito;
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
import org.openjdk.jmh.annotations.Threads;
import org.openjdk.jmh.annotations.Warmup;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode({Mode.AverageTime, Mode.Throughput})
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 10, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(3)
@Threads(1)
public class TrovaCommentiPerPostTestJMH {

    private static final String ID_POST = "post-benchmark-001";
    private static final long BASE_TIME = 1_700_000_000_000L; // data fissa: dataset deterministico

    @Param({"SMALL", "MEDIUM", "LARGE"})
    public String datasetSize;

    private CommentoService service;
    private CommentoRepository commentoRepository;
    private ForumRepository forumRepository;
    private List<Commento> expected;

    @Setup(Level.Trial)
    public void setUp() throws Exception {
        int size = switch (datasetSize) {
            case "SMALL" -> 10;
            case "MEDIUM" -> 1_000;
            case "LARGE" -> 10_000;
            default -> throw new IllegalArgumentException("datasetSize non valido: " + datasetSize);
        };

        // Dataset deterministico, costruito fuori dal codice temporizzato
        List<Commento> commenti = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            Commento c = new Commento();
            c.setIdCommento("commento-" + i);
            c.setIdAutore("autore-" + (i % 50));
            c.setContenuto("Contenuto del commento numero " + i);
            c.setDataCreazione(new Date(BASE_TIME + i * 1_000L));
            c.setLike(i % 100);
            c.setSubcommenti(new ArrayList<>());
            c.setIdPost(ID_POST);
            commenti.add(c);
        }
        expected = Collections.unmodifiableList(commenti);

        // Mock stubOnly: non registra le invocazioni (nessun accumulo di memoria)
        commentoRepository = Mockito.mock(CommentoRepository.class, Mockito.withSettings().stubOnly());
        forumRepository = Mockito.mock(ForumRepository.class, Mockito.withSettings().stubOnly());

        Mockito.when(commentoRepository.findByIdPost(ID_POST)).thenReturn(expected);
        Mockito.when(commentoRepository.findByIdPost(Mockito.argThat(id -> !ID_POST.equals(id))))
                .thenReturn(Collections.emptyList());

        // Il Service usa @Autowired sui campi: iniezione via reflection (nessun contesto Spring)
        service = new CommentoService();
        inject(service, "commentoRepository", commentoRepository);
        inject(service, "forumRepository", forumRepository);

        // Verifica di correttezza fuori dalla misurazione
        List<Commento> check = service.trovaCommentiPerPost(ID_POST);
        if (check == null || check.size() != size || !check.equals(expected)) {
            throw new IllegalStateException("Risultato inatteso per il dataset " + datasetSize);
        }
        if (!service.trovaCommentiPerPost("post-inesistente").isEmpty()) {
            throw new IllegalStateException("Il post inesistente dovrebbe restituire una lista vuota");
        }
    }

    @Benchmark
    public List<Commento> trovaCommentiPerPost() {
        // Il valore restituito viene consumato da JMH (nessuna dead-code elimination)
        return service.trovaCommentiPerPost(ID_POST);
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }
}