package com.retail.ordering.config;

import com.retail.ordering.model.User;
import com.retail.ordering.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.data.mongodb.core.index.IndexResolver;
import org.springframework.data.mongodb.core.index.MongoPersistentEntityIndexResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.stream.Collectors;

/**
 * MongoDB-specific configuration including:
 * <ul>
 *   <li>Auditing support ({@code @CreatedDate}, {@code @LastModifiedDate}) via
 *       {@link EnableMongoAuditing}.</li>
 *   <li>Automatic index creation for all annotated entity fields on startup.</li>
 *   <li>Custom {@link UserDetailsService} bean backed by MongoDB, wiring
 *       Spring Security to the application's {@link User} documents.</li>
 * </ul>
 */
@Configuration
@EnableMongoAuditing
@RequiredArgsConstructor
public class MongoConfig {

    private final MongoTemplate mongoTemplate;
    private final MongoMappingContext mongoMappingContext;
    private final UserRepository userRepository;

    /**
     * Programmatically creates all indexes declared on {@link com.retail.ordering.model}
     * entities so that the app works correctly even when
     * {@code spring.data.mongodb.auto-index-creation} is disabled in production.
     */
    @Bean
    public boolean ensureIndexes() {
        IndexResolver resolver = new MongoPersistentEntityIndexResolver(mongoMappingContext);

        Class<?>[] indexedEntities = {
            com.retail.ordering.model.User.class,
            com.retail.ordering.model.Product.class,
            com.retail.ordering.model.Cart.class,
            com.retail.ordering.model.Order.class
        };

        for (Class<?> entity : indexedEntities) {
            IndexOperations indexOps = mongoTemplate.indexOps(entity);
            resolver.resolveIndexFor(entity).forEach(indexOps::ensureIndex);
        }

        return true;
    }

    /**
     * Provides a {@link UserDetailsService} that loads users from MongoDB.
     *
     * <p>User roles stored as plain strings (e.g. "ROLE_USER") are converted
     * to {@link SimpleGrantedAuthority} objects expected by Spring Security.</p>
     */
    @Bean
    public UserDetailsService userDetailsService() {
        return (String email) -> {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new UsernameNotFoundException(
                            "User not found with email: " + email));

            return org.springframework.security.core.userdetails.User.builder()
                    .username(user.getEmail())
                    .password(user.getPassword())
                    .authorities(
                        user.getRoles().stream()
                            .map(SimpleGrantedAuthority::new)
                            .collect(Collectors.toList())
                    )
                    .accountLocked(!user.isEnabled())
                    .build();
        };
    }
}
