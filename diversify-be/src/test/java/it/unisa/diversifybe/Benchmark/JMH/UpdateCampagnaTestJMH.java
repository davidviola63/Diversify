package it.unisa.diversifybe.Benchmark.JMH;

import it.unisa.diversifybe.Model.CampagnaCrowdFunding;
import it.unisa.diversifybe.Model.Paese;
import it.unisa.diversifybe.Repository.CampagnaCrowdFundingRepository;
import it.unisa.diversifybe.Repository.PaeseRepository;
import it.unisa.diversifybe.Service.CampagnaCrowdFundingService;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.mockito.Mockito.*;

@State(Scope.Thread)
@BenchmarkMode({Mode.AverageTime, Mode.Throughput})
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 10, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(3)
@Threads(1)
public class UpdateCampagnaTestJMH {

    @Param({"SMALL", "MEDIUM", "LARGE"})
    public String datasetSize;

    private CampagnaCrowdFundingService service;

    private PaeseRepository paeseRepository;
    private CampagnaCrowdFundingRepository campagnaRepository;

    private List<Paese> paesi;
    private Paese targetPaese;
    private CampagnaCrowdFunding targetCampagna;

    private String targetId;

    private CampagnaCrowdFunding updateA;
    private CampagnaCrowdFunding updateB;

    private boolean alternate;

    @Setup(Level.Trial)
    public void setup() {

        int numeroPaesi;
        int campagnePerPaese;

        switch (datasetSize) {
            case "SMALL" -> {
                numeroPaesi = 10;
                campagnePerPaese = 10;
            }
            case "MEDIUM" -> {
                numeroPaesi = 50;
                campagnePerPaese = 50;
            }
            case "LARGE" -> {
                numeroPaesi = 200;
                campagnePerPaese = 100;
            }
            default -> throw new IllegalArgumentException(
                    "Dataset non valido: " + datasetSize
            );
        }

        // Creazione dei repository mockati.
        // stubOnly evita la registrazione delle invocazioni,
        // riducendo accumulo di memoria e overhead di Mockito.
        paeseRepository = mock(
                PaeseRepository.class,
                withSettings().stubOnly()
        );

        campagnaRepository = mock(
                CampagnaCrowdFundingRepository.class,
                withSettings().stubOnly()
        );

        service = new CampagnaCrowdFundingService(
                paeseRepository,
                campagnaRepository
        );

        paesi = new ArrayList<>(numeroPaesi);

        int targetPaeseIndex = numeroPaesi / 2;
        int targetCampagnaIndex = campagnePerPaese / 2;

        // Generazione deterministica del dataset.
        for (int i = 0; i < numeroPaesi; i++) {

            Paese paese = new Paese();

            paese.set_id("documento-" + i);
            paese.setIdPaese("paese-" + i);
            paese.setNome("Paese " + i);

            List<CampagnaCrowdFunding> campagne =
                    new ArrayList<>(campagnePerPaese);

            for (int j = 0; j < campagnePerPaese; j++) {

                CampagnaCrowdFunding campagna =
                        new CampagnaCrowdFunding();

                campagna.setIdCampagna(
                        "campagna-" + i + "-" + j
                );

                campagna.setTitolo("Campagna " + i + "-" + j);
                campagna.setDescrizione("Descrizione iniziale");
                campagna.setCategoria("Sostenibilita");

                campagna.setDataInizio(
                        LocalDate.of(2026, 1, 1)
                );

                campagna.setDataPrevistaFine(
                        LocalDate.of(2026, 12, 31)
                );

                campagna.setSommaDaRaccogliere(
                        BigDecimal.valueOf(10000)
                );

                campagna.setSommaRaccolta(
                        BigDecimal.valueOf(1000)
                );

                campagna.setStato("attiva");
                campagna.setImmagine("image.png");
                campagna.setLinkDonazione(
                        "https://example.com/donazione"
                );

                campagna.setPaese(paese.getNome());

                campagne.add(campagna);

                // Individuazione della campagna target.
                if (i == targetPaeseIndex
                        && j == targetCampagnaIndex) {

                    targetPaese = paese;
                    targetCampagna = campagna;
                    targetId = campagna.getIdCampagna();
                }
            }

            paese.setCampagneCrowdfunding(campagne);
            paesi.add(paese);
        }

        // Payload preallocati e alternati durante il benchmark.
        updateA = createUpdate("A", 2000);
        updateB = createUpdate("B", 3000);

        // Configurazione necessaria per BEFORE.
        when(paeseRepository.findAll())
                .thenReturn(paesi);

        // Configurazione necessaria per AFTER.
        when(paeseRepository
                .findByCampagneCrowdfundingContains(targetId))
                .thenReturn(List.of(targetPaese));

        // Comportamento comune a entrambe le versioni.
        when(paeseRepository.save(any(Paese.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        // Verifica funzionale fuori dalla misurazione.
        validateResult(
                service.updateCampagna(targetId, updateA),
                updateA
        );

        validateResult(
                service.updateCampagna(targetId, updateB),
                updateB
        );
    }

    @Setup(Level.Iteration)
    public void resetState() {

        // Ripristina lo stesso stato iniziale
        // all'inizio di ogni iterazione JMH.
        validateResult(
                service.updateCampagna(targetId, updateB),
                updateB
        );

        alternate = false;
    }

    @Benchmark
    public void updateCampagna(Blackhole blackhole) {

        CampagnaCrowdFunding updatedCampagna =
                alternate ? updateB : updateA;

        alternate = !alternate;

        CampagnaCrowdFunding result =
                service.updateCampagna(
                        targetId,
                        updatedCampagna
                );

        blackhole.consume(result);
    }

    @TearDown(Level.Iteration)
    public void validateIteration() {

        CampagnaCrowdFunding expected =
                alternate ? updateA : updateB;

        validateResult(targetCampagna, expected);
    }

    private CampagnaCrowdFunding createUpdate(
            String suffix,
            long sommaRaccolta
    ) {

        CampagnaCrowdFunding update =
                new CampagnaCrowdFunding();

        update.setIdCampagna(targetId);
        update.setTitolo("Titolo aggiornato " + suffix);
        update.setDescrizione("Descrizione aggiornata " + suffix);
        update.setCategoria("Sostenibilita");

        update.setDataInizio(
                LocalDate.of(2026, 1, 1)
        );

        update.setDataPrevistaFine(
                LocalDate.of(2026, 12, 31)
        );

        update.setSommaDaRaccogliere(
                BigDecimal.valueOf(10000)
        );

        update.setSommaRaccolta(
                BigDecimal.valueOf(sommaRaccolta)
        );

        update.setStato("attiva");
        update.setImmagine("image.png");
        update.setLinkDonazione(
                "https://example.com/donazione"
        );

        update.setPaese(targetPaese.getNome());

        return update;
    }

    private void validateResult(
            CampagnaCrowdFunding result,
            CampagnaCrowdFunding expected
    ) {

        if (result == null
                || !expected.equals(result)
                || !expected.equals(targetCampagna)) {

            throw new IllegalStateException(
                    "Risultato non conforme ai dati attesi."
            );
        }
    }
}