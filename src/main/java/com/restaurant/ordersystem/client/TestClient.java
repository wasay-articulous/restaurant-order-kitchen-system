/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.client;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class TestClient {
    public static void main(String[] args) throws IOException {
        Socket socket = new Socket("localhost", 5000);
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        // Background thread: prints anything the server sends
        new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) System.out.println("SERVER: " + line);
            } catch (IOException e) {
                System.out.println("Disconnected");
            }
        }).start();

        // Main thread: whatever you type gets sent to the server
        System.out.println("Connected. Type messages:");
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) out.println(sc.nextLine());
    }
}
