# MoBoxGame-DeathSwap

死亡交换小游戏使用文档。插件按单服务器、单房间运行，适用于 Spigot 26.3 与 JDK 17。

## 玩法

玩家达到最低人数后进入倒计时。倒计时结束后开始比赛，经过安全时间后，系统按随机间隔预警并交换存活玩家的位置。

- 交换前会显示标题、播放音效并逐秒提示倒计时。
- 存活玩家随机两两交换位置，奇数人数时有一名玩家本轮不移动。
- 交换只改变位置，不交换物品栏。
- 玩家死亡即淘汰，击杀者获得击杀记录。
- 最后一名存活玩家获胜。
- 全员淘汰或管理员终止比赛时，本局无人获胜。
- 每局会生成并上报一个 8 位大写 Base36 比赛 ID。
- 比赛结束后按配置结算积分，并返回大厅。

## 安装与部署

### 运行环境

- Spigot 26.3
- JDK 17
- 共享前置插件 `MoBoxGame-Lib`

### 必需插件

将 `MoBoxGame-Lib-Spigot-*.jar` 放入服务端 `plugins/`，启动并确认插件 `MoBoxGame-Lib` 正常启用。

DeathSwap 通过 `MoBoxGame-Lib` 获取配置、消息协议、MOTD、调度和跨服消息能力。缺少共享 Lib 时 DeathSwap 不会启用。

### 可选插件

- `MoBoxGame-Level`：比赛积分结算。
- `MoBoxGame-VIP`：积分 VIP 倍率。
- 支持 `PLAYER_CONNECT`、`PLAYER_LEAVE_GAME` 和 `RETURN_TO_LOBBY` 的 `MoBoxGame-Proxy`：跨服进入、主动离开和返回大厅。

### 部署步骤

1. 安装 Spigot 26.3，并使用 JDK 17 启动。
2. 部署共享 `MoBoxGame-Lib`。
3. 按需部署 `MoBoxGame-Level`、`MoBoxGame-VIP`。
4. 将 `MoBoxGame-DeathSwap.jar` 放入 `plugins/`。
5. 启动服务端，确认 DeathSwap 初始化成功。
6. 在 Proxy 中接入 `PLAYER_LEAVE_GAME`，确保 `/lobby` 主动离开不会建立重连。

首次启动会生成：

- `plugins/MoBoxGame-DeathSwap/config.yml`
- `plugins/MoBoxGame-DeathSwap/messages.yml`

修改配置后，可在等待阶段使用 `/mbds reload` 重新加载。世界名称和共享 Lib 配置变更通常需要重启。

## 房间配置

配置文件为 `plugins/MoBoxGame-DeathSwap/config.yml`。

### 基础信息

| 配置键 | 默认值 | 说明 |
|---|---:|---|
| `config-version` | `1` | 配置结构版本 |
| `server-id` | `deathswap-01` | 当前 Spigot 实例 ID，应与共享 Lib 的 `server-id` 一致 |
| `room.id` | `01` | MOTD 中的房间号，不能包含竖线，最长 32 字符 |
| `room.map-id` | `deathswap` | MOTD 中的地图 ID，不能包含竖线，最长 32 字符 |
| `debug` | `false` | DeathSwap 本地调试日志 |

### 人数与时间

| 配置键 | 默认值 | 说明 |
|---|---:|---|
| `game.min-players` | `4` | 开始倒计时所需最低人数，至少为 2 |
| `game.max-players` | `12` | 单房间最多人数 |
| `game.countdown-seconds` | `30` | 达到最低人数后的开始倒计时 |
| `game.reconnect-grace-seconds` | `180` | 普通断线后的重连宽限，超时淘汰 |
| `swap.safe-time-seconds` | `120` | 开局安全时间，期间不交换位置 |
| `swap.interval-min-seconds` | `60` | 两次交换之间的最短随机间隔 |
| `swap.interval-max-seconds` | `120` | 两次交换之间的最长随机间隔 |
| `swap.warning-seconds` | `10` | 交换前多少秒开始预警 |
| `swap.deny-damage-during-safe-time` | `true` | 安全时间内是否阻止玩家伤害 |
| `lifecycle.ending-seconds` | `10` | 胜负产生后的结算展示时间 |
| `lifecycle.reset-seconds` | `5` | 返回大厅消息发出后的房间重置时间 |

### 游戏场地

