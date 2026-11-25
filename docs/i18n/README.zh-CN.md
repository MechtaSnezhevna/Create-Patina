<p align="center"><img src="https://raw.githubusercontent.com/MechtaSnezhevna/Create-Patina/refs/heads/1.21.1/src/main/resources/logo.png" alt="Logo" width="128"></p>
<h1 align="center">机械动力: 铜染光阴</h1>

一个机械动力附属模组，为含有铜材质的物品与方块添加了氧化变种及其氧化机制。

**下载链接:** [Modrinth](https://modrinth.com/mod/create-patina) or [Github Releases](https://github.com/MechtaSnezhevna/Create-Patina/releases)

**相关资源:** [Better Create Patina Pipes](https://modrinth.com/resourcepack/better-create-patina-pipes), [Touhou Little Maid: Patina](https://github.com/Billadom0123/MaidPatina)

**其他语言版本:**
[English](../../README.md) | [简体中文](README.zh-CN.md)

**有什么新内容？请看** [更新日志](../../CHANGELOG.md)

## 特性

### 新增方块

为机械动力中**所有**含有铜材质的方块，添加了锈蚀的/斑驳的/氧化的/涂蜡的……共计 **7** 种氧化变种。

同时，原版的氧化机制也对这些方块生效。

为你带来更加真实、沉浸的机器搭建体验！

### 新增物品

- **铜锈时钟**: `右键点击` 可将未涂蜡的方块推进到下一个氧化阶段，`长按右键` 可通过界面面板将方块调整到任意氧化阶段。拥有 `256` 点耐久。**依次** 注入`100mB 水`和`100mB 蜂蜜`可恢复 `128` 点耐久。

### 新增配方

- **推进氧化阶段**：通过`注液` 或 `批量洗涤`
- **涂蜡**：通过`注蜜` 或 `批量涂蜡（鼓风机+蜂蜜流体）`
- **脱蜡/除锈**：通过`使用握持斧或砂纸的机械手`或像打磨粗玫瑰石英一样，`手持砂纸`对其`右键`即可逐级除锈或脱蜡
- **装配铜锈时钟**：通过`序列装配`，用`机械手`依次向`钟`安装`精密构件`、`铜板`与`蜜脾`，使用水和蜂蜜增加耐久。

### 新增标签

新增 8 个按氧化程度划分的物品标签：

- `createpatina:unaffected`、`createpatina:exposed`、`createpatina:weathered`、`createpatina:oxidized`——未涂蜡的四个阶段。
- `createpatina:waxed`、`createpatina:waxed_exposed`、`createpatina:waxed_weathered`、`createpatina:waxed_oxidized`——对应的涂蜡版本。

原版铜方块、机械动力的铜制方块，以及本模组的全部氧化变体都会被归入对应标签。
- `createpatina:fan_processing_catalysts/honeying`——批量涂蜡鼓风机触媒的方块与流体标签，与机械动力的 `create:fan_processing_catalysts/*` 约定一致。蜂蜜流体默认即为触媒，任何普通方块或其它流体都可以通过加入标签来成为触媒（例如 `minecraft:honey_block` 已默认加入，且对风扇气流透明）。

## 配置

- **在 JEI 中折叠同类方块**: 若启用，**不**分别显示氧化变种，悬浮鼠标于未氧化物品上可浏览其变体。
- **启用移动式流体接口交叉匹配**: 若启用，不同氧化程度的移动式流体接口可以相互对接。
- **氧化整个流体储罐**: 若启用，自然氧化会让整个流体储罐多方块结构一起进入下一氧化阶段，大型储罐不再被拆分成支离破碎的独立小储罐。
- **工具作用于整个流体储罐**: 若启用，对流体储罐方块使用蜜脾涂蜡，或用斧/砂纸除蜡、除锈（手持或机械手）时，会作用于整个多方块储罐，大型储罐不会被拆散。使用铜锈时钟调整氧化状态时也会作用于整个多方块储罐。
- **启用随机刻氧化**: 若关闭，机械动力的未氧化方块以及本模组添加的氧化变种方块将不再被随机刻氧化，氧化状态只能通过工具进行调整。
- **启用氧化元件应力惩罚**: 若启用，动力泵的氧化变种会消耗更多应力、推送流体的距离更短，蒸汽引擎的氧化变种则产生更少的应力，数值随氧化阶段变化。各阶段的具体数值均可在服务端配置中修改，配置提示中附有未氧化变种的参考值。
