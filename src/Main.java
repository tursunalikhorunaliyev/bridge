import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.*;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/live", exchange -> {
            exchange.getRequestHeaders().set("Content-Type", "audio/mpeg");
            exchange.getResponseHeaders().set("Transfer-Encoding", "chunked");
            exchange.getResponseHeaders().set("Connection", "keep-alive");
            exchange.sendResponseHeaders(200, 0);

            try (OutputStream os = exchange.getResponseBody();
                 MulticastSocket udpSocket = new MulticastSocket(4446)) {

                udpSocket.joinGroup(InetAddress.getByName("230.0.0.1"));
                udpSocket.setSoTimeout(5000); // 2. Add a timeout so it doesn't hang forever

                byte[] buffer = new byte[1024];
                while (true) {
                    try {
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                        udpSocket.receive(packet);
                        os.write(packet.getData(), 0, packet.getLength());
                        os.flush();
                    } catch (SocketTimeoutException e) {
                        System.out.println("Still waiting for UDP 'air'...");
                        // Send a tiny empty byte to keep the HTTP connection alive
                        os.write(new byte[0]);
                        os.flush();
                    }
                }
            } catch (Exception e) {
                System.out.println("Client left: " + e.getMessage());
            }
        });

        server.start();
        System.out.println("Browser radio ready at http://localhost:8080/live");
    }
}