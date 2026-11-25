package vn.edu.uit.loyalty.config;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.cache.interceptor.SimpleKeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CacheKeyGeneratorConfiguration {

    private GitProperties gitProperties;
    private BuildProperties buildProperties;

    @Autowired(required = false)
    public void setGitProperties(GitProperties gitProperties) {
        this.gitProperties = gitProperties;
    }

    @Autowired(required = false)
    public void setBuildProperties(BuildProperties buildProperties) {
        this.buildProperties = buildProperties;
    }

    @Bean
    public KeyGenerator keyGenerator() {
        String shortCommitId = Optional.ofNullable(gitProperties).map(GitProperties::getShortCommitId).orElse("");
        String buildTime = Optional.ofNullable(buildProperties)
            .map(BuildProperties::getTime)
            .map(DateTimeFormatter.ISO_INSTANT::format)
            .orElseGet(() -> DateTimeFormatter.ISO_INSTANT.format(Instant.now()));
        String prefix = shortCommitId.isEmpty() ? buildTime : shortCommitId + "_" + buildTime;
        return (target, method, params) ->
            prefix + "_" + target.getClass().getSimpleName() + "_" + method.getName() + "_" + SimpleKeyGenerator.generateKey(params);
    }
}
