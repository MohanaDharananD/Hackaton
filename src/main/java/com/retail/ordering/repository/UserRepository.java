package com.retail.ordering.repository;

import com.retail.ordering.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * MongoDB repository for {@link User} documents.
 *
 * <p>Spring Data MongoDB automatically implements all CRUD methods at
 * runtime; custom query methods are derived from method-name conventions.</p>
 */
@Repository
public interface UserRepository extends MongoRepository<User, String> {

    /**
     * Finds a user by their unique email address.
     *
     * @param email the email address to search for
     * @return an {@link Optional} containing the user, or empty if not found
     */
    Optional<User> findByEmail(String email);

    /**
     * Checks whether a user with the given email already exists.
     *
     * @param email the email address to check
     * @return {@code true} if the email is already registered
     */
    boolean existsByEmail(String email);
}
