# 股票深度分析 Android APP

原生 Android 手机端工程。输入股票名称或代码后支持模糊搜索，选择股票后展示深度分析报告。

## 当前能力

- 股票名称、拼音缩写、代码模糊搜索
- 搜索结果列表选择
- 深度分析报告展示
- 后端接口不可用时自动使用内置示例数据
- 为 GitHub `wkingnet/stock-analysis` Python 项目预留 HTTP 接口适配层

## 建议后端接口

手机端默认请求 `http://10.0.2.2:8765`，Android 模拟器访问宿主机服务要使用 `10.0.2.2`。

```text
GET /stocks/search?q=茅台
GET /stocks/600519/report
```

响应格式见 `docs/backend-contract.md`。

## 打开方式

用 Android Studio 打开本目录 `D:\CodeX\AI Code\StockAnalysisApp`，等待 Gradle 同步后运行 `app`。

我当前环境没有 Android SDK/Gradle，无法在这里完成 APK 编译；工程结构按 Android Studio 标准创建。
