# Notification-Service 开发说明文档

## 一、服务概述

Notification-Service（通知服务）是图书馆选座管理系统的核心服务之一，负责系统公告的发布、用户通知的推送和管理。

## 二、功能特性

### 2.1 核心功能

1. **系统公告管理**
   - 创建、更新、删除公告
   - 查询公告列表
   - 公告发布功能（草稿/已发布）
   - 公告生效范围（全体/指定区域）

2. **用户通知管理**
   - 查询我的通知（分页）
   - 标记通知为已读
   - 标记所有通知为已读
   - 通知类型：公告、预约结果、反馈回复

3. **消息队列集成**
   - 使用RabbitMQ异步发送通知
   - 通知发布后自动推送到消息队列
   - 支持实时通知推送

### 2.2 技术架构

- Spring Boot 3.2.4
- MyBatis-Plus 3.5.9
- MySQL 8.0.33
- RabbitMQ（消息队列）
- Nacos（服务注册与发现）
- Seata（分布式事务）
- Sentinel（流量控制）
- OpenFeign（服务间调用）

### 2.3 数据库表

#### announcement（系统公告表）
```sql
CREATE TABLE `announcement` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `title` varchar(100) NOT NULL COMMENT '公告标题',
  `content` text NOT NULL COMMENT '公告内容',
  `publish_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  `effective_scope` varchar(20) NULL DEFAULT 'ALL' COMMENT '生效范围',
  `target_area_ids` varchar(200) NULL DEFAULT NULL COMMENT '目标区域ID列表',
  `is_published` tinyint NULL DEFAULT 0 COMMENT '是否已发布',
  `publisher_id` bigint UNSIGNED NOT NULL COMMENT '发布人ID',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_publish_time`(`publish_time`),
  INDEX `publisher_id`(`publisher_id`)
);
```

#### user_notification（用户通知表）
```sql
CREATE TABLE `user_notification` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '接收用户ID',
  `announcement_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '关联的公告ID',
  `title` varchar(100) NOT NULL COMMENT '通知标题',
  `content` text NOT NULL COMMENT '通知内容',
  `type` tinyint NULL DEFAULT 1 COMMENT '通知类型',
  `is_read` tinyint NULL DEFAULT 0 COMMENT '是否已读',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_user_read`(`user_id`, `is_read`),
  INDEX `announcement_id`(`announcement_id`)
);
```

## 三、API接口

### 3.1 公告接口

#### 查询公告列表
```http
GET /notification/announcements

Response:
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 1,
      "title": "图书馆开放时间调整通知",
      "content": "从明天起，图书馆开放时间调整为...",
      "publishTime": "2026-01-06T10:00:00",
      "effectiveScope": "ALL",
      "isPublished": 1
    }
  ]
}
```

#### 查询公告详情
```http
GET /notification/announcements/{id}

Response:
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 1,
    "title": "图书馆开放时间调整通知",
    "content": "从明天起，图书馆开放时间调整为...",
    "publishTime": "2026-01-06T10:00:00"
  }
}
```

#### 创建公告（管理员）
```http
POST /notification/announcements
Content-Type: application/json

{
  "title": "图书馆开放时间调整通知",
  "content": "从明天起，图书馆开放时间调整为...",
  "effectiveScope": "ALL",
  "isPublished": 1
}

Response:
{
  "code": 200,
  "message": "创建成功",
  "data": {
    "id": 1,
    "title": "图书馆开放时间调整通知",
    "content": "从明天起，图书馆开放时间调整为...",
    "publishTime": "2026-01-06T10:00:00"
  }
}
```

#### 更新公告（管理员）
```http
PUT /notification/announcements/{id}
Content-Type: application/json

{
  "title": "图书馆开放时间调整通知（更新）",
  "content": "从明天起，图书馆开放时间调整为...",
  "isPublished": 1
}

Response:
{
  "code": 200,
  "message": "更新成功"
}
```

#### 删除公告（管理员）
```http
DELETE /notification/announcements/{id}

Response:
{
  "code": 200,
  "message": "删除成功"
}
```

### 3.2 用户通知接口

#### 查询我的通知
```http
GET /notification/notifications/me?pageNum=1&pageSize=10
Headers:
  X-User-Id: {userId}

Response:
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [...],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  }
}
```

#### 标记通知为已读
```http
PUT /notification/notifications/{id}/read
Headers:
  X-User-Id: {userId}

Response:
{
  "code": 200,
  "message": "标记成功"
}
```

#### 标记所有通知为已读
```http
PUT /notification/notifications/read-all
Headers:
  X-User-Id: {userId}

Response:
{
  "code": 200,
  "message": "标记成功"
}
```

## 四、RabbitMQ集成

### 4.1 配置说明

```yaml
spring:
  rabbitmq:
    host: 127.0.0.1
    port: 5672
    username: guest
    password: guest
    virtual-host: /
```

### 4.2 队列配置

- **交换机**: notification.exchange
- **队列**: notification.queue
- **路由键**: notification.routing.key
- **类型**: Direct Exchange

