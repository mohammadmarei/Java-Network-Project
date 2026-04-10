package com.example.networkpart2;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ClientAccept extends Thread {
    private ServerSocket socket;
    private HashMap<String, Socket> clientsHash;

    public ClientAccept(ServerSocket socket, HashMap<String, Socket> clientsHash) {
        this.socket = socket;
        this.clientsHash = clientsHash;
    }

    @Override
    public void run() {
        while (true) {
            try {
                Socket clientSocket = socket.accept();
                String username = new DataInputStream(clientSocket.getInputStream()).readUTF();
                DataOutputStream dataOutOfClient = new DataOutputStream(clientSocket.getOutputStream());

                if (clientsHash.containsKey(username)) {
                    dataOutOfClient.writeUTF("founded");
                } else {
                    clientsHash.put(username, clientSocket);
                    addTextToArea(username, true);
                    dataOutOfClient.writeUTF("accept");

                    new ReadMessage(clientSocket, username).start();
                    new EndToEndList().start();
                }
            } catch (IOException ex) {
                Logger.getLogger(ClientAccept.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void addTextToArea(String username, boolean login) {
        System.out.println(username + (login ? " logged in" : " logged out"));
    }

    private class EndToEndList extends Thread {
        @Override
        public void run() {
            try {
                String s = "";
                Set<String> keys = clientsHash.keySet();
                for (String key : keys) {
                    String status = "active";
                    s += key + "," + clientsHash.get(key).getPort() + "," +
                            clientsHash.get(key).getInetAddress().getHostAddress() + "," + status + "&?";
                }

                for (String key : keys) {
                    try {
                        new DataOutputStream(clientsHash.get(key).getOutputStream())
                                .writeUTF("update user list:" + s);
                    } catch (IOException ex) {
                        clientsHash.remove(key);
                        addTextToArea(key, false);
                    }
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    private class ReadMessage extends Thread {
        private Socket socket;
        private String username;

        public ReadMessage(Socket socket, String username) {
            this.socket = socket;
            this.username = username;
        }

        @Override
        public void run() {
            try {
                DataInputStream inputStream = new DataInputStream(socket.getInputStream());

                while (!socket.isClosed()) {
                    try {
                        String message = inputStream.readUTF();
                        System.out.println("Received from " + username + ": " + message);

                        if (message.equals("logout")) {
                            clientsHash.remove(username);
                            addTextToArea(username, false);
                            break;
                        }

                    } catch (IOException e) {
                        System.out.println("Connection lost with: " + username);
                        clientsHash.remove(username);
                        addTextToArea(username, false);
                        break;
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}
