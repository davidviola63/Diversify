package it.unisa.diversifybe.Benchmark.JMH;

import it.unisa.diversifybe.Model.Commento;
import it.unisa.diversifybe.Model.Forum;
import it.unisa.diversifybe.Model.Post;
import it.unisa.diversifybe.Repository.CommentoRepository;
import it.unisa.diversifybe.Repository.ForumRepository;
import it.unisa.diversifybe.Service.CommentoService;
import org.mockito.Answers;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.openjdk.jmh.annotations.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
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
public class AggiungiCommentoAPostTestJMH {

    @Param({"SMALL", "MEDIUM", "LARGE"})
    public String datasetSize;

    private static final String AUTORE = "autore-benchmark";
    private static final String CONTENUTO = "contenuto-benchmark";

    private CommentoService service;
    private List<Forum> forums;
    private Forum targetForum;
    private List<Commento> targetCommenti;
    private int baselineSize;
    private String targetPostId;

    // Contatori/flag del mock (usati dal mock e dalla validazione in setup)
    private int persistCalls;
    private int unexpectedCalls;
    private boolean validating;
    private Commento lastPersisted;
    private boolean lastPersistHitTarget;

    @Setup(Level.Trial)
    public void setUp() throws Exception {
        // {numero forum, post per forum, commenti iniziali per post}
        int[] d = switch (datasetSize) {
            case "SMALL"  -> new int[]{5, 10, 3};
            case "MEDIUM" -> new int[]{20, 50, 5};
            case "LARGE"  -> new int[]{100, 200, 5};
            default -> throw new IllegalArgumentException("datasetSize non valido: " + datasetSize);
        };
        buildDataset(d[0], d[1], d[2]);

        CommentoRepository commentoRepository =
                Mockito.mock(CommentoRepository.class, Mockito.withSettings().stubOnly());
        ForumRepository forumRepository = Mockito.mock(ForumRepository.class,
                Mockito.withSettings().stubOnly().defaultAnswer(this::answerForum));

        service = new CommentoService();
        inject(service, "commentoRepository", commentoRepository);
        inject(service, "forumRepository", forumRepository);

        validate();
    }

    @Benchmark
    public Commento aggiungiCommentoAPost() {
        return service.aggiungiCommentoAPost(targetPostId, nuovoCommento());
    }

    // ---------------------------------------------------------------- mock

    /**
     * Comportamento del mock di ForumRepository, valido per BEFORE e AFTER:
     *  - findAll()               -> BEFORE: restituisce il dataset in memoria
     *  - save(forum)             -> BEFORE: persistenza; ripristina lo stato iniziale (evita accumulo)
     *  - pushCommentoAlPost(...) -> AFTER:  $push mirato; nessuno stato locale da ripristinare
     * Qualsiasi altra chiamata e' contata come "inattesa" e fa fallire la validazione in setup.
     */
    private Object answerForum(InvocationOnMock inv) throws Throwable {
        if (inv.getMethod().getDeclaringClass() == Object.class) {
            return Answers.RETURNS_DEFAULTS.answer(inv);
        }
        Object[] args = inv.getArguments();
        switch (inv.getMethod().getName()) {
            case "findAll":
                if (args.length == 0) {
                    return forums;
                }
                break;
            case "save":
                persistCalls++;
                if (validating) {
                    lastPersisted = targetCommenti.get(targetCommenti.size() - 1);
                    lastPersistHitTarget = args[0] == targetForum;
                }
                ripristinaStato();
                return args[0];
            case "pushCommentoAlPost":
                persistCalls++;
                if (validating) {
                    lastPersisted = (Commento) args[1];
                    lastPersistHitTarget = targetPostId.equals(args[0]);
                }
                return 1L;
            default:
                break;
        }
        unexpectedCalls++;
        return Answers.RETURNS_DEFAULTS.answer(inv);
    }

    /** Riporta la lista commenti del post target alla dimensione iniziale (O(1) per invocazione). */
    private void ripristinaStato() {
        while (targetCommenti.size() > baselineSize) {
            targetCommenti.remove(targetCommenti.size() - 1);
        }
    }

    // ------------------------------------------------------------- dataset

    private void buildDataset(int nForum, int postPerForum, int commentiPerPost) {
        forums = new ArrayList<>(nForum);
        Date data = new Date(1_700_000_000_000L); // data fissa: dataset deterministico
        for (int f = 0; f < nForum; f++) {
            Forum forum = new Forum();
            forum.setIdForum("forum-" + f);
            forum.setTitolo("Forum " + f);
            forum.setDescrizione("Descrizione " + f);
            forum.setPaese("IT");
            List<Post> posts = new ArrayList<>(postPerForum);
            for (int p = 0; p < postPerForum; p++) {
                Post post = new Post();
                post.setIdPost("post-" + f + "-" + p);
                post.setIdForum(forum.getIdForum());
                post.setTitolo("Titolo " + f + "-" + p);
                post.setIdAutore("autore-" + p);
                post.setContenuto("Contenuto " + f + "-" + p);
                post.setDataCreazione(data);
                List<Commento> commenti = new ArrayList<>();
                for (int c = 0; c < commentiPerPost; c++) {
                    Commento commento = new Commento();
                    commento.setIdCommento("commento-" + f + "-" + p + "-" + c);
                    commento.setIdAutore("autore-" + c);
                    commento.setContenuto("Commento " + c);
                    commento.setDataCreazione(data);
                    commento.setSubcommenti(new ArrayList<>());
                    commento.setIdPost(post.getIdPost());
                    commenti.add(commento);
                }
                post.setCommenti(commenti);
                posts.add(post);
            }
            forum.setPost(posts);
            forums.add(forum);
        }
        // Post target deterministico: forum centrale, post centrale
        targetForum = forums.get(nForum / 2);
        Post target = targetForum.getPost().get(postPerForum / 2);
        targetPostId = target.getIdPost();
        targetCommenti = target.getCommenti();
        baselineSize = targetCommenti.size();
    }

    private static Commento nuovoCommento() {
        // Input tipico: id, data e lista subcommenti assenti (valorizzati dal Service)
        Commento c = new Commento();
        c.setIdAutore(AUTORE);
        c.setContenuto(CONTENUTO);
        return c;
    }

    // ---------------------------------------------------------- validazione

    /** Verifica fuori dal codice temporizzato; poi ripristina lo stato iniziale. */
    private void validate() {
        persistCalls = 0;
        unexpectedCalls = 0;
        validating = true;
        Commento input = nuovoCommento();
        Commento result = service.aggiungiCommentoAPost(targetPostId, input);
        validating = false;

        check(result == input, "il metodo deve restituire il commento ricevuto");
        check(result.getIdCommento() != null && !result.getIdCommento().isBlank(), "idCommento non generato");
        check(result.getDataCreazione() != null, "dataCreazione non impostata");
        check(result.getSubcommenti() != null && result.getSubcommenti().isEmpty(), "subcommenti non inizializzati");
        check(result.getLike() == 0, "like deve essere 0");
        check(persistCalls == 1, "attesa esattamente 1 operazione di persistenza, trovate " + persistCalls);
        check(unexpectedCalls == 0, "chiamate inattese su ForumRepository: " + unexpectedCalls);
        check(lastPersisted == result, "il commento persistito deve essere quello restituito");
        check(lastPersistHitTarget, "la persistenza non ha riguardato il post/forum target");

        ripristinaStato();
        check(targetCommenti.size() == baselineSize, "stato iniziale non ripristinato");
        persistCalls = 0;
        unexpectedCalls = 0;
        lastPersisted = null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException("Validazione benchmark fallita: " + message);
        }
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}