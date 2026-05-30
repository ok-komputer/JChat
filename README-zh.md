# JChat — 联邦式 Java 聊天系统

基于 Java 21 + JavaFX 21 + SQLite 的轻量级联邦式聊天应用。

## 功能特性

| 类别 | 功能 |
|------|------|
| 🔒 安全 | SHA-256 + 随机盐值密码哈希、防冒充保护、权限提升防护 |
| 💬 聊天 | 公共广播、私聊 (`/msg`)、@提及、频道/房间 |
| 👑 管理 | `/kick` `/ban` `/mute` `/role` 命令，USER→MODERATOR→ADMIN 三级权限 |
| 🤖 Bot | 基于 Token 的 Bot 认证，可编程收发消息 |
| 📎 文件 | 发送图片（内联预览）和文件，10MB 限制 |
| 🌐 联邦 | 服务器对等互联——跨服用户可在统一频道中聊天 |
| 🎨 体验 | 消息时间戳、自动滚动、错误弹窗、@自动补全、在线状态 |

## 快速开始

### 环境要求
- **Java 21+** (JDK)
- **Maven** 3.8+

### 构建
```bash
mvn compile
```

### 启动服务器
```bash
mvn javafx:run -Djavafx.run.args="server"
```
监听端口 `8080`。首次启动自动创建数据库文件 `data.db`。

### 启动客户端
```bash
mvn javafx:run
```
打开 JavaFX 聊天窗口。通过菜单 **连接 → 连接** 输入 `localhost` 和 `8080` 加入服务器。

### 默认管理员
首次启动时自动创建，**请立即修改密码**：

| 字段 | 值 |
|------|-----|
| 用户名 | `admin` |
| 密码 | `admin` |

## 命令参考

所有命令在聊天输入框中直接输入。

### 基础通信
| 命令 | 说明 | 示例 |
|------|------|------|
| `/help` | 显示所有可用命令 | `/help` |
| `/private 用户 消息` | 发送私聊 | `/private alice 你好` |
| `/msg 用户 消息` | 同 `/private` | `/msg bob hi` |
| `@用户名` | 提及用户（对方消息高亮） | `@张三 收到请回复` |

### 频道管理
| 命令 | 说明 | 示例 |
|------|------|------|
| `/create #名称` | 创建频道 | `/create #综合讨论` |
| `/join #名称` | 加入频道 | `/join #综合讨论` |
| `/leave #名称` | 离开频道 | `/leave #综合讨论` |
| `/channel #名称 消息` | 频道内发消息 | `/channel #综合讨论 大家好` |

### 管理员命令（需 MODERATOR 及以上）
| 命令 | 说明 | 示例 |
|------|------|------|
| `/kick 用户名` | 踢出用户 | `/kick troll` |
| `/ban 用户名` | 永久封禁 | `/ban spammer` |
| `/unban 用户名` | 解封 | `/unban spammer` |
| `/mute 用户名 [分钟]` | 禁言（默认10分钟） | `/mute noisy 30` |
| `/unmute 用户名` | 解除禁言 | `/unmute noisy` |
| `/role 用户名 USER\|MODERATOR\|ADMIN` | 设置角色（仅 ADMIN） | `/role alice ADMIN` |

### Bot 管理
| 命令 | 说明 | 示例 |
|------|------|------|
| `/bot create 名称` | 创建 Bot（返回 API Token） | `/bot create 小助手` |
| `/bot list` | 列出自己的 Bot | `/bot list` |
| `/bot delete 名称` | 删除 Bot | `/bot delete 小助手` |

### 联邦互联
| 命令 | 说明 | 示例 |
|------|------|------|
| `/federate 主机 端口` | 连接到对等服务器 | `/federate 192.168.1.100 9090` |
| `/peers` | 查看已连接的对等服务器 | `/peers` |

## 联邦架构

JChat 支持类似 Mastodon 的联邦式架构——连接多个 JChat 服务器，让不同服务器的用户在同一频道中交流。

```
┌─────────────────┐          ┌─────────────────┐
│  Server A :8080  │←—联邦——→│  Server B :9090  │
│  alice, bob      │          │  carol, dave     │
│  #general        │          │  #general        │
└─────────────────┘          └─────────────────┘
```

### 联邦规则
- 消息双向转发：A 的用户发消息 → A 转发给 B → B 广播给 B 的用户
- 防循环：收到的联邦消息不再次转发给其他对等服务器
- 远程用户标识为 `用户名@主机:端口`
- 同名频道自动同步

### 建立联邦
在服务器 A 上执行：
```
/federate 192.168.1.100 9090
```
服务器 A 将连接到服务器 B，建立双向通信。

## Bot API

详见 [BOT_API.md](BOT_API.md)（英文），Bot 可通过 TCP Socket + Java 对象序列化接入。

## 项目结构

```
src/main/java/me/zzy2357/
├── Main.java                    # 入口（server/client）
├── client/
│   ├── Client.java              # JavaFX 应用 + 网络通信
│   └── Controller.java          # FXML 控制器 + UI 逻辑
├── server/
│   ├── Server.java              # 主服务器（连接池、广播、频道、联邦）
│   ├── Controller.java          # 请求路由、命令处理、消息路由
│   ├── ConnectionThread.java    # 每连接线程 + 清理
│   ├── PeerConnection.java      # 服务器对等连接
│   └── Jdbc.java                # SQLite 持久化
├── entity/
│   ├── User.java                # 用户（含角色）
│   ├── Message.java             # 消息（含文件附件、接收者）
│   ├── Channel.java             # 频道
│   ├── FileAttachment.java      # 文件附件
│   ├── request/                 # 请求实体
│   └── response/                # 响应实体
└── util/
    └── HashUtil.java            # SHA-256 工具
```

## 技术栈

- **Java 21** — 语言
- **JavaFX 21** — 桌面 UI
- **SQLite** (sqlite-jdbc 3.50+) — 数据持久化
- **Maven** — 构建管理
- **ServerSocket + Object Serialization** — 网络协议

## 打包部署

```bash
mvn package
java -jar target/JChat-1.0-SNAPSHOT.jar server   # 运行服务器
java -jar target/JChat-1.0-SNAPSHOT.jar           # 运行客户端
```

## 许可证

MIT

## 链接

- **源代码**: https://github.com/ok-komputer/JChat
- **作者**: ok-komputer
