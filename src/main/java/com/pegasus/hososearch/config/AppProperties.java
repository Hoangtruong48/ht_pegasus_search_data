package com.pegasus.hososearch.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Cache cache = new Cache();
    private final Mongodb mongodb = new Mongodb();
    private final Kafka kafka = new Kafka();

    public Cache getCache() {
        return cache;
    }

    public Mongodb getMongodb() {
        return mongodb;
    }

    public Kafka getKafka() {
        return kafka;
    }

    public static class Cache {
        /**
         * Giới hạn dung lượng RAM tối đa cho Caffeine Cache (mặc định 1GB).
         */
        private DataSize maxWeight = DataSize.ofGigabytes(1);

        public DataSize getMaxWeight() {
            return maxWeight;
        }

        public void setMaxWeight(DataSize maxWeight) {
            this.maxWeight = maxWeight;
        }
    }

    public static class Mongodb {
        private String collection = "ho_so";
        private Duration queryTimeout = Duration.ofMillis(50);
        private final Pool pool = new Pool();
        private final Socket socket = new Socket();
        private final Cluster cluster = new Cluster();

        public String getCollection() {
            return collection;
        }

        public void setCollection(String collection) {
            this.collection = collection;
        }

        public Duration getQueryTimeout() {
            return queryTimeout;
        }

        public void setQueryTimeout(Duration queryTimeout) {
            this.queryTimeout = queryTimeout;
        }

        public Pool getPool() {
            return pool;
        }

        public Socket getSocket() {
            return socket;
        }

        public Cluster getCluster() {
            return cluster;
        }

        public static class Pool {
            private int minSize = 20;
            private int maxSize = 100;
            private Duration maxWaitTime = Duration.ofMillis(30);
            private Duration maxConnectionIdleTime = Duration.ofSeconds(60);
            private Duration maxConnectionLifeTime = Duration.ofMinutes(30);

            public int getMinSize() {
                return minSize;
            }

            public void setMinSize(int minSize) {
                this.minSize = minSize;
            }

            public int getMaxSize() {
                return maxSize;
            }

            public void setMaxSize(int maxSize) {
                this.maxSize = maxSize;
            }

            public Duration getMaxWaitTime() {
                return maxWaitTime;
            }

            public void setMaxWaitTime(Duration maxWaitTime) {
                this.maxWaitTime = maxWaitTime;
            }

            public Duration getMaxConnectionIdleTime() {
                return maxConnectionIdleTime;
            }

            public void setMaxConnectionIdleTime(Duration maxConnectionIdleTime) {
                this.maxConnectionIdleTime = maxConnectionIdleTime;
            }

            public Duration getMaxConnectionLifeTime() {
                return maxConnectionLifeTime;
            }

            public void setMaxConnectionLifeTime(Duration maxConnectionLifeTime) {
                this.maxConnectionLifeTime = maxConnectionLifeTime;
            }
        }

        public static class Socket {
            private Duration connectTimeout = Duration.ofMillis(1000);
            private Duration readTimeout = Duration.ofMillis(50);

            public Duration getConnectTimeout() {
                return connectTimeout;
            }

            public void setConnectTimeout(Duration connectTimeout) {
                this.connectTimeout = connectTimeout;
            }

            public Duration getReadTimeout() {
                return readTimeout;
            }

            public void setReadTimeout(Duration readTimeout) {
                this.readTimeout = readTimeout;
            }
        }

        public static class Cluster {
            private Duration serverSelectionTimeout = Duration.ofMillis(100);

            public Duration getServerSelectionTimeout() {
                return serverSelectionTimeout;
            }

            public void setServerSelectionTimeout(Duration serverSelectionTimeout) {
                this.serverSelectionTimeout = serverSelectionTimeout;
            }
        }
    }

    public static class Kafka {
        private String syncTopic = "sync_data";

        public String getSyncTopic() {
            return syncTopic;
        }

        public void setSyncTopic(String syncTopic) {
            this.syncTopic = syncTopic;
        }
    }
}
