package dev.tqmane.befuck.symbols

/** 3.102.0's screen exposes a privacy-filtered Precise/Approximate marker, not Ready/BitmapReady. */
internal object PostMapMappings31020 {
    private val config = PostMapSymbolResolver.SheetPostMapConfig(
        display = "swh",
        marker = "rwh",
        approximate = "pwh",
        precise = "qwh",
        renderOwner = "owh",
        function0 = "bm9",
        function1 = "fm9",
        closeOwner = "aod",
        unitOwner = "f0p",
        versionLabel = "3.102.0",
    )

    fun resolve(loader: ClassLoader): PostMapSymbols? = PostMapSymbolResolver.resolveSheetPostMap(loader, config)
}
