# Feedback-Service 开发说明文档

## 一、服务概述

Feedback-Service（反馈服务）是图书馆选座管理系统的核心服务之一，负责用户咨询与投诉的收集、处理和搜索功能。

## 二、功能特性

### 2.1 核心功能

1. **反馈提交**
   - 用户提交咨询或投诉
   - 记录反馈类型、内容、联系方式
   - 自动生成处理编号
   - 初始状态为"待处理"

2. **反馈查询**
   - 查询我的反馈（用户）
   - 查询所有反馈（管理员，分页）
   - 查询反馈详情
   - 支持按状态筛选

3. **反馈处理**
   - 管理员回复反馈
   - 更新处理状态
   - 记录处理人、回复内容、回复时间

4. **反馈搜索**
   - 支持关键词搜索
   - 搜索标题、内容、反馈类型
   - 支持分页查询

### 2.2 技术架构

- Spring Boot 3.2.4
- MyBatis-Plus 3.5.9
- MySQL 8.0.33
- Nacos（服务注册与发现）
- Seata（分布式事务）
- Sentinel（流量控制）
- OpenFeign（服务间调用）

### 2.3 数据库表

#### user_feedback（用户反馈表）
```sql
CREATE TABLE `user_feedback` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '提交用户ID',
  `feedback_type` varchar(20) NOT NULL COMMENT '反馈类型',
  `content` text NOT NULL COMMENT '问题描述',
  `contact_info` varchar(50) NULL DEFAULT NULL COMMENT '联系方式',
  `status` tinyint NULL DEFAULT 1 COMMENT '处理状态',
  `process_number` varchar(20) NOT NULL COMMENT '处理编号',
  `handler_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '处理管理员ID',
  `reply_content` text NULL COMMENT '管理员回复内容',
  `reply_time` datetime NULL DEFAULT NULL COMMENT '回复时间',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE INDEX `process_number`(`process_number`),
  INDEX `idx_status`(`status`),
  INDEX `user_id`(`user_id`),
  INDEX `handler_id`(`handler_id`)
);
```

## 三、API接口

### 3.1 用户接口

#### 提交反馈
```http
POST /feedback
Content-Type: application/json

{
  "feedbackType": "consultation",
  "content": "我想咨询一下图书馆的开放时间",
  "contactInfo": "13800138000"
}

Response:
{
  "code": 200,
  "message": "提交成功",
  "data": {
    "id": 1,
    "userId": 1,
    "feedbackType": "consultation",
    "content": "我想咨询一下图书馆的开放时间",
    "contactInfo": "13800138000",
    "status": 1,
    "processNumber": "FB20260106123456"
  }
}
```

#### 查询我的反馈
```http
GET /feedback/me?pageNum=1&pageSize=10
Headers:
  X-User-Id: {userId}

Response:
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [...],
    "total": 50,
    "size": 10,
    "current": 1,
    "pages": 5
  }
}
```

#### 查询反馈详情
```http
GET /feedback/{id}

Response:
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 1,
    "userId": 1,
    "feedbackType": "consultation",
    "content": "我想咨询一下图书馆的开放时间",
    "contactInfo": "13800138000",
    "status": 3,
    "processNumber": "FB20260106123456",
    "handlerId": 1,
    "replyContent": "图书馆开放时间为每天8:00-22:00",
    "replyTime": "2026-01-06T10:00:00"
  }
}
```

### 3.2 管理员接口

#### 查询反馈列表
```http
GET /feedback?pageNum=1&pageSize=10&status=1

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

#### 回复反馈
```http
PUT /feedback/{id}/reply?adminId=1&replyContent=感谢您的反馈

Response:
{
  "code": 200,
  "message": "回复成功"
}
```

#### 更新处理状态
```http
PUT /feedback/{id}/status?status=2

Response:
{
  "code": 200,
  "message": "更新成功"
}
```

