package server;

import common.Message;
import common.Protocol;
import common.User;
import common.UserListUtil;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class Server {
    private static final int PORT = 8888;
    private ServerSocket serverSocket;
    private ExecutorService threadPool = Executors.newCachedThreadPool();
    // 在线用户列表：key=用户ID，value=客户端处理线程
    private Map<String, ClientHandler> onlineClients = new ConcurrentHashMap<>();

    public Server() {
        try {
            serverSocket = new ServerSocket(PORT);
            System.out.println("✅ 服务器已启动，端口：" + PORT);
        } catch (IOException e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    public void start() {
        while (true) {
            try {
                Socket socket = serverSocket.accept();
                System.out.println("🔗 新客户端连接：" + socket.getInetAddress());
                ClientHandler handler = new ClientHandler(socket);
                threadPool.execute(handler);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // 客户端处理器（线程）
    class ClientHandler implements Runnable {
        private Socket socket;
        private ObjectInputStream ois;
        private ObjectOutputStream oos;
        private User user;

        public ClientHandler(Socket socket) {
            this.socket = socket;
            try {
                oos = new ObjectOutputStream(socket.getOutputStream());
                ois = new ObjectInputStream(socket.getInputStream());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void run() {
            try {
                // 1. 读取登录消息
                Message loginMsg = (Message) ois.readObject();
                if (loginMsg.getType() != Protocol.LOGIN) {
                    socket.close();
                    return;
                }
                user = loginMsg.getUser();
                user.setIp(socket.getInetAddress().getHostAddress());
                user.setPort(socket.getPort());
                onlineClients.put(user.getId(), this);
                System.out.println("👤 用户 " + user.getName() + " 上线，当前在线人数：" + onlineClients.size());

                // 2. 广播新用户列表给所有在线客户端
                broadcastUserList();

                // 3. 循环接收消息
                while (true) {
                    Message msg = (Message) ois.readObject();
                    processMessage(msg);
                }
            } catch (IOException | ClassNotFoundException e) {
                // 客户端断开连接
                if (user != null) {
                    onlineClients.remove(user.getId());
                    System.out.println("👋 用户 " + user.getName() + " 下线，当前在线人数：" + onlineClients.size());
                    broadcastUserList();
                }
            } finally {
                try { socket.close(); } catch (IOException e) {}
            }
        }

        private void processMessage(Message msg) throws IOException {
            int type = msg.getType();
            String sender = msg.getSender();
            String receiver = msg.getReceiver();
            String content = msg.getContent();

            switch (type) {
                case Protocol.CHAT: // 群聊
                    broadcast(sender + "：" + content);
                    break;
                case Protocol.PRIVATE_CHAT: // 单聊
                    ClientHandler target = onlineClients.get(receiver);
                    if (target != null) {
                        target.sendMessage(sender + "（私聊）：" + content);
                    } else {
                        sendMessage("系统提示：用户 " + receiver + " 不在线");
                    }
                    break;
                case Protocol.LOGOUT:
                    socket.close();
                    break;
                default:
                    break;
            }
        }

        private void sendMessage(String text) throws IOException {
            oos.writeObject(new Message(Protocol.CHAT, "系统", user.getId(), text));
            oos.flush();
        }

        private void broadcast(String text) {
            for (ClientHandler handler : onlineClients.values()) {
                try {
                    handler.oos.writeObject(new Message(Protocol.CHAT, "系统", "", text));
                    handler.oos.flush();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        // 广播在线用户列表（使用工具类序列化）
        private void broadcastUserList() {
            List<User> userList = new ArrayList<>();
            for (ClientHandler handler : onlineClients.values()) {
                userList.add(handler.user);
            }
            String content = UserListUtil.serialize(userList); // 使用工具类
            for (ClientHandler handler : onlineClients.values()) {
                try {
                    handler.oos.writeObject(new Message(Protocol.USER_LIST, "系统", handler.user.getId(), content));
                    handler.oos.flush();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public static void main(String[] args) {
        new Server().start();
    }
}