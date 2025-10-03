package br.com.poc

import org.redisson.Redisson
import org.redisson.api.RedissonClient
import org.redisson.config.Config

object RedisConfig {
    val client: RedissonClient by lazy {
        val config = Config()
        config.useSingleServer()
            .setAddress("redis://localhost:6379")
            .setConnectionPoolSize(64)
            .setConnectionMinimumIdleSize(16)
            .setTimeout(3000)
            .setRetryAttempts(3)

        Redisson.create(config)
    }
}