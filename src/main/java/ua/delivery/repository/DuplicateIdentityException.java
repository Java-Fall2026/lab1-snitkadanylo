package ua.delivery.repository;

/**
 * Unchecked exception thrown when attempting to add an entity with an identity
 * that already exists in the repository.
 */
public class DuplicateIdentityException extends IllegalStateException {

    public DuplicateIdentityException(String repositoryName, String identity) {
        super("Duplicate identity '" + identity + "' in repository '" + repositoryName + "'");
    }
}