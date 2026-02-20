package com.example.wifidirectnfcunifiedapp;

import java.io.PrintWriter;
import java.net.Socket;

public class ClientThread extends Thread {

    String msg;

    public ClientThread(String m) {
        this.msg = m;
    }

    @Override
    public void run() {
        try {
            // Group Owner IP (Wi-Fi Direct default)
            Socket socket = new Socket("192.168.49.1", 8888);

            PrintWriter pw =
                    new PrintWriter(socket.getOutputStream(), true);

            pw.println(msg);

            pw.close();
            socket.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
