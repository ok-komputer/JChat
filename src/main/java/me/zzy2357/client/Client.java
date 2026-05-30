package me.zzy2357.client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import me.zzy2357.entity.FileAttachment;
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
import me.zzy2357.util.HashUtil;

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

    private static final int USERNAME_MIN = 3;
    private static final int USERNAME_MAX = 30;
    private static final int PASSWORD_MIN = 6;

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
        return user != null ? user.getUsername() : null;
    }

    public static String validateUsername(String username) {
        if (username == null || username.isBlank()) {
            return "Username cannot be empty";
        }
        if (username.length() < USERNAME_MIN || username.length() > USERNAME_MAX) {
            return "Username must be " + USERNAME_MIN + "-" + USERNAME_MAX + " characters";
        }
        if (!username.matches("[a-zA-Z0-9_]+")) {
            return "Username can only contain letters, numbers, and underscores";
        }
        return null;
    }

    public static String validatePassword(String password) {
        if (password == null || password.isBlank()) {
            return "Password cannot be empty";
        }
        if (password.length() < PASSWORD_MIN) {
            return "Password must be at least " + PASSWORD_MIN + " characters";
        }
        return null;
    }

    public void handleLoginResponse(LoginResponse loginResponse) {
        handleAuthResponse(loginResponse.isSuccess(), loginResponse.getUser(),
                loginResponse.getError(), "Login");
    }

    public void handleSignupResponse(SignupResponse signupResponse) {
        handleAuthResponse(signupResponse.isSuccess(), signupResponse.getUser(),
                signupResponse.getError(), "Signup");
    }

    private void handleAuthResponse(boolean success, User authUser, String error, String action) {
        if (success) {
            user = authUser;
            Platform.runLater(() -> {
                controller.usernameLabel.setText(authUser.getUsername());
                controller.updateLoginState(true);
            });
        } else {
            Platform.runLater(() -> controller.showError(action + " Failed", error));
        }
    }

    public void handleMessageResponse(MessageResponse messageResponse) {
        if (!messageResponse.isSuccess()) {
            Platform.runLater(() -> controller.showError("Message Failed", messageResponse.getError()));
        } else if (messageResponse.getError() != null && !messageResponse.getError().isEmpty()) {
            Platform.runLater(() -> controller.addMessage(new Message("JChat", messageResponse.getError())));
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
        Platform.runLater(() -> {
            String username = message.getUsername();
            if ("SYSTEM".equals(username)) {
                controller.addMessage(message);
                String content = message.getContent();
                if (content != null) {
                    if (content.endsWith("joined")) {
                        String joinedUser = content.substring(0, content.indexOf(" "));
                        controller.addOnlineUser(joinedUser);
                    } else if (content.contains("kicked") || content.contains("banned")) {
                        String target = content.substring(content.lastIndexOf(" ") + 1);
                        controller.removeOnlineUser(target);
                    } else if (content.contains("left")) {
                        String target = content.substring(0, content.indexOf(" "));
                    }
                }
            } else {
                controller.addMessage(message);
            }
        });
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
                Platform.runLater(() -> controller.showError("Connection Lost", "Disconnected from server"));
                disconnect();
                break;
            } catch (ClassNotFoundException e) {
                System.out.println("Unknown object received: " + e.getMessage());
                break;
            }
        }
    }

    void disconnect() {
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
        Platform.runLater(() -> {
            controller.usernameLabel.setText("Disconnected");
            controller.clearMessages();
            controller.updateLoginState(false);
        });
    }

    public void login(String username, String password) throws IOException {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername(username);
        loginRequest.setPasswordHash(HashUtil.sha256(password));
        out.writeObject(loginRequest);
    }

    public void signup(String username, String password) throws IOException {
        SignupRequest signupRequest = new SignupRequest();
        signupRequest.setUsername(username);
        signupRequest.setPasswordHash(HashUtil.sha256(password));
        out.writeObject(signupRequest);
    }

    public void send(String content) throws IOException {
        if (user == null) throw new IOException("Not logged in");
        Message msg = new Message(user.getUsername(), content);
        out.writeObject(msg);
    }

    public void send(String content, FileAttachment fileAttachment) throws IOException {
        if (user == null) throw new IOException("Not logged in");
        Message msg = new Message(user.getUsername(), content, fileAttachment);
        out.writeObject(msg);
    }

    public void send(Request request) throws IOException {
        out.writeObject(request);
    }

    public void quit() throws IOException {
        QuitRequest quitRequest = new QuitRequest();
        quitRequest.setUsername(user != null ? user.getUsername() : "");
        out.writeObject(quitRequest);
    }

    public void launchFX(String[] args) {
        launch(args);
    }
}
