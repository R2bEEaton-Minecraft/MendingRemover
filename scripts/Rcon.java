import java.io.*;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/** Minimal RCON client: java Rcon.java <port> <password> <command...>  (prints the response). */
public class Rcon {
    static void send(OutputStream out, int id, int type, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ByteBuffer buf = ByteBuffer.allocate(14 + b.length).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(10 + b.length).putInt(id).putInt(type).put(b).put((byte) 0).put((byte) 0);
        out.write(buf.array());
        out.flush();
    }

    static String[] read(InputStream in) throws IOException {
        byte[] head = in.readNBytes(4);
        int len = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).getInt();
        byte[] data = in.readNBytes(len);
        ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int id = bb.getInt();
        bb.getInt();
        String body = new String(data, 8, len - 10, StandardCharsets.UTF_8);
        return new String[] {Integer.toString(id), body};
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(args[0]);
        try (Socket s = new Socket("127.0.0.1", port)) {
            s.setSoTimeout(20000);
            OutputStream out = s.getOutputStream();
            InputStream in = s.getInputStream();
            send(out, 1, 3, args[1]);
            if (read(in)[0].equals("-1")) {
                System.err.println("RCON auth failed");
                System.exit(2);
            }
            for (int i = 2; i < args.length; i++) {
                send(out, 10 + i, 2, args[i]);
                System.out.println(read(in)[1]);
            }
        }
    }
}
