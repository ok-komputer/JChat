# JChat Bot API 文档

JChat 提供基于 Socket + Java 对象序列化的 Bot 接入接口。

## 1. 创建 Bot

登录 JChat 客户端后：

```
/bot create mybot
```

服务器返回：

```
Bot created! Token (save this): 550e8400-e29b-41d4-a716-446655440000
```

⚠️ Token 仅显示一次，请立即保存。

## 2. 连接流程

```
Bot 程序                      JChat 服务器
   |                              |
   |--- TCP 连接 (端口 8080) ---->|
   |                              |
   |--- BotAuthRequest --------> |
   |    { botName, apiToken }    |
   |                              |
   |<-- BotAuthResponse -------- |
   |    { success, error }       |
   |                              |
   |<-- Message 对象 (历史) ---- |
   |--- Message 对象 (发送) ---->|
   |<-- Message 对象 (接收) ----|
```

### 步骤 1：建立连接

```java
Socket socket = new Socket("localhost", 8080);
ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
```

⚠️ 必须先创建 `ObjectOutputStream`，再创建 `ObjectInputStream`。

### 步骤 2：认证

```java
BotAuthRequest auth = new BotAuthRequest();
auth.setBotName("mybot");
auth.setApiToken("你的Token");
out.writeObject(auth);
```

### 步骤 3：读取认证结果

```java
BotAuthResponse resp = (BotAuthResponse) in.readObject();
if (resp.isSuccess()) {
    System.out.println("已连接: " + resp.getBotName());
} else {
    System.out.println("认证失败: " + resp.getError());
}
```

### 步骤 4：消息收发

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
Message msg = new Message("mybot", "大家好！");
out.writeObject(msg);
```

## 3. 完整示例

```java
import java.io.*;
import java.net.Socket;

public class Bot {
    public static void main(String[] args) throws Exception {
        Socket socket = new Socket("localhost", 8080);
        ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
        ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

        BotAuthRequest auth = new BotAuthRequest();
        auth.setBotName("mybot");
        auth.setApiToken("你的Token");
        out.writeObject(auth);

        BotAuthResponse resp = (BotAuthResponse) in.readObject();
        if (!resp.isSuccess()) { System.out.println("失败"); return; }

        new Thread(() -> {
            while (true) {
                try {
                    Object obj = in.readObject();
                    if (obj instanceof Message msg)
                        System.out.println("[" + msg.getUsername() + "] " + msg.getContent());
                } catch (Exception e) { break; }
            }
        }).start();

        Message hello = new Message("mybot", "Bot 已上线！");
        out.writeObject(hello);
    }
}
```

## 4. 发送文件

```java
byte[] data = Files.readAllBytes(Path.of("photo.png"));
FileAttachment fa = new FileAttachment("photo.png", "image/png", data);
Message msg = new Message("mybot", "看这张图", fa);
out.writeObject(msg);
```

## 5. 发送命令

Bot 可以发送与普通用户相同的命令：

```java
// 私聊
out.writeObject(new Message("mybot", "/private alice 你好"));

// 频道消息
out.writeObject(new Message("mybot", "/channel #general 通知"));
```

## 6. 实体类参考

### Message
| 方法 | 说明 |
|------|------|
| `getUsername()` | 发送者用户名 |
| `getContent()` | 消息文本 |
| `getTime()` | 发送时间 |
| `hasFile()` | 是否含文件 |
| `hasImage()` | 是否为图片 |
| `getFileAttachment()` | 文件附件 |
| `getRecipient()` | 私聊接收者 |

### FileAttachment
| 方法 | 说明 |
|------|------|
| `getFileName()` | 文件名 |
| `getContentType()` | MIME 类型 |
| `getData()` | 文件字节数组 |
| `isImage()` | 是否为图片 |

## 7. Bot 管理

| 命令 | 说明 |
|------|------|
| `/bot create 名称` | 创建 Bot |
| `/bot list` | 列出自己的 Bot |
| `/bot delete 名称` | 删除 Bot |

## 8. 限制

- 文件最大 10MB
- Bot 不能执行管理命令（/kick, /ban 等）
- Token 泄露 = 完全控制权
- 需要实体类依赖（从 JChat 源码或 jar 获取）
