package org.universe912.demo;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.ChessDiedEvent;
import org.universe912.demo.match.gameevent.ChessMovedEvent;
import org.universe912.demo.match.gameevent.GameEndedEvent;
import org.universe912.demo.match.gameevent.GameStartedEvent;
import org.universe912.demo.match.gameevent.SideSwitchEvent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.user.User;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class XiangQiApplication extends Application {

    private static final double DEFAULT_WIDTH = 960;
    private static final double DEFAULT_HEIGHT = 720;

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
        URL viewUrl = Objects.requireNonNull(
                XiangQiApplication.class.getResource("main-view.fxml"),
                "Missing main-view.fxml");

        // DB Initialization
        Configuration cfg = new Configuration()
                .setProperty("jakarta.persistence.jdbc.driver", "org.sqlite.JDBC")
                .setProperty("jakarta.persistence.jdbc.url",
                        "jdbc:sqlite:file:./data/app.db?mode=rw")
                .setProperty("hibernate.dialect", "org.hibernate.community.dialect.SQLiteDialect")
                .setProperty("hibernate.hbm2ddl.auto", "none");

        for (Class<?> entity : ENTITY_OBJECTS) {
            cfg.addAnnotatedClass(entity);
        }

        sf = cfg.buildSessionFactory();

        FXMLLoader loader = new FXMLLoader(viewUrl);
        Scene scene = new Scene(loader.load(), DEFAULT_WIDTH, DEFAULT_HEIGHT);
        URL stylesheet = Objects.requireNonNull(
                XiangQiApplication.class.getResource("styles.css"),
                "Missing styles.css");
        scene.getStylesheets().add(stylesheet.toExternalForm());

        stage.setTitle("中国象棋 · XiangQi");
        stage.setMinWidth(720);
        stage.setMinHeight(560);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
