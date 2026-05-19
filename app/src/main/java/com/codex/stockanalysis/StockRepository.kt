package com.codex.stockanalysis

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class StockRepository(
    private val baseUrl: String = "http://10.0.2.2:8765"
) {
    private val fallbackStocks = listOf(
        Stock("600519", "贵州茅台", "SH", "GZMT"),
        Stock("000001", "平安银行", "SZ", "PAYH"),
        Stock("300750", "宁德时代", "SZ", "NDSD"),
        Stock("300274", "阳光电源", "SZ", "YGDY"),
        Stock("601318", "中国平安", "SH", "ZGPA"),
        Stock("000858", "五粮液", "SZ", "WLY"),
        Stock("600036", "招商银行", "SH", "ZSYH"),
        Stock("002594", "比亚迪", "SZ", "BYD")
    )

    fun searchStocks(keyword: String): List<Stock> {
        val query = keyword.trim()
        if (query.isBlank()) return emptyList()
        return runCatching { searchRemote(query) }
            .getOrElse { searchFallback(query) }
            .ifEmpty { searchFallback(query) }
    }

    fun loadReport(stock: Stock): StockReport {
        return runCatching { loadRemoteReport(stock) }
            .getOrElse { buildFallbackReport(stock) }
    }

    private fun searchRemote(keyword: String): List<Stock> {
        val encoded = URLEncoder.encode(keyword, "UTF-8")
        val json = requestJson("$baseUrl/stocks/search?q=$encoded")
        val items = json.optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            Stock(
                symbol = item.optString("symbol"),
                name = item.optString("name"),
                market = item.optString("market"),
                pinyin = item.optString("pinyin")
            ).takeIf { it.symbol.isNotBlank() && it.name.isNotBlank() }
        }
    }

    private fun loadRemoteReport(stock: Stock): StockReport {
        val json = requestJson("$baseUrl/stocks/${stock.symbol}/report")
        val signals = json.optJSONArray("signals").toSignalList()
        val sections = json.optJSONArray("sections").toSectionList()
        return StockReport(
            symbol = json.optString("symbol", stock.symbol),
            name = json.optString("name", stock.name),
            updatedAt = json.optString("updatedAt"),
            summary = json.optString("summary"),
            signals = signals,
            sections = sections
        )
    }

    private fun requestJson(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 2500
            readTimeout = 5000
        }
        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
            JSONObject(reader.readText())
        }
    }

    private fun searchFallback(keyword: String): List<Stock> {
        val text = keyword.lowercase()
        val matches = fallbackStocks.filter { stock ->
            stock.symbol.contains(text) ||
                stock.name.contains(keyword, ignoreCase = true) ||
                stock.pinyin.lowercase().contains(text)
        }
        if (matches.isNotEmpty()) return matches
        if (keyword.matches(Regex("\\d{6}"))) {
            return listOf(Stock(keyword, "股票 $keyword", inferMarket(keyword), ""))
        }
        return emptyList()
    }

    private fun inferMarket(symbol: String): String {
        return when {
            symbol.startsWith("6") -> "SH"
            symbol.startsWith("0") || symbol.startsWith("3") -> "SZ"
            symbol.startsWith("8") || symbol.startsWith("4") -> "BJ"
            else -> ""
        }
    }

    private fun buildFallbackReport(stock: Stock): StockReport {
        val now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        return StockReport(
            symbol = stock.symbol,
            name = stock.name,
            updatedAt = now,
            summary = "${stock.name} 当前报告来自本地示例分析。接入 stock-analysis 后端后，这里会展示真实的趋势、量价、估值和风险分析。",
            signals = listOf(
                ReportSignal("趋势", "待接入后端", SignalLevel.Neutral),
                ReportSignal("成交量", "样例", SignalLevel.Neutral),
                ReportSignal("风险", "需复核", SignalLevel.Warning)
            ),
            sections = listOf(
                ReportSection("趋势分析", "移动均线、阶段高低点、趋势斜率等指标需要由 stock-analysis 后端计算后返回。APP 端负责展示和交互。"),
                ReportSection("量价结构", "报告将展示成交量变化、放量突破、缩量回撤、价格区间等结构化判断。"),
                ReportSection("风险提示", "股票分析结果仅作为数据观察，不构成投资建议。真实使用时建议增加数据时间、数据源、模型版本和置信度。")
            )
        )
    }

    private fun JSONArray?.toSignalList(): List<ReportSignal> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index ->
            val item = optJSONObject(index) ?: return@mapNotNull null
            ReportSignal(
                name = item.optString("name"),
                value = item.optString("value"),
                level = when (item.optString("level")) {
                    "positive" -> SignalLevel.Positive
                    "warning" -> SignalLevel.Warning
                    else -> SignalLevel.Neutral
                }
            )
        }
    }

    private fun JSONArray?.toSectionList(): List<ReportSection> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index ->
            val item = optJSONObject(index) ?: return@mapNotNull null
            ReportSection(
                title = item.optString("title"),
                body = item.optString("body")
            ).takeIf { it.title.isNotBlank() || it.body.isNotBlank() }
        }
    }
}
