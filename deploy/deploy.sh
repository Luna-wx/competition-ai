#!/usr/bin/env bash
# ============================================================
# 基于 Spring Boot 与 Spring AI 的学科竞赛管理服务系统
# 云服务器一键部署脚本（作者：wx）
# 用法：sudo bash deploy.sh <jar路径> [preview|mysql] [端口]
# 示例：sudo bash deploy.sh ./stutest06-0.0.1-SNAPSHOT.jar preview 8080
# 说明：自动创建低权限运行用户、配置 systemd 常驻服务并开机自启
# ============================================================
set -euo pipefail

JAR_SRC="${1:-}"
MODE="${2:-preview}"
PORT="${3:-8080}"
APP_DIR="/opt/competition"
APP_USER="competition"
SERVICE="competition-ai"

if [ -z "$JAR_SRC" ] || [ ! -f "$JAR_SRC" ]; then
  echo "用法: sudo bash deploy.sh <jar路径> [preview|mysql] [端口]"
  exit 1
fi
if [ "$(id -u)" != "0" ]; then
  echo "请使用 root 或 sudo 运行本脚本"
  exit 1
fi

# ---------- 1. 检查 JDK ----------
if ! command -v java >/dev/null 2>&1; then
  echo "未检测到 java，请先安装 JDK 17："
  echo "  Ubuntu/Debian : apt install -y openjdk-17-jre-headless"
  echo "  CentOS/RHEL   : yum install -y java-17-openjdk-headless"
  exit 1
fi
echo "[1/5] Java 版本: $(java -version 2>&1 | head -1)"

# ---------- 2. 运行用户与目录 ----------
id -u "$APP_USER" >/dev/null 2>&1 || useradd --system --no-create-home --shell /usr/sbin/nologin "$APP_USER"
mkdir -p "$APP_DIR/data" "$APP_DIR/uploads/materials"
cp -f "$JAR_SRC" "$APP_DIR/app.jar"

if [ ! -f "$APP_DIR/app.env" ]; then
  echo "[2/5] 生成环境配置 $APP_DIR/app.env"
  cat > "$APP_DIR/app.env" <<EOF
# 学科竞赛管理服务系统运行环境（作者：wx）
# preview：内嵌 H2 文件库，免装 MySQL（云演示用）；mysql：使用 application.yaml 的 MySQL 配置
SPRING_PROFILES_ACTIVE=$MODE
SERVER_PORT=$PORT
JAVA_OPTS=-Xms256m -Xmx512m -Dfile.encoding=UTF-8

# ---- 正式 MySQL 模式（MODE=mysql 时修改以下三项）----
SPRING_DATASOURCE_URL=jdbc:mysql://127.0.0.1:3306/competition_manager?createDatabaseIfNotExist=true&useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true&allowMultiQueries=true
SPRING_DATASOURCE_USERNAME=root
SPRING_DATASOURCE_PASSWORD=123456

# ---- Spring AI 密钥（真实密钥不写入仓库；在此填写后取消下一行注释，否则 AI 接口降级为本地规则模板）----
# DEEPSEEK_API_KEY=sk-xxxxxxxxxxxxxxxx
EOF
else
  echo "[2/5] 保留已有环境配置 $APP_DIR/app.env"
fi
chown -R "$APP_USER:$APP_USER" "$APP_DIR"

# ---------- 3. 写入 systemd 服务 ----------
echo "[3/5] 写入 systemd 服务 /etc/systemd/system/$SERVICE.service"
cat > "/etc/systemd/system/$SERVICE.service" <<EOF
[Unit]
Description=Competition Management Service (Spring Boot + Spring AI, author: wx)
After=network.target

[Service]
Type=simple
User=$APP_USER
WorkingDirectory=$APP_DIR
EnvironmentFile=$APP_DIR/app.env
ExecStart=/bin/sh -c 'exec java \$\$JAVA_OPTS -jar $APP_DIR/app.jar'
Restart=always
RestartSec=5
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
EOF

# ---------- 4. 启动并等待就绪 ----------
systemctl daemon-reload
systemctl enable "$SERVICE" >/dev/null 2>&1 || true
systemctl restart "$SERVICE"

echo "[4/5] 等待服务启动..."
OK=0
for _ in $(seq 1 40); do
  sleep 1
  if command -v curl >/dev/null 2>&1; then
    code=$(curl -s -o /dev/null -w "%{http_code}" "http://127.0.0.1:$PORT/api/health" || true)
    if [ "$code" = "200" ]; then OK=1; break; fi
  else
    if systemctl is-active --quiet "$SERVICE"; then OK=1; sleep 2; break; fi
  fi
done

if [ "$OK" = "1" ]; then
  echo "[5/5] 部署成功：http://<服务器公网IP>:$PORT"
  echo "      预览模式默认账号：admin / student01~student08，口令 Aa!123"
  echo "      查看日志：journalctl -u $SERVICE -f"
  echo "      请到云控制台安全组放行 TCP $PORT（如需 80/443 请配合 deploy/nginx.competition.conf）"
else
  echo "服务未在预期时间内就绪，请查看日志：journalctl -u $SERVICE -n 80 --no-pager"
  exit 1
fi
