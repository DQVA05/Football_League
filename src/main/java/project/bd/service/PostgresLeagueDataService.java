package project.bd.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import project.bd.bot.FormField;
import project.bd.bot.ManagedEntity;
import project.bd.database.ConnectionFactory;
import project.bd.database.DatabaseConfig;
import project.bd.database.DatabaseInitializer;
import project.bd.logic.Football_Federation;
import project.bd.repo.LeagueDatabaseRepository;

/**
 * Implementación persistente del servicio usado por SoccerBot.
 *
 * La lógica y las validaciones permanecen en InMemoryLeagueDataService. Esta
 * clase carga el agregado desde PostgreSQL y guarda cada operación válida en
 * una transacción.
 */
public final class PostgresLeagueDataService implements LeagueDataService {

    private final LeagueDatabaseRepository repository;
    private InMemoryLeagueDataService delegate;

    public PostgresLeagueDataService(DatabaseConfig config) {
        ConnectionFactory connectionFactory = new ConnectionFactory(config);
        connectionFactory.verifyConnection();
        new DatabaseInitializer(connectionFactory).initialize();
        repository = new LeagueDatabaseRepository(connectionFactory);
        delegate = new InMemoryLeagueDataService(repository.loadFederation());
    }

    @Override
    public synchronized Football_Federation getFederation() {
        return delegate.getFederation();
    }

    @Override
    public synchronized List<Object> findAll(ManagedEntity entity) {
        return delegate.findAll(entity);
    }

    @Override
    public synchronized List<Object> search(ManagedEntity entity, String query) {
        return delegate.search(entity, query);
    }

    @Override
    public synchronized List<Object> relationOptions(
            FormField field,
            Map<String, Object> formValues,
            Object recordBeingEdited) {
        return delegate.relationOptions(field, formValues, recordBeingEdited);
    }

    @Override
    public synchronized String label(ManagedEntity entity, Object record) {
        return delegate.label(entity, record);
    }

    @Override
    public synchronized String details(ManagedEntity entity, Object record) {
        return delegate.details(entity, record);
    }

    @Override
    public synchronized OperationResult create(ManagedEntity entity, Map<String, Object> values) {
        OperationResult result = delegate.create(entity, values);
        return persistWhenSuccessful(result);
    }

    @Override
    public synchronized OperationResult update(
            ManagedEntity entity,
            Object record,
            String fieldKey,
            Object value) {
        OperationResult result = delegate.update(entity, record, fieldKey, value);
        return persistWhenSuccessful(result);
    }

    @Override
    public synchronized OperationResult delete(ManagedEntity entity, Object record) {
        OperationResult result = delegate.delete(entity, record);
        return persistWhenSuccessful(result);
    }

    private OperationResult persistWhenSuccessful(OperationResult result) {
        Objects.requireNonNull(result);
        OperationResult finalResult = result;
        if (result.success()) {
            try {
                repository.saveSnapshot(delegate);
            } catch (RuntimeException exception) {
                restoreFromDatabase();
                String detail = exception.getCause() == null
                        ? exception.getMessage()
                        : exception.getCause().getMessage();
                finalResult = OperationResult.error(
                        "La operación no se guardó en PostgreSQL. "
                        + (detail == null ? "Revisa la consola del programa." : detail));
            }
        }
        return finalResult;
    }

    private void restoreFromDatabase() {
        delegate = new InMemoryLeagueDataService(repository.loadFederation());
    }
}
