package es.glaux;

import es.glaux.data.StudyRepository;
import es.glaux.model.Exam;
import es.glaux.model.StudySession;
import es.glaux.model.Subject;
import es.glaux.model.Topic;
import javafx.application.Application;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Interfaz gráfica principal de EstudiaFP desarrollada en JavaFX.
 */
public class MainApp extends Application {
    private StudyRepository repository;
    private Scene mainScene;
    private boolean nightMode = false;

    private final TableView<Subject> subjectsTable = new TableView<>();
    private final TableView<Topic> topicsTable = new TableView<>();
    private final TableView<StudySession> sessionsTable = new TableView<>();
    private final TableView<Exam> examsTable = new TableView<>();

    private final ComboBox<Subject> topicSubjectCombo = new ComboBox<>();
    private final ComboBox<Topic> sessionTopicCombo = new ComboBox<>();
    private final ComboBox<Subject> examSubjectCombo = new ComboBox<>();

    private final Label summaryLabel = new Label();
    private final TextArea examDetailArea = new TextArea();
    private final TextArea reinforcementArea = new TextArea();
    private BarChart<String, Number> hoursChart;

    @Override
    public void start(Stage stage) {
        try {
            repository = new StudyRepository();
        } catch (SQLException e) {
            showError("Error de base de datos", e.getMessage());
            return;
        }

        Label title = new Label("EstudiaFP");
        title.getStyleClass().add("header-title");
        Label subtitle = new Label("Organiza tus asignaturas, refuerza tus puntos débiles y prepara tus exámenes");
        subtitle.getStyleClass().add("header-subtitle");
        VBox titleBox = new VBox(3, title, subtitle);

        Button themeButton = new Button("Modo Noche");
        themeButton.getStyleClass().add("btn-theme");
        themeButton.setOnAction(event -> {
            nightMode = !nightMode;
            applyTheme();
            themeButton.setText(nightMode ? "Modo Día" : "Modo Noche");
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(15, titleBox, spacer, themeButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header-box");

        summaryLabel.getStyleClass().add("summary-label");
        HBox summaryBar = new HBox(summaryLabel);
        summaryBar.getStyleClass().add("summary-bar");

        VBox topContainer = new VBox(header, summaryBar);

        TabPane tabs = new TabPane(
                createSubjectsTab(),
                createTopicsTab(),
                createSessionsTab(),
                createExamsTab(),
                createStatsTab()
        );
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        BorderPane root = new BorderPane(tabs);
        root.setTop(topContainer);

        mainScene = new Scene(root, 1120, 700);
        applyTheme();
        refreshAll();

        stage.setTitle("EstudiaFP - Gestión del estudio");
        stage.setMinWidth(880);
        stage.setMinHeight(580);
        stage.setScene(mainScene);
        stage.show();
    }

    /**
     * Carga la hoja de estilos correspondiente al modo claro u oscuro.
     */
    private void applyTheme() {
        if (mainScene == null) {
            return;
        }
        mainScene.getStylesheets().clear();
        String cssPath = nightMode ? "/night-theme.css" : "/day-theme.css";
        URL url = MainApp.class.getResource(cssPath);
        if (url != null) {
            mainScene.getStylesheets().add(url.toExternalForm());
        }
    }

    private Tab createSubjectsTab() {
        Label hint = new Label("Crea, modifica o elimina las asignaturas de tu ciclo formativo.");
        hint.getStyleClass().add("section-hint");

        TextField nameField = new TextField();
        nameField.setPromptText("Ej. Programación");
        TextField descriptionField = new TextField();
        descriptionField.setPromptText("Descripción (opcional)");
        HBox.setHgrow(descriptionField, Priority.ALWAYS);

        Button addButton = new Button("Añadir asignatura");
        addButton.getStyleClass().add("btn-primary");
        Button updateButton = new Button("Guardar cambios");
        updateButton.getStyleClass().add("btn-secondary");
        Button deleteButton = new Button("Eliminar seleccionada");
        deleteButton.getStyleClass().add("btn-danger");

        TableColumn<Subject, String> nameCol = new TableColumn<>("Asignatura");
        nameCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        TableColumn<Subject, String> descCol = new TableColumn<>("Descripción");
        descCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDescription()));

        subjectsTable.getColumns().setAll(nameCol, descCol);
        subjectsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        subjectsTable.setPlaceholder(new Label("Todavía no hay asignaturas registradas."));
        VBox.setVgrow(subjectsTable, Priority.ALWAYS);

        subjectsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                nameField.setText(newSel.getName());
                descriptionField.setText(newSel.getDescription());
            }
        });

        addButton.setOnAction(event -> {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                showWarning("Falta el nombre", "Escribe el nombre de la asignatura.");
                return;
            }
            try {
                repository.addSubject(name, descriptionField.getText());
                nameField.clear();
                descriptionField.clear();
                refreshAll();
            } catch (SQLException e) {
                showError("No se ha podido guardar la asignatura", explainSqlError(e));
            }
        });

        updateButton.setOnAction(event -> {
            Subject selected = subjectsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning("No hay selección", "Selecciona una asignatura de la tabla para modificarla.");
                return;
            }
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                showWarning("Falta el nombre", "Escribe el nombre de la asignatura.");
                return;
            }
            try {
                repository.updateSubject(selected.getId(), name, descriptionField.getText());
                nameField.clear();
                descriptionField.clear();
                refreshAll();
            } catch (SQLException e) {
                showError("No se ha podido actualizar la asignatura", explainSqlError(e));
            }
        });

        deleteButton.setOnAction(event -> {
            Subject selected = subjectsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning("No hay selección", "Selecciona la asignatura que deseas eliminar.");
                return;
            }
            String msg = "Se eliminará '" + selected.getName() + "' junto con sus temas, sesiones y exámenes.";
            if (confirmDelete("Eliminar asignatura", msg)) {
                try {
                    repository.deleteSubject(selected.getId());
                    nameField.clear();
                    descriptionField.clear();
                    refreshAll();
                } catch (SQLException e) {
                    showError("Error al eliminar", e.getMessage());
                }
            }
        });

        HBox fields = new HBox(10, nameField, descriptionField, addButton, updateButton);
        VBox layout = new VBox(12, hint, fields, subjectsTable, deleteButton);
        layout.setPadding(new Insets(16));
        return new Tab("Asignaturas", layout);
    }

    private Tab createTopicsTab() {
        Label hint = new Label("Organiza cada asignatura en temas o unidades de trabajo.");
        hint.getStyleClass().add("section-hint");

        topicSubjectCombo.setPromptText("Selecciona asignatura");
        topicSubjectCombo.setPrefWidth(210);
        TextField nameField = new TextField();
        nameField.setPromptText("Ej. Tema 3 - Consultas SQL");
        TextField descriptionField = new TextField();
        descriptionField.setPromptText("Resumen o notas del tema");
        HBox.setHgrow(descriptionField, Priority.ALWAYS);

        Button addButton = new Button("Añadir tema");
        addButton.getStyleClass().add("btn-primary");
        Button updateButton = new Button("Guardar cambios");
        updateButton.getStyleClass().add("btn-secondary");
        Button deleteButton = new Button("Eliminar tema seleccionado");
        deleteButton.getStyleClass().add("btn-danger");

        TableColumn<Topic, String> subjectCol = new TableColumn<>("Asignatura");
        subjectCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getSubjectName()));
        TableColumn<Topic, String> nameCol = new TableColumn<>("Tema");
        nameCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        TableColumn<Topic, String> descCol = new TableColumn<>("Descripción");
        descCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDescription()));

        topicsTable.getColumns().setAll(subjectCol, nameCol, descCol);
        topicsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        topicsTable.setPlaceholder(new Label("Todavía no hay temas registrados."));
        VBox.setVgrow(topicsTable, Priority.ALWAYS);

        topicsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                nameField.setText(newSel.getName());
                descriptionField.setText(newSel.getDescription());
                for (Subject s : topicSubjectCombo.getItems()) {
                    if (s.getId() == newSel.getSubjectId()) {
                        topicSubjectCombo.setValue(s);
                        break;
                    }
                }
            }
        });

        addButton.setOnAction(event -> {
            Subject subject = topicSubjectCombo.getValue();
            String name = nameField.getText().trim();
            if (subject == null) {
                showWarning("Falta la asignatura", "Selecciona primero una asignatura.");
                return;
            }
            if (name.isEmpty()) {
                showWarning("Falta el nombre", "Escribe el nombre del tema.");
                return;
            }
            try {
                repository.addTopic(subject.getId(), name, descriptionField.getText());
                nameField.clear();
                descriptionField.clear();
                refreshAll();
            } catch (SQLException e) {
                showError("No se ha podido guardar el tema", explainSqlError(e));
            }
        });

        updateButton.setOnAction(event -> {
            Topic selected = topicsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning("No hay selección", "Selecciona un tema de la tabla para modificarlo.");
                return;
            }
            Subject subject = topicSubjectCombo.getValue();
            String name = nameField.getText().trim();
            if (subject == null || name.isEmpty()) {
                showWarning("Datos incompletos", "Selecciona una asignatura y escribe el nombre del tema.");
                return;
            }
            try {
                repository.updateTopic(selected.getId(), subject.getId(), name, descriptionField.getText());
                nameField.clear();
                descriptionField.clear();
                refreshAll();
            } catch (SQLException e) {
                showError("No se ha podido actualizar el tema", explainSqlError(e));
            }
        });

        deleteButton.setOnAction(event -> {
            Topic selected = topicsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning("No hay selección", "Selecciona el tema que deseas eliminar.");
                return;
            }
            String msg = "Se eliminará '" + selected.getName() + "' junto con sus sesiones de estudio.";
            if (confirmDelete("Eliminar tema", msg)) {
                try {
                    repository.deleteTopic(selected.getId());
                    nameField.clear();
                    descriptionField.clear();
                    refreshAll();
                } catch (SQLException e) {
                    showError("Error al eliminar", e.getMessage());
                }
            }
        });

        HBox fields = new HBox(10, topicSubjectCombo, nameField, descriptionField, addButton, updateButton);
        VBox layout = new VBox(12, hint, fields, topicsTable, deleteButton);
        layout.setPadding(new Insets(16));
        return new Tab("Temas", layout);
    }

    private Tab createSessionsTab() {
        Label hint = new Label("Registra tus sesiones e indica la dificultad percibida para calcular los repasos.");
        hint.getStyleClass().add("section-hint");

        sessionTopicCombo.setPromptText("Selecciona tema");
        sessionTopicCombo.setPrefWidth(230);

        DatePicker datePicker = new DatePicker(LocalDate.now());
        datePicker.setPrefWidth(135);

        TextField minutesField = new TextField();
        minutesField.setPromptText("Minutos");
        minutesField.setPrefWidth(85);

        ComboBox<String> difficultyCombo = new ComboBox<>(
                FXCollections.observableArrayList("Fácil", "Media", "Difícil"));
        difficultyCombo.setValue("Media");
        difficultyCombo.setPrefWidth(105);

        TextField notesField = new TextField();
        notesField.setPromptText("Notas de estudio, dudas o partes a reforzar...");
        HBox.setHgrow(notesField, Priority.ALWAYS);

        Button addButton = new Button("Registrar sesión");
        addButton.getStyleClass().add("btn-primary");
        Button updateButton = new Button("Guardar cambios");
        updateButton.getStyleClass().add("btn-secondary");
        Button deleteButton = new Button("Eliminar sesión seleccionada");
        deleteButton.getStyleClass().add("btn-danger");

        TableColumn<StudySession, String> dateCol = new TableColumn<>("Fecha");
        dateCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDate()));
        dateCol.setMaxWidth(100);

        TableColumn<StudySession, String> subjectCol = new TableColumn<>("Asignatura");
        subjectCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getSubjectName()));

        TableColumn<StudySession, String> topicCol = new TableColumn<>("Tema");
        topicCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTopicName()));

        TableColumn<StudySession, Integer> minCol = new TableColumn<>("Min");
        minCol.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getMinutes()).asObject());
        minCol.setMaxWidth(70);

        TableColumn<StudySession, String> diffCol = new TableColumn<>("Dificultad");
        diffCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDifficulty()));
        diffCol.setMaxWidth(95);

        TableColumn<StudySession, String> reviewCol = new TableColumn<>("Recordatorio de repaso");
        reviewCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getReviewReminder()));

        TableColumn<StudySession, String> notesCol = new TableColumn<>("Notas");
        notesCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getNotes()));

        sessionsTable.getColumns().setAll(dateCol, subjectCol, topicCol, minCol, diffCol, reviewCol, notesCol);
        sessionsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        sessionsTable.setPlaceholder(new Label("Todavía no hay sesiones de estudio registradas."));
        VBox.setVgrow(sessionsTable, Priority.ALWAYS);

        sessionsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                try {
                    datePicker.setValue(LocalDate.parse(newSel.getDate()));
                } catch (Exception e) {
                    datePicker.setValue(LocalDate.now());
                }
                minutesField.setText(String.valueOf(newSel.getMinutes()));
                difficultyCombo.setValue(newSel.getDifficulty());
                notesField.setText(newSel.getNotes());
                for (Topic t : sessionTopicCombo.getItems()) {
                    if (t.getId() == newSel.getTopicId()) {
                        sessionTopicCombo.setValue(t);
                        break;
                    }
                }
            }
        });

        addButton.setOnAction(event -> {
            Topic topic = sessionTopicCombo.getValue();
            if (topic == null || datePicker.getValue() == null) {
                showWarning("Datos incompletos", "Selecciona un tema y una fecha de estudio.");
                return;
            }
            Integer minutes = parsePositiveInt(minutesField.getText());
            if (minutes == null) {
                showWarning("Duración incorrecta", "Introduce los minutos como un número entero mayor que 0.");
                return;
            }
            try {
                repository.addSession(topic.getId(), datePicker.getValue().toString(),
                        minutes, difficultyCombo.getValue(), notesField.getText());
                minutesField.clear();
                notesField.clear();
                refreshAll();
            } catch (SQLException e) {
                showError("No se ha podido guardar la sesión", e.getMessage());
            }
        });

        updateButton.setOnAction(event -> {
            StudySession selected = sessionsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning("No hay selección", "Selecciona una sesión de la tabla para modificarla.");
                return;
            }
            Topic topic = sessionTopicCombo.getValue();
            if (topic == null || datePicker.getValue() == null) {
                showWarning("Datos incompletos", "Selecciona un tema y una fecha.");
                return;
            }
            Integer minutes = parsePositiveInt(minutesField.getText());
            if (minutes == null) {
                showWarning("Duración incorrecta", "Introduce los minutos como un número entero mayor que 0.");
                return;
            }
            try {
                repository.updateSession(selected.getId(), topic.getId(), datePicker.getValue().toString(),
                        minutes, difficultyCombo.getValue(), notesField.getText());
                minutesField.clear();
                notesField.clear();
                refreshAll();
            } catch (SQLException e) {
                showError("No se ha podido actualizar la sesión", e.getMessage());
            }
        });

        deleteButton.setOnAction(event -> {
            StudySession selected = sessionsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning("No hay selección", "Selecciona la sesión que deseas eliminar.");
                return;
            }
            if (confirmDelete("Eliminar sesión", "Se eliminará la sesión del " + selected.getDate() + ".")) {
                try {
                    repository.deleteSession(selected.getId());
                    minutesField.clear();
                    notesField.clear();
                    refreshAll();
                } catch (SQLException e) {
                    showError("Error al eliminar", e.getMessage());
                }
            }
        });

        HBox row1 = new HBox(10, sessionTopicCombo, datePicker, minutesField, difficultyCombo, addButton, updateButton);
        HBox row2 = new HBox(10, new Label("Notas:"), notesField);
        row2.setAlignment(Pos.CENTER_LEFT);

        VBox layout = new VBox(12, hint, row1, row2, sessionsTable, deleteButton);
        layout.setPadding(new Insets(16));
        return new Tab("Sesiones de estudio", layout);
    }

    private Tab createExamsTab() {
        Label hint = new Label("Programa tus exámenes. A los 7-10 días podrás registrar tu resultado y calcular el plan de recuperación.");
        hint.getStyleClass().add("section-hint");

        examSubjectCombo.setPromptText("Selecciona asignatura");
        examSubjectCombo.setPrefWidth(230);

        DatePicker examDatePicker = new DatePicker(LocalDate.now().plusDays(14));
        examDatePicker.setPrefWidth(150);

        Button addExamButton = new Button("Programar examen");
        addExamButton.getStyleClass().add("btn-primary");

        Button evaluateButton = new Button("Evaluar resultado / Plan recuperación");
        evaluateButton.getStyleClass().add("btn-secondary");

        Button deleteExamButton = new Button("Eliminar examen");
        deleteExamButton.getStyleClass().add("btn-danger");

        TableColumn<Exam, String> subjCol = new TableColumn<>("Asignatura");
        subjCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getSubjectName()));

        TableColumn<Exam, String> dateCol = new TableColumn<>("Fecha examen");
        dateCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getExamDate()));
        dateCol.setMaxWidth(120);

        TableColumn<Exam, String> alertCol = new TableColumn<>("Estado / Revisión (7-10 días)");
        alertCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getReviewAlert()));

        TableColumn<Exam, String> failedCol = new TableColumn<>("Temas fallados");
        failedCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getFailedTopics()));

        TableColumn<Exam, String> feedbackCol = new TableColumn<>("Resumen de retroalimentación");
        feedbackCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getFeedback()));

        examsTable.getColumns().setAll(subjCol, dateCol, alertCol, failedCol, feedbackCol);
        examsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        examsTable.setPlaceholder(new Label("No hay exámenes programados todavía."));
        VBox.setVgrow(examsTable, Priority.ALWAYS);

        examDetailArea.setEditable(false);
        examDetailArea.setWrapText(true);
        examDetailArea.setPrefRowCount(4);
        examDetailArea.setPromptText("Selecciona un examen en la tabla para consultar el diagnóstico y el plan de recuperación...");

        examsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel == null) {
                examDetailArea.clear();
            } else if (newSel.getFeedback() == null || newSel.getFeedback().trim().isEmpty()) {
                examDetailArea.setText("Examen de " + newSel.getSubjectName() + " (" + newSel.getExamDate() + ") - "
                        + newSel.getReviewAlert() + ".\nPulsa 'Evaluar resultado / Plan recuperación' cuando conozcas tu nota.");
            } else {
                examDetailArea.setText("Diagnóstico de " + newSel.getSubjectName() + " (" + newSel.getStatus() + "):\n"
                        + newSel.getFeedback());
            }
        });

        addExamButton.setOnAction(event -> {
            Subject subject = examSubjectCombo.getValue();
            if (subject == null || examDatePicker.getValue() == null) {
                showWarning("Datos incompletos", "Selecciona una asignatura y la fecha del examen.");
                return;
            }
            try {
                repository.addExam(subject.getId(), examDatePicker.getValue().toString());
                refreshAll();
            } catch (SQLException e) {
                showError("No se ha podido programar el examen", e.getMessage());
            }
        });

        evaluateButton.setOnAction(event -> {
            Exam selected = examsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning("No hay selección", "Selecciona primero un examen de la tabla.");
                return;
            }
            openExamEvaluationDialog(selected);
        });

        deleteExamButton.setOnAction(event -> {
            Exam selected = examsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning("No hay selección", "Selecciona el examen que deseas eliminar.");
                return;
            }
            if (confirmDelete("Eliminar examen", "Se eliminará el examen de " + selected.getSubjectName() + ".")) {
                try {
                    repository.deleteExam(selected.getId());
                    examDetailArea.clear();
                    refreshAll();
                } catch (SQLException e) {
                    showError("Error al eliminar", e.getMessage());
                }
            }
        });

        HBox topRow = new HBox(10, examSubjectCombo, examDatePicker, addExamButton, evaluateButton);
        HBox bottomRow = new HBox(10, deleteExamButton);

        VBox layout = new VBox(12, hint, topRow, examsTable,
                new Label("Detalle del diagnóstico y plan de recuperación:"), examDetailArea, bottomRow);
        layout.setPadding(new Insets(16));
        return new Tab("Exámenes y Recuperación", layout);
    }

    /**
     * Muestra el diálogo para evaluar un examen y calcular las horas recomendadas de recuperación.
     */
    private void openExamEvaluationDialog(Exam exam) {
        List<Topic> subjectTopics;
        try {
            subjectTopics = repository.getTopicsBySubject(exam.getSubjectId());
        } catch (SQLException e) {
            showError("Error al cargar temas", e.getMessage());
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Evaluación Post-Examen - " + exam.getSubjectName());
        dialog.setHeaderText("Indica tu resultado del examen del " + exam.getExamDate());
        styleDialog(dialog);

        ButtonType saveType = new ButtonType("Guardar y Calcular Plan", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        ToggleGroup resultGroup = new ToggleGroup();
        RadioButton passedRadio = new RadioButton("Resultado positivo (Examen aprobado)");
        passedRadio.setToggleGroup(resultGroup);
        RadioButton failedRadio = new RadioButton("Necesito repasar / Recuperación (seleccionar temas fallados)");
        failedRadio.setToggleGroup(resultGroup);
        failedRadio.setSelected(true);

        VBox topicsBox = new VBox(6);
        topicsBox.setPadding(new Insets(6));
        List<CheckBox> topicChecks = new ArrayList<>();

        if (subjectTopics.isEmpty()) {
            topicsBox.getChildren().add(new Label("No hay temas registrados en esta asignatura (se aplicará plan general)."));
        } else {
            for (Topic topic : subjectTopics) {
                CheckBox cb = new CheckBox(topic.getName());
                cb.setUserData(topic);
                topicChecks.add(cb);
                topicsBox.getChildren().add(cb);
            }
        }

        ScrollPane scroll = new ScrollPane(topicsBox);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(150);

        passedRadio.selectedProperty().addListener((obs, oldVal, isPassed) -> scroll.setDisable(isPassed));

        VBox content = new VBox(10, passedRadio, failedRadio,
                new Label("Marca los temas en los que fallaste:"), scroll);
        content.setPadding(new Insets(12));
        content.setPrefWidth(480);
        dialog.getDialogPane().setContent(content);

        Optional<ButtonType> response = dialog.showAndWait();
        if (response.isEmpty() || response.get() != saveType) {
            return;
        }

        try {
            if (passedRadio.isSelected()) {
                String msg = "Resultado positivo en " + exam.getSubjectName()
                        + ". Mantén repasos ligeros de mantenimiento antes de la evaluación final.";
                repository.evaluateExam(exam.getId(), "Aprobado", "Ninguno", msg);
                refreshAll();
                showInfo("Examen superado", msg);
                return;
            }

            List<Topic> failedList = new ArrayList<>();
            for (CheckBox cb : topicChecks) {
                if (cb.isSelected()) {
                    failedList.add((Topic) cb.getUserData());
                }
            }

            if (failedList.isEmpty()) {
                String generalFeedback = "Plan general de recuperación: dedica al menos 120 min (3 sesiones de 40 min) "
                        + "a repasar los ejercicios clave de " + exam.getSubjectName() + ".";
                repository.evaluateExam(exam.getId(), "Recuperación", "Repaso general", generalFeedback);
                refreshAll();
                showInfo("Plan de recuperación generado", generalFeedback);
                return;
            }

            // Cruzamos los temas fallados con los minutos y la dificultad guardados en SQLite
            StringBuilder failedNames = new StringBuilder();
            StringBuilder plan = new StringBuilder();
            int totalExtraMinutes = 0;

            for (Topic topic : failedList) {
                if (failedNames.length() > 0) {
                    failedNames.append(", ");
                }
                failedNames.append(topic.getName());

                int studiedMin = repository.getTotalMinutesForTopic(topic.getId());
                String lastDiff = repository.getLastDifficultyForTopic(topic.getId());

                int recommendedMin;
                String diagnosis;
                if (studiedMin == 0) {
                    recommendedMin = 120;
                    diagnosis = "Sin sesiones previas registradas";
                } else if (studiedMin < 60 || "Fácil".equalsIgnoreCase(lastDiff)) {
                    recommendedMin = Math.max(60, 120 - studiedMin);
                    diagnosis = "Tiempo insuficiente o exceso de confianza (" + studiedMin + " min previos, dificultad " + lastDiff + ")";
                } else if ("Difícil".equalsIgnoreCase(lastDiff)) {
                    recommendedMin = 90;
                    diagnosis = "Bloqueo conceptual tras " + studiedMin + " min (priorizar práctica guiada)";
                } else {
                    recommendedMin = 60;
                    diagnosis = "Consolidación incompleta (" + studiedMin + " min previos)";
                }

                totalExtraMinutes += recommendedMin;
                int sessionsCount = Math.max(1, (int) Math.ceil(recommendedMin / 45.0));
                plan.append("- ").append(topic.getName())
                        .append(": +").append(recommendedMin).append(" min (")
                        .append(sessionsCount).append(" sesiones de ~45 min) -> ")
                        .append(diagnosis).append("\n");
            }

            plan.append("TOTAL RECOMENDADO PARA RECUPERACIÓN: ")
                    .append(totalExtraMinutes).append(" minutos (")
                    .append(String.format("%.1f", totalExtraMinutes / 60.0)).append(" horas).");

            repository.evaluateExam(exam.getId(), "Recuperación", failedNames.toString(), plan.toString());
            refreshAll();
            showInfo("Plan de recuperación calculado", plan.toString());
        } catch (SQLException e) {
            showError("Error al guardar la evaluación", e.getMessage());
        }
    }

    private Tab createStatsTab() {
        Label hint = new Label("Visualiza tu dedicación total por asignatura y los temas que requieren refuerzo.");
        hint.getStyleClass().add("section-hint");

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Asignatura");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Minutos estudiados");

        hoursChart = new BarChart<>(xAxis, yAxis);
        hoursChart.setTitle("Tiempo de estudio acumulado por asignatura");
        hoursChart.setLegendVisible(false);
        hoursChart.setAnimated(false);
        VBox.setVgrow(hoursChart, Priority.ALWAYS);

        reinforcementArea.setEditable(false);
        reinforcementArea.setWrapText(true);
        reinforcementArea.setPrefRowCount(6);

        VBox layout = new VBox(12, hint, hoursChart,
                new Label("Radar de refuerzo y recordatorios activos:"), reinforcementArea);
        layout.setPadding(new Insets(16));
        return new Tab("Progreso y Gráficas", layout);
    }

    /**
     * Recarga todas las tablas, selectores, alertas y el gráfico desde la base de datos.
     */
    private void refreshAll() {
        try {
            List<Subject> subjects = repository.getSubjects();
            List<Topic> topics = repository.getTopics();
            List<StudySession> sessions = repository.getSessions();
            List<Exam> exams = repository.getExams();

            subjectsTable.setItems(FXCollections.observableArrayList(subjects));
            topicsTable.setItems(FXCollections.observableArrayList(topics));
            sessionsTable.setItems(FXCollections.observableArrayList(sessions));
            examsTable.setItems(FXCollections.observableArrayList(exams));

            topicSubjectCombo.setItems(FXCollections.observableArrayList(subjects));
            examSubjectCombo.setItems(FXCollections.observableArrayList(subjects));
            sessionTopicCombo.setItems(FXCollections.observableArrayList(topics));

            int totalMinutes = 0;
            int dueReviews = 0;
            StringBuilder radar = new StringBuilder();

            for (StudySession s : sessions) {
                totalMinutes += s.getMinutes();
                if (s.isReviewDue() || "Difícil".equalsIgnoreCase(s.getDifficulty())) {
                    if (s.isReviewDue()) {
                        dueReviews++;
                    }
                    radar.append("- [").append(s.getSubjectName()).append(" - ").append(s.getTopicName())
                            .append("] Dificultad: ").append(s.getDifficulty())
                            .append(" | ").append(s.getReviewReminder()).append("\n");
                }
            }

            int dueExams = 0;
            for (Exam ex : exams) {
                if (ex.isEvaluationDue()) {
                    dueExams++;
                    radar.append("- [EXAMEN PENDIENTE DE NOTA] ").append(ex.getSubjectName())
                            .append(" (").append(ex.getExamDate()).append(") -> ")
                            .append(ex.getReviewAlert()).append("\n");
                } else if ("Recuperación".equalsIgnoreCase(ex.getStatus())) {
                    radar.append("- [RECUPERACIÓN ACTIVA] ").append(ex.getSubjectName())
                            .append(" -> Temas a reforzar: ").append(ex.getFailedTopics()).append("\n");
                }
            }

            summaryLabel.setText(String.format(
                    "Tiempo total registrado: %d min (%.1f h)   |   Repasos vencidos hoy: %d   |   Exámenes por evaluar (7-10 días): %d",
                    totalMinutes, totalMinutes / 60.0, dueReviews, dueExams));

            if (radar.length() == 0) {
                reinforcementArea.setText("Todo al día. No hay repasos urgentes ni exámenes pendientes de evaluación.");
            } else {
                reinforcementArea.setText(radar.toString());
            }

            if (hoursChart != null) {
                hoursChart.getData().clear();
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                for (Map.Entry<String, Integer> entry : repository.getMinutesBySubject().entrySet()) {
                    series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
                }
                hoursChart.getData().add(series);
            }
        } catch (SQLException e) {
            showError("No se han podido cargar los datos", e.getMessage());
        }
    }

    private Integer parsePositiveInt(String text) {
        try {
            int val = Integer.parseInt(text.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String explainSqlError(SQLException e) {
        if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
            return "Ya existe un registro con ese mismo nombre.";
        }
        return e.getMessage();
    }

    private boolean confirmDelete(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, content, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle(title);
        alert.setHeaderText("Confirmar eliminación");
        styleDialog(alert);
        return alert.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    private void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        styleDialog(alert);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        styleDialog(alert);
        alert.showAndWait();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        styleDialog(alert);
        alert.showAndWait();
    }

    private void styleDialog(Dialog<?> dialog) {
        if (mainScene != null && !mainScene.getStylesheets().isEmpty()) {
            dialog.getDialogPane().getStylesheets().addAll(mainScene.getStylesheets());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}