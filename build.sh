#!/bin/bash
# ═══════════════════════════════════════════════════════
#  MultiChat Build Script (Linux/macOS)
# ═══════════════════════════════════════════════════════

set -e

echo ""
echo "╔═══════════════════════════════════════╗"
echo "║     MultiChat Build Tool v1.0         ║"
echo "╚═══════════════════════════════════════╝"
echo ""

echo "[1/3] Build tất cả module..."
mvn clean package -DskipTests

echo ""
echo "[2/3] Copy JAR files..."
mkdir -p dist

cp server-core/target/server-core-1.0.0-jar-with-dependencies.jar dist/multichat-server.jar
cp client-ui/target/client-ui-1.0.0-jar-with-dependencies.jar     dist/multichat-client.jar
cp admin-ui/target/admin-ui-1.0.0-jar-with-dependencies.jar       dist/multichat-admin.jar

echo ""
echo "[3/3] Tạo script chạy..."

cat > dist/run-server.sh << 'EOF'
#!/bin/bash
echo "Khởi động MultiChat Server..."
java -jar multichat-server.jar
EOF
chmod +x dist/run-server.sh

cat > dist/run-client.sh << 'EOF'
#!/bin/bash
java -jar multichat-client.jar
EOF
chmod +x dist/run-client.sh

cat > dist/run-admin.sh << 'EOF'
#!/bin/bash
java -jar multichat-admin.jar
EOF
chmod +x dist/run-admin.sh

echo ""
echo "✅ Build thành công! Các file JAR nằm trong thư mục: dist/"
echo ""
echo "   multichat-server.jar  - Core Server (chạy trên cloud)"
echo "   multichat-client.jar  - Client UI   (người dùng)"
echo "   multichat-admin.jar   - Admin UI    (quản trị)"
echo ""
ls -lh dist/*.jar
