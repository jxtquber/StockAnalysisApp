package com.codex.stockanalysis

data class Stock(
    val symbol: String,
    val name: String,
    val market: String,
    val pinyin: String = ""
)

data class ReportSignal(
    val name: String,
    val value: String,
    val level: SignalLevel
)

enum class SignalLevel {
    Positive,
    Neutral,
    Warning
}

data class ReportSection(
    val title: String,
    val body: String
)

data class StockReport(
    val symbol: String,
    val name: String,
    val updatedAt: String,
    val summary: String,
    val signals: List<ReportSignal>,
    val sections: List<ReportSection>
)
