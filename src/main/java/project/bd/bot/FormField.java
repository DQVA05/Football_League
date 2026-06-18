package project.bd.bot;

import java.util.List;

/** Describe un paso de entrada de datos del formulario conversacional. */
public record FormField(
        String key,
        String label,
        String prompt,
        InputKind kind,
        ManagedEntity relationType,
        boolean required,
        List<String> options) {

    public static FormField text(String key, String label, String prompt) {
        return new FormField(key, label, prompt, InputKind.TEXT, null, true, List.of());
    }

    public static FormField integer(String key, String label, String prompt) {
        return new FormField(key, label, prompt, InputKind.INTEGER, null, true, List.of());
    }

    public static FormField date(String key, String label, String prompt) {
        return new FormField(key, label, prompt, InputKind.DATE, null, true, List.of());
    }

    public static FormField relation(
            String key,
            String label,
            String prompt,
            ManagedEntity relationType,
            boolean required) {
        return new FormField(key, label, prompt, InputKind.RELATION, relationType, required, List.of());
    }

    public static FormField option(
            String key,
            String label,
            String prompt,
            List<String> options) {
        return new FormField(key, label, prompt, InputKind.OPTION, null, true, options);
    }
}
