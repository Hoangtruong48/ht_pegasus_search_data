package com.pegasus.hososearch.repository;

import com.pegasus.hososearch.config.AppProperties;
import java.time.Duration;
import org.bson.Document;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class HoSoRepository {

    private final ReactiveMongoTemplate reactiveMongoTemplate;
    private final String collectionName;
    private final Duration queryTimeout;

    public HoSoRepository(ReactiveMongoTemplate reactiveMongoTemplate, AppProperties appProperties) {
        this.reactiveMongoTemplate = reactiveMongoTemplate;
        this.collectionName = appProperties.getMongodb().getCollection();
        this.queryTimeout = appProperties.getMongodb().getQueryTimeout();
    }

    /**
     * Truy vấn bất đồng bộ theo _id với hard timeout (mặc định 50ms) ở cả phía server lẫn Reactor client.
     */
    public Mono<Document> findRawById(String id) {
        Query query = Query.query(Criteria.where("_id").is(id))
                .maxTimeMsec(queryTimeout.toMillis());
        return reactiveMongoTemplate
                .findOne(query, Document.class, collectionName)
                .timeout(queryTimeout);
    }
}