### 4.3 消息发送

当创建公告并发布时，系统会自动将通知发送到RabbitMQ：

```java
private void sendToRabbitMQ(UserNotification notification) {
    try {
        rabbitTemplate.convertAndSend("notification.exchange", "notification.routing.key", notification);
        log.info("通知已发送到RabbitMQ: userId={}, title={}", notification.getUserId(), notification.getTitle());
    } catch (Exception e) {
        log.error("发送通知到RabbitMQ失败", e);
    }
}
```

## 五、业务流程

### 5.1 公告发布流程

1. 管理员创建公告
2. 设置公告内容、生效范围、是否发布
3. 如果设置为已发布：
   - 记录发布时间
   - 根据生效范围发送通知
   - 全体：发送给所有用户
   - 指定区域：发送给指定区域用户
4. 将通知发送到RabbitMQ队列
5. 前端或其他服务从队列消费通知

### 5.2 通知推送流程

1. 管理员发布公告
2. Notification-Service创建通知记录
3. Notification-Service发送消息到RabbitMQ
4. 消费者从队列获取通知
5. 消费者推送给用户（WebSocket、邮件、短信等）

## 六、配置说明

### 6.1 application-dev.yml

```yaml
spring:
  application:
    name: notification-service
  cloud:
    nacos:
      discovery:
        server-addr: 127.0.0.1:8848
        username: nacos
        password: nacos
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://127.0.0.1:3306/library_seat_system?serverTimezone=Asia/Shanghai
    username: root
    password: 123456
  rabbitmq:
    host: 127.0.0.1
    port: 5672
    username: guest
    password: guest
    virtual-host: /

seata:
  registry:
    type: nacos
    nacos:
      server-addr: 127.0.0.1:8848
      namespace: ""
      group: DEFAULT_GROUP
      application: seata-server
      username: nacos
      password: nacos
  tx-service-group: library
  service:
    vgroup-mapping:
      library: "default"

mybatis-plus:
  configuration:
    default-enum-type-handler: com.baomidou.mybatisplus.core.handlers.MybatisEnumTypeHandler
  global-config:
    db-config:
      update-strategy: not_null
      id-type: auto
  mapper-locations: classpath*:/mapper/*.xml

server:
  port: 8088
```

### 6.2 端口配置

- Notification-Service端口：8088
- Gateway路由：`/notification/**` → `notification-service`

## 七、部署与启动

### 7.1 前置条件

1. MySQL数据库已启动，并执行了`library_seat_system.sql`脚本
2. RabbitMQ已启动
3. Nacos已启动
4. Common模块已安装到本地Maven仓库

### 7.2 启动步骤

```bash
# 1. 编译common模块
cd common
mvn clean install -DskipTests

# 2. 启动notification-service
cd ../notification-service
mvn spring-boot:run
```

### 7.3 验证服务

1. 访问Nacos控制台，确认notification-service已注册
2. 访问Swagger文档：http://localhost:8088/swagger-ui.html
3. 测试创建公告接口
4. 查看RabbitMQ管理界面，确认消息队列创建成功

## 八、注意事项

### 8.1 事务管理

- 使用`@Transactional`注解保证数据一致性
- 公告创建和通知发送在同一事务中
- 通知发送失败不影响公告创建

### 8.2 异常处理

- RabbitMQ连接失败不影响主业务
- 记录详细的错误日志
- 使用try-catch包裹消息发送逻辑

### 8.3 性能优化

- 公告列表支持分页查询（待实现）
- 通知列表支持分页查询
- 使用消息队列异步处理通知发送
- 数据库索引优化

### 8.4 扩展性

- 支持多种通知类型（公告、预约、反馈等）
- 支持多种生效范围（全体、指定区域）
- 可扩展WebSocket实时推送
- 可扩展邮件、短信通知

## 九、后续优化建议

1. **定时任务**
   - 自动清理已读通知
   - 定期统计通知数据

2. **WebSocket集成**
   - 实现实时通知推送
   - 支持在线状态管理
   - 支持通知已读状态同步

3. **邮件通知**
   - 集成邮件发送功能
   - 支持邮件模板
   - 支持批量发送

4. **短信通知**
   - 集成短信发送功能
   - 支持短信模板
   - 支持批量发送

5. **统计分析**
   - 通知发送统计
   - 通知阅读率统计
   - 公告发布统计

## 十、常见问题

### Q1: RabbitMQ连接失败怎么办？

A: 检查RabbitMQ服务是否启动，检查配置文件中的连接信息是否正确。

### Q2: 如何修改通知类型？

A: 在创建通知时设置`type`字段，1-公告，2-预约结果，3-反馈回复。

### Q3: 如何实现实时通知？

A: 可以集成WebSocket，当有新通知时，通过WebSocket推送给在线用户。

### Q4: 公告发布后多久用户能收到？

A: 取决于RabbitMQ消费者的处理速度，通常在几秒内可以收到。

---

**开发完成时间**: 2026-01-06
**服务版本**: 1.0.0-SNAPSHOT
