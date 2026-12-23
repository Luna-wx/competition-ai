# 基于 Spring Boot 与 Spring AI 的学科竞赛管理服务系统 —— 云端部署镜像（作者：wx）
# 说明：
#   1. 镜像内置已打包的 target/stutest06-0.0.1-SNAPSHOT.jar，无需在云端重新 Maven 构建；
#   2. 默认 SPRING_PROFILES_ACTIVE=preview：使用内嵌 H2 文件数据库，首次启动自动建表并灌入演示数据，开箱即用；
#   3. 使用外部 MySQL 时：设置 SPRING_PROFILES_ACTIVE=prod（不存在的 profile 即回落到 application.yaml），
#      并注入 SPRING_DATASOURCE_URL / SPRING_DATASOURCE_USERNAME / SPRING_DATASOURCE_PASSWORD 环境变量；
#   4. Spring AI 密钥：在平台环境变量中注入 DEEPSEEK_API_KEY（未配置时自动降级为本地规则模板）；
#   5. 云平台会注入 PORT 环境变量，容器自动监听 0.0.0.0:${PORT}。
FROM eclipse-temurin:17-jre

WORKDIR /app

COPY target/stutest06-0.0.1-SNAPSHOT.jar app.jar

ENV SPRING_PROFILES_ACTIVE=preview \
    PORT=8080 \
    JAVA_OPTS="-Xms256m -Xmx512m -Dfile.encoding=UTF-8"

# 数据目录（H2 预览库 / 上传材料），如需持久化请在平台侧挂载卷到 /app/data 与 /app/uploads
RUN mkdir -p /app/data /app/uploads

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar --spring.profiles.active=${SPRING_PROFILES_ACTIVE} --server.port=${PORT}"]
