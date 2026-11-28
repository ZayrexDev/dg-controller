# Controller

复制 `config.example.properties` 为 `config.properties`。配置监听地址、端口、采集端使用的 `token`、Backend 事件地址和
`backend.token`。在本仓库用 JDK 25 执行 `mvn package`，再运行 `java -jar target/controller-1.0.jar`。

## 请求流程

`Controller` 读取配置、注册来源处理器并启动 Javalin。`POST /events` 使用 Bearer Token 鉴权，正文上限为 16 KiB。
`EventEndpoint` 负责 HTTP 状态和响应，`EventParser` 解析 `{t,e,d}` 并按来源分发。`BackendClient` 复用一个 HTTP 客户端，连接超时为
3 秒，请求超时为 7 秒。Backend 的状态码和响应体会返回采集端。非法事件返回 400，下游通信失败返回 502。

## 新增来源

实现 `EventHandler`，由 `source()` 返回唯一的来源标识，在 `handle(eventType, data)` 中校验来源特有的字段并返回 `Operation`
。不支持的事件或数据可抛出 `IllegalArgumentException`。在 `Controller` 创建 `EventParser`
时加入新实现；重复来源会在启动时被拒绝。处理器可能并发调用，应保持无状态或自行同步。

现有 `MinecraftHandler` 将非负伤害向下取整后乘 10，上限 100，持续 3000 毫秒。死亡事件生成 3000 毫秒的 BUBBLE 波形。
