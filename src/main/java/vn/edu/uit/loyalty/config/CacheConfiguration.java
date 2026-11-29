package vn.edu.uit.loyalty.config;

import java.net.URI;
import java.util.concurrent.TimeUnit;
import javax.cache.configuration.MutableConfiguration;
import javax.cache.expiry.CreatedExpiryPolicy;
import javax.cache.expiry.Duration;
import org.hibernate.cache.jcache.ConfigSettings;
import org.redisson.Redisson;
import org.redisson.config.BaseConfig;
import org.redisson.config.ClusterServersConfig;
import org.redisson.config.Config;
import org.redisson.config.SingleServerConfig;
import org.redisson.jcache.configuration.RedissonConfiguration;
import org.springframework.boot.cache.autoconfigure.JCacheManagerCustomizer;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfiguration {

    @Bean
    @SuppressWarnings("deprecation")
    public javax.cache.configuration.Configuration<Object, Object> jcacheConfiguration(ApplicationProperties applicationProperties) {
        MutableConfiguration<Object, Object> jcacheConfig = new MutableConfiguration<>();

        var redis = applicationProperties.getCache().getRedis();
        URI redisUri = URI.create(redis.getServer()[0]);

        Config config = new Config();
        config.setCodec(new org.redisson.codec.SerializationCodec());
        if (redis.isCluster()) {
            ClusterServersConfig clusterServersConfig = config
                .useClusterServers()
                .setMasterConnectionPoolSize(redis.getConnectionPoolSize())
                .setMasterConnectionMinimumIdleSize(redis.getConnectionMinimumIdleSize())
                .setSubscriptionConnectionPoolSize(redis.getSubscriptionConnectionPoolSize())
                .addNodeAddress(redis.getServer());

            applyCommonConfig(clusterServersConfig, redis, redisUri);
        } else {
            SingleServerConfig singleServerConfig = config
                .useSingleServer()
                .setConnectionPoolSize(redis.getConnectionPoolSize())
                .setConnectionMinimumIdleSize(redis.getConnectionMinimumIdleSize())
                .setSubscriptionConnectionPoolSize(redis.getSubscriptionConnectionPoolSize())
                .setAddress(redis.getServer()[0]);

            applyCommonConfig(singleServerConfig, redis, redisUri);
        }
        jcacheConfig.setStatisticsEnabled(true);
        jcacheConfig.setExpiryPolicyFactory(CreatedExpiryPolicy.factoryOf(new Duration(TimeUnit.SECONDS, redis.getExpiration())));
        return RedissonConfiguration.fromInstance(Redisson.create(config), jcacheConfig);
    }

    private void applyCommonConfig(BaseConfig<?> baseConfig, ApplicationProperties.Cache.Redis redis, URI redisUri) {
        baseConfig
            .setTimeout(redis.getTimeout())
            .setConnectTimeout(redis.getConnectTimeout())
            .setRetryAttempts(redis.getRetryAttempts())
            .setKeepAlive(redis.isKeepAlive());

        String userInfo = redisUri.getUserInfo();
        if (userInfo == null || userInfo.isEmpty()) {
            return;
        }
        int colonIndex = userInfo.indexOf(':');
        if (colonIndex > 0) {
            baseConfig.setUsername(userInfo.substring(0, colonIndex));
        }
        String password = colonIndex >= 0 ? userInfo.substring(colonIndex + 1) : userInfo;
        if (!password.isEmpty()) {
            baseConfig.setPassword(password);
        }
    }

    @Bean
    public HibernatePropertiesCustomizer hibernatePropertiesCustomizer(javax.cache.CacheManager cm) {
        return hibernateProperties -> hibernateProperties.put(ConfigSettings.CACHE_MANAGER, cm);
    }

    @Bean
    public JCacheManagerCustomizer cacheManagerCustomizer(javax.cache.configuration.Configuration<Object, Object> jcacheConfiguration) {
        return cm -> {
            createCache(cm, vn.edu.uit.loyalty.domain.ProductCategory.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.Product.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.Store.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.UserAccount.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.RefreshToken.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.OtpVerification.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.MembershipTier.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.Member.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.TierHistory.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.Wallet.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.Reward.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.Voucher.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.Invoice.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.InvoiceItem.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.EarningRule.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.InvoiceRuleHit.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.Ledger.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.LedgerAllocation.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.AuditLog.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.SystemConfig.class.getName(), jcacheConfiguration);
            createCache(cm, vn.edu.uit.loyalty.domain.IdempotencyKey.class.getName(), jcacheConfiguration);
        };
    }

    private void createCache(
        javax.cache.CacheManager cm,
        String cacheName,
        javax.cache.configuration.Configuration<Object, Object> jcacheConfiguration
    ) {
        javax.cache.Cache<Object, Object> cache = cm.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        } else {
            cm.createCache(cacheName, jcacheConfiguration);
        }
    }
}
