package it.unisa.diversifybe.Service;

import it.unisa.diversifybe.Model.CampagnaCrowdFunding;
import it.unisa.diversifybe.Model.Paese;
import it.unisa.diversifybe.Repository.CampagnaCrowdFundingRepository;
import it.unisa.diversifybe.Repository.PaeseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Objects;

/**
 * Service per la gestione delle campagne di crowdfunding.
 * Fornisce metodi per le operazioni CRUD e per il filtraggio delle campagne.
 */
@Service
@RequiredArgsConstructor
public class CampagnaCrowdFundingService {

    private final PaeseRepository paeseRepository;
    private final CampagnaCrowdFundingRepository repository;

    /**
     * Restituisce tutte le campagne di crowdfunding.
     *
     * @return una lista di tutte le campagne disponibili.
     */
    public List<CampagnaCrowdFunding> getAllCampagne() {
        final List<CampagnaCrowdFunding> allCampaigns = new ArrayList<>();
        final List<Paese> paesi = paeseRepository.findAll();

        for (final Paese paese : paesi) {
            if (paese.getCampagneCrowdfunding() != null) {
                allCampaigns.addAll(paese.getCampagneCrowdfunding());
            }
        }

        return allCampaigns;
    }

    /**
     * Cerca una campagna di crowdfunding in base al suo ID.
     *
     * @param idCampagna l'ID della campagna.
     * @return un Optional contenente la campagna se trovata, altrimenti vuoto.
     */
    public Optional<CampagnaCrowdFunding> getCampagnaByIdCampagna(final String idCampagna) {
        if (idCampagna == null || idCampagna.isBlank()) {
            throw new IllegalArgumentException(
                    "L'ID della campagna non può essere nullo o vuoto."
            );
        }

       final List<Paese> paesi =
                paeseRepository.findByCampagneCrowdfundingContains(idCampagna);

        for (final Paese paese : paesi) {
            if (paese.getCampagneCrowdfunding() != null) {
                for (final CampagnaCrowdFunding campagna : paese.getCampagneCrowdfunding()) {
                    if (idCampagna.equals(campagna.getIdCampagna())) {
                        return Optional.of(campagna);
                    }
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Restituisce tutte le campagne con un titolo esatto specificato.
     *
     * @param titolo il titolo della campagna.
     * @return una lista di campagne con il titolo specificato.
     */
    public List<CampagnaCrowdFunding> getCampagneByTitolo(final String titolo) {
        if (titolo == null || titolo.isBlank()) {
            throw new IllegalArgumentException("Il titolo non può essere nullo o vuoto.");
        }

        return repository.findByTitolo(titolo);
    }

    /**
     * Cerca le campagne che contengono una parola chiave nel titolo.
     *
     * @param keyword la parola chiave da cercare nel titolo.
     * @return una lista di campagne che contengono la parola chiave.
     */
    public List<CampagnaCrowdFunding> getCampagneByTitoloContaining(final String keyword) {
        return repository.findByTitoloContaining(keyword);
    }

    public List<CampagnaCrowdFunding> getCampagneByDataInizio(final LocalDate dataInizio) {
        if (dataInizio == null) {
            throw new IllegalArgumentException("Lo stato non può essere nullo o vuoto.");
        }

        return repository.findByDataInizio(dataInizio);
    }

    /**
     * Cerca le campagne in base al loro stato.
     *
     * @param stato lo stato della campagna.
     * @return una lista di campagne con lo stato specificato.
     */
    public List<CampagnaCrowdFunding> getCampagneByStato(final String stato) {
        if (stato == null || stato.isBlank()) {
            throw new IllegalArgumentException("Lo stato non può essere nullo o vuoto.");
        }

        return repository.findByStato(stato);
    }

    /**
     * Cerca le campagne in base al Paese in cui sono state pubblicate
     *
     * @param paese il Paese in cui sono state pubblicate.
     * @return una lista di campagne pubblicate in quel Paese
     */
    public List<CampagnaCrowdFunding> findCampagneByPaese(final String paese) {
        final List<Paese> paesi = paeseRepository.findByNome(paese);
        final List<CampagnaCrowdFunding> campagneEstratte = new ArrayList<>();

        for (final Paese p : paesi) {
            if (p.getCampagneCrowdfunding() != null) {
                campagneEstratte.addAll(p.getCampagneCrowdfunding());
            }
        }

        return campagneEstratte;
    }

    /**
     * Cerca le campagne in base alla data prevista di fine.
     *
     * @param dataPrevistaFine la data prevista di fine della campagna.
     * @return una lista di campagne con la data di fine prevista specificata.
     */
    public List<CampagnaCrowdFunding> getCampagneByDataPrevistaFine(final LocalDate dataPrevistaFine) {
        if (dataPrevistaFine == null) {
            throw new IllegalArgumentException("La data prevista di fine non può essere nulla.");
        }

        return repository.findByDataPrevistaFine(dataPrevistaFine);
    }

    /**
     * Crea una nuova campagna di crowdfunding.
     *
     * @param campagna i dati della nuova campagna.
     * @return la campagna creata.
     */
    public CampagnaCrowdFunding createCampagna(final CampagnaCrowdFunding campagna) {
        if (campagna == null || campagna.getTitolo() == null || campagna.getTitolo().isBlank()) {
            throw new IllegalArgumentException("I dati della campagna non possono essere nulli o incompleti.");
        }

        final String paese = campagna.getPaese();

        // Trova il paese di riferimento
        final Paese paeseEntity = paeseRepository.findByNome(paese).stream().findFirst()
                .orElseThrow(() -> new RuntimeException("Paese non trovato: " + paese));

        // Aggiungi la campagna alla lista
        if (paeseEntity.getCampagneCrowdfunding() == null) {
            paeseEntity.setCampagneCrowdfunding(new ArrayList<>());
        }

        paeseEntity.getCampagneCrowdfunding().add(campagna);

        // Salva il paese aggiornato
        paeseRepository.save(paeseEntity);
        return campagna;
    }

    /**
     * Aggiorna una campagna esistente.
     *
     * @param idCampagna      l'ID della campagna da aggiornare.
     * @param updatedCampagna i dati aggiornati della campagna.
     * @return la campagna aggiornata.
     * @throws RuntimeException se la campagna con l'ID specificato non viene trovata.
     */
    public CampagnaCrowdFunding updateCampagna(final String idCampagna, final CampagnaCrowdFunding updatedCampagna) {
        if (idCampagna == null || idCampagna.isBlank()) {
            throw new IllegalArgumentException(
                    "L'ID della campagna non può essere nullo o vuoto."
            );
        }

        if (updatedCampagna == null
                || updatedCampagna.getTitolo() == null
                || updatedCampagna.getTitolo().isBlank()) {

            throw new IllegalArgumentException(
                    "I dati aggiornati della campagna non possono essere nulli o incompleti."
            );
        }

        // C1, C2, C3: recupera esclusivamente i Paesi
        // contenenti la campagna richiesta.
        List<Paese> paesi =
                paeseRepository.findByCampagneCrowdfundingContains(
                        idCampagna
                );

        for (Paese paese : paesi) {

            if (paese.getCampagneCrowdfunding() == null) {
                continue;
            }

            for (CampagnaCrowdFunding campagna
                    : paese.getCampagneCrowdfunding()) {

                if (!idCampagna.equals(campagna.getIdCampagna())) {
                    continue;
                }

                // C4: aggiorna esclusivamente gli attributi modificati.
                boolean modified = false;

                if (!Objects.equals(
                        campagna.getTitolo(),
                        updatedCampagna.getTitolo()
                )) {
                    campagna.setTitolo(updatedCampagna.getTitolo());
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getDescrizione(),
                        updatedCampagna.getDescrizione()
                )) {
                    campagna.setDescrizione(
                            updatedCampagna.getDescrizione()
                    );
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getCategoria(),
                        updatedCampagna.getCategoria()
                )) {
                    campagna.setCategoria(
                            updatedCampagna.getCategoria()
                    );
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getDataInizio(),
                        updatedCampagna.getDataInizio()
                )) {
                    campagna.setDataInizio(
                            updatedCampagna.getDataInizio()
                    );
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getDataPrevistaFine(),
                        updatedCampagna.getDataPrevistaFine()
                )) {
                    campagna.setDataPrevistaFine(
                            updatedCampagna.getDataPrevistaFine()
                    );
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getSommaDaRaccogliere(),
                        updatedCampagna.getSommaDaRaccogliere()
                )) {
                    campagna.setSommaDaRaccogliere(
                            updatedCampagna.getSommaDaRaccogliere()
                    );
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getSommaRaccolta(),
                        updatedCampagna.getSommaRaccolta()
                )) {
                    campagna.setSommaRaccolta(
                            updatedCampagna.getSommaRaccolta()
                    );
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getStato(),
                        updatedCampagna.getStato()
                )) {
                    campagna.setStato(updatedCampagna.getStato());
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getLinkDonazione(),
                        updatedCampagna.getLinkDonazione()
                )) {
                    campagna.setLinkDonazione(
                            updatedCampagna.getLinkDonazione()
                    );
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getImmagine(),
                        updatedCampagna.getImmagine()
                )) {
                    campagna.setImmagine(updatedCampagna.getImmagine());
                    modified = true;
                }

                if (!Objects.equals(
                        campagna.getPaese(),
                        updatedCampagna.getPaese()
                )) {
                    campagna.setPaese(updatedCampagna.getPaese());
                    modified = true;
                }

                // C4: evita scritture sul database
                // quando la campagna non è stata modificata.
                if (modified) {
                    paeseRepository.save(paese);
                }

                return campagna;
            }
        }

        // Gestione originale della campagna non trovata.
        throw new RuntimeException(
                "Campagna non trovata con ID: " + idCampagna
        );
    }

    /**
     * Elimina una campagna specifica in base al suo ID.
     *
     * @param idCampagna l'ID della campagna da eliminare.
     * @throws RuntimeException se la campagna con l'ID specificato non viene trovata.
     */

   public void deleteCampagna(String idCampagna) {

    // Validazione originale.
    if (idCampagna == null || idCampagna.isBlank()) {

        throw new IllegalArgumentException(
                "L'ID della campagna non può essere nullo o vuoto."
        );
    }

    // C1, C2, C3:
    // recupera soltanto i Paesi contenenti la campagna.
    List<Paese> paesi =
            paeseRepository.findByCampagneCrowdfundingContains(
                    idCampagna
            );

    for (Paese paese : paesi) {

        List<CampagnaCrowdFunding> campagne =
                paese.getCampagneCrowdfunding();

        if (campagne == null) {
            continue;
        }

        // Rimuove tutte le occorrenze dell'ID
        // all'interno del Paese individuato.
        boolean campagnaRimossa = campagne.removeIf(
                campagna ->
                        idCampagna.equals(campagna.getIdCampagna())
        );

        if (campagnaRimossa) {

            // Mantiene la semantica originale della persistenza.
            paeseRepository.save(paese);

            // C1, C4:
            // termina immediatamente dopo il salvataggio.
            return;
        }
    }

    // Gestione originale della campagna non trovata.
    throw new RuntimeException(
            "Campagna non trovata con ID: " + idCampagna
    );

  }
}
