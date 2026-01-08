package me.zzy2357;

import me.zzy2357.client.Client;
import me.zzy2357.server.Jdbc;
import me.zzy2357.server.Server;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;

//TIP 要<b>运行</b>代码，请按 <shortcut actionId="Run"/> 或
// 点击装订区域中的 <icon src="AllIcons.Actions.Execute"/> 图标。
public class Main {
    public static void main(String[] args) throws IOException, SQLException {
        if (args.length > 0 && Objects.equals(args[0], "server")) {
            new Server(8080);
            Server.getInstance().start();
        } else {
            Client client = new Client();
            client.setVisible(true);
        }
    }
}