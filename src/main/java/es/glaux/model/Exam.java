package es.glaux.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Modelo de un examen programado y su estado de revisión posterior.
 */
public class Exam {
    private final int id;
    private final int subjectId;
    private final String subjectName;
    private final String examDate;
    private final String status;
    private final String failedTopics;
    private final String feedback;

    public Exam(int id, int subjectId, String subjectName, String examDate,
                String status, String failedTopics, String feedback) {
        this.id = id;
        this.subjectId = subjectId;
        this.subjectName = subjectName;
        this.examDate = examDate;
        this.status = status;
        this.failedTopics = failedTopics;
        this.feedback = feedback;
    }

    public int getId() {
        return id;
    }

    public int getSubjectId() {
        return subjectId;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public String getExamDate() {
        return examDate;
    }

    public String getStatus() {
        return status;
    }

    public String getFailedTopics() {
        return failedTopics;
    }

    public String getFeedback() {
        return feedback;
    }

    /**
     * Devuelve true cuando han pasado al menos 7 días desde el examen y aún no se ha evaluado.
     */
    public boolean isEvaluationDue() {
        if (!"Pendiente".equalsIgnoreCase(status)) {
            return false;
        }
        try {
            long days = ChronoUnit.DAYS.between(LocalDate.parse(examDate), LocalDate.now());
            return days >= 7;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Texto informativo con la cuenta atrás o el aviso de revisión del examen.
     */
    public String getReviewAlert() {
        if ("Aprobado".equalsIgnoreCase(status)) {
            return "Superado";
        }
        if ("Recuperación".equalsIgnoreCase(status)) {
            return "[Recuperación activa]";
        }
        try {
            LocalDate date = LocalDate.parse(examDate);
            long diff = ChronoUnit.DAYS.between(LocalDate.now(), date);
            if (diff > 0) {
                return "Faltan " + diff + " días";
            }
            if (diff == 0) {
                return "Examen hoy";
            }
            long daysPassed = -diff;
            if (daysPassed >= 7) {
                return "[Evaluar resultado] Hace " + daysPassed + " días";
            }
            return "Revisión en " + (7 - daysPassed) + " días";
        } catch (Exception e) {
            return status;
        }
    }
}