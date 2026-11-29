# Chicken Sand

Minecraft **26.3** / Fabric。每只鸡有**两条染色体**：空染色体是原版隐性，喂进去的方块是显性；下什么蛋、后代带什么基因都由这两条决定。

## 遗传规则

- 默认/没喂过的鸡：两条都是隐性 → 下原版蛋（按变种 `egg` / `brown_egg` / `blue_egg`）。
- **一次喂食随机替换一条染色体**为所喂方块；另一条不变。
- 表现型：
  - 一条显性 + 一条隐性 → 下显性方块（隐性被压住）。
  - 两条相同显性 → 一直下该方块。
  - 两条不同显性 → **每次下蛋随机二选一**。
  - 两条隐性 → 原版蛋。
- **繁殖**：两只鸡各随机传一条染色体，小鸡得到两条（父母各一）。小鸡不继承名字、冷却、沙计数或“啥子”状态；变种按原版继承。
- 没被喂过的小鸡也可能带显性基因（从父母遗传），成年后直接下对应方块。
- 旧 1.5.x 的 `ChickenSandFed` 会迁移成一条显性 + 一条隐性。

## 喂食规则

- 接受 26.3 的所有 `Fallable` 重力方块，以及之前点名放行的 16 色成品混凝土。
- 非沙子喂食会把每日冷却设到 `now + 24000` tick；**冷却内所有重力方块喂食都拒绝，包括沙子**。
- 沙子本身不设冷却：没冷却时可以连续喂；如果鸡刚被其它方块占住冷却，沙子也喂不进去。
- 每只鸡的冷却、沙计数、基因都独立。

## 沙子彩蛋：啥子

同一只鸡在 **24000 tick 窗口内第 3 次喂沙** 后进入**临时啥子**：

- 彩虹名“啥子” + 红/绿/紫/白粒子光环。
- **3 游戏日（72000 tick）不下蛋**。
- 拒绝重力方块，但**接受种子**（用于繁殖）；不能靠继续喂沙重触发。
- 只能和另一只**临时啥子**繁殖；和普通鸡或永久啥子都不产仔。
- 临时啥子 × 临时啥子 → 后代是**永久啥子**。
- 3 天后恢复：清掉名字、冷却、沙计数和彩蛋状态，两条染色体重置为隐性，重新下原版蛋。

**永久啥子**：

- 只由“临时啥子 × 临时啥子”产生；出生即永久，不会到期恢复。
- 永远保持彩虹名/粒子，**永远不下蛋**。
- **拒绝一切喂食**（重力方块和种子都不吃），**完全绝育**，不能和任何鸡繁殖。

普通鸡 × 啥子、永久啥子参与的配对都会直接取消，不会生仔。

“彩色”是彩虹名字 + 彩色粒子；鸡的模型纹理仍是原版，彩虹皮肤需要额外资源包。

## 中键复制

26.3 的实体 pick block 是**服务端处理**的。本模组在 `Mob#getPickResult` 返回鸡刷怪蛋时，把两条染色体写进蛋的 `minecraft:entity_data`。

- 创造模式中键鸡 → 得到带基因的鸡刷怪蛋；放下后继承两条染色体。
- 不复制永久/临时啥子状态、名字或冷却。
- 只装服务端即可，客户端不装也能用。

## 为什么看起来“不下”

原版 `eggTime` 首次是 6000–12000 tick（约 5–10 分钟），之后每次下蛋都重置。刚放下的鸡不会马上有产出。26.3 的 `EggLayTime` 会随鸡存档。

测试可以直接指定基因和计时器：

```mcfunction
/summon minecraft:chicken ~ ~ ~ {EggLayTime:20,ChickenSandGeneA:{id:"minecraft:sand",count:1},ChickenSandGeneB:{id:"minecraft:anvil",count:1}}
/summon minecraft:chicken ~ ~ ~ {EggLayTime:20,ChickenSandCurseEnd:999999999,ChickenSandGeneA:{id:"minecraft:sand",count:1}}
/summon minecraft:chicken ~ ~ ~ {ChickenSandPermanent:1b,ChickenSandGeneA:{id:"minecraft:sand",count:1}}
/tick rate 1000
```

