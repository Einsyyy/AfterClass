package com.afterclass;

import com.afterclass.components.AmbientEffects;
import com.afterclass.components.AudioManager;
import com.afterclass.pages.AcademicExamPage;
import com.afterclass.pages.AcademicJourneyPage;
import com.afterclass.pages.AcademicLessonPage;
import com.afterclass.pages.AcademicQuizPage;
import com.afterclass.pages.AcademicResultsPage;
import com.afterclass.pages.CampaignPage;
import com.afterclass.pages.CharacterCustomizerPage;
import com.afterclass.components.GameChrome;
import com.afterclass.components.HubScreenCache;
import com.afterclass.components.NavigationBar;
import com.afterclass.components.SignOutDialog;
import com.afterclass.pages.AuthAnimations;
import com.afterclass.pages.ForgotPasswordPage;
import com.afterclass.pages.GameHistoryPage;
import com.afterclass.pages.AboutPage;
import com.afterclass.pages.HomePage;
import com.afterclass.pages.LoginPage;
import com.afterclass.pages.PostLoginLandingPage;
import com.afterclass.pages.PvpHostSetupPage;
import com.afterclass.pages.PvpJoinPage;
import com.afterclass.pages.PvpLobbyPage;
import com.afterclass.pages.PvpComingSoonPage;
import com.afterclass.pages.PvpPlayPage;
import com.afterclass.pages.QuizPage;
import com.afterclass.pages.ShopPage;
import com.afterclass.pages.SignupPage;
import com.afterclass.pages.SoloCreatePage;
import com.afterclass.pages.SoloPage;
import com.afterclass.pages.SoloPlayPage;
import com.afterclass.pages.SoloQuizListPage;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;

public class App extends Application {

    private static App instance;

    private final String MAROON = "#751C2B";

    private Stage stage;
    private Scene scene;
    private BorderPane mainLayout;
    private Image logoImage;
    private VBox centerContent;
    private AudioManager audioManager;
    private StackPane authRoot;
    private StackPane postLoginRoot;
    private BorderPane postLoginLayout;
    private NavigationBar navigationBar;
    private String lastAuthScreen = "login";
    private boolean authFirstShow = true;

    @Override
    public void start(Stage stage) {
        AppFonts.load();
        instance = this;
        this.stage = stage;
        Platform.setImplicitExit(true);
        Database.warmUp();

        URL classroomURL = getClass().getResource("/com/afterclass/images/classroom.jpg");
        URL logoURL = getClass().getResource("/com/afterclass/images/logo.png");
        if (classroomURL == null) {
            throw new IllegalStateException("classroom.jpg not found!");
        }
        if (logoURL == null) {
            throw new IllegalStateException("logo.png not found!");
        }

        Image backgroundImage = new Image(classroomURL.toExternalForm());
        logoImage = new Image(logoURL.toExternalForm());
        audioManager = new AudioManager("/com/afterclass/audio/home_theme.mp3");
        stage.getIcons().add(logoImage);

        ImageView background = new ImageView(backgroundImage);
        background.setPreserveRatio(false);
        background.fitWidthProperty().bind(stage.widthProperty());
        background.fitHeightProperty().bind(stage.heightProperty());

        Rectangle darkOverlay = new Rectangle();
        darkOverlay.setFill(Color.rgb(0, 0, 0, 0.20));
        darkOverlay.widthProperty().bind(stage.widthProperty());
        darkOverlay.heightProperty().bind(stage.heightProperty());

        navigationBar = new NavigationBar(
                this::showLoginPage,
                this::showLoginPage,
                this::showSignupPage
        );
        navigationBar.setViewOrder(-1);
        navigationBar.setMinHeight(52);
        navigationBar.setPrefHeight(52);
        navigationBar.setMaxHeight(52);

        mainLayout = new BorderPane();
        mainLayout.setTop(navigationBar);

        AmbientEffects ambientEffects = new AmbientEffects();
        ambientEffects.widthProperty().bind(stage.widthProperty());
        ambientEffects.heightProperty().bind(stage.heightProperty());

        HBox audioControls = createAudioControls();
        audioControls.setMaxSize(
                javafx.scene.layout.Region.USE_PREF_SIZE,
                javafx.scene.layout.Region.USE_PREF_SIZE
        );
        StackPane.setAlignment(audioControls, Pos.BOTTOM_LEFT);
        StackPane.setMargin(audioControls, new Insets(0, 0, 20, 25));

        authRoot = new StackPane();
        authRoot.getStyleClass().add("auth-root");
        authRoot.getChildren().addAll(
                background,
                darkOverlay,
                ambientEffects,
                mainLayout,
                audioControls
        );

        scene = new Scene(authRoot, 1200, 675);
        var theme = getClass().getResource("/com/afterclass/afterclass.css");
        if (theme != null) {
            scene.getStylesheets().add(theme.toExternalForm());
        }
        stage.setTitle("AfterClass: Beyond The Bell!");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(550);
        stage.show();

        audioManager.play();
        showLoginPage();
    }

