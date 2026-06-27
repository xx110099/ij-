package client;

import common.Message;
import common.Protocol;
import common.User;
import common.UserListUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.Socket;
import java.util.List;

public class Client extends JFrame {
    private static final String SERVER_IP = "127.0.0.1";
    private static final int SERVER_PORT = 8888;

    private Socket socket;
    private ObjectOutputStream oos;
    private ObjectInputStream ois;
    private User currentUser;

    // GUI组件
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendBtn;
    private JComboBox<String> userCombo;   // 在线用户下拉列表
    private JLabel onlineCountLabel;       // 新增：在线人数标签
    private JButton connectBtn;
    private JButton exitBtn;
    private JTextField idField;
    private JTextField nameField;

    public Client() {
        initGUI();
    }

    private void initGUI() {
        setTitle("即时通信客户端");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(550, 480);
        setLocationRelativeTo(null);

        // 顶部：登录面板
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("ID:"));
        idField = new JTextField(8);
        topPanel.add(idField);
        topPanel.add(new JLabel("姓名:"));
        nameField = new JTextField(8);
        topPanel.add(nameField);
        connectBtn = new JButton("登录");
        connectBtn.addActionListener(e -> connectToServer());
        topPanel.add(connectBtn);
        exitBtn = new JButton("退出");
        exitBtn.addActionListener(e -> logoutAndExit());
        topPanel.add(exitBtn);

        // 在线人数标签（新增，任务14）
        onlineCountLabel = new JLabel("在线人数：0");
        topPanel.add(onlineCountLabel);

        // 聊天显示区
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(chatArea);

        // 底部：输入和发送
        JPanel bottomPanel = new JPanel(new BorderLayout());
        inputField = new JTextField();
        sendBtn = new JButton("发送");
        sendBtn.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());
        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(sendBtn, BorderLayout.EAST);

        // 下拉列表（放在底部左侧）
        JPanel comboPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        comboPanel.add(new JLabel("发送给:"));
        userCombo = new JComboBox<>();
        userCombo.addItem("所有人(群聊)");
        comboPanel.add(userCombo);
        bottomPanel.add(comboPanel, BorderLayout.WEST);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        setVisible(true);
    }

    // 连接服务器并登录
    private void connectToServer() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        if (id.isEmpty() || name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入ID和姓名");
            return;
        }

        try {
            socket = new Socket(SERVER_IP, SERVER_PORT);
            oos = new ObjectOutputStream(socket.getOutputStream());
            ois = new ObjectInputStream(socket.getInputStream());

            currentUser = new User(id, name, "", 0);
            Message loginMsg = new Message(Protocol.LOGIN, id, "", "");
            loginMsg.setUser(currentUser);
            oos.writeObject(loginMsg);
            oos.flush();

            // 启动接收线程
            new Thread(new ReceiveHandler()).start();

            connectBtn.setEnabled(false);
            idField.setEnabled(false);
            nameField.setEnabled(false);
            chatArea.append("✅ 已连接到服务器，欢迎 " + name + "！\n");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "连接服务器失败：" + e.getMessage());
        }
    }

    // 发送消息
    private void sendMessage() {
        if (socket == null || socket.isClosed()) {
            JOptionPane.showMessageDialog(this, "未连接到服务器");
            return;
        }
        String content = inputField.getText().trim();
        if (content.isEmpty()) return;

        String receiver = (String) userCombo.getSelectedItem();
        int type = Protocol.CHAT;
        String targetId = "";
        if (!"所有人(群聊)".equals(receiver)) {
            int start = receiver.indexOf('(');
            int end = receiver.indexOf(')');
            if (start > 0 && end > start) {
                targetId = receiver.substring(start + 1, end);
                type = Protocol.PRIVATE_CHAT;
            }
        }
        try {
            Message msg = new Message(type, currentUser.getId(), targetId, content);
            oos.writeObject(msg);
            oos.flush();
            inputField.setText("");
        } catch (IOException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "发送失败");
        }
    }

    // 退出
    private void logoutAndExit() {
        if (socket != null && !socket.isClosed()) {
            try {
                Message logout = new Message(Protocol.LOGOUT, currentUser.getId(), "", "");
                oos.writeObject(logout);
                oos.flush();
                socket.close();
            } catch (IOException e) {}
        }
        System.exit(0);
    }

    // 接收消息线程
    class ReceiveHandler implements Runnable {
        @Override
        public void run() {
            try {
                while (true) {
                    Message msg = (Message) ois.readObject();
                    int type = msg.getType();
                    if (type == Protocol.USER_LIST) {
                        // 解析用户列表（使用工具类）
                        List<User> users = UserListUtil.parse(msg.getContent());
                        SwingUtilities.invokeLater(() -> updateUserCombo(users));
                    } else {
                        String sender = msg.getSender();
                        chatArea.append("[" + sender + "] " + msg.getContent() + "\n");
                    }
                }
            } catch (IOException | ClassNotFoundException e) {
                SwingUtilities.invokeLater(() -> {
                    chatArea.append("❌ 与服务器断开连接\n");
                    connectBtn.setEnabled(true);
                    idField.setEnabled(true);
                    nameField.setEnabled(true);
                    onlineCountLabel.setText("在线人数：0");
                });
            }
        }
    }

    // 更新下拉列表和在线人数
    private void updateUserCombo(List<User> users) {
        userCombo.removeAllItems();
        userCombo.addItem("所有人(群聊)");
        for (User u : users) {
            if (!u.getId().equals(currentUser.getId())) {
                userCombo.addItem(u.getName() + " (" + u.getId() + ")");
            }
        }
        // 更新在线人数（包含自己）
        onlineCountLabel.setText("在线人数：" + (users.size() + 1));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Client::new);
    }
}