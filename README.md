# 💬 MultiChat System

Hệ thống chat nhiều người dùng xây dựng bằng **Java Core + Socket Programming**.  
Không dùng framework, không dùng database – chỉ TCP Socket thuần.

---

## 🏗 Kiến trúc

```
                        ┌─────────────────────┐
                        │    Core Server       │  ← chạy trên cloud/VPS
                        │  (TCP Socket :5000)  │
                        └──────┬──────┬────────┘
                               │      │
               ┌───────────────┘      └──────────────┐
               ▼                                      ▼
     ┌─────────────────┐                  ┌──────────────────┐
     │   Client UI     │                  │   Admin UI       │
     │  (Java Swing)   │                  │  (Java Swing)    │
     │  người dùng chat│                  │  quản trị viên   │
     └─────────────────┘                  └──────────────────┘
```

**Giao tiếp:** `ObjectOutputStream / ObjectInputStream` (Java Serialization over TCP)

---

## 📁 Cấu trúc project

```
multichat/
├── pom.xml                    ← Parent Maven POM
├── build.bat / build.sh       ← Script build nhanh
│
├── common/                    ← Shared: Message, DTO, Enum
│   └── src/main/java/com/multichat/common/
│       ├── Message.java       ← Đơn vị giao tiếp duy nhất
│       ├── MessageType.java   ← Tất cả loại message
│       ├── UserRole.java      ← USER / ADMIN
│       ├── RoomInfo.java      ← DTO thông tin phòng
│       ├── AdminUpdateData.java ← DTO cập nhật realtime cho admin
│       └── FileData.java      ← DTO gửi file/ảnh
│
├── server-core/               ← TCP Socket Server
│   └── src/main/java/com/multichat/server/
│       ├── Server.java        ← Entry point, accept connections
│       ├── ClientHandler.java ← Xử lý từng client (1 thread/client)
│       ├── ChatRoom.java      ← Một phòng chat
│       └── RoomManager.java   ← Quản lý tất cả phòng
│
├── client-ui/                 ← Java Swing Client
│   └── src/main/java/com/multichat/client/
│       ├── ClientApp.java     ← Entry point
│       ├── ChatClient.java    ← Tầng mạng (thread riêng)
│       ├── LoginFrame.java    ← Màn hình đăng nhập
│       ├── ChatFrame.java     ← Màn hình chat chính
│       └── MessageBubble.java ← Component hiển thị 1 tin nhắn
│
├── admin-ui/                  ← Java Swing Admin Dashboard
│   └── src/main/java/com/multichat/admin/
│       ├── AdminApp.java      ← Entry point
│       ├── AdminClient.java   ← Tầng mạng
│       ├── AdminLoginFrame.java ← Màn hình đăng nhập Admin
│       └── AdminDashboard.java  ← Dashboard realtime
│
└── docker/
    ├── Dockerfile             ← Build & run server trong container
    └── docker-compose.yml
```

---

## ⚡ Chạy nhanh (Development)

### Yêu cầu
- Java JDK 11+
- Apache Maven 3.6+

### Bước 1: Build
```bash
# Windows
build.bat

# Linux/macOS
chmod +x build.sh && ./build.sh
```

### Bước 2: Chạy Server
```bash
cd dist
java -jar multichat-server.jar
```

### Bước 3: Chạy Client (mỗi máy 1 cửa sổ)
```bash
java -jar multichat-client.jar
```

### Bước 4: Chạy Admin UI
```bash
java -jar multichat-admin.jar
```

---

## 🐳 Docker (Deploy Server)

### Build image
```bash
cd multichat/
docker build -f docker/Dockerfile -t multichat-server:1.0.0 .
```

### Chạy container
```bash
docker run -d \
  --name multichat-server \
  -p 5000:5000 \
  --restart unless-stopped \
  multichat-server:1.0.0
```

### Hoặc dùng Docker Compose
```bash
cd docker/
docker-compose up -d
```

### Xem log
```bash
docker logs -f multichat-server
```

---

## ☁️ Deploy lên Google Cloud Platform (GCP)

### 1. Tạo VM Instance trên GCP

```bash
# Tạo VM e2-micro (miễn phí tier)
gcloud compute instances create multichat-server \
  --machine-type=e2-micro \
  --zone=asia-southeast1-b \
  --image-family=debian-11 \
  --image-project=debian-cloud \
  --tags=multichat-server
```

### 2. Mở firewall port 5000

```bash
gcloud compute firewall-rules create allow-multichat \
  --allow=tcp:5000 \
  --target-tags=multichat-server \
  --description="MultiChat Server port"
```

### 3. SSH vào VM và cài Docker

```bash
gcloud compute ssh multichat-server --zone=asia-southeast1-b

# Trên VM:
sudo apt update && sudo apt install -y docker.io
sudo systemctl enable docker && sudo systemctl start docker
```

### 4. Copy JAR lên VM và chạy