| 配置键 | 默认值 | 说明 |
|---|---:|---|
| `arena.world` | `world` | 游戏世界名称 |
| `arena.center.x` | `0` | 开局散布中心 X |
| `arena.center.y` | `100` | 未开启安全高度查找时使用的 Y |
| `arena.center.z` | `0` | 开局散布中心 Z |
| `arena.spawn-radius` | `12` | 玩家开局散布半径 |
| `arena.find-safe-y` | `true` | 是否自动使用最高方块上方作为落点 |
| `arena.waiting-spawn.use-world-spawn` | `true` | 等待区是否使用世界出生点 |
| `arena.waiting-spawn.x` | `0` | 自定义等待区 X |
| `arena.waiting-spawn.y` | `100` | 自定义等待区 Y |
| `arena.waiting-spawn.z` | `0` | 自定义等待区 Z |

### 世界规则

| 配置键 | 默认值 | 说明 |
|---|---:|---|
| `world.pvp-during-running` | `true` | 安全时间结束后是否开放 PvP |
| `world.waiting-difficulty` | `PEACEFUL` | 等待阶段难度 |
| `world.running-difficulty` | `HARD` | 游戏阶段难度 |
| `world.game-rules.advance-time` | `false` | 是否推进世界时间 |
| `world.game-rules.advance-weather` | `false` | 是否推进天气 |
| `world.game-rules.spawn-mobs` | `false` | 是否自然生成生物 |
| `world.game-rules.entity-drops` | `true` | 是否产生实体掉落 |
| `world.game-rules.mob-griefing` | `false` | 是否允许生物破坏方块 |
| `world.game-rules.fall-damage` | `true` | 是否启用摔落伤害 |
| `world.game-rules.natural-regeneration` | `true` | 是否启用自然回血 |
| `world.game-rules.keep-inventory` | `true` | 死亡是否保留物品 |
| `world.game-rules.show-death-messages` | `true` | 是否显示死亡消息 |
| `world.game-rules.immediate-respawn` | `false` | 是否立即重生 |

死亡交换会兼容新旧 GameRule 名称。服务端不支持某个规则时，会记录警告并跳过该规则。

### 积分与集成

| 配置键 | 默认值 | 说明 |
|---|---:|---|
| `points.enabled` | `true` | 是否启用 Level 积分结算 |
| `points.participation` | `5` | 完成一局的基础积分 |
| `points.per-kill` | `5` | 每次击杀积分 |
| `points.winner` | `20` | 获胜者额外积分 |
| `points.vip-multiplier` | `true` | 是否应用 VIP 积分倍率 |
| `reconnect.require-match-id` | `true` | 重连时是否必须匹配当前比赛 ID |
| `integration.game-finished` | `true` | 是否发送比赛结束消息 |
| `integration.player-leave-game` | `true` | 是否接收主动离开消息 |
| `integration.player-leave-game-allow-missing-match-id` | `true` | 协议 1 是否兼容旧 Proxy 不带比赛 ID 的主动离开消息 |
| `integration.return-to-lobby.enabled` | `true` | 是否发送返回大厅消息 |
| `integration.return-to-lobby.reason` | `deathswap-finished` | 返回大厅原因标识 |

所有 Proxy 升级为携带 `matchId` 后，建议将 `player-leave-game-allow-missing-match-id` 改为 `false`。

共享 `MoBoxGame-Lib` 负责 MOTD 总开关和机器行开关，配置位于 `plugins/MoBoxGame-Lib/config.yml`。

## 命令

- 主命令：`/mobogame-deathswap`
- 别名：`/mbds`

| 命令 | 说明 | 权限 |
|---|---|---|
| `/mbds help` | 查看帮助 | `moboxgame.deathswap.play` |
| `/mbds status` | 查看阶段、人数、倒计时和下次交换时间 | `moboxgame.deathswap.play` |
| `/mbds leave` | 主动离开房间；比赛中按淘汰处理 | `moboxgame.deathswap.play` |
| `/mbds start` | 跳过等待，强制开始比赛，至少需要 2 人 | `moboxgame.deathswap.admin` |
| `/mbds stop` | 取消倒计时或终止当前比赛 | `moboxgame.deathswap.admin` |
| `/mbds swap` | 立即执行一次位置交换 | `moboxgame.deathswap.admin` |
| `/mbds finish <玩家>` | 指定一名存活玩家获胜并结算 | `moboxgame.deathswap.admin` |
| `/mbds debug` | 查看比赛和管理状态 | `moboxgame.deathswap.admin` |
| `/mbds reload` | 在等待阶段重载本地配置和消息 | `moboxgame.deathswap.admin` |