    public static App get() {
        return instance;
    }

    public static void showLanding() {
        if (instance != null) {
            instance.enterAuth();
        }
    }

    public static void promptSignOutOrExit() {
        SignOutDialog.show();
    }

    public static void completeSignOut() {
        User.logout();
        GameChrome.discard();
        HubScreenCache.clear();
        showLanding();
    }

    public static void exitApplication() {
        User.logout();
        GameChrome.discard();
        HubScreenCache.clear();
        Platform.exit();
    }

    public static void showDashboard() {
        showGame(HomePage.create(), "AfterClass Dashboard");
    }

    /** @deprecated use {@link #showDashboard()} */
    public static void showHome() {
        showDashboard();
    }

    public static void showPostLoginLanding() {
        if (instance != null) {
            instance.openPostLoginLanding();
        }
    }

    public static void showAbout() {
        if (instance != null) {
            instance.openPostLoginAbout();
        }
    }

    public static void showCampaign() {
        showGame(CampaignPage.create(), "Academic Adventure");
    }

    public static void showAcademicJourney() {
        showAcademicJourney(null);
    }

    public static void showAcademicJourney(String focusId) {
        showGame(AcademicJourneyPage.create(focusId), "Academic Journey");
    }

    public static void showAcademicLesson(String lessonId) {
        showGame(AcademicLessonPage.create(lessonId), "Lesson");
    }

    public static void showAcademicQuiz(String lessonId) {
        showGame(AcademicQuizPage.create(lessonId), "Lesson Quiz");
    }

    public static void showAcademicResults(String lessonId, AcademicProgress.Outcome outcome) {
        showGame(AcademicResultsPage.create(lessonId, outcome), "Lesson Results");
    }

    public static void showAcademicExam() {
        showGame(AcademicExamPage.create(), "Academic Challenge");
    }

    public static void showAcademicExamQuiz() {
        showGame(AcademicQuizPage.createExam(), "Examination");
    }

    public static void showAcademicExamResults(AcademicProgress.Outcome outcome) {
        showGame(AcademicResultsPage.createExam(outcome), "Examination Results");
    }

    public static void showQuiz(QuestionBank.Subject subject) {
        showGame(QuizPage.create(subject), "Campaign - " + subject.getLabel());
    }

    public static void showSolo() {
        showGame(SoloPage.create(), "Solo Mode");
    }

    public static void showSoloList() {
        showGame(SoloQuizListPage.create(), "Solo Quizzes");
    }

    public static void showSoloCreate() {
        showGame(SoloCreatePage.create(), "Create Quiz");
    }

    public static void showSoloCreate(int quizId) {
        showGame(SoloCreatePage.create(quizId), "Edit Quiz");
    }

