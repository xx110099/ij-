
package common;

public class Protocol {
    public static final int LOGIN = 1;
    public static final int LOGOUT = 2;
    public static final int CHAT = 3;
    public static final int PRIVATE_CHAT = 4;
    public static final int USER_LIST = 5;

    public static final String SEPARATOR = "|";

    public static String buildMessage(int type, String sender, String receiver, String content) {
        return type + SEPARATOR + sender + SEPARATOR + receiver + SEPARATOR + content;
    }

    public static String[] parseMessage(String msg) {
        return msg.split("\\" + SEPARATOR, -1);
    }
}