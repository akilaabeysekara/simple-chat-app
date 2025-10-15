package org.example;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ServerController {

    @FXML
    private TextArea txtAreaServer;
    @FXML
    private TextField txtServerMessage;

    private ServerSocket serverSocket;
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;

    @FXML
    public void initialize() {
        new Thread(this::startServer).start();
    }

    private void startServer() {
        try {
            serverSocket = new ServerSocket(8080);
            Platform.runLater(() -> txtAreaServer.appendText("Server started. Waiting for client...\n"));
            socket = serverSocket.accept();
            Platform.runLater(() -> txtAreaServer.appendText("Client connected!\n"));

            in = new DataInputStream(socket.getInputStream());
            out = new DataOutputStream(socket.getOutputStream());

            listenForMessages();
        } catch (IOException e) {
            Platform.runLater(() -> txtAreaServer.appendText("Error: " + e.getMessage() + "\n"));
        }
    }

    private void listenForMessages() {
        new Thread(() -> {
            try {
                while (true) {
                    String msg = in.readUTF();
                    Platform.runLater(() -> txtAreaServer.appendText("Client: " + msg + "\n"));
                }
            } catch (IOException e) {
                Platform.runLater(() -> txtAreaServer.appendText("Client disconnected.\n"));
            }
        }).start();
    }

    @FXML
    private void onSend() {
        try {
            String msg = txtServerMessage.getText().trim();
            if (msg.isEmpty()) return;

            out.writeUTF(msg);
            out.flush();
            txtAreaServer.appendText("You: " + msg + "\n");
            txtServerMessage.clear();

        } catch (IOException e) {
            txtAreaServer.appendText("Error sending message.\n");
        }
    }
}
