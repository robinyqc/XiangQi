package org.universe912.demo;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.GameSave;
import org.universe912.demo.match.gameevent.ChessDiedEvent;
import org.universe912.demo.match.gameevent.ChessMovedEvent;
import org.universe912.demo.match.gameevent.GameEndedEvent;
import org.universe912.demo.match.gameevent.GameStartedEvent;
import org.universe912.demo.match.gameevent.SideSwitchEvent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.gameevent.proto.GameEventStream;
import org.universe912.demo.match.user.User;
import org.universe912.demo.ui.BoardController;
import org.universe912.demo.ui.GameBarController;
import org.universe912.demo.ui.GameBarResult;
import org.universe912.demo.ui.GameController;
import org.universe912.demo.ui.LoginController;
import org.universe912.demo.ui.SaveInfo;

import java.nio.file.Files;
import java.nio.file.Path;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.input.Clipboard;
import javafx.stage.Stage;

final class AppFlow {
    private final Stage stage;
    private final Scene loginScene;
    private final Scene gameScene;
    private final LoginController loginController;
    private final GameController gameController;
    private final URL gameBarUrl;
    private final URL stylesheet;
    private final SessionFactory sf;

    private User currentUser;
    private GameBarController gameBarController;

    AppFlow(Stage stage, Scene loginScene, Scene gameScene,
            LoginController lc, GameController gc,
            URL gameBarUrl, URL stylesheet, SessionFactory sf) {
        this.stage = stage;
        this.loginScene = loginScene;
        this.gameScene = gameScene;
        this.loginController = lc;
        this.gameController = gc;
        this.gameBarUrl = gameBarUrl;
        this.stylesheet = stylesheet;
        this.sf = sf;
    }

    void bind() {
        loginController.setOnResult(this::onLogin);
        gameController.setOnReturnHome(this::showGameBar);
    }

    private void onLogin(User user) {
        this.currentUser = user;
        if (user.getUsername().isEmpty()) {
            gameController.setUsername("游客");        }
        else {
            gameController.setUsername(user.getUsername());
        }
        showGameBar();
    }

    private void showGameBar() {
        try {
            FXMLLoader loader = new FXMLLoader(gameBarUrl);
            Scene scene = new Scene(
                loader.load(),
                XiangQiApplication.DEFAULT_WIDTH,
                XiangQiApplication.DEFAULT_HEIGHT);
            scene.getStylesheets().add(stylesheet.toExternalForm());

            gameBarController = loader.getController();
            gameBarController.setOnResult(this::onGameBar);
            if (currentUser.getUsername().isEmpty()) {
                gameBarController.setUsernameWhenLoading("游客");
                gameBarController.enterGuestMode();
            }
            else {
                gameBarController.setUsernameWhenLoading(currentUser.getUsername());
            }
            gameBarController.updateSaves(SaveInfo.listForUser(currentUser.getId()));

            stage.setScene(scene);
        } catch (Exception e) {
            showError(e);
        }
    }

    private void onGameBar(GameBarResult result) {
        try {
            switch (result) {
                case GAME -> {
                    startGame(gameBarController.selectedSave());
                }
                case DIY -> {
                    openDiyWindow();
                }
                case LOAD_LIST -> {
                    loadSaveList();
                }
                case NEW_GAME -> {
                    newGame();
                }
                case IMPORT_GAME -> importGame();
            }
        } catch (Exception e) {
            showError(e);
        }
    }

    private void loadSaveList() {
        gameBarController.showSaves(SaveInfo.listForUser(currentUser.getId())
    );
    }

    private void newGame() {
        Game game = new Game(currentUser, gameBarController.askSaveName());

        game.persist(sf);
        GameEventStream gameEventStream = GameEventStream.load(sf, game.getId());

        gameEventStream.commitTurn(sf, gameEventStream.replay(), new GameStartedEvent(game, 0));

        openBoard(game);
    }

