// Percorso: src/test/java/it/unisa/diversifybe/Benchmark/JMH/AggiungiSubcommentoACommentoTestJMH.java
package it.unisa.diversifybe.Benchmark.JMH;

import it.unisa.diversifybe.Model.Commento;
import it.unisa.diversifybe.Model.Forum;
import it.unisa.diversifybe.Model.Post;
import it.unisa.diversifybe.Model.Subcommento;
import it.unisa.diversifybe.Repository.CommentoRepository;
import it.unisa.diversifybe.Repository.ForumRepository;
import it.unisa.diversifybe.Service.CommentoService;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Threads;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Warmup;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Benchmark JMH per {@link CommentoService#aggiungiSubcommentoACommento(String, Subcommento)}.
 *
 * Il benchmark e' IDENTICO per BEFORE e AFTER e compila con entrambe le implementazioni:
 * non referenzia direttamente il nuovo metodo di ForumRepository, ma usa una default Answer
 * che risponde in base al nome del metodo invocato dal Service:
 *   - findAll                -> tutti i Forum del dataset (implementazione BEFORE);
 *   - findByPost*  (List)    -> solo il Forum che contiene il commento target, cioe' cio' che
 *                               una query mirata restituirebbe (implementazione AFTER);
 *   - save                   -> registra la chiamata e ripristina lo stato (vedi sotto);
 *   - qualsiasi altro metodo -> UnsupportedOperationException (nessun risultato silenziosamente null).
 *
 * Gestione dello stato (senza @Setup(Level.Invocation)):
 * ogni invocazione aggiunge un Subcommento alla lista del commento target. Per evitare
 * accumulo di dati nell'arco di warmup/misure, la risposta del mock a save(forum) rimuove
 * il Subcommento appena aggiunto (operazione O(1) sull'ultimo elemento). Il costo e' identico
 * in BEFORE e AFTER perche' entrambe le versioni invocano save una volta per il commento target.
 * Il ripristino e' quindi incluso nel tempo misurato (costo costante, trascurabile e uguale).
 *
 * LIMITE: i Repository sono mock. Il costo reale di findAll() / query mirata / save() su MongoDB
 * (I/O, serializzazione, materializzazione dei documenti, indici) NON e' misurato; i benefici
 * delle query vanno verificati con un database reale.
 */
@State(Scope.Thread)
@BenchmarkMode({Mode.AverageTime, Mode.Throughput})
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 10, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(3)
@Threads(1)
public class AggiungiSubcommentoACommentoTestJMH {

    @Param({"SMALL", "MEDIUM", "LARGE"})
    public String datasetSize;

    private static final int SUBCOMMENTI_INIZIALI = 2;
    private static final long BASE_TIME = 1_700_000_000_000L;

    private CommentoService service;
    private List<Forum> forums;
    private Forum targetForum;
    private List<Forum> targetForumList;
    private Commento targetCommento;
    private String targetIdCommento;
    private Subcommento subcommento;

    // Contatori usati solo per la verifica in setup (letti fuori dal codice temporizzato)
    private int saveCalls;
    private int ripristini;

    @Setup(Level.Trial)
    public void setup() throws Exception {
        final int nForum;
        final int nPost;
        final int nCommenti;
        switch (datasetSize) {
            case "SMALL" -> { nForum = 2; nPost = 5; nCommenti = 10; }          //     100 commenti
            case "MEDIUM" -> { nForum = 10; nPost = 20; nCommenti = 20; }       //   4.000 commenti
            case "LARGE" -> { nForum = 50; nPost = 40; nCommenti = 25; }        //  50.000 commenti
            default -> throw new IllegalArgumentException("datasetSize non valido: " + datasetSize);
        }

        // Dataset deterministico (nessun random)
        forums = new ArrayList<>(nForum);
        long t = 0;
        for (int f = 0; f < nForum; f++) {
            Forum forum = new Forum();
            forum.setIdForum("forum-" + f);
            forum.setTitolo("Forum " + f);
            forum.setDescrizione("Descrizione " + f);
            forum.setPaese("IT");
            List<Post> posts = new ArrayList<>(nPost);
            for (int p = 0; p < nPost; p++) {
                Post post = new Post();
                post.setIdPost("post-" + f + "-" + p);
                post.setTitolo("Post " + f + "-" + p);
                post.setIdAutore("autore-" + (p % 7));
                post.setContenuto("Contenuto post " + f + "-" + p);
                post.setDataCreazione(new Date(BASE_TIME + (t++) * 1000L));
                post.setIdForum(forum.getIdForum());
                List<Commento> commenti = new ArrayList<>(nCommenti);
                for (int c = 0; c < nCommenti; c++) {
                    Commento commento = new Commento();
                    commento.setIdAutore("autore-" + (c % 11));
                    commento.setIdCommento("commento-" + f + "-" + p + "-" + c);
                    commento.setContenuto("Contenuto commento " + f + "-" + p + "-" + c);
                    commento.setDataCreazione(new Date(BASE_TIME + (t++) * 1000L));
                    commento.setLike(c % 5);
                    commento.setIdPost(post.getIdPost());
                    List<Subcommento> subs = new ArrayList<>();
                    for (int s = 0; s < SUBCOMMENTI_INIZIALI; s++) {
                        Subcommento sub = new Subcommento();
                        sub.setIdAutore("autore-" + (s % 3));
                        sub.setContenuto("Subcommento " + s);
                        sub.setDataCreazione(new Date(BASE_TIME + (t++) * 1000L));
                        subs.add(sub);
                    }
                    commento.setSubcommenti(subs);
                    commenti.add(commento);
                }
                post.setCommenti(commenti);
                posts.add(post);
            }
            forum.setPost(posts);
            forums.add(forum);
        }

        // Commento target fisso: posizione centrale (forum, post e commento a meta' dataset)
        targetForum = forums.get(nForum / 2);
        targetCommento = targetForum.getPost().get(nPost / 2).getCommenti().get(nCommenti / 2);
        targetIdCommento = targetCommento.getIdCommento();
        targetForumList = List.of(targetForum);

        // Subcommento riutilizzato: il Service ne sovrascrive solo dataCreazione
        subcommento = new Subcommento();
        subcommento.setIdAutore("autore-benchmark");
        subcommento.setContenuto("Subcommento di benchmark");

        // Mock stubOnly: nessun accumulo delle invocazioni registrate
        ForumRepository forumRepository = Mockito.mock(ForumRepository.class,
                Mockito.withSettings().stubOnly().defaultAnswer(this::rispostaForumRepository));
        CommentoRepository commentoRepository = Mockito.mock(CommentoRepository.class,
                Mockito.withSettings().stubOnly());

        service = new CommentoService();
        inject(service, "forumRepository", forumRepository);
        inject(service, "commentoRepository", commentoRepository);

        // Verifica di correttezza FUORI dal codice temporizzato
        saveCalls = 0;
        ripristini = 0;
        Subcommento risultato = service.aggiungiSubcommentoACommento(targetIdCommento, subcommento);
        if (risultato != subcommento) {
            throw new IllegalStateException("Il metodo non restituisce il subcommento atteso");
        }
        if (risultato.getDataCreazione() == null) {
            throw new IllegalStateException("dataCreazione non impostata");
        }
        if (saveCalls != 1 || ripristini != 1) {
            throw new IllegalStateException("Atteso un solo save con subcommento aggiunto al commento target: save="
                    + saveCalls + ", ripristini=" + ripristini);
        }
        if (targetCommento.getSubcommenti().size() != SUBCOMMENTI_INIZIALI) {
            throw new IllegalStateException("Stato iniziale non ripristinato");
        }
        saveCalls = 0;
        ripristini = 0;
    }

    @TearDown(Level.Trial)
    public void tearDown() {
        forums = null;
        targetForum = null;
        targetForumList = null;
        targetCommento = null;
        service = null;
    }

    private Object rispostaForumRepository(InvocationOnMock invocation) {
        final String nome = invocation.getMethod().getName();
        switch (nome) {
            case "findAll":
                return forums;
            case "save": {
                Forum forum = invocation.getArgument(0);
                saveCalls++;
                if (forum == targetForum) {
                    List<Subcommento> subs = targetCommento.getSubcommenti();
                    int n = subs.size();
                    if (n > SUBCOMMENTI_INIZIALI && subs.get(n - 1) == subcommento) {
                        subs.remove(n - 1);
                        ripristini++;
                    }
                }
                return forum;
            }
            default:
                if (nome.startsWith("findByPost") && List.class.isAssignableFrom(invocation.getMethod().getReturnType())) {
                    return targetForumList;
                }
                throw new UnsupportedOperationException("Metodo ForumRepository non previsto dal benchmark: " + nome);
        }
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Benchmark
    public Subcommento aggiungiSubcommentoACommento() {
        return service.aggiungiSubcommentoACommento(targetIdCommento, subcommento);
    }
}
