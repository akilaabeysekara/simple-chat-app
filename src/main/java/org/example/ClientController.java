package org.example;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

public class ClientController {

    @FXML
    private TextArea txtAreaClient;
    @FXML
    private TextField txtClientMessage;

    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;

    @FXML
    public void initialize() {
        new Thread(this::connectToServer).start();
    }

    private void connectToServer() {
        try {
            socket = new Socket("127.0.0.1", 8080);
            Platform.runLater(() -> txtAreaClient.appendText("Connected to server!\n"));

            in = new DataInputStream(socket.getInputStream());
            out = new DataOutputStream(socket.getOutputStream());

            listenForMessages();
        } catch (IOException e) {
            Platform.runLater(() -> txtAreaClient.appendText("Error: " + e.getMessage() + "\n"));
        }
    }

    private void listenForMessages() {
        new Thread(() -> {
            try {
                while (true) {
                    String msg = in.readUTF();
                    Platform.runLater(() -> txtAreaClient.appendText("Server: " + msg + "\n"));
                }
            } catch (IOException e) {
                Platform.runLater(() -> txtAreaClient.appendText("Server disconnected.\n"));
            }
        }).start();
    }

    @FXML
    private void onSend() {
        try {
            String msg = txtClientMessage.getText().trim();
            if (msg.isEmpty()) return;

            out.writeUTF(msg);
            out.flush();
            txtAreaClient.appendText("You: " + msg + "\n");
            txtClientMessage.clear();

        } catch (IOException e) {
            txtAreaClient.appendText("Error sending message.\n");
        }
    }
}
