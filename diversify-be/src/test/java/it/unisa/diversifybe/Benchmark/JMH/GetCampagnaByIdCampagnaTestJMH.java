
package it.unisa.diversifybe.Benchmark.JMH;

import it.unisa.diversifybe.Model.CampagnaCrowdFunding;
import it.unisa.diversifybe.Model.Paese;
import it.unisa.diversifybe.Repository.CampagnaCrowdFundingRepository;
import it.unisa.diversifybe.Repository.PaeseRepository;
import it.unisa.diversifybe.Service.CampagnaCrowdFundingService;

import org.mockito.Answers;
import org.mockito.Mockito;
import org.openjdk.jmh.annotations.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode({Mode.AverageTime, Mode.Throughput})
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 3, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 10, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(3)
@Threads(1)
public class GetCampagnaByIdCampagnaTestJMH {

    @Param({"SMALL", "MEDIUM", "LARGE"})
    public String datasetSize;

    private CampagnaCrowdFundingService service;
    private String idCampagna;
    private CampagnaCrowdFunding campagnaAttesa;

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
                campagnePerPaese = 100;
            }
            case "LARGE" -> {
                numeroPaesi = 200;
                campagnePerPaese = 500;
            }
            default -> throw new IllegalArgumentException(
                    "Dataset non valido: " + datasetSize
            );
        }

        // Dataset deterministico, comune a BEFORE e AFTER.
        List<Paese> paesi = new ArrayList<>(numeroPaesi);

        for (int i = 0; i < numeroPaesi; i++) {
            Paese paese = new Paese();
            paese.setIdPaese("paese-" + i);

            List<CampagnaCrowdFunding> campagne =
                    new ArrayList<>(campagnePerPaese);

            for (int j = 0; j < campagnePerPaese; j++) {
                CampagnaCrowdFunding campagna =
                        new CampagnaCrowdFunding();

                campagna.setIdCampagna(
                        "campagna-" + i + "-" + j
                );

                campagne.add(campagna);
            }

            paese.setCampagneCrowdfunding(campagne);
            paesi.add(paese);
        }

        // Caso peggiore per la ricerca originale:
        // ultima campagna dell'ultimo Paese.
        campagnaAttesa = paesi.get(numeroPaesi - 1)
                .getCampagneCrowdfunding()
                .get(campagnePerPaese - 1);

        idCampagna = campagnaAttesa.getIdCampagna();

        // Paese restituito dalla ricerca mirata (AFTER).
        Paese paeseCorrispondente = paesi.get(numeroPaesi - 1);

        // Mock compatibile con entrambe le versioni del Service.
        // BEFORE usa findAll(), AFTER usa findByCampagneCrowdfundingContains().
        PaeseRepository paeseRepository = Mockito.mock(
                PaeseRepository.class,
                Mockito.withSettings().defaultAnswer(invocation -> {

                    String nomeMetodo =
                            invocation.getMethod().getName();

                    if ("findAll".equals(nomeMetodo)
                            && invocation.getArguments().length == 0) {
                        return paesi;
                    }

                    if ("findByCampagneCrowdfundingContains".equals(nomeMetodo)) {
                        String idRichiesto =
                                invocation.getArgument(0, String.class);

                        return idCampagna.equals(idRichiesto)
                                ? List.of(paeseCorrispondente)
                                : List.of();
                    }

                    return Answers.RETURNS_DEFAULTS.answer(invocation);
                })
        );

        CampagnaCrowdFundingRepository repository =
                Mockito.mock(CampagnaCrowdFundingRepository.class);

        service = new CampagnaCrowdFundingService(
                paeseRepository,
                repository
        );

        // Controlli funzionali esterni alle misurazioni.
        Optional<CampagnaCrowdFunding> risultato =
                service.getCampagnaByIdCampagna(idCampagna);

        if (risultato.isEmpty()
                || risultato.get() != campagnaAttesa) {
            throw new IllegalStateException(
                    "La ricerca della campagna non è corretta."
            );
        }

        if (service.getCampagnaByIdCampagna(
                "campagna-inesistente").isPresent()) {
            throw new IllegalStateException(
                    "La ricerca di una campagna assente è errata."
            );
        }
    }

    @Benchmark
    public Optional<CampagnaCrowdFunding>
    getCampagnaByIdCampagna() {

        return service.getCampagnaByIdCampagna(idCampagna);
    }
}
