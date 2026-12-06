package es.glaux.data;

import es.glaux.model.Exam;
import es.glaux.model.StudySession;
import es.glaux.model.Subject;
import es.glaux.model.Topic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Capa de acceso a datos en SQLite para todas las entidades de EstudiaFP.
 */
public class StudyRepository {
    private final String url;

    public StudyRepository() throws SQLException {
        Path folder = Paths.get(System.getProperty("user.home"), ".estudiafp");
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new SQLException("No se pudo crear la carpeta de datos: " + folder, e);
        }
        this.url = "jdbc:sqlite:" + folder.resolve("estudiafp.db").toAbsolutePath();
        createTables();
    }

    private Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    private void createTables() throws SQLException {
        String sqlSubjects = "CREATE TABLE IF NOT EXISTS subjects ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL UNIQUE, "
                + "description TEXT NOT NULL DEFAULT '')";

        String sqlTopics = "CREATE TABLE IF NOT EXISTS topics ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "subject_id INTEGER NOT NULL, "
                + "name TEXT NOT NULL, "
                + "description TEXT NOT NULL DEFAULT '', "
                + "FOREIGN KEY(subject_id) REFERENCES subjects(id) ON DELETE CASCADE, "
                + "UNIQUE(subject_id, name))";

        String sqlSessions = "CREATE TABLE IF NOT EXISTS study_sessions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "topic_id INTEGER NOT NULL, "
                + "study_date TEXT NOT NULL, "
                + "minutes INTEGER NOT NULL CHECK(minutes > 0), "
                + "difficulty TEXT NOT NULL DEFAULT 'Media', "
                + "notes TEXT NOT NULL DEFAULT '', "
                + "FOREIGN KEY(topic_id) REFERENCES topics(id) ON DELETE CASCADE)";

        String sqlExams = "CREATE TABLE IF NOT EXISTS exams ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "subject_id INTEGER NOT NULL, "
                + "exam_date TEXT NOT NULL, "
                + "status TEXT NOT NULL DEFAULT 'Pendiente', "
                + "failed_topics TEXT NOT NULL DEFAULT '', "
                + "feedback TEXT NOT NULL DEFAULT '', "
                + "FOREIGN KEY(subject_id) REFERENCES subjects(id) ON DELETE CASCADE)";

        try (Connection c = connect(); Statement st = c.createStatement()) {
            st.execute(sqlSubjects);
            st.execute(sqlTopics);
            st.execute(sqlSessions);
            st.execute(sqlExams);

            // Actualización para bases de datos creadas antes de añadir la dificultad
            try {
                st.execute("ALTER TABLE study_sessions ADD COLUMN difficulty TEXT NOT NULL DEFAULT 'Media'");
            } catch (SQLException e) {
                // Ya existía la columna
            }
        }
    }

    public List<Subject> getSubjects() throws SQLException {
        List<Subject> list = new ArrayList<>();
        String sql = "SELECT id, name, description FROM subjects ORDER BY name COLLATE NOCASE";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Subject(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("description")));
            }
        }
        return list;
    }

    public void addSubject(String name, String description) throws SQLException {
        String sql = "INSERT INTO subjects(name, description) VALUES(?, ?)";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setString(2, cleanText(description));
            ps.executeUpdate();
        }
    }

    public void updateSubject(int id, String name, String description) throws SQLException {
        String sql = "UPDATE subjects SET name = ?, description = ? WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setString(2, cleanText(description));
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    public void deleteSubject(int id) throws SQLException {
        String sql = "DELETE FROM subjects WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public List<Topic> getTopics() throws SQLException {
        List<Topic> list = new ArrayList<>();
        String sql = "SELECT t.id, t.subject_id, s.name AS subject_name, t.name, t.description "
                + "FROM topics t JOIN subjects s ON s.id = t.subject_id "
                + "ORDER BY s.name COLLATE NOCASE, t.name COLLATE NOCASE";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Topic(
                        rs.getInt("id"),
                        rs.getInt("subject_id"),
                        rs.getString("subject_name"),
                        rs.getString("name"),
                        rs.getString("description")));
            }
        }
        return list;
    }

    public List<Topic> getTopicsBySubject(int subjectId) throws SQLException {
        List<Topic> list = new ArrayList<>();
        String sql = "SELECT t.id, t.subject_id, s.name AS subject_name, t.name, t.description "
                + "FROM topics t JOIN subjects s ON s.id = t.subject_id "
                + "WHERE t.subject_id = ? ORDER BY t.name COLLATE NOCASE";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, subjectId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Topic(
                            rs.getInt("id"),
                            rs.getInt("subject_id"),
                            rs.getString("subject_name"),
                            rs.getString("name"),
                            rs.getString("description")));
                }
            }
        }
        return list;
    }

    public void addTopic(int subjectId, String name, String description) throws SQLException {
        String sql = "INSERT INTO topics(subject_id, name, description) VALUES(?, ?, ?)";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, subjectId);
            ps.setString(2, name.trim());
            ps.setString(3, cleanText(description));
            ps.executeUpdate();
        }
    }

    public void updateTopic(int id, int subjectId, String name, String description) throws SQLException {
        String sql = "UPDATE topics SET subject_id = ?, name = ?, description = ? WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, subjectId);
            ps.setString(2, name.trim());
            ps.setString(3, cleanText(description));
            ps.setInt(4, id);
            ps.executeUpdate();
        }
    }

    public void deleteTopic(int id) throws SQLException {
        String sql = "DELETE FROM topics WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public List<StudySession> getSessions() throws SQLException {
        List<StudySession> list = new ArrayList<>();
        String sql = "SELECT ss.id, ss.topic_id, t.name AS topic_name, s.name AS subject_name, "
                + "ss.study_date, ss.minutes, ss.difficulty, ss.notes "
                + "FROM study_sessions ss "
                + "JOIN topics t ON t.id = ss.topic_id "
                + "JOIN subjects s ON s.id = t.subject_id "
                + "ORDER BY ss.study_date DESC, ss.id DESC";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new StudySession(
                        rs.getInt("id"),
                        rs.getInt("topic_id"),
                        rs.getString("topic_name"),
                        rs.getString("subject_name"),
                        rs.getString("study_date"),
                        rs.getInt("minutes"),
                        rs.getString("difficulty"),
                        rs.getString("notes")));
            }
        }
        return list;
    }

    public void addSession(int topicId, String date, int minutes, String difficulty, String notes) throws SQLException {
        String sql = "INSERT INTO study_sessions(topic_id, study_date, minutes, difficulty, notes) VALUES(?, ?, ?, ?, ?)";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, topicId);
            ps.setString(2, date);
            ps.setInt(3, minutes);
            ps.setString(4, difficulty);
            ps.setString(5, cleanText(notes));
            ps.executeUpdate();
        }
    }

    public void updateSession(int id, int topicId, String date, int minutes, String difficulty, String notes) throws SQLException {
        String sql = "UPDATE study_sessions SET topic_id = ?, study_date = ?, minutes = ?, difficulty = ?, notes = ? WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, topicId);
            ps.setString(2, date);
            ps.setInt(3, minutes);
            ps.setString(4, difficulty);
            ps.setString(5, cleanText(notes));
            ps.setInt(6, id);
            ps.executeUpdate();
        }
    }

    public void deleteSession(int id) throws SQLException {
        String sql = "DELETE FROM study_sessions WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public List<Exam> getExams() throws SQLException {
        List<Exam> list = new ArrayList<>();
        String sql = "SELECT e.id, e.subject_id, s.name AS subject_name, e.exam_date, e.status, "
                + "e.failed_topics, e.feedback FROM exams e "
                + "JOIN subjects s ON s.id = e.subject_id "
                + "ORDER BY e.exam_date ASC, e.id DESC";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Exam(
                        rs.getInt("id"),
                        rs.getInt("subject_id"),
                        rs.getString("subject_name"),
                        rs.getString("exam_date"),
                        rs.getString("status"),
                        rs.getString("failed_topics"),
                        rs.getString("feedback")));
            }
        }
        return list;
    }

    public void addExam(int subjectId, String examDate) throws SQLException {
        String sql = "INSERT INTO exams(subject_id, exam_date, status, failed_topics, feedback) VALUES(?, ?, 'Pendiente', '', '')";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, subjectId);
            ps.setString(2, examDate);
            ps.executeUpdate();
        }
    }

    public void evaluateExam(int examId, String status, String failedTopics, String feedback) throws SQLException {
        String sql = "UPDATE exams SET status = ?, failed_topics = ?, feedback = ? WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, cleanText(failedTopics));
            ps.setString(3, cleanText(feedback));
            ps.setInt(4, examId);
            ps.executeUpdate();
        }
    }

    public void deleteExam(int id) throws SQLException {
        String sql = "DELETE FROM exams WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /**
     * Devuelve el total de minutos estudiados para un tema concreto.
     */
    public int getTotalMinutesForTopic(int topicId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(minutes), 0) FROM study_sessions WHERE topic_id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, topicId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    /**
     * Obtiene la dificultad registrada en la última sesión de estudio de un tema.
     */
    public String getLastDifficultyForTopic(int topicId) throws SQLException {
        String sql = "SELECT difficulty FROM study_sessions WHERE topic_id = ? ORDER BY study_date DESC, id DESC LIMIT 1";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, topicId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        }
        return "Sin sesiones";
    }

    /**
     * Calcula los minutos acumulados por asignatura para mostrarlos en el gráfico.
     */
    public Map<String, Integer> getMinutesBySubject() throws SQLException {
        Map<String, Integer> totals = new LinkedHashMap<>();
        String sql = "SELECT s.name, COALESCE(SUM(ss.minutes), 0) AS total "
                + "FROM subjects s "
                + "LEFT JOIN topics t ON t.subject_id = s.id "
                + "LEFT JOIN study_sessions ss ON ss.topic_id = t.id "
                + "GROUP BY s.id, s.name ORDER BY total DESC";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                totals.put(rs.getString("name"), rs.getInt("total"));
            }
        }
        return totals;
    }

    private String cleanText(String value) {
        return value == null ? "" : value.trim();
    }
}