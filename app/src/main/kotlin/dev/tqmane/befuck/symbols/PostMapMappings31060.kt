package dev.tqmane.befuck.symbols

/** 3.106.0's screen exposes a privacy-filtered Precise/Approximate marker, not Ready/BitmapReady. */
internal object PostMapMappings31060 {
    private val config = PostMapSymbolResolver.SheetPostMapConfig(
        display = "wbi",
        marker = "vbi",
        approximate = "tbi",
        precise = "ubi",
        renderOwner = "sbi",
        function0 = "ht9",
        function1 = "lt9",
        closeOwner = "ht9",
        unitOwner = "pqp",
        versionLabel = "3.106.0",
    )

    fun resolve(loader: ClassLoader): PostMapSymbols? = PostMapSymbolResolver.resolveSheetPostMap(loader, config)
}
