package com.example.demo1.network;

import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;

public class Client {

    private static final String SERVER_IP = "192.168.1.189";
    private static final int SERVER_PORT = 50000;
    private static final int TIMEOUT_MS = 10000;

    public static String request(String command, String jsonString) {
        try (Socket socket = new Socket(SERVER_IP, SERVER_PORT)) {
            socket.setSoTimeout(TIMEOUT_MS);
            PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            out.println(command);
            if (jsonString != null) out.println(jsonString);
            out.println();

            StringBuilder response = new StringBuilder();
            String line;
            try {
                while ((line = in.readLine()) != null) {
                    if (line.isEmpty()) break;
                    response.append(line).append("\n");
                }
            } catch (SocketTimeoutException e) {
                return "error: Client timeout";
            }

            String responseStr = response.toString().trim();
            if (responseStr.isEmpty()) {
                return "error: Empty response from server";
            }
            return responseStr;
        } catch (IOException e) {
            e.printStackTrace();
            return "error: " + e.getMessage();
        }
    }
}