package it.unisa.diversifybe.Repository;

import it.unisa.diversifybe.Model.Benchmark;
import it.unisa.diversifybe.Model.Paese;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.Query;

/**
 * Repository per la gestione delle entità {@link Paese} nel database MongoDB.
 * <p>
 * Estende {@link MongoRepository}, fornendo operazioni CRUD standard per le entità di tipo {@link Paese}.
 * Include metodi personalizzati per query specifiche basate sui campi del modello.
 */

public interface PaeseRepository extends MongoRepository<Paese, String> {

    /**
     * Trova i paesi in base al nome esatto.
     *
     * @param nome il nome esatto del paese da cercare.
     * @return una lista di paesi con il nome specificato.
     */

    List<Paese> findByNome(String nome);

    /**
     * Trova i paesi che contengono una specifica parola chiave nel nome.
     *
     * @param keyword la parola chiave da cercare nel nome dei paesi.
     * @return una lista di paesi con nomi che contengono la parola chiave specificata.
     */

    List<Paese> findByNomeContaining(String keyword);

    /**
     * Trova i paesi che sono associati a un forum specifico.
     *
     * @param idForum l'ID del forum associato al paese.
     * @return una lista di paesi con il forum specificato.
     */

    List<Paese> findByForum(String idForum);

    /**
     * Trova i paesi che contengono una specifica campagna di crowdfunding.
     *
     * @param idCampagna l'ID della campagna di crowdfunding.
     * @return una lista di paesi che includono la campagna di crowdfunding specificata.
     */
    @Query("{ 'campagneCrowdfunding.idCampagna': ?0 }")
    List<Paese> findByCampagneCrowdfundingContains(String idCampagna);

    /**
     * Trova i paesi che contengono almeno una campagna di crowdfunding con l'ID specificato.
     * Il filtro è eseguito da MongoDB sul campo annidato campagneCrowdfunding.idCampagna
     * (match su elemento di array).
     *
     * @param idCampagna l'ID della campagna di crowdfunding.
     * @return una lista di paesi che includono la campagna specificata.
     */
    @Query("{ 'campagneCrowdfunding.idCampagna': ?0 }")
    List<Paese> findByCampagneCrowdfundingIdCampagna(String idCampagna);

    /**
     * Trova i paesi che hanno un benchmark di un tipo specifico.
     *
     * @param tipo il tipo di benchmark da cercare.
     * @return una lista di paesi che includono il benchmark con il tipo specificato.
     */

    List<Paese> findByBenchmark(List<Benchmark> tipo);

    /**
     * Trova i paesi che contengono almeno un benchmark con l'ID specificato.
     * Il filtro è eseguito da MongoDB sul campo annidato benchmark.idBenchmark
     * (match su elemento di array).
     *
     * @param idBenchmark l'ID del benchmark.
     * @return una lista di paesi che includono il benchmark specificato.
     */

    @Query("{ 'benchmark.idBenchmark': ?0 }")
    List<Paese> findByBenchmarkIdBenchmark(String idBenchmark);

    /**
     * Imposta il campo benchmark di tutti i paesi con il nome indicato,
     * senza riscrivere l'intero documento (operazione $set sul solo campo benchmark).
     *
     * @param nome      il nome esatto del paese.
     * @param benchmark la nuova lista di benchmark.
     * @return il numero di documenti modificati.
     */
    @Query("{ 'nome': ?0 }")
    @Update("{ '$set': { 'benchmark': ?1 } }")
    long updateBenchmarkByNome(String nome, List<Benchmark> benchmark);

    /**
     * Trova i paesi associati a documenti informativi specifici.
     *
     * @param documentiInformativi il nome o l'identificatore dei documenti informativi da cercare.
     * @return una lista di paesi che contengono i documenti informativi specificati.
     */

    List<Paese> findByDocumentiInformativi(String documentiInformativi);
}


