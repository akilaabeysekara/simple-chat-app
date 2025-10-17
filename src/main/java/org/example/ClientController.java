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
import java.net.Socket;
import java.nio.file.Files;

public class ClientController {

    public TextField txtServerSelector;
    public ImageView clientImg;
    @FXML
    private TextArea txtAreaClient;
    @FXML
    private TextField txtClientMessage;

    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;
    private File selectedFile;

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
                    String header = in.readUTF();

                    if (header.startsWith("TEXT|")) {
                        String msg = header.substring(5);
                        Platform.runLater(() -> txtAreaClient.appendText("Server: " + msg + "\n"));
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
                            txtAreaClient.appendText("Received file: " + fileName + "\n");
                            Image image = new Image(receivedFile.toURI().toString());
                            clientImg.setImage(image);
                        });
                    }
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
            if (!msg.isEmpty()) {
                out.writeUTF("TEXT|" + msg);
                out.flush();
                txtAreaClient.appendText("You: " + msg + "\n");
                txtClientMessage.clear();
            }

            if (selectedFile != null && selectedFile.exists()) {
                sendFile(selectedFile);
                Image image = new Image(selectedFile.toURI().toString());
                clientImg.setImage(image);
                selectedFile = null;
                txtServerSelector.clear();
            }

        } catch (IOException e) {
            txtAreaClient.appendText("Error sending message.\n");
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
            txtAreaClient.appendText("Selected image: " + selectedFile.getName() + "\n");
        }
    }

    private void sendFile(File file) throws IOException {
        byte[] bufferCli = Files.readAllBytes(file.toPath());

        out.writeUTF("FILE|" + file.getName() + "|" + bufferCli.length);
        out.flush();

        out.write(bufferCli);
        out.flush();

        txtAreaClient.appendText("You sent image file: " + file.getName() + "\n");
    }
}