    private void importGame() {
        Game game;
        try {
            String code = Clipboard.getSystemClipboard().getString();
            if (code == null || code.isBlank()) {
                showImportError("剪贴板里没有文字，请先复制存档码。");
                return;
            }
            game = GameSave.importFromString(sf, currentUser, code);
        } catch (IllegalArgumentException e) {
            showImportError("存档码无效或不完整，请重新复制。");
            return;
        } catch (RuntimeException e) {
            showImportError("无法读取剪贴板或保存对局，请重试。");
            return;
        }
        openBoard(game);
    }

    private void showImportError(String message) {
        var alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setHeaderText("导入存档失败");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void startGame(SaveInfo save) {
        Game game = sf.fromTransaction(session -> session.find(Game.class, save.getId()));

        openBoard(game);
    }

    private void openBoard(Game game) {
        gameController.setGame(game);
        stage.setScene(gameScene);
    }

    private void openDiyWindow() throws Exception { System.err.println("DIY!"); }
    private void showError(Exception e) {  }
}

public final class XiangQiApplication extends Application {

    public static final double DEFAULT_WIDTH = 960;
    public static final double DEFAULT_HEIGHT = 720;

    private static final Class<?>[] ENTITY_OBJECTS = new Class<?>[] { 
        User.class,
        Game.class,
        GameEvent.class, 
        GameStartedEvent.class,
        GameEndedEvent.class, 
        SideSwitchEvent.class, 
        ChessMovedEvent.class, 
        ChessDiedEvent.class 
    };

    public static SessionFactory sf;

    @Override
    public void start(Stage stage) throws Exception {
        URL userLoginUrl = Objects.requireNonNull(
                XiangQiApplication.class.getResource("user-login.fxml"),
                "Missing user-login.fxml");
        URL gameBarUrl = Objects.requireNonNull(
                XiangQiApplication.class.getResource("game-bar.fxml"),
                "Missing game-bar.fxml");
        URL gameUrl = Objects.requireNonNull(
                XiangQiApplication.class.getResource("game-view.fxml"),
                "Missing game-view.fxml");
        // URL userLoginUrl = Objects.requireNonNull(
        //         XiangQiApplication.class.getResource("user-login.fxml"),
        //         "Missing user-login.fxml");

        // DB Initialization
        Files.createDirectories(Path.of("data"));

        Configuration cfg = new Configuration()
                .setProperty("jakarta.persistence.jdbc.driver", "org.sqlite.JDBC")
                .setProperty("jakarta.persistence.jdbc.url",
                        "jdbc:sqlite:file:./data/app.db?mode=rwc")
                .setProperty("hibernate.dialect",
                        "org.hibernate.community.dialect.SQLiteDialect")
                .setProperty("hibernate.hbm2ddl.auto", "update");

        for (Class<?> entity : ENTITY_OBJECTS) {
            cfg.addAnnotatedClass(entity);
        }

        sf = cfg.buildSessionFactory();

        FXMLLoader loginLoader = new FXMLLoader(userLoginUrl);
        Scene loginScene = new Scene(loginLoader.load(), DEFAULT_WIDTH, DEFAULT_HEIGHT);
        LoginController loginController = loginLoader.getController();

        URL stylesheet = Objects.requireNonNull(
            XiangQiApplication.class.getResource("styles.css"),
            "Missing styles.css");
        loginScene.getStylesheets().add(stylesheet.toExternalForm());
        
        FXMLLoader gameLoader = new FXMLLoader(gameUrl);
        Scene gameScene = new Scene(gameLoader.load(), DEFAULT_WIDTH, DEFAULT_HEIGHT);
        GameController gameController = gameLoader.getController();
        gameScene.getStylesheets().add(stylesheet.toExternalForm());
        
        stage.setTitle("中国象棋 · XiangQi");
        stage.setMinWidth(720);
        stage.setMinHeight(560);
        stage.setScene(loginScene);

        new AppFlow(stage, loginScene, gameScene,
            loginController, gameController, gameBarUrl, stylesheet, sf).bind();

        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
