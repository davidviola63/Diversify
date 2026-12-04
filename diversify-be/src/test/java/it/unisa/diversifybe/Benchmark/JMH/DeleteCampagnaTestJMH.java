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
public class DeleteCampagnaTestJMH {

    @Param({"SMALL", "MEDIUM", "LARGE"})
    public String datasetSize;

    private CampagnaCrowdFundingService service;

    private PaeseRepository paeseRepository;
    private CampagnaCrowdFundingRepository campagnaRepository;

    private List<Paese> paesi;
    private Paese targetPaese;

    private List<CampagnaCrowdFunding> targetCampagne;
    private CampagnaCrowdFunding targetCampagna;

    private String targetId;
    private int targetCampagnaIndex;
    private int campagnePerPaese;

    @Setup(Level.Trial)
    public void setup() {

        int numeroPaesi;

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

        // Repository mockati senza accumulo delle invocazioni.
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
        targetCampagnaIndex = campagnePerPaese / 2;

        // Generazione deterministica dei dataset.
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

                campagna.setTitolo(
                        "Campagna " + i + "-" + j
                );

                campagna.setDescrizione(
                        "Descrizione della campagna"
                );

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
                    targetCampagne = campagne;
                }
            }

            paese.setCampagneCrowdfunding(campagne);
            paesi.add(paese);
        }

        // Configurazione necessaria per BEFORE.
        when(paeseRepository.findAll())
                .thenReturn(paesi);

        // Configurazione necessaria per AFTER.
        when(paeseRepository
                .findByCampagneCrowdfundingContains(targetId))
                .thenReturn(List.of(targetPaese));

        // Operazione di persistenza comune.
        when(paeseRepository.save(any(Paese.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        // Verifica funzionale preliminare.
        service.deleteCampagna(targetId);

        validateDeletion();

        // Ripristino dello stato iniziale.
        targetCampagne.add(
                targetCampagnaIndex,
                targetCampagna
        );
    }

    @Setup(Level.Invocation)
    public void resetState() {

        // Ripristina esclusivamente la campagna eliminata.
        // Non ricostruisce il dataset e non crea nuovi oggetti.
        if (targetCampagne.size() == campagnePerPaese - 1) {

            targetCampagne.add(
                    targetCampagnaIndex,
                    targetCampagna
            );
        }

        if (targetCampagne.size() != campagnePerPaese
                || targetCampagne.get(targetCampagnaIndex)
                != targetCampagna) {

            throw new IllegalStateException(
                    "Stato iniziale del dataset non valido."
            );
        }
    }

    @Benchmark
    public void deleteCampagna(Blackhole blackhole) {

        service.deleteCampagna(targetId);

        // Consuma lo stato modificato dal metodo void.
        blackhole.consume(targetCampagne);
    }

    @TearDown(Level.Invocation)
    public void validateInvocation() {

        validateDeletion();
    }

    private void validateDeletion() {

        if (targetCampagne.size() != campagnePerPaese - 1) {

            throw new IllegalStateException(
                    "Numero di campagne non corretto dopo la cancellazione."
            );
        }

        for (CampagnaCrowdFunding campagna : targetCampagne) {

            if (targetId.equals(campagna.getIdCampagna())) {

                throw new IllegalStateException(
                        "La campagna target non è stata eliminata."
                );
            }
        }
    }
}