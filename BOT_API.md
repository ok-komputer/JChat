# JChat Bot API 文档

JChat 提供基于 Socket + Java Object Serialization 的 Bot 接入接口。

## 1. 创建 Bot

在 JChat 客户端登录后，使用命令创建 Bot：

```
/bot create mybot
```

服务器返回：

```
Bot created! Token (save this): 550e8400-e29b-41d4-a716-446655440000
```

> ⚠️ Token 仅显示一次，请妥善保存。

## 2. 连接协议

Bot 通过原生 TCP Socket 连接服务器，使用 Java Object Serialization 协议。

### 连接流程

```
Bot Client                    JChat Server
    |                              |
    |--- TCP Connect (port 8080) ->|
    |                              |
    |--- BotAuthRequest ---------> |
    |    { botName, apiToken }     |
    |                              |
    |<-- BotAuthResponse --------- |
    |    { success, error }        |
    |                              |
    |<-- Message objects... ------ |  (历史消息)
    |--- Message objects... -----> |  (发送消息)
    |<-- Message objects... ------ |  (接收消息)
    |                              |
```

### 步骤 1: 建立 Socket 连接

```java
Socket socket = new Socket("localhost", 8080);
ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
```

### 步骤 2: 发送 BotAuthRequest

```java
BotAuthRequest auth = new BotAuthRequest();
auth.setBotName("mybot");
auth.setApiToken("550e8400-e29b-41d4-a716-446655440000");
out.writeObject(auth);
```

### 步骤 3: 读取 BotAuthResponse

```java
BotAuthResponse response = (BotAuthResponse) in.readObject();
if (response.isSuccess()) {
    System.out.println("Bot connected as: " + response.getBotName());
} else {
    System.out.println("Auth failed: " + response.getError());
}
```

### 步骤 4: 消息循环

认证成功后，开始收发消息：

```java
// 接收消息线程
new Thread(() -> {
    while (true) {
        Object obj = in.readObject();
        if (obj instanceof Message msg) {
            System.out.println("[" + msg.getUsername() + "] " + msg.getContent());
        }
    }
}).start();

// 发送消息
Message msg = new Message("mybot", "Hello from bot!");
out.writeObject(msg);
```

## 3. 完整示例 (Java)

```java
import java.io.*;
import java.net.Socket;

public class ExampleBot {
    public static void main(String[] args) throws Exception {
        Socket socket = new Socket("localhost", 8080);
        ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
        ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

        // 认证
        BotAuthRequest auth = new BotAuthRequest();
        auth.setBotName("mybot");
        auth.setApiToken("YOUR_TOKEN_HERE");
        out.writeObject(auth);

        BotAuthResponse resp = (BotAuthResponse) in.readObject();
        if (!resp.isSuccess()) {
            System.out.println("Auth failed: " + resp.getError());
            return;
        }
        System.out.println("Connected!");

        // 收发消息
        new Thread(() -> {
            while (true) {
                try {
                    Object obj = in.readObject();
                    if (obj instanceof Message msg) {
                        System.out.println("[" + msg.getUsername() + "] " + msg.getContent());
                    }
                } catch (Exception e) { break; }
            }
        }).start();

        // 自动回复: 收到消息时回复 "pong"
        // 发送消息
        Message hello = new Message("mybot", "Hello everyone! I'm alive.");
        out.writeObject(hello);
    }
}
```

## 4. 消息格式

### 发送消息

```java
Message msg = new Message(botName, content);
msg.setContent("Hello world!");
out.writeObject(msg);
```

### 发送文件/图片

```java
byte[] imageBytes = Files.readAllBytes(Path.of("photo.png"));
FileAttachment attachment = new FileAttachment("photo.png", "image/png", imageBytes);
Message msg = new Message(botName, "Check out this photo", attachment);
out.writeObject(msg);
```

### 接收消息

接收到的 `Message` 对象包含：

| 字段 | 类型 | 说明 |
|------|------|------|
| `getUsername()` | String | 发送者用户名 |
| `getContent()` | String | 消息文本内容 |
| `getTime()` | LocalDateTime | 发送时间 |
| `hasFile()` | boolean | 是否包含文件 |
| `hasImage()` | boolean | 是否为图片 |
| `getFileAttachment()` | FileAttachment | 文件附件 (含 `getData()`, `getFileName()`) |
| `getRecipient()` | String | 私聊接收者 (私聊时非 null) |

## 5. Bot 管理

| 命令 | 说明 |
|------|------|
| `/bot create <name>` | 创建新 Bot，返回 Token |
| `/bot list` | 列出自己的所有 Bot |
| `/bot delete <name>` | 删除 Bot (撤销 Token) |

## 6. 限制说明

- 文件发送限制 10MB
- Bot 不能执行管理命令
- Bot 通过 Token 认证，不占用普通用户名额
- Token 暴露 = 完全控制权，请妥善保管

## 7. 实体类依赖

Bot 开发需要以下实体类（从 JChat 源码复制或引用 jar）：

```
me.zzy2357.entity.Message
me.zzy2357.entity.FileAttachment
me.zzy2357.entity.request.BotAuthRequest
me.zzy2357.entity.response.BotAuthResponse
```

所有实体类均实现 `java.io.Serializable`。
