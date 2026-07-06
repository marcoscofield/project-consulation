# 使用官方 OpenJDK 1.8 作为基础镜像
FROM eclipse-temurin:8-jdk-alpine



# 设置工作目录
WORKDIR /app

# 将打包好的 jar 复制到镜像中
COPY target/consulation-management-0.0.1-SNAPSHOT.jar app.jar

# 暴露应用端口（Spring Boot 默认 8080）
EXPOSE 8080

# 启动命令
ENTRYPOINT ["java","-jar","app.jar"]
