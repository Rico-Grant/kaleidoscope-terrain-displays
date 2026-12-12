# Kaleidoscope Terrain Displays · 森罗展示渲染优化

面向 Minecraft 1.21.1 的 NeoForge 客户端优化。把森罗物语静止摆放的酒瓶和菜品合入区块网格，减少密集陈列时每帧调用的方块实体渲染。放菜、取菜、改变切片数量或切制进度时，会刷新对应的网格。

## 安装

从 [Releases](../../releases) 下载 JAR，放入客户端的 `mods` 目录，再启动游戏。需要 Minecraft 1.21.1、NeoForge 21.1.267 或同系列更新版，以及至少一种下表中的森罗模组。客户端可单独安装，支持原版渲染器和 Sodium。已有油泼鱼 S3 区块展品模组时，由 S3 模组接管渲染。

| 已验证的森罗版本 | 覆盖范围 |
| --- | --- |
| 厨房 1.7.0 | 切片冷火腿、餐桌、厨房架、竹盘、果篮、蒸笼、砧板 |
| 酒馆 1.2.0 | 普通、窖藏和玻璃酒柜，倾斜酒架、圆周酒架、酒杯架 |
| 烤制附属 1.1.1 | 串盘、进阶烤串架 |

已有方块模型的菜品沿用原模型。炒锅和烤炉等设备保留实时动作。特殊材质和需要自定义绘制的物品会交回原渲染器。

从 1.1.0 开始，同一个展品在一次客户端 tick 内的更新会合并。展示网格改变时刷新对应的渲染区块段，同一区块段每 tick 最多由本模组请求一次刷新。

用准星对准展示方块并运行 `/kaleidoscope_displays inspect`，可以检查区块网格面数、等待更新的状态或回退到原渲染器的原因。该指令在客户端执行，联机也可使用。

隔离联机测试使用 NeoForge 21.1.267 客户端与 21.1.268 服务端。开启 Sodium、Iris 与 Complementary Reimagined 后，火腿、餐桌、酒柜与串盘的网格随内容更新。服务端只安装了对应的森罗模组。

## 构建

安装 JDK 21 后运行 `./gradlew build`，Windows 使用 `gradlew.bat build`。产物位于 `build/libs/`。

## English

Client-side optimization for Minecraft 1.21.1 and NeoForge 21.1.267 or a later 21.1.x build. It moves supported static dishes and drink displays from Kaleidoscope Cookery, Tavern and Grilling into chunk meshes. Inventory and block state changes rebuild the display. Cooking animations and unsupported rendering layers use their original renderers.

Install the [release JAR](../../releases) on the client with any of the supported mods above. The Youpoyu S3 addon takes precedence if both mods are installed. Build with JDK 21 and `./gradlew build`.

Version 1.1.0 coalesces display updates each client tick and requests one rebuild per changed section. Aim at a display and run `/kaleidoscope_displays inspect` to see its quad count or fallback reason.
