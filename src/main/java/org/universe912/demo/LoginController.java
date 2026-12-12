package org.universe912.demo;

import java.util.function.Consumer;

import org.universe912.demo.match.user.User;

import javafx.fxml.FXML;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.control.PasswordField;
import javafx.scene.text.Text;

public class LoginController {

    @FXML private VBox loginTab;
    @FXML private VBox registerTab;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    
    @FXML private HBox confirmHBox; 
    @FXML private Button btnLogin;
    @FXML private Text errorInfo;

    private boolean isLogin = true;

    @FXML
    private void switchToLogin(MouseEvent event) {
        loginTab.getStyleClass().setAll("tab-item-selected");
        registerTab.getStyleClass().setAll("tab-item-unselected");

        confirmHBox.setVisible(false);
        confirmHBox.setManaged(false);
        isLogin = true;
        btnLogin.setText("登录");
    }

    @FXML
    private void switchToRegister(MouseEvent event) {
        loginTab.getStyleClass().setAll("tab-item-unselected");
        registerTab.getStyleClass().setAll("tab-item-selected");

        confirmHBox.setVisible(true);
        confirmHBox.setManaged(true);
        isLogin = false;
        btnLogin.setText("注册并登录");
    }

    private String getUsername() {
        return usernameField.getText();
    }
    private String getPassword() {
        return passwordField.getText();
    }
    private String getConfirmation() {
        return confirmField.getText();
    }

    private Consumer<User> onResult;

    public void setOnResult(Consumer<User> onResult) {
        this.onResult = onResult;
    }

    @FXML
    private void handleLogin() throws Exception {
        String username = getUsername();
        String password = getPassword();
        boolean isCorrectAccount = false;
        if (isLogin) {
            User user = User.login(XiangQiApplication.sf, username, password);
            onResult.accept(user);
            // TODO: Post login
        }
        else {
            String confirm = getConfirmation();
            if (confirm.equals(password)) {
                isCorrectAccount = true;
            }

            User user = User.register(XiangQiApplication.sf, username, password);

            onResult.accept(user);
            // TODO: Post Register
        }
        if (isCorrectAccount) {
            errorInfo.setVisible(false);
        }
        else {
            errorInfo.setVisible(true);
        }
    }
}
