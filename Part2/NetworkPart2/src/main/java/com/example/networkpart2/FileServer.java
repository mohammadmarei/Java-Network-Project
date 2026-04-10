package com.example.networkpart2;

import java.awt.Desktop;
import java.io.*;
import java.net.*;

public class FileServer {
    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(5000)) {
            System.out.println("📡 Waiting for connection on port 5000...");

            // انتظار الاتصال من العميل
            Socket socket = serverSocket.accept();
            System.out.println("✅ Client connected: " + socket.getInetAddress());

            // إعداد الداتا إنبوت
            DataInputStream dataInputStream = new DataInputStream(socket.getInputStream());

            // استقبل اسم الملف وحجمه من العميل
            String fileName = dataInputStream.readUTF();
            long fileSize = dataInputStream.readLong();

            System.out.println("📥 Receiving file: " + fileName + " (" + fileSize + " bytes)");

            // احفظ الملف في مجلد التنزيلات أو مجلد مخصص
            String downloadDirectory = System.getProperty("user.home") + "/Downloads/";  // يمكن تغيير المسار هنا
            File file = new File(downloadDirectory + "received_" + fileName);

            // استلام البيانات وحفظ الملف
            try (FileOutputStream fileOutputStream = new FileOutputStream(file)) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while (fileSize > 0 && (bytesRead = dataInputStream.read(buffer, 0, (int)Math.min(buffer.length, fileSize))) != -1) {
                    fileOutputStream.write(buffer, 0, bytesRead);
                    fileSize -= bytesRead;
                }
            }

            dataInputStream.close();
            socket.close();

            // طباعة رسالة استلام الملف
            System.out.println("✅ File received successfully at: " + file.getAbsolutePath());

            // محاولة فتح الملف باستخدام التطبيق الافتراضي للنظام
            if (file.exists()) {
                try {
                    // محاولة فتح الملف باستخدام التطبيق الافتراضي للنظام
                    System.out.println("✅ Attempting to open file: " + file.getAbsolutePath());
                    Desktop.getDesktop().open(file);
                    System.out.println("✅ File opened successfully.");
                } catch (IOException e) {
                    System.err.println("❌ Error opening the file: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                System.err.println("❌ File does not exist at path: " + file.getAbsolutePath());
            }

        } catch (IOException e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
