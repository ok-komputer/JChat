package me.zzy2357.server;

import me.zzy2357.entity.User;
import me.zzy2357.entity.request.LoginRequest;
import me.zzy2357.entity.Message;
import me.zzy2357.entity.request.QuitRequest;
import me.zzy2357.entity.request.Request;
import me.zzy2357.entity.request.SignupRequest;
import me.zzy2357.entity.response.*;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;

public class Controller {
    private final ConnectionThread connectionThread;

    public Controller(ConnectionThread connectionThread) {
        this.connectionThread = connectionThread;
    }

    public LoginResponse loginControl(LoginRequest request) throws SQLException {
        LoginResponse response = new LoginResponse();

        User user = Jdbc.getInstance().getUser(request.getUsername());

        if (user == null) {
            response.setSuccess(false);
            response.setError("User not found");
        } else if (!user.passwordHash.equals(request.getPasswordHash())) {
            response.setSuccess(false);
            response.setError("Wrong password");
        } else {
            this.connectionThread.verified = true;
            response.setSuccess(true);
            response.setUser(user);
        }

        return response;
    }

    public SignupResponse signupControl(SignupRequest request) throws SQLException {
        SignupResponse response = new SignupResponse();

        if (Jdbc.getInstance().getUser(request.getUsername()) != null) {
            response.setSuccess(false);
            response.setError("Username already exists");
        } else {
            User user = new User(request.getUsername(), request.getPasswordHash());
            Jdbc.getInstance().createUser(user);
            this.connectionThread.verified = true;
            response.setSuccess(true);
            response.setUser(user);
        }

        return response;
    }

    public QuitResponse quitControl(QuitRequest request) {
        QuitResponse response = new QuitResponse();

        this.connectionThread.verified = false;
        this.connectionThread.interrupt();
        response.setSuccess(true);

        return response;
    }

    public Object handleInput(Object input) throws IOException, SQLException {
        if (input instanceof LoginRequest) {
            LoginResponse response = loginControl((LoginRequest) input);
            this.connectionThread.out.writeObject(response);
            if (response.isSuccess()) {
                sendHistoryMessages();
            }
            return null;
        } else if (input instanceof SignupRequest) {
            SignupResponse response = signupControl((SignupRequest) input);
            this.connectionThread.out.writeObject(response);
            if (response.isSuccess()) {
                sendHistoryMessages();
            }
            return null;
        } else if (input instanceof QuitRequest) {
            return quitControl((QuitRequest) input);
        } else if (input instanceof Message) {
            return handleMessage((Message) input);
        } else {
            return "Unknown input: " + input.toString();
        }
    }

    private void sendHistoryMessages() throws IOException, SQLException {
        ArrayList<Message> messages = Jdbc.getInstance().getLastMessages(50);
        for (Message message : messages) {
            this.connectionThread.out.writeObject(message);
        }
    }

    public MessageResponse handleMessage(Message message) throws IOException, SQLException {
        MessageResponse response = new MessageResponse();

        if (!this.connectionThread.verified) {
            response.setSuccess(false);
            response.setError("Not logged in");
            return response;
        }

        Server.getInstance().broadcast(message);

        response.setSuccess(true);
        return response;
    }
}
