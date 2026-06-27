package common;

import java.util.ArrayList;
import java.util.List;

public class UserListUtil {

    // 将用户列表序列化为字符串（格式：id,name,ip,port;id,name,ip,port;...）
    public static String serialize(List<User> users) {
        if (users == null || users.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (User u : users) {
            sb.append(u.getId()).append(",")
                    .append(u.getName()).append(",")
                    .append(u.getIp()).append(",")
                    .append(u.getPort()).append(";");
        }
        return sb.toString();
    }

    // 从字符串解析用户列表
    public static List<User> parse(String data) {
        List<User> list = new ArrayList<>();
        if (data == null || data.isEmpty()) return list;
        String[] users = data.split(";");
        for (String u : users) {
            if (u.isEmpty()) continue;
            String[] parts = u.split(",");
            if (parts.length >= 4) {
                User user = new User(parts[0], parts[1], parts[2], Integer.parseInt(parts[3]));
                list.add(user);
            }
        }
        return list;
    }
}