有管理权限的玩家同时可以执行玩家子命令。`finish` 支持在线玩家名 Tab 补全。

## 权限

| 权限 | 默认 | 说明 |
|---|---|---|
| `moboxgame.deathswap.play` | `true` | 使用帮助、状态和主动离开命令 |
| `moboxgame.deathswap.admin` | `op` | 使用开始、停止、交换、指定获胜、调试和重载命令 |

权限由 LuckPerms 统一管理。

## 断线重连与主动离开

### 普通断线

- 比赛运行中，存活玩家非主动断线后进入重连保留状态。
- DeathSwap 保存断开时间、当前比赛 ID、最后位置和比赛状态。
- 宽限期内重新进入同一服务器，并且比赛 ID 一致时，恢复物品栏、生命、饥饿、经验、药水效果和位置。
- 重连宽限超时后立即淘汰。
- 比赛 ID 变化、房间重置或宽限已过期时，不恢复旧比赛，只能观战或返回大厅。
- Proxy 应在传送前发送 `PLAYER_CONNECT`，并携带 `matchId` 与 `reconnect` 信息。

### 主动离开

- 统一 `/lobby` 由 Proxy 拦截，DeathSwap 不重复注册 `/lobby` 命令。
- Proxy 收到 `/lobby` 后应向游戏服发送 `PLAYER_LEAVE_GAME`。
- DeathSwap 收到主动离开消息后立即按淘汰处理，并清除重连状态。
- 被 Proxy 转回大厅的玩家不会再次建立断线重连记录。
- 游戏内 `/mbds leave` 使用相同的主动离开语义。
- 主动离开导致最后存活者确定或全员淘汰时，会立即刷新胜负。

## 兼容性

- 服务端：Spigot 26.3。
- Java：JDK 17 运行；JAR 保持 Java 8 字节码兼容。
- 共享前置：`MoBoxGame-Lib`，通过 Bukkit 服务获取。
- 可选前置：`MoBoxGame-Level`、`MoBoxGame-VIP`。
- 跨服协议：当前协议版本 1。
- MOTD 机器行使用 Lib 编解码器，并包含可选 `matchId`。
- GameRule 使用字符串和反射兼容新旧名称，不依赖服务端可能缺失的 GameRule 字段。
- DeathSwap 不包含 Lib、Level、VIP、SnakeYAML 或 Spigot API 类。
- 跨版本客户端由 ViaVersion/ViaBackwards 负责，本插件不按客户端版本分流。

## 常见问题

### 插件启动失败，提示 Lib 未提供

确认 `MoBoxGame-Lib-Spigot-*.jar` 已部署、插件名是 `MoBoxGame-Lib`，并且 Lib 正常启用。

### MOTD 没有比赛 ID

确认共享 `MoBoxGame-Lib/config.yml` 中 MOTD 已启用，且机器行开关没有被关闭。

### 玩家重连后无法恢复比赛

可能原因：

- 已超过 `game.reconnect-grace-seconds`。
- 服务器当前比赛 ID 与玩家断开时记录的不同。
- Proxy 的 `PLAYER_CONNECT.matchId` 与服务器不一致。
- 比赛已经结束或房间已经重置。

此时玩家会被淘汰，只能观战或返回大厅。

### 使用 `/lobby` 后仍进入重连保留

确认 Proxy 正确处理 `/lobby` 并向游戏服发送 `PLAYER_LEAVE_GAME`。协议 1 的旧 Proxy 兼容开关开启时，可以缺少 `matchId`，但不能完全不发送消息。

### 玩家比赛结束后没有返回大厅

确认 Proxy 支持 `RETURN_TO_LOBBY`，并检查 `integration.return-to-lobby.enabled`。如果 Proxy 未处理该消息，玩家会留在地图服并重新进入等待状态。

### 日志提示不支持某个 GameRule

该服务端的规则名称与配置不同。DeathSwap 会跳过该规则，其他玩法和世界规则继续运行。请检查服务端允许的 GameRule 名称。

### 没有积分或 VIP 倍率

确认已安装 `MoBoxGame-Level`、`MoBoxGame-VIP`，并检查 `points.enabled`、`points.vip-multiplier` 以及对应插件日志。