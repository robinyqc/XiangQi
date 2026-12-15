package org.universe912.demo.ui;

import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.TableRow;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.function.Consumer;

import org.universe912.demo.match.Game;
import org.universe912.demo.ui.SaveInfo;

public class GameBarController {

    @FXML
    private Pane loadPane;

    @FXML
    private Button btnDIY;

    @FXML
    private Button btnGameStart;

    @FXML
    private Button btnLoad;

    @FXML
    private Button btnNewGame;

    @FXML
    private Button btnReturnLoadPane;

    @FXML
    private Button btnReturnNewGamePane;

    @FXML
    private Button btnSaveFromFile;

    @FXML
    private StackPane hoverPane;

    @FXML
    private Pane newGamePane;

    @FXML
    private Label saveCountWhenLoading;

    @FXML
    private TextField saveNameField;

    @FXML
    private AnchorPane savePane;

    @FXML
    private Label usernameWhenLoading;

    @FXML private Button btnLastGame;

    @FXML private Label lastGameInfo;

    @FXML private Button btnOpenSave;

    private SaveInfo latestSave;

    public void setUsernameWhenLoading(String usernameWhenLoading) {
        this.usernameWhenLoading.setText(usernameWhenLoading);
    }
    public void setSaveCountWhenLoading(long saveCount) {
        this.saveCountWhenLoading.setText(String.valueOf(saveCount));
    }

    @FXML 
    private TableView<SaveInfo> saveTable;
    @FXML private TableColumn<SaveInfo, String> saveNameColumn;
    @FXML private TableColumn<SaveInfo, String> saveIDColumn;
    @FXML private TableColumn<SaveInfo, String> saveProgressColumn;
    @FXML private TableColumn<SaveInfo, String> saveTimeColumn;

    @FXML private Button btnDeleteCurrentSave;
    @FXML private Button btnModifySaveName;
    public ObservableList<SaveInfo> saveData;

    @FXML private TextField newNameField;
    @FXML private VBox newNameVBox;
    @FXML private Button btnConfirmNewName;

    private Consumer<GameBarResult> onResult;
    public void setOnResult(Consumer<GameBarResult> onResult) {
        this.onResult = onResult;
    }

    @FXML private void createNewGame() {
        newGamePane.setVisible(true);
        saveNameField.clear();
    }

    @FXML private void continueLastGame() {
        if (latestSave != null) loadSaveAndStart(latestSave);
    }

    @FXML private void importGame() {
        onResult.accept(GameBarResult.IMPORT_GAME);
    }

    @FXML private void returnHomeFromNewGamePane() {
        newGamePane.setVisible(false);
    }
    @FXML private void returnHomeFromLoadPane() {
        loadPane.setVisible(false);
    }

    @FXML private void gameStart() {
        newGamePane.setVisible(false);
        onResult.accept(GameBarResult.NEW_GAME);
    }

    public String askSaveName() {
        return saveNameField.getText();
    }

    public void startGameHook(Game game) {
        loadSaveAndStart(SaveInfo.fromGame(game));
    }

    private boolean guest = false;

    public void enterGuestMode() {
        guest = true;
        btnLoad.setDisable(true);
    }

