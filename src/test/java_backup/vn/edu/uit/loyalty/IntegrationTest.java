package vn.edu.uit.loyalty;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import vn.edu.uit.loyalty.config.AsyncSyncConfiguration;
import vn.edu.uit.loyalty.config.DatabaseTestcontainer;
import vn.edu.uit.loyalty.config.RedisTestContainer;

/**
 * Base composite annotation for integration tests.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(
    classes = {
        LoyaltySystemApp.class,
        AsyncSyncConfiguration.class,
        vn.edu.uit.loyalty.config.JacksonHibernateConfiguration.class,
        DatabaseTestcontainer.class,
        RedisTestContainer.class,
    }
)
public @interface IntegrationTest {}
