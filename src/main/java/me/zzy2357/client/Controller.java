package me.zzy2357.client;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import me.zzy2357.entity.FileAttachment;
import me.zzy2357.entity.Message;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Controller {
    public Client client;

    public GridPane messageGrid;
    public TextField hostInput;
    public TextField portInput;
    public TextField usernameInput;
    public TextField passwordInput;
    public TextField messageInput;
    public ScrollPane messageScroll;
    public Button sendButton;
    public MenuItem disconnectItem;
    public MenuItem connectItem;
    public Label usernameLabel;

    private int messageRow = 0;
    private FileAttachment pendingFileAttachment;
    private final List<String> onlineUsers = new ArrayList<>();

    public void setClient(Client client) {
        this.client = client;
        messageInput.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && newVal.endsWith("@")) {
                showMentionPopup();
            }
        });
    }

    private void showMentionPopup() {
        if (onlineUsers.isEmpty()) return;
        String currentText = messageInput.getText();
        int atIndex = currentText.lastIndexOf('@');
        String partial = atIndex >= 0 ? currentText.substring(atIndex + 1).toLowerCase() : "";

        javafx.scene.control.ContextMenu menu = new javafx.scene.control.ContextMenu();
        for (String user : onlineUsers) {
            if (!partial.isEmpty() && !user.toLowerCase().startsWith(partial)) continue;
            javafx.scene.control.MenuItem item = new javafx.scene.control.MenuItem("@" + user);
            item.setOnAction(e -> {
                messageInput.setText(currentText.substring(0, atIndex) + "@" + user + " ");
                messageInput.positionCaret(messageInput.getText().length());
            });
            menu.getItems().add(item);
        }
        if (!menu.getItems().isEmpty()) {
            menu.show(messageInput, javafx.geometry.Side.BOTTOM, 0, 0);
        }
    }

    public void addOnlineUser(String username) {
        if (!onlineUsers.contains(username)) {
            onlineUsers.add(username);
        }
    }

    public void removeOnlineUser(String username) {
        onlineUsers.remove(username);
    }

    public void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("JChat - " + title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public void addMessage(Message message) {
        String myUsername = Client.currentClient != null ? Client.currentClient.getUsername() : null;
        GridPane grid = messageGrid;
        int row = messageRow++;

        RowConstraints rc = new RowConstraints();
        rc.setMinHeight(10);
        rc.setValignment(VPos.TOP);
        rc.setVgrow(Priority.SOMETIMES);
        grid.getRowConstraints().add(rc);

        Label nameLabel = new Label(message.getUsername());
        boolean isMine = myUsername != null && message.getUsername().equals(myUsername);
        nameLabel.setTextFill(Color.web(isMine ? "#63ab49" : "#ab864b"));
        nameLabel.setFont(Font.font(16));

        boolean isMentioned = !isMine && myUsername != null &&
                message.getContent() != null &&
                message.getContent().toLowerCase().contains("@" + myUsername.toLowerCase());
        if (isMentioned) {
            nameLabel.setTextFill(Color.web("#e6a817"));
            nameLabel.setStyle("-fx-font-weight: bold;");
        }

        GridPane.setRowIndex(nameLabel, row);

        Label contentLabel = new Label(message.getContent());
        contentLabel.setWrapText(true);
        contentLabel.setFont(Font.font(16));
        GridPane.setRowIndex(contentLabel, row);
        GridPane.setColumnIndex(contentLabel, 1);

        Label timeLabel = new Label(message.getTime() != null ? message.getTime().format(DateTimeFormatter.ofPattern("HH:mm")) : "");
        timeLabel.setFont(Font.font(12));
        timeLabel.setTextFill(Color.GRAY);
        GridPane.setRowIndex(timeLabel, row);
        GridPane.setColumnIndex(timeLabel, 2);

        grid.getChildren().addAll(nameLabel, contentLabel, timeLabel);

        if (message.hasImage()) {
            FileAttachment fa = message.getFileAttachment();
            Image image = new Image(new ByteArrayInputStream(fa.getData()));
            ImageView imageView = new ImageView(image);
            imageView.setPreserveRatio(true);
            imageView.setFitWidth(300);
            int imageRow = messageRow++;
            RowConstraints imageRc = new RowConstraints();
            imageRc.setValignment(VPos.TOP);
            imageRc.setVgrow(Priority.SOMETIMES);
            grid.getRowConstraints().add(imageRc);
            GridPane.setRowIndex(imageView, imageRow);
            GridPane.setColumnIndex(imageView, 1);
            grid.getChildren().add(imageView);
        } else if (message.hasFile()) {
            FileAttachment fa = message.getFileAttachment();
            Label fileLabel = new Label("[File: " + fa.getFileName() + "]");
            fileLabel.setFont(Font.font(14));
            int fileRow = messageRow++;
            RowConstraints fileRc = new RowConstraints();
            fileRc.setValignment(VPos.TOP);
            fileRc.setVgrow(Priority.SOMETIMES);
            grid.getRowConstraints().add(fileRc);
            GridPane.setRowIndex(fileLabel, fileRow);
            GridPane.setColumnIndex(fileLabel, 1);
            grid.getChildren().add(fileLabel);
        }

        Platform.runLater(() -> messageScroll.setVvalue(1.0));
    }

    public void clearMessages() {
        messageGrid.getChildren().clear();
        messageGrid.getRowConstraints().clear();
        messageRow = 0;
    }

    public void updateLoginState(boolean loggedIn) {
        messageScroll.setVisible(loggedIn);
        messageInput.setVisible(loggedIn);
        sendButton.setVisible(loggedIn);
        disconnectItem.setVisible(loggedIn);
        connectItem.setVisible(!loggedIn);
    }

    @FXML
    private void connectWindow() throws IOException {
        Stage stage = new Stage();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/Connect.fxml"));
        Scene scene = new Scene(loader.load());
        stage.setScene(scene);
        stage.setTitle("Connect");
        stage.show();
    }

    @FXML
    private void loginWindow() throws IOException {
        Stage stage = new Stage();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/Login.fxml"));
        Scene scene = new Scene(loader.load());
        stage.setScene(scene);
        stage.setTitle("Login");
        stage.show();
    }

    @FXML
    private void signupWindow() throws IOException {
        Stage stage = new Stage();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/Signup.fxml"));
        Scene scene = new Scene(loader.load());
        stage.setScene(scene);
        stage.setTitle("Signup");
        stage.show();
    }

    @FXML
    private void quit() {
        if (Client.currentClient != null) {
            try {
                Client.currentClient.quit();
            } catch (IOException e) {
                showError("Quit Failed", e.getMessage());
            }
        }
        Platform.exit();
    }

    @FXML
    private void connect() {
        Client c = Client.currentClient;
        if (c == null) {
            showError("Error", "Client not initialized");
            return;
        }
        String host = hostInput.getText();
        if (host == null || host.isBlank()) {
            showError("Connection Error", "Host cannot be empty");
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portInput.getText());
        } catch (NumberFormatException e) {
            showError("Connection Error", "Invalid port number");
            return;
        }
        if (port < 1 || port > 65535) {
            showError("Connection Error", "Port must be between 1 and 65535");
            return;
        }
        try {
            c.connect(host, port);
            ((Stage) hostInput.getScene().getWindow()).close();
        } catch (IOException e) {
            showError("Connection Failed", e.getMessage());
        }
    }

    @FXML
    private void login() {
        Client c = Client.currentClient;
        if (c == null) {
            showError("Error", "Client not initialized");
            return;
        }
        String username = usernameInput.getText();
        String password = passwordInput.getText();

        String error = Client.validateUsername(username);
        if (error != null) {
            showError("Validation Error", error);
            return;
        }
        error = Client.validatePassword(password);
        if (error != null) {
            showError("Validation Error", error);
            return;
        }

        try {
            c.login(username, password);
            ((Stage) usernameInput.getScene().getWindow()).close();
        } catch (IOException e) {
            showError("Connection Error", e.getMessage());
        }
    }

    @FXML
    private void signup() {
        Client c = Client.currentClient;
        if (c == null) {
            showError("Error", "Client not initialized");
            return;
        }
        String username = usernameInput.getText();
        String password = passwordInput.getText();

        String error = Client.validateUsername(username);
        if (error != null) {
            showError("Validation Error", error);
            return;
        }
        error = Client.validatePassword(password);
        if (error != null) {
            showError("Validation Error", error);
            return;
        }

        try {
            c.signup(username, password);
            ((Stage) usernameInput.getScene().getWindow()).close();
        } catch (IOException e) {
            showError("Connection Error", e.getMessage());
        }
    }

    @FXML
    private void disconnectAction() {
        if (Client.currentClient != null) {
            Client.currentClient.disconnect();
        }
    }

    @FXML
    private void send() {
        Client c = Client.currentClient;
        if (c == null || !c.isLoggedIn()) {
            showError("Error", "Not connected or not logged in");
            return;
        }
        String message = messageInput.getText();
        if (message.isEmpty() && pendingFileAttachment == null) {
            return;
        }

        if (message.startsWith("/msg ") && pendingFileAttachment == null) {
            handlePrivateMessage(message);
            messageInput.clear();
            return;
        }

        if (pendingFileAttachment != null && message.startsWith("/")) {
            showError("Cannot Send", "Cannot send files with commands. Use commands without file attachments.");
            return;
        }

        try {
            if (pendingFileAttachment != null) {
                c.send(message, pendingFileAttachment);
                pendingFileAttachment = null;
                messageInput.setPromptText("Type your message here...");
            } else {
                c.send(message);
            }
            messageInput.clear();
        } catch (IOException e) {
            showError("Send Failed", e.getMessage());
        }
    }

    @FXML
    private void pickFile() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select File or Image");
        File file = fileChooser.showOpenDialog(messageInput.getScene().getWindow());
        if (file != null) {
            try {
                long fileSize = file.length();
                if (fileSize > 10 * 1024 * 1024) {
                    showError("File Too Large", "Maximum file size is 10MB");
                    return;
                }
                byte[] data = Files.readAllBytes(file.toPath());
                String contentType = Files.probeContentType(file.toPath());
                if (contentType == null) {
                    contentType = "application/octet-stream";
                }
                pendingFileAttachment = new FileAttachment(file.getName(), contentType, data);
                messageInput.setPromptText("File: " + file.getName() + " (type a caption, then Send)");
            } catch (IOException e) {
                showError("File Error", "Failed to read file: " + e.getMessage());
            }
        }
    }

    @FXML
    private void clearFile() {
        pendingFileAttachment = null;
        messageInput.setPromptText("Type your message here...");
    }

    private void handlePrivateMessage(String message) {
        String[] parts = message.split("\\s+", 3);
        if (parts.length < 3) {
            showError("Private Message", "Usage: /msg <username> <message>");
            return;
        }
        try {
            client.send("/private " + parts[1] + " " + parts[2]);
        } catch (IOException e) {
            showError("Send Failed", e.getMessage());
        }
    }

    @FXML
    private void openSource() {
        try {
            java.awt.Desktop.getDesktop().browse(java.net.URI.create("https://github.com/ok-komputer/JChat"));
        } catch (IOException e) {
            showError("Error", "Cannot open browser: " + e.getMessage());
        }
    }

    @FXML
    private void aboutAuthor() {
        showError("JChat", "Author: ok-komputer\nGitHub: https://github.com/ok-komputer");
    }
}
