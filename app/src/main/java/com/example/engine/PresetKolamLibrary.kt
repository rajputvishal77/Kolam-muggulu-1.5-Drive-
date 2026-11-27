package com.example.engine

object PresetKolamLibrary {

    /**
     * Instant lightweight initial 3x3 design for ViewModel cold start on the main thread.
     * Avoids running multi-design Sikku search loops synchronously during Activity creation.
     */
    fun createFastInitialDesign(): KolamDesign {
        val dots3x3 = PrastaramEngine.generateSquareDots(3, 3)
        val gates3x3 = PrastaramEngine.findGateSites(dots3x3).associate { it.coord to true }
        return KolamDesign(
            name = "Brahma Mudichu",
            description = "Classic 3×3 continuous 1-stroke Sikku knot",
            family = GridFamily.SQUARE,
            formula = "3×3",
            squareRows = 3,
            squareCols = 3,
            dots = dots3x3,
            openGates = gates3x3,
            curvature = 0.92f,
            strokeWidth = 4.4f,
            colorMode = KolamColorMode.FESTIVAL,
            brushColorHex = "#F8FAFC",
            chalkGlow = true,
            isFavorite = true,
            isPreloaded = true
        )
    }

    fun createDefaultPresets(): List<KolamDesign> {
        val now = System.currentTimeMillis()

        // 1. 3x3 Brahma Mudichu (1-Stroke D4 Sikku)
        val dots3x3 = PrastaramEngine.generateSquareDots(3, 3)
        val gates3x3 = PrastaramEngine.findSingleStrokeSikku(dots3x3, SymmetryClass.D4, seed = 101L)

        // 2. 1-3-3-1 Srivatsa (Auspicious Temple Knot)
        val dotsSrivatsa = PrastaramEngine.dotsFromRows(listOf(1, 3, 3, 1))
        val gatesSrivatsa = PrastaramEngine.findSingleStrokeSikku(dotsSrivatsa, SymmetryClass.MIRROR, seed = 202L)

        // 3. 1-5-1 Lotus Sikku
        val dots151 = PrastaramEngine.generateDiamondDots(5)
        val gates151 = PrastaramEngine.findSingleStrokeSikku(dots151, SymmetryClass.D4, seed = 303L)

        // 4. 5x5 Padi Kolam (All Open Pure Weave)
        val dots5x5 = PrastaramEngine.generateSquareDots(5, 5)
        val gates5x5Pure = PrastaramEngine.findGateSites(dots5x5).associate { it.coord to true }

        // 5. 4x4 Kambi Weave (Sharp geometric Kambi style)
        val dots4x4 = PrastaramEngine.generateSquareDots(4, 4)
        val gates4x4 = PrastaramEngine.findSingleStrokeSikku(dots4x4, SymmetryClass.D4, seed = 404L)

        // 6. 3-5-3 Twin Petal Muggulu
        val dots353 = PrastaramEngine.dotsFromRows(listOf(3, 5, 3))
        val gates353 = PrastaramEngine.findSingleStrokeSikku(dots353, SymmetryClass.MIRROR, seed = 505L)

        // 7. 7-5-3-1 Star Muggulu
        val dots7531 = PrastaramEngine.dotsFromRows(listOf(7, 5, 3, 1))
        val gates7531 = PrastaramEngine.findSingleStrokeSikku(dots7531, SymmetryClass.MIRROR, seed = 606L)

        // 8. 9-7-5-7-9 Festival Mandalam
        val dotsMandalam = PrastaramEngine.dotsFromRows(listOf(9, 7, 5, 7, 9))
        val gatesMandalam = PrastaramEngine.findSingleStrokeSikku(dotsMandalam, SymmetryClass.D4, seed = 707L)

        return listOf(
            KolamDesign(
                name = "Brahma Mudichu",
                description = "Classic 3×3 continuous 1-stroke Sikku knot",
                family = GridFamily.SQUARE,
                formula = "3×3",
                squareRows = 3,
                squareCols = 3,
                dots = dots3x3,
                openGates = gates3x3,
                curvature = 0.92f,
                strokeWidth = 4.4f,
                colorMode = KolamColorMode.FESTIVAL,
                brushColorHex = "#F8FAFC",
                chalkGlow = true,
                isFavorite = true,
                isPreloaded = true,
                createdAt = now - 80_000,
                updatedAt = now - 80_000
            ),
            KolamDesign(
                name = "Śrīvatsa Knot",
                description = "Traditional 1-3-3-1 auspicious temple emblem",
                family = GridFamily.ROW_SEQUENCE,
                formula = "1-3-3-1",
                rowSequenceText = "1-3-3-1",
                dots = dotsSrivatsa,
                openGates = gatesSrivatsa,
                curvature = 0.88f,
                strokeWidth = 4.2f,
                colorMode = KolamColorMode.FESTIVAL,
                brushColorHex = "#EC4899",
                chalkGlow = true,
                isFavorite = true,
                isPreloaded = true,
                createdAt = now - 70_000,
                updatedAt = now - 70_000
            ),
            KolamDesign(
                name = "Lotus Sikku",
                description = "1-5-1 diamond Pulli lotus braid",
                family = GridFamily.DIAMOND,
                formula = "1-5-1",
                diamondPeak = 5,
                dots = dots151,
                openGates = gates151,
                curvature = 0.95f,
                strokeWidth = 4.0f,
                colorMode = KolamColorMode.FESTIVAL,
                brushColorHex = "#FACC15",
                chalkGlow = true,
                isFavorite = false,
                isPreloaded = true,
                createdAt = now - 60_000,
                updatedAt = now - 60_000
            ),
            KolamDesign(
                name = "5×5 Pure Weave",
                description = "Piṅgala #1 all-open interlocking lattice",
                family = GridFamily.SQUARE,
                formula = "5×5",
                squareRows = 5,
                squareCols = 5,
                dots = dots5x5,
                openGates = gates5x5Pure,
                curvature = 0.85f,
                strokeWidth = 3.8f,
                colorMode = KolamColorMode.FESTIVAL,
                brushColorHex = "#F8FAFC",
                chalkGlow = true,
                isFavorite = false,
                isPreloaded = true,
                createdAt = now - 50_000,
                updatedAt = now - 50_000
            ),
            KolamDesign(
                name = "4×4 Kambi Star",
                description = "Crisp architectural 0% curvature Kambi weave",
                family = GridFamily.SQUARE,
                formula = "4×4",
                squareRows = 4,
                squareCols = 4,
                dots = dots4x4,
                openGates = gates4x4,
                curvature = 0.20f,
                strokeWidth = 4.0f,
                colorMode = KolamColorMode.SINGLE_BRUSH,
                brushColorHex = "#F97316",
                chalkGlow = true,
                isFavorite = false,
                isPreloaded = true,
                createdAt = now - 40_000,
                updatedAt = now - 40_000
            ),
            KolamDesign(
                name = "3-5-3 Courtyard",
                description = "Symmetrical threshold Muggulu",
                family = GridFamily.ROW_SEQUENCE,
                formula = "3-5-3",
                rowSequenceText = "3-5-3",
                dots = dots353,
                openGates = gates353,
                curvature = 0.90f,
                strokeWidth = 4.0f,
                colorMode = KolamColorMode.FESTIVAL,
                brushColorHex = "#22C55E",
                chalkGlow = true,
                isFavorite = false,
                isPreloaded = true,
                createdAt = now - 30_000,
                updatedAt = now - 30_000
            ),
            KolamDesign(
                name = "7-5-3-1 Gopuram",
                description = "Tapering temple tower Pulli sequence",
                family = GridFamily.ROW_SEQUENCE,
                formula = "7-5-3-1",
                rowSequenceText = "7-5-3-1",
                dots = dots7531,
                openGates = gates7531,
                curvature = 0.86f,
                strokeWidth = 3.8f,
                colorMode = KolamColorMode.FESTIVAL,
                brushColorHex = "#F8FAFC",
                chalkGlow = true,
                isFavorite = false,
                isPreloaded = true,
                createdAt = now - 20_000,
                updatedAt = now - 20_000
            ),
            KolamDesign(
                name = "9-7-5-7-9 Mandalam",
                description = "Grand festival Pulli Mandalam",
                family = GridFamily.ROW_SEQUENCE,
                formula = "9-7-5-7-9",
                rowSequenceText = "9-7-5-7-9",
                dots = dotsMandalam,
                openGates = gatesMandalam,
                curvature = 0.90f,
                strokeWidth = 3.5f,
                colorMode = KolamColorMode.FESTIVAL,
                brushColorHex = "#EC4899",
                chalkGlow = true,
                isFavorite = true,
                isPreloaded = true,
                createdAt = now - 10_000,
                updatedAt = now - 10_000
            )
        )
    }

    fun createDefaultDotPresets(): List<DotPreset> {
        val now = System.currentTimeMillis()
        return listOf(
            DotPreset(
                name = "Śrīvatsa 1-3-3-1",
                family = GridFamily.ROW_SEQUENCE,
                formula = "1-3-3-1",
                dots = PrastaramEngine.dotsFromRows(listOf(1, 3, 3, 1)),
                createdAt = now - 3000
            ),
            DotPreset(
                name = "Festival 9-7-5-7-9",
                family = GridFamily.ROW_SEQUENCE,
                formula = "9-7-5-7-9",
                dots = PrastaramEngine.dotsFromRows(listOf(9, 7, 5, 7, 9)),
                createdAt = now - 2000
            ),
            DotPreset(
                name = "Lotus 1-7-1",
                family = GridFamily.DIAMOND,
                formula = "1-7-1",
                dots = PrastaramEngine.generateDiamondDots(7),
                createdAt = now - 1000
            )
        )
    }
}
