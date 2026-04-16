package com.multichat.common;

/**
 * Payload của message SEND_FILE.
 *
 * Khác với phiên bản TCP (dùng byte[]):
 * Phiên bản WebSocket dùng Base64 String để có thể truyền qua JSON text frame.
 *
 * Sender:
 *   byte[] bytes = Files.readAllBytes(file.toPath());
 *   String b64   = Base64.getEncoder().encodeToString(bytes);
 *   FileData fd  = new FileData(name, b64, "IMAGE");
 *
 * Receiver:
 *   byte[] bytes = Base64.getDecoder().decode(fileData.getBase64Data());
 */
public class FileData {

    private String fileName;
    private String base64Data; // nội dung file mã hóa Base64
    private String fileType;   // "IMAGE" hoặc "FILE"

    public FileData() {}

    public FileData(String fileName, String base64Data, String fileType) {
        this.fileName   = fileName;
        this.base64Data = base64Data;
        this.fileType   = fileType;
    }

    public String getFileName()   { return fileName; }
    public String getBase64Data() { return base64Data; }
    public String getFileType()   { return fileType; }

    public boolean isImage() {
        return "IMAGE".equalsIgnoreCase(fileType);
    }

    /** Kích thước file ước tính (KB) từ base64 string */
    public long getSizeKB() {
        if (base64Data == null) return 0;
        return (long) (base64Data.length() * 0.75 / 1024);
    }
}
