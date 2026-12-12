package it.unisa.diversifybe.Repository;

import it.unisa.diversifybe.Model.Commento;

public interface ForumRepositoryCustom {
    /**
     * Aggiunge il commento in coda a post.commenti del primo Forum contenente il post indicato,
     * tramite un singolo updateFirst con $push e operatore posizionale.
     *
     * @return numero di Forum che hanno soddisfatto il filtro (0 se il post non esiste)
     */
    long pushCommentoAlPost(String idPost, Commento commento);
}
