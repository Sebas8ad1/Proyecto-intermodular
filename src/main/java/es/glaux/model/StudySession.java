package es.glaux.model;

import java.time.LocalDate;

/**
 * Modelo de una sesión de estudio asociada a un tema.
 */
public class StudySession {
    private final int id;
    private final int topicId;
    private final String topicName;
    private final String subjectName;
    private final String date;
    private final int minutes;
    private final String difficulty;
    private final String notes;

    public StudySession(int id, int topicId, String topicName, String subjectName,
                        String date, int minutes, String difficulty, String notes) {
        this.id = id;
        this.topicId = topicId;
        this.topicName = topicName;
        this.subjectName = subjectName;
        this.date = date;
        this.minutes = minutes;
        if (difficulty == null || difficulty.trim().isEmpty()) {
            this.difficulty = "Media";
        } else {
            this.difficulty = difficulty;
        }
        this.notes = notes;
    }

    public int getId() {
        return id;
    }

    public int getTopicId() {
        return topicId;
    }

    public String getTopicName() {
        return topicName;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public String getDate() {
        return date;
    }

    public int getMinutes() {
        return minutes;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public String getNotes() {
        return notes;
    }

    /**
     * Calcula la fecha sugerida del siguiente repaso en función de la dificultad.
     */
    public LocalDate calculateReviewDate() {
        try {
            LocalDate studyDate = LocalDate.parse(date);
            if ("Difícil".equalsIgnoreCase(difficulty)) {
                return studyDate.plusDays(2);
            }
            if ("Media".equalsIgnoreCase(difficulty)) {
                return studyDate.plusDays(5);
            }
            return studyDate.plusDays(14);
        } catch (Exception e) {
            return LocalDate.now();
        }
    }

    /**
     * Comprueba si la fecha recomendada de repaso ya ha llegado o se ha pasado.
     */
    public boolean isReviewDue() {
        return !LocalDate.now().isBefore(calculateReviewDate());
    }

    /**
     * Genera el mensaje de estado del repaso para mostrarlo en la tabla.
     */
    public String getReviewReminder() {
        LocalDate reviewDate = calculateReviewDate();
        if (isReviewDue()) {
            if ("Difícil".equalsIgnoreCase(difficulty)) {
                return "[REFORZAR HOY] " + reviewDate;
            }
            return "[Repasar hoy] " + reviewDate;
        }
        if ("Difícil".equalsIgnoreCase(difficulty)) {
            return "Reforzar el " + reviewDate;
        }
        return "Repasar el " + reviewDate;
    }
}