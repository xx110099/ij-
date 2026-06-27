
package common;

import java.io.Serializable;

public class Message implements Serializable {
    private int type;
    private String sender;
    private String receiver;
    private String content;
    private User user;   // 用于登录时携带用户信息

    public Message(int type, String sender, String receiver, String content) {
        this.type = type;
        this.sender = sender;
        this.receiver = receiver;
        this.content = content;
    }

    public int getType() { return type; }
    public String getSender() { return sender; }
    public String getReceiver() { return receiver; }
    public String getContent() { return content; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}