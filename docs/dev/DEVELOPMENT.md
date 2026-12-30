# 构建、编译规范和客户端回归

从 [开发入口](../../README.md#开发入口) 开始，先查 [已有功能](CAPABILITIES.md)。Gradle 使用 JDK 25，游戏使用 Java 8。在项目根目录的 PowerShell 中运行，客户端需要图形桌面。MixinBooter 11.18 由 Gradle 提供，避免在 run/mods 放重复 JAR。

## 开发流程

1. 对照[交接](HANDOFF.md)和 `build/smoke` 最近报告，检查工作树与现有用例。从[路线图](../PLAN.md#路线图)选择能力，写明场景、预期类型、错误位置和兼容边界。
2. 对照依赖 JAR 核实脚本可见成员、重载、已有扩展与 Mixin 顺序。按下方规范实现，并同步补正例、负例和旧语法共存用例，覆盖空输入、作用域、求值次数和短路。
3. 先构建，按需跑目标用例，再串行执行完整客户端回归。核对结果和诊断后，将可用行为写入 [Wiki](../README.md)。只在路线图更新阶段状态，在交接中记录最近报告、局限和下一步。提案表只维护设计规则与验收方式。

## 编译规范

1. 禁止用正则替换、读取并重新拼接整个脚本实现扩展。保留 CRT 和 ZenUtils 的词法规则、注释和预处理器行为。
2. 直接复用 ZenTokener、ParsedExpression、ZenType 和原生编译环境。变量、重载、成员和类型错误交给原有检查器。
3. 仅在确认扩展语法后消费 Token。前瞻失败须恢复位置和标记栈。已有合法调用优先。共同注入点先核对 ZenUtils，再选择最小注入范围。
4. 所有 .zs 文件直接使用新语法，无需文件标记。
5. 保留原始 ZenPosition，诊断应指向当前文件的实际出错行列。带副作用的左值和索引只求值一次，保持短路顺序。
6. 优先使用已有成员和扩展注册机制。语法糖组合现有节点，确需保留求值顺序或推断回调类型时才补充编译节点。类型别名使用 EnvironmentScript 和 SymbolType，原生数组遍历优先使用 IZenIterator。

## 直接启动游戏测试

```powershell
.\gradlew.bat build
.\smoke.ps1
.\smoke.ps1 -Case core
.\smoke.ps1 -Case none
```

[smoke.ps1](../../smoke.ps1) 可直接启动 runClient。关闭使用相同 run 目录的其他客户端。默认串行启动三次，分别运行正常脚本、解析负例和类型负例。解析错误会阻止后续类型检查，所以两类错误分开加载。

|筛选项|运行内容|
|---|---|
|core、power|分别检查语言示例、幂运算输出|
|error、diagnostics|分别检查幂表达式错误、其他解析错误|
|types|类型和成员诊断|
|none|仅运行 run/scripts 现有脚本|

在 [fixtures](../../src/test/fixtures) 添加 .zs，在 [smoke.psd1](../../src/test/smoke.psd1) 注册同名用例、分组和期望输出或诊断。负例精确核对本轮文件、行号、消息前缀和数量，符合预期即成功。脚本只清理本轮临时文件。

MenuProbe 在首次绘制主菜单后请求退出，普通 runClient 不自动退出。默认每轮 240 秒，可用 -TimeoutSeconds 调整。build/smoke/编号/report.json 记录 pass、menu、gradle、意外错误及原始诊断。排查时查看同目录 client.log、stderr.log、crafttweaker.log 和 latest.log。
