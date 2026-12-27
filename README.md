# RailSwitch Map · 转辙地图

适用于 **Minecraft 1.21.1 / NeoForge 21.1.228+** 的客户端辅助模组。基于
**机械动力：汽鸣铁道（Create: Steam 'n' Rails）** 与 **Xaero 的小地图 / 世界地图**：

1. 在 Xaero 小地图与世界地图上显示所有已知的 **转辙器（Track Switch）** 图标；
2. 直接在地图上切换转辙器方向 —— 手感与原模组一致：**左键 = 向右切换（对应游戏内右键）**，
   **Shift + 左键 = 向左切换（对应游戏内潜行 + 右键）**；**右键图标** 还会弹出 Xaero 原生菜单，
   可查看当前方向并直接选择 直行 / 向左 / 向右。

> This project is not affiliated with Create, Create: Steam 'n' Rails or Xaero's maps.

---

## 功能

### 地图图标

图标为 32×32 像素的手绘圆徽章（默认世界地图 48 GUI 像素、小地图 24 GUI 像素），形状与游戏内转辙器 HUD 图标对应：

| 外观 | 含义 |
| --- | --- |
| 灰色徽章 | 安山岩转辙器（手动） |
| 金色徽章 | 黄铜转辙器（自动） |
| 白色高亮的岔道 | 当前开通的方向；暗灰色岔道表示该转辙器具有、但当前未开通的岔道 |
| 只画两条岔道 | 双型岔道（左右）/ 双向岔道（左直、右直）——和官方遮盖模型一致，没有的岔道不会画出来 |
| 整体变灰 + 右下角小锁 | 被红石信号锁定（此时无法切换）；变灰的图标仍保留当前方向，只是去色压暗 |

- **世界地图**：显示当前维度里所有 *已发现* 的转辙器。离开后区块卸载，图标仍以最后已知状态保留
  （可在客户端配置里关闭 `showRemembered`），重新靠近时自动刷新为实际状态。
- **小地图**：实时显示周围已加载区块中的转辙器图标。
- 两个地图分别可选：只装 Xaero 小地图或只装 Xaero 世界地图都能正常工作；都没装时模组不会崩溃，
  只是没有地图显示。

### 地图上切换方向

- **世界地图**：
  - `左键` 点击图标 → 向右切换（等价于游戏内右键转辙器）
  - `Shift + 左键` 点击图标 → 向左切换（等价于游戏内潜行 + 右键）
  - `右键` 点击图标 → Xaero 原生菜单：
    - 顶部显示转辙器名称、当前方向、可用岔道（例如“可用岔道：直行 / 向左”）
    - `向右切换（左键）` / `向左切换（Shift+左键）`：与原版右键 / 潜行+右键一样在可用岔道间循环
    - `切换到直行` / `切换到向左` / `切换到向右`：直达某个方向；**转辙器没有的方向会置灰不可点**
    - 被红石锁定时所有切换项都会置灰
- 切换结果会在动作栏给出提示（成功方向 / 被锁定 / 没有该岔道 / 距离过远 / 权限不足 / 未找到等）。
- 服务端逻辑与游戏内右键完全一致：直接调用汽鸣铁道自身的状态机
  （`SwitchState#nextStateFor`、`TrackSwitch#setSwitchState`、`TrackSwitch#trySetSwitchState`），
  不会绕过锁定、也不会有额外的冷却或同步问题。

### 多人游戏

| 场景 | 需要安装模组的一侧 |
| --- | --- |
| 仅显示图标（小地图 / 世界地图） | 仅客户端 |
| 从地图切换方向 | 客户端 **和** 服务端 |

- 服务端未安装本模组时，点击图标只会提示“此服务器未安装 RailSwitch Map”，不会发送任何非法数据包。
- 服务端有配置项可以整体关闭地图切换，或限制最大切换距离（默认不限距离）。
- 服务端会校验：方块实体确实是转辙器、玩家非旁观模式、`ServerLevel#mayInteract`（出生点保护 / 冒险模式等）、
  距离限制、红石锁定状态。

---

## 环境要求

| 依赖 | 版本 | 说明 |
| --- | --- | --- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.228 及以上（开发时使用 21.1.268） | |
| 机械动力 Create | 6.0.10（`[6.0.10,6.1.0)`） | 必需 |
| 机械动力：汽鸣铁道 | 1.8.2（`[1.8.0,)`） | 必需，`railways` |
| Xaero's Minimap | 26.6.0+（开发时使用 26.6.0） | 可选 |
| Xaero's World Map | 1.47.0+（开发时使用 1.47.0） | 可选 |

Java 21。

## 安装

把构建得到的 `railswitchmap-1.0.0.jar` 放入实例的 `mods/` 目录，与 Create、Steam 'n' Rails、
Xaero 地图模组一起加载即可。

## 配置

配置文件位于 `config/railswitchmap-client.toml` 和世界/服务器的 `serverconfig/railswitchmap-server.toml`
（单人游戏在存档目录中），也可以在模组列表界面里使用 NeoForge 自带的配置界面修改。

**客户端 `[display]`**

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `showOnWorldMap` | `true` | 在世界地图显示转辙器图标 |
| `showOnMinimap` | `true` | 在小地图显示转辙器图标 |
| `showRemembered` | `true` | 区块卸载后仍显示已发现的转辙器（最后已知状态） |
| `iconScale` | `1.0` | 图标缩放（1.0 = 世界地图 48×48、小地图 24×24 GUI 像素），范围 0.5 – 3.0 |