    public static void showSoloPlay(int quizId) {
        showGame(SoloPlayPage.create(quizId), "Solo Play");
    }

    public static void showPvp() {
        showGame(PvpComingSoonPage.create(), "PVP Mode");
    }

    public static void showPvpHostSetup() {
        showGame(PvpHostSetupPage.create(), "Create Lobby");
    }

    public static void showPvpJoin() {
        showGame(PvpJoinPage.create(), "Join Lobby");
    }

    public static void showPvpLobby(String code) {
        showGame(PvpLobbyPage.create(code), "PVP Lobby");
    }

    public static void showPvpPlay(String code) {
        showGame(PvpPlayPage.create(code), "PVP Play");
    }

    public static void showShop() {
        showGame(com.afterclass.components.HubScreenCache.shop(), "Shop");
    }

    public static void showCustomizer() {
        showGame(com.afterclass.components.HubScreenCache.customizer(), "Customize Character");
    }

    public static void showHistory() {
        showGame(com.afterclass.components.HubScreenCache.history(), "Game History");
    }

    private static void showGame(Parent root, String title) {
        if (instance == null) {
            return;
        }
        if (Platform.isFxApplicationThread()) {
            instance.enterGame(root, title);
        } else {
            Platform.runLater(() -> instance.enterGame(root, title));
        }
    }

    private void enterGame(Parent root, String title) {
        if (audioManager != null) {
            audioManager.pause();
        }
        stage.setTitle(title);
        com.afterclass.components.GameChrome.refreshHeader(title);
        if (scene.getFill() == null) {
            scene.setFill(Color.web("#F7F0E6"));
        }
        Parent current = scene.getRoot();
        if (current != root) {
            scene.setRoot(root);
            if (audioManager != null) {
                audioManager.playNavigation();
            }
        }
        stage.setWidth(Math.max(stage.getWidth(), 960));
        stage.setHeight(Math.max(stage.getHeight(), 600));
    }

    private void enterAuth() {
        if (scene.getRoot() != authRoot) {
            scene.setRoot(authRoot);
        }
        stage.setTitle("AfterClass: Beyond The Bell!");
        showLoginPage();
        if (audioManager != null) {
            audioManager.play();
        }
    }

    private void enterAppAfterAuth() {
        if (audioManager != null) {
            audioManager.playLoginSuccess();
        }
        openPostLoginLanding();
    }

    private void ensurePostLoginRoot() {
        if (postLoginRoot != null) {
            return;
        }
        postLoginLayout = new BorderPane();
        postLoginLayout.getStyleClass().add("post-login-shell");
        postLoginLayout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        postLoginRoot = new StackPane(postLoginLayout);
        postLoginRoot.getStyleClass().add("auth-root");
        postLoginLayout.prefWidthProperty().bind(postLoginRoot.widthProperty());
        postLoginLayout.prefHeightProperty().bind(postLoginRoot.heightProperty());
    }

    private void openPostLoginLanding() {
        ensurePostLoginRoot();
        if (audioManager != null) {
            audioManager.play();
        }
        stage.setTitle("AfterClass: Beyond The Bell!");
        postLoginLayout.setTop(null);
        Parent landing = PostLoginLandingPage.create();
        postLoginLayout.setCenter(landing);
        StackPane.setAlignment(landing, Pos.CENTER);
        if (scene.getRoot() != postLoginRoot) {
            scene.setRoot(postLoginRoot);
        }
        Platform.runLater(() -> {
            if (landing instanceof StackPane pane) {
                pane.requestLayout();
            }
        });
    }

    private void bindCoverBackground(ImageView view, Image image) {
        Runnable refit = () -> {
            if (image.getWidth() <= 0 || image.getHeight() <= 0) {
                return;
            }
            double w = stage.getWidth();
            double h = stage.getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            double scale = Math.max(w / image.getWidth(), h / image.getHeight());
            view.setFitWidth(image.getWidth() * scale);
            view.setFitHeight(image.getHeight() * scale);
        };
        image.widthProperty().addListener((obs, prev, next) -> refit.run());
        image.heightProperty().addListener((obs, prev, next) -> refit.run());
        stage.widthProperty().addListener((obs, prev, next) -> refit.run());
        stage.heightProperty().addListener((obs, prev, next) -> refit.run());
        refit.run();
    }

