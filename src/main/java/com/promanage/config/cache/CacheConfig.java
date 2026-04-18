package com.promanage.config.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.Map;

@Configuration
public class CacheConfig implements CachingConfigurer {

	public static final String CACHE_PROJECTS = "projects";
	public static final String CACHE_ISSUES = "issues";
	public static final String CACHE_USERS = "users";
	public static final String CACHE_PERMISSIONS = "permissions";
	public static final String CACHE_WORKFLOWS = "workflows";

	@Bean
	public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {

		ObjectMapper mapper = new ObjectMapper();

		mapper.registerModule(new JavaTimeModule());
		mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

		// 🔥 CRITICAL FIX — enable type info
		mapper.activateDefaultTyping(mapper.getPolymorphicTypeValidator(), ObjectMapper.DefaultTyping.NON_FINAL);

		GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer(mapper);

		RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
				.entryTtl(Duration.ofMinutes(30))
				.serializeKeysWith(
						RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
				.serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(jsonSerializer))
				.disableCachingNullValues();

		Map<String, RedisCacheConfiguration> perCacheConfig = Map.of(CACHE_PROJECTS,
				defaultConfig.entryTtl(Duration.ofMinutes(15)), CACHE_ISSUES,
				defaultConfig.entryTtl(Duration.ofMinutes(5)), CACHE_USERS, defaultConfig.entryTtl(Duration.ofHours(1)),
				CACHE_PERMISSIONS, defaultConfig.entryTtl(Duration.ofHours(6)), CACHE_WORKFLOWS,
				defaultConfig.entryTtl(Duration.ofHours(2)));

		return RedisCacheManager.builder(connectionFactory).cacheDefaults(defaultConfig)
				.withInitialCacheConfigurations(perCacheConfig).transactionAware().build();
	}
}
