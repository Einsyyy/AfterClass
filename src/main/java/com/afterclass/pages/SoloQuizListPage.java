package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.Database;
import com.afterclass.SoloQuiz;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.SceneFrame;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.List;

/** Lists saved solo quizzes with play, edit, delete, and back. */
public final class SoloQuizListPage {

    private final VBox quizList = new VBox(10);
    private final Label status = new Label("Loading quizzes...");
    private final VBox emptyState = new VBox(12);
    private final ScrollPane listScroll = new ScrollPane(quizList);

    public static Parent create() {
        return new SoloQuizListPage().getView();
    }

    public SoloQuizListPage() {
        quizList.getStyleClass().add("solo-quiz-list");
        quizList.setFillWidth(true);
        listScroll.setFitToWidth(true);
        listScroll.getStyleClass().add("solo-scroll");
        listScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        listScroll.setPrefViewportHeight(380);
        listScroll.setMaxHeight(420);
        Platform.runLater(this::refresh);
    }

    public Parent getView() {
        Label title = new Label("My Quizzes");
        title.getStyleClass().add("solo-page-title");

        Label subtitle = new Label("Pick a quiz to play, or open the editor to make changes.");
        subtitle.getStyleClass().add("solo-page-subtitle");
        subtitle.setWrapText(true);

        Button back = new Button("← Back to Solo");
        back.getStyleClass().add("solo-back-link");
        back.setOnAction(e -> App.showSolo());

        HBox header = new HBox(back);
        header.setAlignment(Pos.CENTER_LEFT);

        buildEmptyState();

        status.getStyleClass().add("solo-status");
        status.setWrapText(true);

        VBox body = new VBox(16, header, title, subtitle, listScroll, emptyState, status);
        body.getStyleClass().addAll("solo-page", "dashboard-content-fit");
        body.setFillWidth(true);
        VBox.setVgrow(listScroll, Priority.ALWAYS);

        return SceneFrame.dashboardHubMedium("Solo", body, true);
    }

    private void buildEmptyState() {
        Label emptyTitle = new Label("No quizzes yet");
        emptyTitle.getStyleClass().add("solo-empty-title");
        Label emptyText = new Label("Create your first quiz to start practicing on your own.");
        emptyText.getStyleClass().add("solo-empty-text");
        emptyText.setWrapText(true);
        emptyText.setMaxWidth(400);
        Button create = UiTheme.primaryButton("Create Quiz");
        create.setOnAction(e -> App.showSoloCreate());
        emptyState.getChildren().addAll(emptyTitle, emptyText, create);
        emptyState.getStyleClass().add("solo-empty-state");
        emptyState.setAlignment(Pos.CENTER);
        emptyState.setVisible(false);
        emptyState.setManaged(false);
    }

    public void refresh() {
        quizList.getChildren().clear();
        User user = User.current();
        if (user == null) {
            status.setText("Log in to see your quizzes.");
            emptyState.setVisible(false);
            emptyState.setManaged(false);
            listScroll.setVisible(false);
            listScroll.setManaged(false);
            return;
        }
        try {
            List<SoloQuiz> quizzes = SoloQuiz.listFor(user.getId());
            if (quizzes.isEmpty()) {
                emptyState.setVisible(true);
                emptyState.setManaged(true);
                listScroll.setVisible(false);
                listScroll.setManaged(false);
                status.setText("");
            } else {
                emptyState.setVisible(false);
                emptyState.setManaged(false);
                listScroll.setVisible(true);
                listScroll.setManaged(true);
                for (SoloQuiz quiz : quizzes) {
                    quizList.getChildren().add(buildQuizRow(quiz));
                }
                status.setText(quizzes.size() + " saved quiz(zes).");
            }
        } catch (SQLException ex) {
            status.setText(Database.explain(ex));
            UiTheme.error("Could not load quizzes", Database.explain(ex));
        } catch (RuntimeException ex) {
            status.setText("Could not load quizzes: " + ex.getMessage());
            UiTheme.error("My Quizzes", "Could not load quizzes:\n" + ex.getMessage());
        }
    }

    private HBox buildQuizRow(SoloQuiz quiz) {
        Label name = new Label(quiz.getName());
        name.getStyleClass().add("solo-quiz-row-title");
        name.setWrapText(true);

        int count = quiz.getQuestions().size();
        Label meta = new Label(count + (count == 1 ? " question" : " questions"));
        meta.getStyleClass().add("solo-quiz-row-meta");

        VBox info = new VBox(4, name, meta);
        info.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button play = UiTheme.compactButton("Play");
        play.getStyleClass().add("solo-btn-play");
        play.setOnAction(e -> playQuiz(quiz));

        Button edit = UiTheme.compactButton("Edit");
        edit.getStyleClass().add("solo-btn-edit");
        edit.setOnAction(e -> App.showSoloCreate(quiz.getId()));

        Button delete = UiTheme.compactButton("Delete");
        delete.getStyleClass().add("solo-btn-delete");
        delete.setOnAction(e -> confirmDelete(quiz));

        HBox actions = new HBox(8, play, edit, delete);
        actions.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(14, info, actions);
        row.getStyleClass().add("solo-quiz-row");
        row.setMaxWidth(Double.MAX_VALUE);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void playQuiz(SoloQuiz quiz) {
        if (quiz.getQuestions().isEmpty()) {
            status.setText("That quiz has no questions yet.");
            return;
        }
        App.showSoloPlay(quiz.getId());
    }

    private void confirmDelete(SoloQuiz quiz) {
        User user = User.current();
        if (user == null) {
            status.setText("Log in first.");
            return;
        }
        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete quiz \"" + quiz.getName() + "\"?",
                ButtonType.YES,
                ButtonType.NO);
        confirm.setTitle("Delete quiz");
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        status.setText(SoloQuiz.delete(user.getId(), quiz.getId()));
        refresh();
    }
}