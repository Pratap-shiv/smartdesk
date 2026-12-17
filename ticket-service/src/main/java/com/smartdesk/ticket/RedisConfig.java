package com.smartdesk.ticket;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.cache.support.NullValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.RedisSerializer;

@Configuration
public class RedisConfig {

	@Bean
	RedisCacheConfiguration cacheConfiguration() {
		return RedisCacheConfiguration.defaultCacheConfig()
				.entryTtl((key, value) -> (value == null || value instanceof NullValue) ? Duration.ofMinutes(1)
						: Duration.ofMinutes(10).plusSeconds(ThreadLocalRandom.current().nextInt(120)))
				.serializeKeysWith(SerializationPair.fromSerializer(RedisSerializer.string()))
				.serializeValuesWith(SerializationPair.fromSerializer(RedisSerializer.json()));
	}
	
	@Bean
	RedisCacheManager cacheManager(RedisConnectionFactory factory, RedisCacheConfiguration config) {
		RedisCacheWriter writer = RedisCacheWriter.create(factory, w -> w.enableLocking().immediateWrites());
		return RedisCacheManager.builder(writer).cacheDefaults(config).build();
	}
}
