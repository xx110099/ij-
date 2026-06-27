package common;

import java.io.Serializable;

public class User implements Serializable {
    private String id;
    private String name;
    private String ip;
    private int port;

    public User(String id, String name, String ip, int port) {
        this.id = id;
        this.name = name;
        this.ip = ip;
        this.port = port;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getIp() { return ip; }
    public int getPort() { return port; }
    public void setIp(String ip) { this.ip = ip; }
    public void setPort(int port) { this.port = port; }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}