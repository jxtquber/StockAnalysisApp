package com.codex.stockanalysis

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val repository = StockRepository()
    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var searchInput: EditText
    private lateinit var resultList: LinearLayout
    private lateinit var reportContainer: LinearLayout
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildLayout())
        bindSearch()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun buildLayout(): View {
        val root = ScrollView(this).apply {
            setBackgroundColor(color("#F6F7FB"))
            isFillViewport = true
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }
        root.addView(content)

        content.addView(text("股票深度分析", 26, "#172033", true))
        content.addView(text("输入股票名称、代码或拼音缩写", 14, "#607085"))

        searchInput = EditText(this).apply {
            hint = "例如：茅台 / 600519 / GZMT"
            textSize = 17f
            setSingleLine(true)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(Color.WHITE)
        }
        content.addView(searchInput, margins(match(), wrap(), 0, dp(16), 0, dp(12)))

        progressBar = ProgressBar(this).apply {
            visibility = View.GONE
        }
        content.addView(progressBar, margins(wrap(), wrap(), 0, 0, 0, dp(10)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })

        resultList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(resultList)

        reportContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(reportContainer, margins(match(), wrap(), 0, dp(16), 0, 0))

        showEmptyReport()
        return root
    }

    private fun bindSearch() {
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchStocks(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun searchStocks(keyword: String) {
        if (keyword.trim().isBlank()) {
            resultList.removeAllViews()
            showEmptyReport()
            return
        }
        progressBar.visibility = View.VISIBLE
        executor.execute {
            val results = repository.searchStocks(keyword)
            runOnUiThread {
                progressBar.visibility = View.GONE
                renderSearchResults(results)
            }
        }
    }

    private fun renderSearchResults(stocks: List<Stock>) {
        resultList.removeAllViews()
        if (stocks.isEmpty()) {
            resultList.addView(panel("没有找到匹配股票"))
            return
        }
        stocks.forEach { stock ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                setBackgroundColor(Color.WHITE)
                setOnClickListener { loadReport(stock) }
            }
            row.addView(text(stock.name, 18, "#172033", true))
            row.addView(text("${stock.market} · ${stock.symbol} · ${stock.pinyin}", 13, "#607085"))
            resultList.addView(row, margins(match(), wrap(), 0, 0, 0, dp(8)))
        }
    }

    private fun loadReport(stock: Stock) {
        progressBar.visibility = View.VISIBLE
        reportContainer.removeAllViews()
        reportContainer.addView(panel("正在生成 ${stock.name} 的深度分析报告..."))
        executor.execute {
            val report = repository.loadReport(stock)
            runOnUiThread {
                progressBar.visibility = View.GONE
                renderReport(report)
            }
        }
    }

    private fun renderReport(report: StockReport) {
        reportContainer.removeAllViews()
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(Color.WHITE)
        }
        header.addView(text("${report.name} ${report.symbol}", 22, "#172033", true))
        header.addView(text("更新时间：${report.updatedAt}", 13, "#607085"))
        header.addView(text(report.summary, 16, "#172033"))
        reportContainer.addView(header, margins(match(), wrap(), 0, 0, 0, dp(10)))

        val signals = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setBackgroundColor(Color.WHITE)
        }
        signals.addView(text("核心信号", 18, "#172033", true))
        report.signals.forEach { signal ->
            signals.addView(text("${signal.name}：${signal.value}", 15, signalColor(signal.level)))
        }
        reportContainer.addView(signals, margins(match(), wrap(), 0, 0, 0, dp(10)))

        report.sections.forEach { section ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                setBackgroundColor(Color.WHITE)
            }
            card.addView(text(section.title, 18, "#172033", true))
            card.addView(text(section.body, 15, "#344258"))
            reportContainer.addView(card, margins(match(), wrap(), 0, 0, 0, dp(10)))
        }
    }

    private fun showEmptyReport() {
        reportContainer.removeAllViews()
        reportContainer.addView(panel("选择一只股票后，这里会展示深度分析报告。"))
    }

    private fun panel(message: String): View {
        return text(message, 15, "#607085").apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(Color.WHITE)
        }
    }

    private fun text(value: String, size: Int, color: String, bold: Boolean = false): TextView {
        return TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color(color))
            includeFontPadding = true
            if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
            setLineSpacing(2f, 1.08f)
        }
    }

    private fun signalColor(level: SignalLevel): String {
        return when (level) {
            SignalLevel.Positive -> "#0F7B52"
            SignalLevel.Warning -> "#B45309"
            SignalLevel.Neutral -> "#344258"
        }
    }

    private fun color(value: String): Int = Color.parseColor(value)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun match(): Int = ViewGroup.LayoutParams.MATCH_PARENT
    private fun wrap(): Int = ViewGroup.LayoutParams.WRAP_CONTENT

    private fun margins(width: Int, height: Int, left: Int, top: Int, right: Int, bottom: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(width, height).apply {
            setMargins(left, top, right, bottom)
        }
    }
}
