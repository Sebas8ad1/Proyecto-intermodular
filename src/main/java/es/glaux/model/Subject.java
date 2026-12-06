package es.glaux.model;

/**
 * Representa la asignatura que el estudiante se encuentra cursando.
 *
 * @author Juan Sebastián Ochoa Diaz
 * @version 1.0
 */
public class Subject {

    private final int id;
    private final String name;
    private final String description;

    public Subject(int id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return name;
    }
}