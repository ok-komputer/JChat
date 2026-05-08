package me.zzy2357.client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import me.zzy2357.entity.Message;
import me.zzy2357.entity.User;
import me.zzy2357.entity.request.LoginRequest;
import me.zzy2357.entity.request.QuitRequest;
import me.zzy2357.entity.request.Request;
import me.zzy2357.entity.request.SignupRequest;
import me.zzy2357.entity.response.LoginResponse;
import me.zzy2357.entity.response.MessageResponse;
import me.zzy2357.entity.response.Response;
import me.zzy2357.entity.response.SignupResponse;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class Client extends Application {
    public static Client currentClient;

    public Socket socket;
    public Controller controller;
    public ObjectInputStream in;
    public ObjectOutputStream out;
    private User user;

    public Client() {
    }

    @Override
    public void start(Stage stage) throws Exception {
        currentClient = this;

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/View.fxml"));
        Parent root = loader.load();
        this.controller = loader.getController();
        this.controller.setClient(this);

        Scene scene = new Scene(root);
        stage.setTitle("JChat");
        stage.setScene(scene);
        stage.show();
    }

    public void connect(String host, int port) throws IOException {
        this.socket = new Socket(host, port);
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.in = new ObjectInputStream(socket.getInputStream());

        Thread listenerThread = new Thread(this::handleInput, "Client-Listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    public boolean isLoggedIn() {
        return user != null;
    }

    public String getUsername() {
        return user != null ? user.username : null;
    }

    public void handleLoginResponse(LoginResponse loginResponse) {
        if (loginResponse.isSuccess()) {
            user = loginResponse.getUser();
            Platform.runLater(() -> {
                controller.usernameLabel.setText(user.username);
                controller.messageGrid.setVisible(true);
            });
            System.out.println("Login success: " + user.username);
        } else {
            System.out.println("Login failed: " + loginResponse.getError());
        }
    }

    public void handleSignupResponse(SignupResponse signupResponse) {
        if (signupResponse.isSuccess()) {
            user = signupResponse.getUser();
            Platform.runLater(() -> {
                controller.usernameLabel.setText(user.username);
                controller.messageGrid.setVisible(true);
            });
            System.out.println("Signup success: " + user.username);
        } else {
            System.out.println("Signup failed: " + signupResponse.getError());
        }
    }

    public void handleMessageResponse(MessageResponse messageResponse) {
        if (!messageResponse.isSuccess()) {
            System.out.println("Message send failed: " + messageResponse.getError());
        }
    }

    public void handleResponse(Response response) {
        if (response instanceof LoginResponse) {
            handleLoginResponse((LoginResponse) response);
        } else if (response instanceof SignupResponse) {
            handleSignupResponse((SignupResponse) response);
        } else if (response instanceof MessageResponse) {
            handleMessageResponse((MessageResponse) response);
        }
    }

    public void handleMessage(Message message) {
        Platform.runLater(() -> controller.addMessage(message));
    }

    public void handleInput() {
        while (socket != null && !socket.isClosed()) {
            try {
                Object obj = in.readObject();
                if (obj instanceof Response response) {
                    handleResponse(response);
                } else if (obj instanceof Message message) {
                    handleMessage(message);
                }
            } catch (IOException e) {
                disconnect();
                break;
            } catch (ClassNotFoundException e) {
                System.out.println("Unknown object received: " + e.getMessage());
                break;
            }
        }
    }

    private void disconnect() {
        System.out.println("Disconnected from server");
        this.user = null;
        try {
            if (in != null) in.close();
        } catch (IOException ignored) {}
        try {
            if (out != null) out.close();
        } catch (IOException ignored) {}
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
        this.in = null;
        this.out = null;
        this.socket = null;
        Platform.runLater(() -> controller.usernameLabel.setText("Disconnected"));
    }

    public static String sha256(String password) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] array = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : array) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public void login(String username, String password) throws IOException {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername(username);
        loginRequest.setPasswordHash(sha256(password));
        out.writeObject(loginRequest);
    }

    public void signup(String username, String password) throws IOException {
        SignupRequest signupRequest = new SignupRequest();
        signupRequest.setUsername(username);
        signupRequest.setPasswordHash(sha256(password));
        out.writeObject(signupRequest);
    }

    public void send(String content) throws IOException {
        Message msg = new Message(user.username, content);
        out.writeObject(msg);
    }

    public void send(Request request) throws IOException {
        out.writeObject(request);
    }

    public void quit() throws IOException {
        QuitRequest quitRequest = new QuitRequest();
        quitRequest.setUsername(user != null ? user.username : "");
        out.writeObject(quitRequest);
    }

    public void launchFX(String[] args) {
        launch(args);
    }
}
