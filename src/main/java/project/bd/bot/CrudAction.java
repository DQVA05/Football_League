package project.bd.bot;

/** Operaciones disponibles para cada tipo de dato. */
public enum CrudAction {
    CREATE("Agregar"),
    SEARCH("Buscar"),
    UPDATE("Modificar"),
    DELETE("Eliminar");

    private final String label;

    CrudAction(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
