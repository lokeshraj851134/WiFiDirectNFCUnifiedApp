package com.example.wifidirectnfcunifiedapp;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;

public class ServerThread extends Thread {

    @Override
    public void run() {
        try {
            ServerSocket serverSocket = new ServerSocket(8888);
            Socket client = serverSocket.accept();

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(client.getInputStream())
            );

            String msg = br.readLine();
            System.out.println("Received: " + msg);

            br.close();
            client.close();
            serverSocket.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
