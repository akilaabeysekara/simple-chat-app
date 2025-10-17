package org.example;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;

public class ServerController {

    public TextField txtServerSelector;
    public ImageView serverImg;
    @FXML
    private TextArea txtAreaServer;
    @FXML
    private TextField txtServerMessage;

    private ServerSocket serverSocket;
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;

    private File selectedFile; // store selected file for sending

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
                    String header = in.readUTF();

                    if (header.startsWith("TEXT|")) {
                        String msg = header.substring(5);
                        Platform.runLater(() -> txtAreaServer.appendText("Client: " + msg + "\n"));
                    } else if (header.startsWith("FILE|")) {
                        String[] parts = header.split("\\|");
                        String fileName = parts[1];
                        int size = Integer.parseInt(parts[2]);

                        byte[] data = new byte[size];
                        in.readFully(data);

                        File folder = new File("received_files");
                        if (!folder.exists()) folder.mkdir();

                        File receivedFile = new File(folder, fileName);
                        FileOutputStream fos = new FileOutputStream(receivedFile);
                        fos.write(data);
                        fos.close();

                        Platform.runLater(() -> {
                            txtAreaServer.appendText("Received file: " + fileName + "\n");
                            Image image = new Image(receivedFile.toURI().toString());
                            serverImg.setImage(image);
                        });
                    }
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
            if (!msg.isEmpty()) {
                //  Normal message sending
                out.writeUTF("TEXT|" + msg);
                out.flush();
                txtAreaServer.appendText("You: " + msg + "\n");
                txtServerMessage.clear();
            }

            //  If an image was selected previously, send it
            if (selectedFile != null && selectedFile.exists()) {
                sendFile(selectedFile);
                Image image = new Image(selectedFile.toURI().toString());
                serverImg.setImage(image);
                selectedFile = null;
                txtServerSelector.clear();
            }

        } catch (IOException e) {
            txtAreaServer.appendText("Error sending message.\n");
        }
    }

    public void onSelect(ActionEvent actionEvent) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Image File");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        selectedFile = fileChooser.showOpenDialog(txtServerSelector.getScene().getWindow());

        if (selectedFile != null) {
            txtServerSelector.setText(selectedFile.getAbsolutePath());
            txtAreaServer.appendText("Selected image: " + selectedFile.getName() + "\n");
        }
    }

    private void sendFile(File file) throws IOException {
        byte[] buffer = Files.readAllBytes(file.toPath());

        //  Inform the client that a file is coming
        out.writeUTF("FILE|" + file.getName() + "|" + buffer.length);
        out.flush();

        //  Send file content
        out.write(buffer);
        out.flush();

        txtAreaServer.appendText("You sent image file: " + file.getName() + "\n");
    }
}