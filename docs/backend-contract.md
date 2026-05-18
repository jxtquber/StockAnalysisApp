# 后端接口契约

Android 端把 GitHub `wkingnet/stock-analysis` 作为分析后端能力来源，但该项目本身是 Python 脚本，不是 Android 可直接调用的库。推荐用一个轻量 HTTP 服务包装它。

## 股票搜索

`GET /stocks/search?q={keyword}`

```json
{
  "items": [
    {
      "symbol": "600519",
      "name": "贵州茅台",
      "market": "SH",
      "pinyin": "GZMT"
    }
  ]
}
```

## 深度报告

`GET /stocks/{symbol}/report`

```json
{
  "symbol": "600519",
  "name": "贵州茅台",
  "updatedAt": "2026-05-18 15:30",
  "summary": "趋势强势，估值处于历史中高区间。",
  "sections": [
    {
      "title": "趋势分析",
      "body": "基于均线、成交量、阶段高低点生成的分析文本。"
    }
  ],
  "signals": [
    {
      "name": "趋势",
      "value": "偏强",
      "level": "positive"
    }
  ]
}
```

## 对接 stock-analysis 的建议

- 搜索接口可以先维护一份 A 股代码表，支持名称、代码、拼音首字母匹配。
- 报告接口调用 `stock-analysis` 项目的数据读取和指标计算逻辑，把选股、趋势、成交量、财务或回测结果整理成上面的 JSON。
- Android 端不做投资结论，只展示数据分析结果和风险提示。
