package me.zzy2357.client;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import me.zzy2357.entity.Message;

import java.io.IOException;

public class Controller {
    public Client client;

    public GridPane messageGrid;
    public TextField hostInput;
    public TextField portInput;
    public TextField usernameInput;
    public TextField passwordInput;
    public TextField messageInput;
    public Label usernameLabel;

    private int messageRow = 0;

    public void setClient(Client client) {
        this.client = client;
    }

    public void addMessage(Message message) {
        GridPane grid = messageGrid;
        int row = messageRow++;

        RowConstraints rc = new RowConstraints();
        rc.setMinHeight(10);
        rc.setValignment(VPos.TOP);
        rc.setVgrow(Priority.SOMETIMES);
        grid.getRowConstraints().add(rc);

        Label nameLabel = new Label(message.username);
        boolean isMine = Client.currentClient != null && message.username.equals(Client.currentClient.getUsername());
        nameLabel.setTextFill(Color.web(isMine ? "#63ab49" : "#ab864b"));
        nameLabel.setFont(Font.font(16));
        GridPane.setRowIndex(nameLabel, row);

        Label contentLabel = new Label(message.content);
        contentLabel.setWrapText(true);
        contentLabel.setFont(Font.font(16));
        GridPane.setRowIndex(contentLabel, row);
        GridPane.setColumnIndex(contentLabel, 1);

        grid.getChildren().addAll(nameLabel, contentLabel);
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
                System.out.println("Quit failed: " + e.getMessage());
            }
        }
        Platform.exit();
    }

    @FXML
    private void connect() {
        Client c = Client.currentClient;
        if (c == null) {
            System.out.println("Client not initialized");
            return;
        }
        String host = hostInput.getText();
        int port;
        try {
            port = Integer.parseInt(portInput.getText());
        } catch (NumberFormatException e) {
            System.out.println("Invalid port number");
            return;
        }
        try {
            c.connect(host, port);
            System.out.println("Connected to " + host + ":" + port);
            ((Stage) hostInput.getScene().getWindow()).close();
        } catch (IOException e) {
            System.out.println("Connect failed: " + e.getMessage());
        }
    }

    @FXML
    private void login() {
        Client c = Client.currentClient;
        if (c == null) {
            System.out.println("Client not initialized");
            return;
        }
        String username = usernameInput.getText();
        String password = passwordInput.getText();
        try {
            c.login(username, password);
            ((Stage) usernameInput.getScene().getWindow()).close();
        } catch (IOException e) {
            System.out.println("Login failed: " + e.getMessage());
        }
    }

    @FXML
    private void signup() {
        Client c = Client.currentClient;
        if (c == null) {
            System.out.println("Client not initialized");
            return;
        }
        String username = usernameInput.getText();
        String password = passwordInput.getText();
        try {
            c.signup(username, password);
            ((Stage) usernameInput.getScene().getWindow()).close();
        } catch (IOException e) {
            System.out.println("Signup failed: " + e.getMessage());
        }
    }

    @FXML
    private void send() {
        Client c = Client.currentClient;
        if (c == null || !c.isLoggedIn()) {
            System.out.println("Not connected or not logged in");
            return;
        }
        String message = messageInput.getText();
        if (!message.isEmpty()) {
            try {
                c.send(message);
                messageInput.clear();
            } catch (IOException e) {
                System.out.println("Send failed: " + e.getMessage());
            }
        }
    }
}