**Cách 1: Dùng JAR trực tiếp**
```bash
# Upload JAR
gcloud compute scp dist/multichat-server.jar multichat-server:~/ --zone=asia-southeast1-b

# Trên VM - cài Java và chạy
sudo apt install -y default-jre
nohup java -jar ~/multichat-server.jar > server.log 2>&1 &
```

**Cách 2: Docker (khuyến nghị)**
```bash
# Copy toàn bộ project lên VM
gcloud compute scp --recurse . multichat-server:~/multichat --zone=asia-southeast1-b

# SSH vào VM
gcloud compute ssh multichat-server --zone=asia-southeast1-b

# Build và chạy
cd ~/multichat
sudo docker build -f docker/Dockerfile -t multichat-server:1.0.0 .
sudo docker run -d --name multichat-server -p 5000:5000 --restart unless-stopped multichat-server:1.0.0
```

### 5. Lấy IP public và kết nối

```bash
gcloud compute instances describe multichat-server \
  --zone=asia-southeast1-b \
  --format='get(networkInterfaces[0].accessConfigs[0].natIP)'
```

→ Dùng IP này trong Client/Admin UI để kết nối.

---

## 📦 Build .exe bằng Launch4j (Windows)

1. Tải [Launch4j](http://launch4j.sourceforge.net/)
2. Mở Launch4j GUI
3. Cấu hình:
   - **Output file**: `multichat-client.exe`
   - **Jar**: chọn `dist/multichat-client.jar`
   - **Min JRE version**: `11`
   - **Icon**: chọn file `.ico` (tùy chọn)
4. Click **Build wrapper**

---

## 🔌 Giao thức Message

Tất cả giao tiếp đều qua class `Message`:

```
Message {
  messageId : String   // UUID duy nhất
  type      : MessageType
  sender    : String   // username người gửi
  role      : UserRole // USER hoặc ADMIN
  roomId    : String   // phòng liên quan
  data      : Object   // payload (xem bảng dưới)
  timestamp : long
}
```

| MessageType | Chiều | data |
|---|---|---|
| `LOGIN` | Client→Server | String (username) |
| `LOGIN_SUCCESS` | Server→Client | `List<RoomInfo>` |
| `LOGIN_ERROR` | Server→Client | String (lỗi) |
| `CHAT` | Client↔Server↔Client | String (nội dung) |
| `RECALL_MESSAGE` | Client→Server | String (messageId) |
| `MESSAGE_RECALLED` | Server→Client | String (messageId) |
| `CREATE_ROOM` | Client→Server | String (tên phòng) |
| `JOIN_ROOM` | Client→Server | null (roomId trong field) |
| `ROOM_JOINED` | Server→Client | `RoomInfo` |
| `ROOM_LIST_UPDATE` | Server→All | `List<RoomInfo>` |
| `SEND_FILE` | Client↔Server↔Client | `FileData` |
| `KICK_USER` | Admin→Server | String (username) |
| `DELETE_ROOM` | Admin→Server | null (roomId trong field) |
| `ADMIN_UPDATE` | Server→Admin | `AdminUpdateData` |

---

## ✅ Checklist tính năng

### Client UI
- [x] Đăng nhập với username
- [x] Xem danh sách phòng
- [x] Tạo phòng mới
- [x] Vào / Rời phòng
- [x] Chat realtime
- [x] Thu hồi tin nhắn
- [x] Xóa tin nhắn local
- [x] Gửi file / ảnh (tối đa 5MB)
- [x] Hiển thị ảnh inline
- [x] Message bubble (trái/phải)

### Admin UI
- [x] Đăng nhập với quyền ADMIN
- [x] Dashboard realtime (không cần refresh)
- [x] Xem tất cả phòng + số thành viên
- [x] Xem user trong từng phòng
- [x] Tạo phòng
- [x] Xóa phòng
- [x] Kick user khỏi phòng
- [x] Kick user khỏi hệ thống
- [x] Activity log

### Server
- [x] Multi-client (thread pool 200)
- [x] Multi-room
- [x] Broadcast trong phòng
- [x] Broadcast admin update realtime
- [x] Broadcast room list update

---

## 🧵 Thread Model

```
Server Main Thread
 └── accept() loop
      ├── ClientHandler Thread #1   (User A)
      ├── ClientHandler Thread #2   (User B)
      ├── ClientHandler Thread #3   (Admin)
      └── ...

Client UI
 ├── EDT (Event Dispatch Thread) – Swing UI
 └── client-listener Thread – nhận message từ server
      └── → SwingUtilities.invokeLater() → cập nhật UI
```

---

## 🛠 Troubleshooting

**Lỗi "Connection refused"**
- Kiểm tra server đã chạy chưa
- Kiểm tra IP và port đúng chưa
- Kiểm tra firewall cho phép port 5000

**Lỗi "Username already taken"**
- Chọn tên khác (không cho phép trùng tên)

**File quá lớn**
- Giới hạn 5MB. File lớn hơn cần chia nhỏ.

**Admin không nhận được update**
- Đảm bảo đăng nhập với role ADMIN (dùng Admin UI, không phải Client UI)
