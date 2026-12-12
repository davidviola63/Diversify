package it.unisa.diversifybe.Repository;

import it.unisa.diversifybe.Model.Commento;
import it.unisa.diversifybe.Model.Forum;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

public class ForumRepositoryCustomImpl implements ForumRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public ForumRepositoryCustomImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public long pushCommentoAlPost(String idPost, Commento commento) {
        Query query = Query.query(Criteria.where("post.idPost").is(idPost));
        Update update = new Update().push("post.$.commenti", commento);
        return mongoTemplate.updateFirst(query, update, Forum.class).getMatchedCount();
    }
}
