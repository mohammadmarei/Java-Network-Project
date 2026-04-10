package com.example.networkpart2;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Server implements Initializable {
    @FXML private Label status;
    @FXML private ChoiceBox<String> interfaceBox;
    @FXML private ListView<String> onlineUsers;
    @FXML private TextFlow serverMessages;
    @FXML private TextField Port;

    private ServerSocket socket;
    private final HashMap<String, Socket> clientsHash = new HashMap<>();

    @FXML
    public void onStart() {
        try {
            int portNumber = Integer.parseInt(Port.getText());
            socket = new ServerSocket(portNumber);
            String serverAddress = InetAddress.getLocalHost().getHostAddress();
            addServerMessage("Start Listening at IP: " + serverAddress + ", Port: " + portNumber, Color.BLUE);
            new ClientAccept(socket).start();
            status.setText("Server is running at IP: " + serverAddress + ", Port: " + portNumber);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(null, "Please enter only numbers in the 'port number' field.");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "The port number is already in use or invalid.");
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        interfaceBox.getItems().addAll("WIFI", "Ethernet", "Loopback pseudo-Interface");
        interfaceBox.setValue("Loopback pseudo-Interface");
    }

    private class ClientAccept extends Thread {
        private final ServerSocket socket;

        public ClientAccept(ServerSocket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            while (!socket.isClosed()) {
                try {
                    Socket clientSocket = socket.accept();
                    DataInputStream dis = new DataInputStream(clientSocket.getInputStream());
                    String username = dis.readUTF();
                    DataOutputStream dataOut = new DataOutputStream(clientSocket.getOutputStream());

                    if (clientsHash.containsKey(username)) {
                        dataOut.writeUTF("founded");
                        clientSocket.close();
                    } else {
                        clientsHash.put(username, clientSocket);
                        addTextToArea(username, true);
                        dataOut.writeUTF("accept");
                        new ReadMessage(clientSocket, username).start();
                        new EndToEndList().start();
                    }
                } catch (IOException ex) {
                    Logger.getLogger(ClientAccept.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
        }
    }

    class ReadMessage extends Thread {
        private final Socket socket;
        private final String username;

        public ReadMessage(Socket socket, String username) {
            this.socket = socket;
            this.username = username;
        }

        @Override
        public void run() {
            try {
                DataInputStream dis = new DataInputStream(socket.getInputStream());

                while (true) {
                    String fileName = dis.readUTF();
                    long fileSize = dis.readLong();

                    // استلام وحفظ الملف
                    File receivedFile = new File("received_" + fileName);
                    try (FileOutputStream fos = new FileOutputStream(receivedFile)) {
                        byte[] buffer = new byte[4096];
                        int bytesRead;
                        long totalRead = 0;

                        while (totalRead < fileSize &&
                                (bytesRead = dis.read(buffer, 0, (int)Math.min(buffer.length, fileSize - totalRead))) != -1) {
                            fos.write(buffer, 0, bytesRead);
                            totalRead += bytesRead;
                        }
                    }

                    // إظهار رسالة أن الملف تم استلامه
                    Platform.runLater(() -> {
                        Text t = new Text("Received file: " + fileName + "\n");
                        t.setFill(Color.GREEN);
                        serverMessages.getChildren().add(t);

                        // محاولة فتح الملف بعد استلامه
                        try {
                            File fileToOpen = new File("received_" + fileName);
                            if (fileToOpen.exists()) {
                                Desktop.getDesktop().open(fileToOpen);
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    });
                }
            } catch (IOException e) {
                try {
                    if (!socket.isClosed()) {
                        clientsHash.remove(username);
                        addTextToArea(username, false);
                        new EndToEndList().start();
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }
    }

    private class EndToEndList extends Thread {
        @Override
        public void run() {
            try {
                StringBuilder userList = new StringBuilder();
                Set<String> usernames = clientsHash.keySet();

                Platform.runLater(() -> onlineUsers.getItems().clear());

                for (String username : usernames) {
                    Socket socket = clientsHash.get(username);
                    String status = getUserStatus(username);
                    userList.append(username).append(",")
                            .append(socket.getPort()).append(",")
                            .append(socket.getInetAddress().getHostAddress()).append(",")
                            .append(status).append("&?");

                    String userDisplay = socket.getInetAddress().getHostAddress() + "," + socket.getPort();
                    Platform.runLater(() -> onlineUsers.getItems().add(userDisplay));
                }

                for (String username : usernames) {
                    try {
                        new DataOutputStream(clientsHash.get(username).getOutputStream()).writeUTF("add to list" + userList);
                    } catch (IOException ex) {
                        clientsHash.remove(username);
                        addTextToArea(username, false);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        private String getUserStatus(String username) {
            String status = "active";
            try (BufferedReader reader = new BufferedReader(new FileReader("accounts.txt"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split(" ");
                    if (parts.length >= 5 && parts[0].equalsIgnoreCase(username)) {
                        status = parts[4];
                        break;
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
            return status;
        }
    }

    public void addTextToArea(String username, boolean login) {
        Platform.runLater(() -> {
            String s = username + (login ? " login\n" : " logout\n");
            Text text = new Text(s);
            text.setFill(login ? Color.RED : Color.BLUE);
            serverMessages.getChildren().add(text);
        });
    }

    private void addServerMessage(String message, Color color) {
        Platform.runLater(() -> {
            Text text = new Text(message + "\n");
            text.setFill(color);
            serverMessages.getChildren().add(text);
        });
    }

    public void onAddUser(ActionEvent actionEvent) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("SignUp.fxml"));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.setTitle("New Window");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