    public void initialize() {
        btnOpenSave.disableProperty().bind(saveTable.getSelectionModel().selectedItemProperty().isNull());
        saveNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        saveIDColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        saveProgressColumn.setCellValueFactory(new PropertyValueFactory<>("progressString"));
        saveTimeColumn.setCellValueFactory(new PropertyValueFactory<>("time"));

        saveTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        saveTimeColumn.setSortable(true);
        saveTimeColumn.setSortType(TableColumn.SortType.ASCENDING);

        // AI gen
        saveTable.setRowFactory(tv -> {
        TableRow<SaveInfo> row = new TableRow<>();
        
        row.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2 && !row.isEmpty()) {
                    SaveInfo selectedItem = row.getItem(); 
                    // System.out.println("双击了存档: " + selectedItem.getName());
                    loadSaveAndStart(selectedItem); 
                }
            });
            return row;
        });

        saveTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            newNameVBox.setVisible(false);
            newNameField.clear();
            if (newSelection != null) {
                btnDeleteCurrentSave.setVisible(true);
                btnModifySaveName.setVisible(true);
            }
            else {
                btnDeleteCurrentSave.setVisible(false);
                btnModifySaveName.setVisible(false);
                newNameVBox.setVisible(false);
            }
        });
    }

    private SaveInfo selectedSave;
    public SaveInfo selectedSave() { return selectedSave; }
    public void loadSaveAndStart(SaveInfo saveInfo) {
        selectedSave = saveInfo;
        loadPane.setVisible(false);
        onResult.accept(GameBarResult.GAME);
    }

    @FXML private void modifySaveName() {
        var saveInfo = saveTable.getSelectionModel().getSelectedItem();
        if (saveInfo != null) {
            newNameVBox.setVisible(true);
            System.err.println(saveInfo.getName());
        }
        else {
            Alert alert = new Alert(AlertType.INFORMATION);
            alert.setTitle("注意");
            alert.setHeaderText("未选择存档");
            alert.setContentText("点击存档以选择");
            alert.showAndWait();
        }
    }

    // 调用这个函数的时候已经保证了已选存档。
    @FXML private void confirmNewName() {
        String newName = newNameField.getText();
        if (newName == null || newName.isEmpty()) {
            Alert alert = new Alert(AlertType.INFORMATION);
            alert.setTitle("注意");
            alert.setHeaderText("新名字不能为空");
            alert.setContentText("请输入文本");
            alert.showAndWait();
        }
        else {
            var saveInfo = saveTable.getSelectionModel().getSelectedItem();

            saveInfo.updateGameName(newName);
            saveInfo.setName(newName);

            saveTable.refresh();
            updateLatest();

            newNameVBox.setVisible(false);
            newNameField.clear();
        }
    }
    @FXML private void deleteCurrentSave() {
        var saveInfo = saveTable.getSelectionModel().getSelectedItem();
        if (saveInfo != null) {
            saveInfo.removeGame();
            saveData.remove(saveInfo);
            saveTable.getSelectionModel().clearSelection();
            updateLatest();
        }
        else {
            Alert alert = new Alert(AlertType.INFORMATION);
            alert.setTitle("注意");
            alert.setHeaderText("未选择存档");
            alert.setContentText("点击存档以选择");
            alert.showAndWait();
        }
    }


    @FXML private void loadGame() {
        // saveData = FXCollections.observableArrayList();
        // saveData.add(new SaveInfo("haha", 1, LocalDateTime.now()));
        // saveData.add(new SaveInfo("bebe", 4, LocalDateTime.now()));
        // saveData.add(new SaveInfo("你好", 2, LocalDateTime.now()));
        // saveData.add(new SaveInfo("rua", 3, LocalDateTime.now()));
        // saveTable.setItems(saveData);
        // saveTable.getSelectionModel().clearSelection();
        // loadPane.setVisible(true);
        // 记得观察 newNameVBox 第二次打开时是否隐藏。
        onResult.accept(GameBarResult.LOAD_LIST);
    }

    private static final Comparator<SaveInfo> RECENT = Comparator.comparing(SaveInfo::getTime)
            .thenComparingLong(SaveInfo::getId).reversed();

    public void updateSaves(SaveInfo[] saves) {
        saveData = FXCollections.observableArrayList(saves);
        saveData.sort(RECENT);
        updateLatest();
    }

    private void updateLatest() {
        setSaveCountWhenLoading(saveData.size());
        latestSave = saveData.stream().min(RECENT).orElse(null);
        btnLastGame.setDisable(latestSave == null || guest);
        lastGameInfo.setText((latestSave == null || guest) ? "暂无可继续的对局"
                : latestSave.getProgressString() + "   " + latestSave.getName());
    }

    @FXML private void openSave() {
        var save = saveTable.getSelectionModel().getSelectedItem();
        if (save != null) loadSaveAndStart(save);
    }

    public void showSaves(SaveInfo[] saves) {
        saveData = FXCollections.observableArrayList(saves);
        saveTable.setItems(saveData);
        saveTable.getSelectionModel().clearSelection();

        setSaveCountWhenLoading(saveData.size());

        loadPane.setVisible(true);
    }

    @FXML private void diyNewGame() {
        onResult.accept(GameBarResult.DIY);
    }

}
