# MoBoxGame-DeathSwap

基于 MoBoxGame 框架重写的死亡交换小游戏，单服务器单房间。

## 固定版本

- 服务端 API：Spigot API `26.3-R0.1-SNAPSHOT`
- 构建与运行 JDK：17
- 源码风格：Java 8
- 前置：MoBoxGame-Lib；可选 MoBoxGame-Level、MoBoxGame-VIP

## 构建

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1 -JavaHome "C:\path\to\jdk-17"
```

工作区构建默认使用 `..\.m2repo`。本机默认 JAVA_HOME 不是 JDK 17 时，请显式传入 `-JavaHome`。

本地已验证：JDK 17.0.21.1、10 个单元测试通过、JAR 为 Java 8 字节码且未打包 Spigot API。当前缺少 `Spigot-26.3.jar`，真实服务端启动与客户端联调尚未执行。

## 玩法

等待人数达到最低值后开始倒计时。安全时间结束后按随机间隔预警并交换存活玩家的位置。死亡或退出宽限超时即淘汰，最后一名存活玩家获胜；全员淘汰时按无人获胜结算。

每个等待周期生成 8 位大写 Base36 `matchId` 并通过 Lib MOTD 上报。普通断线在宽限期内可凭同一 matchId 恢复比赛状态；Proxy 的 `/lobby` 主动离开通过 `PLAYER_LEAVE_GAME` 直接淘汰，不建立重连。

## 文档

- 开发文档：`../Plan/MoBoxGame-DeathSwap-开发文档.md`
- 总体规划：`../Plan/总体开发规划.md`

## 发布

- `build.yml` 在 push 和 pull request 时使用 JDK 17 构建。
- 推送 `v*` 标签触发 `release.yml`，附加 JAR 与 `SHA256SUMS.txt`。