package org.universe912.demo.ui;

import java.util.function.Consumer;

import org.universe912.demo.XiangQiApplication;
import org.universe912.demo.match.user.User;
import org.universe912.demo.match.user.exceptions.UserDuplicateException;
import org.universe912.demo.match.user.exceptions.UserException;

import javafx.fxml.FXML;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.control.PasswordField;

public class LoginController {

    @FXML private VBox loginTab;
    @FXML private VBox registerTab;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    
    @FXML private HBox confirmHBox; 
    @FXML private Button btnLogin;
    @FXML private Label errorInfo;

    private boolean isLogin = true;

    @FXML void initialize() {
        usernameField.textProperty().addListener((obs, oldval, newval) -> {
            if (isLogin) {
                if (newval.isEmpty()) {
                    btnLogin.setText("游客登录");
                }
                else {
                    btnLogin.setText("登录");
                }
            }
        });
    }

    @FXML
    private void switchToLogin(MouseEvent event) {
        errorInfo.setVisible(false);
        loginTab.getStyleClass().setAll("tab-item-selected");
        registerTab.getStyleClass().setAll("tab-item-unselected");

        confirmHBox.setVisible(false);
        confirmHBox.setManaged(false);
        isLogin = true;
        if (getUsername().isEmpty()) {
            btnLogin.setText("游客登录");
        }
        else {
            btnLogin.setText("登录");
        }
    }

    @FXML
    private void switchToRegister(MouseEvent event) {
        errorInfo.setVisible(false);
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

    private void showError(String message) {
        errorInfo.setText(message);
        errorInfo.setVisible(true);
    }

    @FXML
    private void handleLogin() {
        String username = getUsername();
        String password = getPassword();
        if (!isLogin && !password.equals(getConfirmation())) {
            showError("两次输入的密码不一致");
            return;
        }
        if (!isLogin && username.isEmpty()) {
            showError("不能注册名字为空的账户");
            return;
        }

        User user;
        try {
            if (username.isEmpty()) {
                try {
                    user = User.register(XiangQiApplication.sf, "", "");
                } catch (UserDuplicateException e) {
                    user = User.login(XiangQiApplication.sf, "", "");
                }
            } else {
                user = isLogin
                        ? User.login(XiangQiApplication.sf, username, password)
                        : User.register(XiangQiApplication.sf, username, password);
            }
        } catch (UserDuplicateException e) {
            showError("该账号已存在");
            return;
        } catch (UserException e) {
            showError("账号或密码不正确");
            return;
        }

        errorInfo.setVisible(false);
        onResult.accept(user);
    }
}
