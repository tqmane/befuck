package dev.tqmane.befuck.symbols

/** 3.105.1's screen exposes a privacy-filtered Precise/Approximate marker, not Ready/BitmapReady. */
internal object PostMapMappings31051 {
    private val config = PostMapSymbolResolver.SheetPostMapConfig(
        display = "y3i",
        marker = "x3i",
        approximate = "v3i",
        precise = "w3i",
        renderOwner = "u3i",
        function0 = "yn9",
        function1 = "co9",
        closeOwner = "vmf",
        unitOwner = "vep",
        versionLabel = "3.105.1",
    )

    fun resolve(loader: ClassLoader): PostMapSymbols? = PostMapSymbolResolver.resolveSheetPostMap(loader, config)
}
