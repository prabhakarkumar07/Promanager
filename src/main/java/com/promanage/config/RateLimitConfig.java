package com.promanage.config;

import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.grid.jcache.JCacheProxyManager;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.redisson.jcache.configuration.RedissonConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.cache.Cache;
import javax.cache.CacheManager;
import javax.cache.Caching;


@Configuration
public class RateLimitConfig {

    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.useSingleServer()
                .setAddress("redis://127.0.0.1:6379");

        return Redisson.create(config);
    }

    @Bean
    public ProxyManager<String> proxyManager(RedissonClient redissonClient) {

        CacheManager cacheManager = Caching.getCachingProvider().getCacheManager();

        // ✅ FIX: Proper typed configuration
        javax.cache.configuration.Configuration<String, byte[]> config =
                RedissonConfiguration.fromInstance(redissonClient);

        Cache<String, byte[]> cache =
                cacheManager.createCache("bucket4j-cache", config);

        return new JCacheProxyManager<>(cache);
    }
}