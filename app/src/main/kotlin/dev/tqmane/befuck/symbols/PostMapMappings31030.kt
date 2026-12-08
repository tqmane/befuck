package dev.tqmane.befuck.symbols

/** 3.103.0's screen exposes a privacy-filtered Precise/Approximate marker, not Ready/BitmapReady. */
internal object PostMapMappings31030 {
    private val config = PostMapSymbolResolver.SheetPostMapConfig(
        display = "o0i",
        marker = "n0i",
        approximate = "l0i",
        precise = "m0i",
        renderOwner = "k0i",
        function0 = "jn9",
        function1 = "nn9",
        closeOwner = "b0h",
        unitOwner = "z1p",
        versionLabel = "3.103.0",
    )

    fun resolve(loader: ClassLoader): PostMapSymbols? = PostMapSymbolResolver.resolveSheetPostMap(loader, config)
}
