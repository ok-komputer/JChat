package me.zzy2357;

import me.zzy2357.client.Client;
import me.zzy2357.server.Jdbc;
import me.zzy2357.server.Server;

import java.io.IOException;
import java.sql.SQLException;

public class Main {
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) throws IOException, SQLException {
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            printHelp();
            return;
        }

        String mode = args[0].toLowerCase();
        switch (mode) {
            case "server" -> {
                int port = args.length > 1 ? parsePort(args[1]) : DEFAULT_PORT;
                System.out.println("JChat Server starting on port " + port + "...");
                new Server(port);
                Server.getInstance().start();
            }
            case "client" -> {
                System.out.println("JChat Client starting...");
                new Client().launchFX(args);
            }
            default -> {
                System.out.println("Unknown mode: " + args[0]);
                printHelp();
            }
        }
    }

    private static int parsePort(String s) {
        try { int p = Integer.parseInt(s); if (p < 1 || p > 65535) throw new NumberFormatException(); return p; }
        catch (NumberFormatException e) { System.out.println("Invalid port: " + s + ". Using " + DEFAULT_PORT); return DEFAULT_PORT; }
    }

    private static void printHelp() {
        System.out.println("""
                JChat — Federated Chat Application
                
                Usage:
                  java -jar JChat.jar server [port]     Start chat server (default port 8080)
                  java -jar JChat.jar client             Start chat client (GUI)
                  java -jar JChat.jar help               Show this help

                Build from source:
                  mvn compile
                  mvn javafx:run -Djavafx.run.args="server"
                  mvn javafx:run

                Default admin: admin / admin

                Commands in chat:
                  /help, /msg, /create, /join, /leave, /channel,
                  /kick, /ban, /mute, /unmute, /role,
                  /bot create|delete|list, /federate, /peers

                Project: https://github.com/ok-komputer/JChat""");
    }
}