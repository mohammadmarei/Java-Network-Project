
package com.example.networkpart2;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;

public class OpenFile {
    public static void main(String[] args) {
        // المسار إلى الملف الذي تم استلامه
        String receivedFilePath = "received_your_file_name_here";

        File file = new File(receivedFilePath);
        if (file.exists()) {
            try {
                // فتح الملف باستخدام التطبيق الافتراضي للنظام
                Desktop.getDesktop().open(file);
                System.out.println("✅ File opened successfully.");
            } catch (IOException e) {
                System.err.println("❌ Error opening the file: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            System.err.println("❌ File does not exist.");
        }
    }
}

