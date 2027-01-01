package com.example.data

/** TradingView widget-er jonno symbol mapping. */
object TradingViewSymbols {

    fun forQuotexAsset(asset: QuotexAsset): String = when (asset) {
        QuotexAsset.EURUSD -> "FX:EURUSD"
        QuotexAsset.GBPUSD -> "FX:GBPUSD"
        QuotexAsset.USDJPY -> "FX:USDJPY"
        QuotexAsset.AUDUSD -> "FX:AUDUSD"
        QuotexAsset.USDCAD -> "FX:USDCAD"
        QuotexAsset.USDCHF -> "FX:USDCHF"
        QuotexAsset.NZDUSD -> "FX:NZDUSD"
        QuotexAsset.EURGBP -> "FX:EURGBP"
        QuotexAsset.BTCUSD -> "BINANCE:BTCUSDT"
        QuotexAsset.ETHUSD -> "BINANCE:ETHUSDT"
        QuotexAsset.SOLUSD -> "BINANCE:SOLUSDT"
        QuotexAsset.XRPUSD -> "BINANCE:XRPUSDT"
        QuotexAsset.GOLD -> "OANDA:XAUUSD"
        QuotexAsset.SILVER -> "OANDA:XAGUSD"
        QuotexAsset.OIL -> "TVC:USOIL"
        QuotexAsset.US30 -> "OANDA:US30USD"
        QuotexAsset.NAS100 -> "OANDA:NAS100USD"
        QuotexAsset.SPX500 -> "OANDA:SPX500USD"
        QuotexAsset.AAPL -> "NASDAQ:AAPL"
        QuotexAsset.MSFT -> "NASDAQ:MSFT"
        QuotexAsset.NVDA -> "NASDAQ:NVDA"
        QuotexAsset.TSLA -> "NASDAQ:TSLA"
    }

    fun forTradingPair(pair: TradingPair): String = "BINANCE:${pair.base}USDT"

    /** TradingView interval code. */
    fun intervalFor(timeframe: Timeframe): String = when (timeframe) {
        Timeframe.M1 -> "1"
        Timeframe.M5 -> "5"
        Timeframe.M15 -> "15"
        Timeframe.H1 -> "60"
        Timeframe.H4 -> "240"
        Timeframe.D1 -> "D"
    }
}