**服务端 `[toggling]`**

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `allowToggling` | `true` | 是否允许从地图切换转辙器 |
| `maxToggleDistance` | `0` | 允许切换的最大距离（格）；`0` = 不限距离 |

---

## 发布到 GitHub 前

- 把 `gradle.properties` 中的 `mod_authors`、`mod_group_id` 改成你自己的信息；
- 把 `src/main/templates/META-INF/neoforge.mods.toml` 中的 `issueTrackerURL`
  （当前是占位地址 `https://github.com/your-name/railswitchmap/issues`）改成真实仓库地址；
- 推送到 GitHub 后，`.github/workflows/build.yml` 会在每次 push 时自动构建并把 jar 作为 artifact 上传。

---

## 从源码构建

需要 JDK 21。Windows 下使用 `gradlew.bat`，Linux/macOS 使用 `./gradlew`：

```bash
./gradlew build
# 产物：build/libs/railswitchmap-1.0.0.jar
```

构建使用 [ModDevGradle](https://github.com/neoforged/ModDevGradle) 2.0.152 与 NeoForge 21.1.268，
编译期依赖从以下 Maven 仓库获取：

- Create / Ponder / Flywheel：`https://maven.createmod.net`
- Registrate：`https://mvn.devos.one/snapshots`
- Steam 'n' Rails、Xaero's Minimap、Xaero's World Map：`https://api.modrinth.com/maven`
- Minecraft 依赖库：Maven Central + `libraries.minecraft.net`（由 NeoForge 工具自动配置）

### 国内网络

如果 `maven.neoforged.net` 或 `libraries.minecraft.net` 访问困难，可改用附带的镜像初始化脚本：

```bash
./gradlew -I gradle/mirror.init.gradle build
```

它会把 NeoForge Maven 与 Minecraft 依赖库重定向到 BMCLAPI 镜像，并用 `gradle/local-mirror/m2`
提供少量镜像上缺失的元数据 / 产物（`minecraft-dependencies`、`fancymodloader 4.0.45`、
`earlydisplay 4.0.45`、`modlauncher 11.0.5`）。该脚本不修改 `build.gradle`，不使用镜像时无需理会。

### 在开发环境里启动游戏

`gradlew runClient` 只会加载本模组与 NeoForge。由于 Create 需要 Flywheel / Ponder 等前置，
若要直接在开发环境里测试，请把实例 `mods/` 中的 Create、Steam 'n' Rails、Xaero 等 jar 放入
`run/mods/` 后再启动（也可以直接像普通玩家一样把构建产物放进你的 PCL 实例测试）。

---

## 工作原理（给想改代码的人）

- `com.railswitchmap.client.SwitchStore`：客户端每 10 tick 扫描一次玩家周围已加载区块中的
  `TrackSwitchBlockEntity`，把状态（朝向、类型、`SwitchState`、红石锁定、`TrackSwitch` 的可用岔道）镜像到 `SwitchMarker`；
  区块卸载后保留为“记忆条目”，并按世界写入 `railswitchmap/cache/<world>.json`。
- `com.railswitchmap.network`：`toggle_switch`（客户端→服务端，动作：向右循环 / 向左循环 /
  直行 / 向左 / 向右）与 `toggle_switch_result`（服务端→客户端，结果状态 + 新方向）。
- `com.railswitchmap.server.ServerSwitchHandler`：校验并执行切换，不依赖任何访问转换器或反射。
- `com.railswitchmap.compat.xaero`：
  - 世界地图：实现 Xaero 的 `MapElementRenderProvider / MapElementRenderer / MapElementReader`
    三件套，并通过 `WorldMap.mapElementRenderHandler#add` 在运行时注册；右键菜单复用 Xaero 的
    `RightClickOption`。
  - 小地图：实现 `MinimapElementRenderer` 等接口，注册到
    `HudMod.INSTANCE.getMinimap().getOverMapRendererHandler()`。
  - 图标：512×512 图集 `assets/railswitchmap/textures/gui/switch_icons.png`，32×32 格子，含 4 种岔道形状 ×
    当前方向（共 9 个字形）× 安山岩/黄铜两种徽章，以及对应的两组去色锁定版 + 锁定小锁（由
    `tools/generate_icons.py` 生成，纯标准库，无需 Pillow）。
- `com.railswitchmap.mixin.GuiMapLeftClickMixin`：Xaero 的元素 API 只把右键事件派发给元素，
  左键点击切换因此通过一个极小的 `@Inject`（注入 `GuiMap#mapClicked` 的 HEAD，仅处理左键）
  实现；当未安装世界地图时，mixin 插件 `RailSwitchMapMixinPlugin` 会跳过应用。

## 已知限制

- 未加载区块中的转辙器只能显示 *最后已知* 状态；被黄铜（自动）转辙器被列车自动扳动后，
  直到你再次靠近该区块才会刷新。
- 小地图上超出小地图可视范围的转辙器图标不会贴在边缘显示。
- 图标不随转辙器朝向旋转，“向左 / 向右” 与汽鸣铁道 HUD 中的定义一致（相对轨道前进方向）。
- 载具 / 蓝图中的转辙器不在地图上显示（只有世界中的真实方块才会）。

## 许可

[MIT](LICENSE)