## NBT 键

| 键 | 含义 |
| --- | --- |
| `ChickenSandGeneA` / `ChickenSandGeneB` | 两条染色体；不存在 = 原版隐性 |
| `ChickenSandPermanent` | `1b` = 永久啥子，绝育 |
| `ChickenSandFeedCooldown` | 每日喂食冷却结束时间 |
| `ChickenSandSandFeeds` / `ChickenSandSandWindowStart` | 沙子彩蛋窗口计数 |
| `ChickenSandCurseEnd` | 临时啥子到期时间 |
| `ChickenSandFed` | 旧版单方块字段，只读迁移用 |

## 版本

| 项目 | 版本 |
| --- | --- |
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric Loom | 1.19.4 |
| Java | 25 |

26.3 的 Minecraft jar 已不再混淆，所以 `build.gradle` 里没有 `mappings` 依赖，也不需要 Yarn。

## 构建

需要 **JDK 25**。

```bash
./gradlew build            # Windows: gradlew.bat build
```

产物：`build/libs/chicken-sand-2.0.0.jar`

Wrapper 已固定 Gradle 9.8.2（Loom 1.19.4 要求 ≥ 9.8）。默认分发地址走华为镜像，并用官方 SHA-256 校验；网络条件合适时也可以把 `gradle/wrapper/gradle-wrapper.properties` 里的 `distributionUrl` 换回 `https://services.gradle.org/distributions/gradle-9.8.2.zip`，校验和不变。

把 jar 丢进 `mods/` 即可。模组不注册任何方块/物品，**只装服务端也生效**，客户端不装也能进服（单人游戏直接装）。

## 实现

五处挂点：

1. **喂食**：`AnimalMixin` 注入 `Animal#mobInteract` 头部。服务端检查冷却；沙子豁免冷却并累计 24000 tick 窗口次数；成功时随机替换一条染色体、扣 1 个、播放进食音效并广播 `ParticleTypes.HEART`。第 3 次沙子设 `curseEnd = now + 72000`、改彩虹名、广播 `ParticleTypes.WITCH`。临时啥子只拒重力方块，种子放行；永久啥子全部拒绝。
2. **基因存档**：`ChickenMixin` 用 `@Unique ItemStack` 保存两条染色体、`@Unique long` 保存冷却/窗口/彩蛋/永久标记，注入 `addAdditionalSaveData` / `readAdditionalSaveData`。
3. **下蛋**：`ChickenMixin` 拦截 `Chicken#aiStep` 对 `dropFromGiftLootTable` 的调用。彩蛋期间重置 `eggTime` 并返回 `false`，完全不掉蛋；否则按表现型取方块，两条隐性时原样放行原版蛋。
4. **繁殖**：`AnimalMixin` 注入 `Animal#spawnChildFromBreeding` 头部，永久啥子或“啥子 × 普通”直接清恋爱并取消；注入 `Animal#finalizeSpawnChildFromBreeding`，在真正的 offspring 上写父母各随机一条染色体；临时啥子 × 临时啥子把后代标成永久啥子并设置彩虹名。
5. **中键复制**：`MobMixin` 注入 `Mob#getPickResult` 末尾，把两条染色体编码进刷怪蛋的 `DataComponents.ENTITY_DATA`。

结合体：`ChickenSandText` 提供彩虹名组件，`FedBlockHolder` 是对鸡的基因/冷却/彩蛋访问接口。

## 目录

```
chicken-sand/
├── build.gradle
├── gradle.properties
├── settings.gradle
└── src/main/
    ├── java/com/coldcoffee/chickensand/
    │   ├── ChickenSandText.java
    │   ├── FedBlockHolder.java
    │   └── mixin/
    │       ├── AnimalMixin.java
    │       ├── ChickenMixin.java
    │       └── MobMixin.java
    └── resources/
        ├── fabric.mod.json
        └── chickensand.mixins.json
```

## 许可

MIT