    private void openPostLoginAbout() {
        ensurePostLoginRoot();
        if (audioManager != null) {
            audioManager.play();
        }
        stage.setTitle("AfterClass — About");
        postLoginLayout.setCenter(AboutPage.create());
        if (scene.getRoot() != postLoginRoot) {
            scene.setRoot(postLoginRoot);
        }
    }

    private HBox createAudioControls() {
        Button volumeButton = new Button("🔊");
        volumeButton.setPrefSize(40, 40);
        volumeButton.setMinSize(40, 40);
        volumeButton.setMaxSize(40, 40);
        volumeButton.setStyle(
                "-fx-background-color: transparent;"
                        + "-fx-border-color: transparent;"
                        + "-fx-background-insets: 0;"
                        + "-fx-border-insets: 0;"
                        + "-fx-padding: 0;"
                        + "-fx-font-size: 25px;"
                        + "-fx-text-fill: white;"
                        + "-fx-cursor: hand;"
        );

        Slider volumeSlider = new Slider(0, 1, 0.35);
        volumeSlider.setPrefWidth(110);
        volumeSlider.setMinWidth(110);
        volumeSlider.setMaxWidth(110);
        volumeSlider.setVisible(false);
        volumeSlider.setManaged(false);

        Button sfxButton = new Button("SFX");
        sfxButton.setPrefSize(52, 40);
        sfxButton.setMinSize(52, 40);
        sfxButton.setStyle(
                "-fx-background-color: rgba(58,42,34,0.35);"
                        + "-fx-text-fill: #F7F0E6;"
                        + "-fx-font-size: 11px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 8;"
                        + "-fx-cursor: hand;");

        HBox controls = new HBox(8);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(Insets.EMPTY);
        controls.getChildren().addAll(volumeButton, volumeSlider, sfxButton);
        controls.setStyle("-fx-background-color: transparent;");

        sfxButton.setOnAction(event -> {
            boolean on = !audioManager.isSfxEnabled();
            audioManager.setSfxEnabled(on);
            sfxButton.setOpacity(on ? 1.0 : 0.45);
            sfxButton.setText(on ? "SFX" : "SFX");
        });

        volumeButton.setOnAction(event -> {
            boolean showSlider = !volumeSlider.isVisible();
            volumeSlider.setVisible(showSlider);
            volumeSlider.setManaged(showSlider);
        });

        volumeSlider.valueProperty().addListener((observable, oldValue, newValue) -> {
            double volume = newValue.doubleValue();
            audioManager.setVolume(volume);
            audioManager.setSfxVolume(0.12 + volume * 0.88);
            if (volume == 0) {
                volumeButton.setText("🔇");
            } else if (volume < 0.5) {
                volumeButton.setText("🔉");
            } else {
                volumeButton.setText("🔊");
            }
        });
        return controls;
    }

    private void createMainPage() {
        ImageView logo = new ImageView(logoImage);
        logo.setPreserveRatio(true);
        logo.setFitWidth(560);
        logo.setFitHeight(280);

        Label tagline = new Label("A classroom adventure after the bell.");
        tagline.getStyleClass().add("landing-tagline");

        centerContent = new VBox(16, logo, tagline);
        centerContent.setAlignment(Pos.CENTER);
    }

