package com.pegasus.hososearch.config;

import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.mongo.MongoClientSettingsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MongoConfig {

    @Bean
    public MongoClientSettingsBuilderCustomizer mongoClientSettingsCustomizer(AppProperties appProperties) {
        AppProperties.Mongodb mongoProps = appProperties.getMongodb();
        AppProperties.Mongodb.Pool pool = mongoProps.getPool();
        AppProperties.Mongodb.Socket socket = mongoProps.getSocket();
        AppProperties.Mongodb.Cluster cluster = mongoProps.getCluster();

        return builder -> builder
                .applyToConnectionPoolSettings(poolBuilder -> poolBuilder
                        .minSize(pool.getMinSize())
                        .maxSize(pool.getMaxSize())
                        .maxWaitTime(pool.getMaxWaitTime().toMillis(), TimeUnit.MILLISECONDS)
                        .maxConnectionIdleTime(pool.getMaxConnectionIdleTime().toMillis(), TimeUnit.MILLISECONDS)
                        .maxConnectionLifeTime(pool.getMaxConnectionLifeTime().toMillis(), TimeUnit.MILLISECONDS))
                .applyToSocketSettings(socketBuilder -> socketBuilder
                        .connectTimeout(Math.toIntExact(socket.getConnectTimeout().toMillis()), TimeUnit.MILLISECONDS)
                        .readTimeout(Math.toIntExact(socket.getReadTimeout().toMillis()), TimeUnit.MILLISECONDS))
                .applyToClusterSettings(clusterBuilder -> clusterBuilder
                        .serverSelectionTimeout(
                                cluster.getServerSelectionTimeout().toMillis(), TimeUnit.MILLISECONDS));
    }
}