#### 删除反馈
```http
DELETE /feedback/{id}

Response:
{
  "code": 200,
  "message": "删除成功"
}
```

#### 搜索反馈
```http
GET /feedback/search?keyword=开放时间&pageNum=1&pageSize=10

Response:
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [...],
    "total": 20,
    "size": 10,
    "current": 1,
    "pages": 2
  }
}
```

## 四、业务流程

### 4.1 反馈提交流程

1. 用户填写反馈表单
2. 提交反馈
3. 系统生成处理编号（FB+日期+随机数）
4. 系统保存反馈到数据库
5. 系统返回反馈信息给用户

### 4.2 反馈处理流程

1. 管理员查看反馈列表
2. 管理员选择待处理的反馈
3. 管理员回复反馈
4. 系统更新反馈状态为"已回复"
5. 系统记录回复时间和处理人

### 4.3 反馈搜索流程

1. 管理员输入搜索关键词
2. 系统在数据库中搜索（标题、内容、反馈类型）
3. 系统返回匹配的反馈列表
4. 支持分页查询

## 五、配置说明

### 5.1 application-dev.yml

```yaml
spring:
  application:
    name: feedback-service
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
  port: 8089
```

### 5.2 端口配置

- Feedback-Service端口：8089
- Gateway路由：`/feedback/**` → `feedback-service`

## 六、部署与启动

### 6.1 前置条件

1. MySQL数据库已启动，并执行了`library_seat_system.sql`脚本
2. Nacos已启动
3. Common模块已安装到本地Maven仓库

### 6.2 启动步骤

```bash
# 1. 编译common模块
cd common
mvn clean install -DskipTests

# 2. 启动feedback-service
cd ../feedback-service
mvn spring-boot:run
```

### 6.3 验证服务

1. 访问Nacos控制台，确认feedback-service已注册
2. 访问Swagger文档：http://localhost:8089/swagger-ui.html
3. 测试提交反馈接口
4. 测试搜索反馈接口

## 七、注意事项

### 7.1 事务管理

- 使用`@Transactional`注解保证数据一致性
- 反馈创建和状态更新在同一事务中
- 回复反馈时同时更新多个字段

### 7.2 异常处理

- 记录详细的错误日志
- 使用try-catch包裹数据库操作
- 提供友好的错误提示

### 7.3 性能优化

- 反馈列表支持分页查询
- 搜索功能使用数据库LIKE查询
- 数据库索引优化

### 7.4 扩展性

- 支持多种反馈类型（咨询、投诉）
- 支持多种处理状态
- 可扩展附件上传功能
- 可扩展反馈统计功能

## 八、后续优化建议

1. **Elasticsearch集成**
   - 将反馈数据同步到Elasticsearch
   - 实现全文搜索功能
   - 提高搜索性能

2. **附件上传**
   - 支持用户上传截图
   - 支持管理员上传处理凭证
   - 使用OSS或本地存储

3. **统计分析**
   - 反馈数量统计
   - 反馈类型分布
   - 处理时效统计
   - 满意度统计

4. **通知集成**
   - 反馈提交后通知管理员
   - 反馈回复后通知用户
   - 集成Notification-Service

5. **数据导出**
   - 支持导出反馈列表
   - 支持多种格式（Excel、CSV）

## 九、常见问题

### Q1: 如何查看所有反馈？

A: 管理员可以通过`GET /feedback`接口查询所有反馈，支持分页和状态筛选。

### Q2: 反馈提交后多久能被处理？

A: 取决于管理员的处理速度，系统会自动生成处理编号，管理员可以按编号查询。

### Q3: 如何实现全文搜索？

A: 可以集成Elasticsearch，将反馈数据同步到Elasticsearch，使用全文搜索提高性能。

### Q4: 如何实现附件上传？

A: 可以集成文件上传功能，使用OSS或本地存储附件，在反馈表中记录附件路径。

---

**开发完成时间**: 2026-01-06
**服务版本**: 1.0.0-SNAPSHOT
