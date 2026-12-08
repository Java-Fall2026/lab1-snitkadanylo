package ua.delivery.repository;

/**
 * Functional interface for extracting a unique string identifier from a domain entity.
 *
 * @param <T> the type of the entity
 */
@FunctionalInterface
public interface IdentityExtractor<T> {
    String identityOf(T item);
}