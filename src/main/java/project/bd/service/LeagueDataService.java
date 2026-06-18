package project.bd.service;

import java.util.List;
import java.util.Map;

import project.bd.bot.FormField;
import project.bd.bot.ManagedEntity;
import project.bd.logic.Football_Federation;

/**
 * Contrato entre SoccerBot y la fuente de datos.
 * La implementación actual trabaja en memoria; una implementación JDBC puede
 * sustituirla sin cambiar el flujo conversacional del bot.
 */
public interface LeagueDataService {

    Football_Federation getFederation();

    List<Object> findAll(ManagedEntity entity);

    List<Object> search(ManagedEntity entity, String query);

    List<Object> relationOptions(
            FormField field,
            Map<String, Object> formValues,
            Object recordBeingEdited);

    String label(ManagedEntity entity, Object record);

    String details(ManagedEntity entity, Object record);

    OperationResult create(ManagedEntity entity, Map<String, Object> values);

    OperationResult update(
            ManagedEntity entity,
            Object record,
            String fieldKey,
            Object value);

    OperationResult delete(ManagedEntity entity, Object record);
}
