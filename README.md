# Controller

复制 `config.example.properties` 为 `config.properties`。配置监听地址、端口、采集端使用的 `token`、Backend 事件地址和
`backend.token`。在本仓库用 JDK 25 执行 `mvn package`，再运行 `java -jar target/dg-controller-1.0.jar`。

## 请求流程

`Controller` 读取配置、注册来源处理器并启动 Javalin。`POST /events` 使用 Bearer Token 鉴权，正文上限为 16 KiB。
`EventEndpoint` 负责 HTTP 状态和响应，`EventParser` 解析 `{t,e,d}` 并按来源分发。`BackendClient` 复用一个 HTTP 客户端，连接超时为
3 秒，请求超时为 7 秒。Backend 的状态码和响应体会返回采集端。非法事件返回 400，下游通信失败返回 502。

## 新增来源

实现 `EventHandler`，由 `source()` 返回唯一的来源标识，在 `handle(eventType, data)` 中校验来源特有的字段并返回 `Operation`
。不支持的事件或数据可抛出 `IllegalArgumentException`。在 `Controller` 创建 `EventParser`
时加入新实现；重复来源会在启动时被拒绝。处理器可能并发调用，应保持无状态或自行同步。

现有 `MinecraftHandler` 将非负伤害向下取整后乘 10，上限 100，持续 3000 毫秒。死亡事件生成 3000 毫秒的 BUBBLE 波形。

## 控制台

在 `dg>` 输入 `help` 查看所有指令的参数，按 Tab 补全指令名。手动操作直接发送至 Backend，控制台显示 HTTP 状态码和响应正文。
强度和增减量范围为 0–100，时长单位为毫秒，范围为 0–60000。真实设备的中继仅支持用 `set_intensity` 设置为 0。

```text
ping
request_devices
set_intensity A 0
add_intensity A 1
reduce_strength A 1
reset_intensity B
set_temp_intensity B 1 500
send_pulse A 500 BUBBLE
send_pulse B 500 frames 0000000000000000 0101010101010101
clear_pulse A
clear_operate B
clear_operate
```

修改工作目录下的 `config.properties` 后输入 `reload`。采集端令牌、Backend 地址与令牌、事件处理器的强度配置一起生效。
重载失败时继续使用上一份配置。修改 `host`、`port.A` 或 `port.B` 需要重启进程。