    private Button createMainButton(String text, boolean primary) {
        Button button = new Button(text);
        button.setPrefWidth(220);
        button.setPrefHeight(50);
        button.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        if (primary) {
            button.setStyle(
                    "-fx-background-color: " + MAROON + ";"
                            + "-fx-text-fill: white;"
                            + "-fx-background-radius: 8;"
                            + "-fx-cursor: hand;"
            );
        } else {
            button.setStyle(
                    "-fx-background-color: white;"
                            + "-fx-text-fill: " + MAROON + ";"
                            + "-fx-background-radius: 8;"
                            + "-fx-cursor: hand;"
            );
        }
        addButtonAnimations(button);
        return button;
    }

    private void addButtonAnimations(Button button) {
        ScaleTransition hoverIn = new ScaleTransition(Duration.millis(160), button);
        hoverIn.setToX(1.06);
        hoverIn.setToY(1.06);
        ScaleTransition hoverOut = new ScaleTransition(Duration.millis(160), button);
        hoverOut.setToX(1.0);
        hoverOut.setToY(1.0);

        DropShadow glow = new DropShadow();
        glow.setColor(Color.rgb(255, 220, 150, 0.65));
        glow.setRadius(18);
        glow.setSpread(0.15);

        button.setOnMouseEntered(event -> {
            hoverOut.stop();
            hoverIn.playFromStart();
            button.setEffect(glow);
        });
        button.setOnMouseExited(event -> {
            hoverIn.stop();
            hoverOut.playFromStart();
            button.setEffect(null);
        });
        button.setOnMousePressed(event -> {
            button.setScaleX(0.96);
            button.setScaleY(0.96);
        });
        button.setOnMouseReleased(event -> {
            if (button.isHover()) {
                button.setScaleX(1.06);
                button.setScaleY(1.06);
            } else {
                button.setScaleX(1.0);
                button.setScaleY(1.0);
            }
        });
    }

    private void playHomeEntranceAnimation() {
        if (centerContent == null) {
            return;
        }
        centerContent.setOpacity(0);
        centerContent.setTranslateY(12);
        FadeTransition fade = new FadeTransition(Duration.millis(900), centerContent);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(900), centerContent);
        slide.setFromY(12);
        slide.setToY(0);
        new ParallelTransition(fade, slide).play();
    }

    private void showLandingCenter() {
        createMainPage();
        mainLayout.setCenter(centerContent);
        playHomeEntranceAnimation();
    }

    private void showLoginPage() {
        LoginPage loginPage = new LoginPage(
                logoImage,
                this::showSignupPage,
                this::showForgotPasswordPage,
                this::enterAppAfterAuth
        );
        showAuthScreen(loginPage.getView(), "login", true, "login");
    }

    private void showSignupPage() {
        SignupPage signupPage = new SignupPage(
                logoImage,
                this::showLoginPage,
                this::enterAppAfterAuth
        );
        showAuthScreen(signupPage.getView(), "signup", true, "signup");
    }

    private void showForgotPasswordPage() {
        ForgotPasswordPage forgotPasswordPage = new ForgotPasswordPage(
                logoImage,
                this::showLoginPage
        );
        showAuthScreen(forgotPasswordPage.getView(), "login", false, "forgot");
    }

    private void showAuthScreen(
            javafx.scene.Parent view,
            String navActive,
            boolean lockNavTab,
            String screenId) {
        mainLayout.setCenter(view);
        navigationBar.setActive(navActive, lockNavTab);
        if (authFirstShow) {
            authFirstShow = false;
        } else {
            AuthAnimations.playPageSwap(view, authSlideOffset(screenId));
        }
        lastAuthScreen = screenId;
    }

    private double authSlideOffset(String target) {
        if ("signup".equals(target) && "login".equals(lastAuthScreen)) {
            return 24;
        }
        if ("login".equals(target) && "signup".equals(lastAuthScreen)) {
            return -24;
        }
        if ("forgot".equals(target)) {
            return 16;
        }
        if ("login".equals(target) && "forgot".equals(lastAuthScreen)) {
            return -16;
        }
        return 0;
    }

    @Override
    public void stop() {
        if (audioManager != null) {
            audioManager.dispose();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
