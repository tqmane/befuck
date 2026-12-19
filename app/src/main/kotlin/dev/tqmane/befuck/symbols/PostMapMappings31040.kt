package dev.tqmane.befuck.symbols

/** 3.104.0's screen exposes a privacy-filtered Precise/Approximate marker, not Ready/BitmapReady. */
internal object PostMapMappings31040 {
    private val config = PostMapSymbolResolver.SheetPostMapConfig(
        display = "g7i",
        marker = "f7i",
        approximate = "d7i",
        precise = "e7i",
        renderOwner = "c7i",
        function0 = "pp9",
        function1 = "tp9",
        closeOwner = "vpf",
        unitOwner = "rip",
        versionLabel = "3.104.0",
    )

    fun resolve(loader: ClassLoader): PostMapSymbols? = PostMapSymbolResolver.resolveSheetPostMap(loader, config)
}
